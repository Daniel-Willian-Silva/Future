package com.example.core

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.R
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale

data class PdfMetadataInspection(
    val fileName: String,
    val fileSizeBytes: Long
) {
    val fileSizeMbText: String
        get() = LessonMediaStore.formatFileSizeMb(fileSizeBytes)
}

data class ResolvedLessonMedia(
    val file: File,
    val fileName: String,
    val mimeType: String,
    val byteSize: Long
)

object LessonMediaStore {
    const val CHUNK_SIZE_BYTES = 512 * 1024
    const val MAX_VIDEO_UPLOAD_BYTES = 80L * 1024L * 1024L
    const val MAX_PDF_UPLOAD_BYTES = 25L * 1024L * 1024L
    const val MAX_CHUNK_COUNT = 165

    fun getDatabase(context: Context): FirebaseFirestore =
        FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))

    fun isPdfMagicBytes(bytes: ByteArray): Boolean =
        bytes.size >= 5 &&
            bytes[0] == '%'.code.toByte() &&
            bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[4] == '-'.code.toByte()

    fun formatFileSizeMb(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        if (safe < 1024L * 1024L) {
            val kb = (safe / 1024.0).coerceAtLeast(1.0)
            return String.format(Locale.US, "%.0f KB", kb)
        }
        val mb = safe / (1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f MB", mb)
    }

    private fun queryFileNameAndSize(context: Context, uri: Uri, fallbackName: String): Pair<String, Long?> {
        var displayName: String? = null
        var size: Long? = null
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx)?.trim()?.takeIf { it.isNotBlank() }
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx).takeIf { it > 0L }
                    }
                }
            }
        }
        if (size == null) {
            size = runCatching {
                context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    afd.length.takeIf { it > 0L }
                }
            }.getOrNull()
        }
        val sanitizedName = (displayName ?: fallbackName)
            .replace(Regex("[\\r\\n]+"), " ")
            .trim()
            .take(180)
            .ifBlank { fallbackName }
        return sanitizedName to size
    }

    suspend fun inspectLocalPdf(context: Context, uri: Uri): Result<PdfMetadataInspection> =
        withContext(Dispatchers.IO) {
            runCatching {
                val (fileName, queriedSize) = queryFileNameAndSize(context, uri, "apostila.pdf")
                if (queriedSize != null && queriedSize > MAX_PDF_UPLOAD_BYTES) {
                    error("O arquivo PDF excede o limite de 25 MB.")
                }
                var countedSize = 0L
                val header = ByteArray(5)
                var headerRead = 0
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val buffer = ByteArray(16_384)
                    while (true) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        if (headerRead < 5) {
                            val need = (5 - headerRead).coerceAtMost(read)
                            System.arraycopy(buffer, 0, header, headerRead, need)
                            headerRead += need
                        }
                        countedSize += read
                        require(countedSize <= MAX_PDF_UPLOAD_BYTES) {
                            "O arquivo PDF excede o limite de 25 MB."
                        }
                    }
                } ?: error("Não foi possível abrir o arquivo PDF selecionado.")

                require(headerRead >= 5 && isPdfMagicBytes(header)) {
                    "O arquivo selecionado não é um documento PDF válido."
                }
                require(countedSize > 0L) {
                    "O arquivo PDF selecionado está vazio."
                }
                PdfMetadataInspection(
                    fileName = fileName,
                    fileSizeBytes = countedSize
                )
            }
        }

    suspend fun uploadLessonMediaToFirestore(
        context: Context,
        db: FirebaseFirestore,
        courseId: String,
        lessonId: String,
        kind: String, // "VIDEO" or "PDF"
        uri: Uri,
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        if (!InputSecurity.isSafeFirestoreId(courseId) || !InputSecurity.isSafeFirestoreId(lessonId)) {
            return Result.failure(IllegalArgumentException("Identificador de curso ou aula inválido para envio."))
        }
        val normalizedKind = if (kind.equals("PDF", ignoreCase = true)) "PDF" else "VIDEO"
        val maxBytes = if (normalizedKind == "PDF") MAX_PDF_UPLOAD_BYTES else MAX_VIDEO_UPLOAD_BYTES
        val mediaPrefix = if (normalizedKind == "PDF") "pdf" else "vid"
        val mediaId = "${mediaPrefix}_${System.currentTimeMillis()}"
        val fallbackName = if (normalizedKind == "PDF") "apostila.pdf" else "videoaula.mp4"
        val (fileName, knownTotalBytes) = queryFileNameAndSize(context, uri, fallbackName)

        if (knownTotalBytes != null && knownTotalBytes > maxBytes) {
            val limitMb = (maxBytes / (1024L * 1024L)).toInt()
            return Result.failure(
                IllegalArgumentException("Arquivo excede o limite máximo de $limitMb MB para envio.")
            )
        }

        val detectedMime = context.contentResolver.getType(uri)?.trim()?.take(80)
        val mimeType = when (normalizedKind) {
            "PDF" -> "application/pdf"
            else -> detectedMime?.takeIf { it.startsWith("video/", ignoreCase = true) && it.length >= 3 } ?: "video/mp4"
        }

        val mediaDocRef = db.collection("courses").document(courseId)
            .collection("lesson_contents").document(lessonId)
            .collection("lesson_media").document(mediaId)

        var uploadedChunks = 0
        var activeStage = "enviar blocos ($normalizedKind)"
        var activePath = mediaDocRef.path
        return try {
            onProgress(0.01f)
            val totalUploadedBytes = withContext(Dispatchers.IO) {
                val inputStream = context.contentResolver.openInputStream(uri)
                    ?: error("Não foi possível ler o arquivo selecionado do celular.")

                var totalBytes = 0L
                val buffer = ByteArray(CHUNK_SIZE_BYTES)
                inputStream.use { stream ->
                    while (true) {
                        val readCount = readFullChunk(stream, buffer)
                        if (readCount <= 0) break

                        val exactBytes = if (readCount == buffer.size) {
                            buffer.copyOf()
                        } else {
                            buffer.copyOf(readCount)
                        }

                        if (uploadedChunks == 0 && normalizedKind == "PDF") {
                            require(isPdfMagicBytes(exactBytes)) {
                                "O arquivo selecionado não é um PDF válido."
                            }
                        }

                        totalBytes += readCount
                        require(totalBytes <= maxBytes) {
                            val limitMb = (maxBytes / (1024L * 1024L)).toInt()
                            "Arquivo excede o limite máximo de $limitMb MB."
                        }
                        require(uploadedChunks < MAX_CHUNK_COUNT) {
                            "Arquivo excede o limite máximo de blocos permitidos."
                        }

                        val chunkDocRef = mediaDocRef.collection("chunks").document("chunk_$uploadedChunks")
                        activeStage = "enviar bloco ${uploadedChunks + 1} ($normalizedKind)"
                        activePath = chunkDocRef.path
                        chunkDocRef.set(
                            mapOf(
                                "courseId" to courseId,
                                "lessonId" to lessonId,
                                "mediaId" to mediaId,
                                "chunkIndex" to uploadedChunks.toLong(),
                                "data" to Blob.fromBytes(exactBytes),
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()

                        uploadedChunks++
                        val progress = if (knownTotalBytes != null && knownTotalBytes > 0L) {
                            (totalBytes.toDouble() / knownTotalBytes.toDouble()).toFloat().coerceIn(0.02f, 0.96f)
                        } else {
                            (uploadedChunks.toFloat() / (uploadedChunks + 1).toFloat()).coerceIn(0.05f, 0.95f)
                        }
                        onProgress(progress)
                    }
                }

                require(totalBytes > 0L && uploadedChunks > 0) {
                    "O arquivo selecionado está vazio ou não pôde ser lido."
                }
                totalBytes
            }

            activeStage = "registrar metadados ($normalizedKind)"
            activePath = mediaDocRef.path
            mediaDocRef.set(
                mapOf(
                    "courseId" to courseId,
                    "lessonId" to lessonId,
                    "mediaId" to mediaId,
                    "kind" to normalizedKind,
                    "mimeType" to mimeType,
                    "fileName" to fileName,
                    "byteSize" to totalUploadedBytes,
                    "chunkCount" to uploadedChunks.toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            onProgress(1f)
            val schemeKind = normalizedKind.lowercase(Locale.US)
            Result.success("futuremedia://$schemeKind/$courseId/$lessonId/$mediaId")
        } catch (e: CancellationException) {
            withContext(NonCancellable) {
                cleanupMediaDocs(mediaDocRef, uploadedChunks)
            }
            throw e
        } catch (e: Exception) {
            withContext(NonCancellable) {
                cleanupMediaDocs(mediaDocRef, uploadedChunks)
            }
            SecurityLogger.w("LessonMediaStore", "Falha em $activeStage ($activePath)", e)
            Result.failure(AdminFirestoreOperationException(activeStage, activePath, e))
        }
    }

    suspend fun resolveLessonMediaFile(
        context: Context,
        db: FirebaseFirestore,
        mediaUrl: String,
        onProgress: (Float) -> Unit = {}
    ): Result<ResolvedLessonMedia> {
        val ref = InputSecurity.parseInternalLessonMediaRef(mediaUrl)
            ?: return Result.failure(IllegalArgumentException("Referência de mídia interna inválida."))

        return try {
            val mediaDocRef = db.collection("courses").document(ref.courseId)
                .collection("lesson_contents").document(ref.lessonId)
                .collection("lesson_media").document(ref.mediaId)

            val metaSnap = mediaDocRef.get().await()
            if (!metaSnap.exists()) {
                return Result.failure(NoSuchElementException("Mídia da aula não encontrada."))
            }

            val chunkCount = (metaSnap.getLong("chunkCount") ?: 0L).toInt()
            val byteSize = metaSnap.getLong("byteSize") ?: 0L
            val fileName = metaSnap.getString("fileName").orEmpty()
                .ifBlank { if (ref.kind == "pdf") "apostila.pdf" else "videoaula.mp4" }
            val mimeType = metaSnap.getString("mimeType").orEmpty()
                .ifBlank { if (ref.kind == "pdf") "application/pdf" else "video/mp4" }

            if (chunkCount <= 0 || byteSize <= 0L) {
                return Result.failure(IllegalStateException("Metadados da mídia da aula inválidos."))
            }

            val ext = extensionForMime(mimeType, ref.kind)
            val cacheDir = File(context.applicationContext.cacheDir, "lesson_media").apply { mkdirs() }
            val finalFile = File(cacheDir, "${ref.mediaId}.$ext")
            if (finalFile.exists() && finalFile.length() == byteSize) {
                onProgress(1f)
                return Result.success(
                    ResolvedLessonMedia(
                        file = finalFile,
                        fileName = fileName,
                        mimeType = mimeType,
                        byteSize = byteSize
                    )
                )
            }

            val tempFile = File(cacheDir, "${ref.mediaId}.$ext.tmp")
            withContext(Dispatchers.IO) {
                if (tempFile.exists()) tempFile.delete()
                FileOutputStream(tempFile).use { fos ->
                    val indices = (0 until chunkCount).toList()
                    var downloaded = 0
                    indices.chunked(4).forEach { window ->
                        val chunkSnaps = coroutineScope {
                            window.map { idx ->
                                async {
                                    mediaDocRef.collection("chunks").document("chunk_$idx").get().await()
                                }
                            }.awaitAll()
                        }
                        chunkSnaps.forEach { snap ->
                            val blob = snap.getBlob("data")
                                ?: error("Bloco de mídia ausente (${snap.id}).")
                            fos.write(blob.toBytes())
                        }
                        downloaded += window.size
                        onProgress((downloaded.toFloat() / chunkCount.toFloat()).coerceIn(0.05f, 0.99f))
                    }
                    fos.flush()
                }
                if (finalFile.exists()) finalFile.delete()
                if (!tempFile.renameTo(finalFile)) {
                    tempFile.copyTo(finalFile, overwrite = true)
                    tempFile.delete()
                }
            }

            onProgress(1f)
            Result.success(
                ResolvedLessonMedia(
                    file = finalFile,
                    fileName = fileName,
                    mimeType = mimeType,
                    byteSize = finalFile.length()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SecurityLogger.w("LessonMediaStore", "Falha ao baixar mídia da aula", e)
            Result.failure(e)
        }
    }

    suspend fun deleteFirestoreLessonMediaIfOwned(db: FirebaseFirestore, mediaUrl: String?) {
        val ref = InputSecurity.parseInternalLessonMediaRef(mediaUrl) ?: return
        runCatching {
            val mediaDocRef = db.collection("courses").document(ref.courseId)
                .collection("lesson_contents").document(ref.lessonId)
                .collection("lesson_media").document(ref.mediaId)

            val chunksSnap = mediaDocRef.collection("chunks").get().await()
            val refs = chunksSnap.documents.map { it.reference } + mediaDocRef
            refs.chunked(400).forEach { batchRefs ->
                val batch = db.batch()
                batchRefs.forEach { batch.delete(it) }
                batch.commit().await()
            }
        }
    }

    suspend fun deleteAllLessonMediaUnderLesson(
        db: FirebaseFirestore,
        courseId: String,
        lessonId: String
    ) {
        if (!InputSecurity.isSafeFirestoreId(courseId) || !InputSecurity.isSafeFirestoreId(lessonId)) return
        runCatching {
            val mediaCol = db.collection("courses").document(courseId)
                .collection("lesson_contents").document(lessonId)
                .collection("lesson_media")
            val mediaDocs = mediaCol.get().await().documents
            val refsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()
            mediaDocs.forEach { mediaDoc ->
                val chunks = mediaDoc.reference.collection("chunks").get().await().documents
                chunks.forEach { refsToDelete.add(it.reference) }
                refsToDelete.add(mediaDoc.reference)
            }
            refsToDelete.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
        }
    }

    private suspend fun cleanupMediaDocs(
        mediaDocRef: com.google.firebase.firestore.DocumentReference,
        uploadedChunks: Int
    ) {
        runCatching {
            val refs = (0 until uploadedChunks).map { idx ->
                mediaDocRef.collection("chunks").document("chunk_$idx")
            } + mediaDocRef
            refs.chunked(400).forEach { chunk ->
                val batch = mediaDocRef.firestore.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
        }
    }

    private fun readFullChunk(stream: InputStream, buffer: ByteArray): Int {
        var offset = 0
        while (offset < buffer.size) {
            val read = stream.read(buffer, offset, buffer.size - offset)
            if (read <= 0) break
            offset += read
        }
        return offset
    }

    private fun extensionForMime(mimeType: String, kind: String): String {
        if (kind == "pdf" || mimeType.contains("pdf", ignoreCase = true)) return "pdf"
        return when {
            mimeType.contains("webm", ignoreCase = true) -> "webm"
            mimeType.contains("quicktime", ignoreCase = true) -> "mov"
            mimeType.contains("x-matroska", ignoreCase = true) -> "mkv"
            mimeType.contains("3gpp", ignoreCase = true) -> "3gp"
            else -> "mp4"
        }
    }
}
