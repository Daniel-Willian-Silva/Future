package com.example.domain.service

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.repository.parseSyllabusEntry
import com.example.domain.model.Certificate
import com.example.domain.model.PlatformConfig
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.io.File
import java.io.FileOutputStream

object CertificatePdfGenerator {

    fun buildValidationUrl(
        validationCode: String,
        publicWebUrl: String = "https://future-3ccdc.web.app"
    ): String {
        val base = publicWebUrl.trim().trimEnd('/').ifBlank { "https://future-3ccdc.web.app" }
        return "$base/certificado.html?code=${Uri.encode(validationCode)}"
    }

    fun generateQrBitmap(content: String, sizePx: Int = 220): Bitmap? = runCatching {
        val hints = mapOf(
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }.getOrNull()

    fun generatePdfFile(
        context: Context,
        certificate: Certificate,
        platformConfig: PlatformConfig = PlatformConfig(),
        syllabus: List<String> = emptyList()
    ): Result<File> {
        var document: PdfDocument? = null
        var qrBitmap: Bitmap? = null
        return try {
            document = PdfDocument()
            val validationUrl = buildValidationUrl(
                validationCode = certificate.validationCode,
                publicWebUrl = platformConfig.publicWebUrl
            )
            qrBitmap = generateQrBitmap(validationUrl, 180)

            // --- PÁGINA 1: FRENTE DO CERTIFICADO (A4 Paisagem 842 x 595 pt) ---
            val page1Info = PdfDocument.PageInfo.Builder(842, 595, 1).create()
            val page1 = document.startPage(page1Info)
            val canvas = page1.canvas

            canvas.drawColor(Color.BLACK)

            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
            canvas.drawRect(28f, 28f, 814f, 567f, borderPaint)

            val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(140, 255, 255, 255)
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }
            canvas.drawRect(40f, 40f, 802f, 555f, innerBorderPaint)

            val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 36f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                letterSpacing = 0.18f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("FUTURE", 421f, 94f, logoPaint)

            val instLine = buildString {
                append(platformConfig.institutionName.ifBlank { "FUTURE Educação e Tecnologia" })
                platformConfig.institutionCnpj?.takeIf { it.isNotBlank() }?.let { cnpj ->
                    append("  •  CNPJ: ")
                    append(cnpj)
                }
            }
            val sloganPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.LTGRAY
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                letterSpacing = 0.12f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(instLine.uppercase(), 421f, 116f, sloganPaint)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 25f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("CERTIFICADO DIGITAL DE CONCLUSÃO", 421f, 174f, titlePaint)

            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.LTGRAY
                textSize = 15.5f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Certificamos que", 421f, 214f, bodyPaint)

            val studentText = certificate.studentName.uppercase()
            val studentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 31f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            while (studentPaint.measureText(studentText) > 700f && studentPaint.textSize > 16f) {
                studentPaint.textSize -= 2f
            }
            canvas.drawText(studentText, 421f, 258f, studentPaint)

            canvas.drawText(
                "concluiu com aproveitamento de ${certificate.finalScore}% o curso livre de",
                421f,
                300f,
                bodyPaint
            )

            val coursePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 23f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            while (coursePaint.measureText(certificate.courseTitle) > 700f && coursePaint.textSize > 14f) {
                coursePaint.textSize -= 1.5f
            }
            canvas.drawText(certificate.courseTitle, 421f, 340f, coursePaint)

            canvas.drawText(
                "Carga horária total: ${certificate.formatWorkloadFull()}  •  Concluído em: ${certificate.issuedAtLabel}",
                421f,
                380f,
                bodyPaint
            )

            val ldbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(185, 200, 224)
                textSize = 9.5f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                "Curso Livre — Modalidade Educação Profissional Básica, amparado pela Lei nº 9.394/1996 (LDB) e Decreto nº 5.154/2004.",
                421f,
                412f,
                ldbPaint
            )

            // Rodapé esquerdo: código e URL de verificação
            val footerLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 12f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.LEFT
            }
            val footerSubLeftPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.LTGRAY
                textSize = 9.5f
                textAlign = Paint.Align.LEFT
            }
            canvas.drawText("AUTENTICIDADE: ${certificate.validationCode}", 64f, 488f, footerLeftPaint)
            canvas.drawText("Verifique em: $validationUrl", 64f, 506f, footerSubLeftPaint)
            canvas.drawText(
                "Conteúdo programático completo disponível no verso (Página 2).",
                64f,
                524f,
                footerSubLeftPaint
            )

            // QR Code no canto inferior direito
            qrBitmap?.let { bmp ->
                val bgPaint = Paint().apply { color = Color.WHITE }
                canvas.drawRect(674f, 434f, 774f, 534f, bgPaint)
                canvas.drawBitmap(
                    bmp,
                    null,
                    android.graphics.RectF(678f, 438f, 770f, 530f),
                    null
                )
                bmp.recycle()
            }

            document.finishPage(page1)

            // --- PÁGINA 2: VERSO / CONTEÚDO PROGRAMÁTICO ---
            val page2Info = PdfDocument.PageInfo.Builder(842, 595, 2).create()
            val page2 = document.startPage(page2Info)
            val c2 = page2.canvas
            c2.drawColor(Color.BLACK)
            c2.drawRect(28f, 28f, 814f, 567f, borderPaint)
            c2.drawRect(40f, 40f, 802f, 555f, innerBorderPaint)

            val h2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 20f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.LEFT
            }
            c2.drawText("CONTEÚDO PROGRAMÁTICO — VERSO DO CERTIFICADO", 64f, 86f, h2Paint)

            val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.LTGRAY
                textSize = 11.5f
                textAlign = Paint.Align.LEFT
            }
            c2.drawText(
                "Aluno(a): ${certificate.studentName}   •   Curso: ${certificate.courseTitle}",
                64f,
                112f,
                metaPaint
            )
            c2.drawText(
                "Carga Horária: ${certificate.formatWorkloadFull()}   •   Aproveitamento Final: ${certificate.finalScore}%   •   Código: ${certificate.validationCode}",
                64f,
                130f,
                metaPaint
            )

            val parsedLessons = syllabus.mapIndexed { idx, raw -> parseSyllabusEntry(raw, idx) }
            val itemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 11f
                textAlign = Paint.Align.LEFT
            }
            val modulePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(165, 210, 255)
                textSize = 11.5f
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textAlign = Paint.Align.LEFT
            }

            if (parsedLessons.isEmpty()) {
                c2.drawText(
                    "Programa integral de aulas práticas, materiais complementares e avaliação final da trilha ${certificate.courseTitle}.",
                    64f,
                    174f,
                    itemPaint
                )
            } else {
                var y = 166f
                var lastModule = -1
                val maxPerCol = 18
                var colOffset = 0f
                var rowInCol = 0
                parsedLessons.take(36).forEach { lesson ->
                    if (rowInCol >= maxPerCol && colOffset == 0f) {
                        colOffset = 380f
                        y = 166f
                        rowInCol = 0
                    }
                    if (lesson.moduleOrder != lastModule && rowInCol < maxPerCol) {
                        lastModule = lesson.moduleOrder
                        c2.drawText(
                            "Módulo ${lesson.moduleOrder}: ${lesson.moduleTitle}".take(48),
                            64f + colOffset,
                            y,
                            modulePaint
                        )
                        y += 17f
                        rowInCol++
                    }
                    if (rowInCol < maxPerCol) {
                        val line = "• ${lesson.title} (${lesson.durationMinutes} min)".take(54)
                        c2.drawText(line, 74f + colOffset, y, itemPaint)
                        y += 16f
                        rowInCol++
                    }
                }
            }

            c2.drawText(
                "$instLine  •  Registro Digital Verificável: $validationUrl",
                64f,
                532f,
                footerSubLeftPaint
            )

            document.finishPage(page2)

            val dir = File(context.cacheDir, "certificates").apply { mkdirs() }
            val staleCutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.lastModified() < staleCutoff) {
                    file.delete()
                }
            }
            val safeCode = certificate.validationCode.replace(Regex("[^a-zA-Z0-9_\\-]"), "")
                .ifBlank { "VALID" }
            val outFile = File(dir, "FUTURE_Certificado_$safeCode.pdf")
            FileOutputStream(outFile).use { stream ->
                document.writeTo(stream)
            }

            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            runCatching { document?.close() }
            runCatching {
                if (qrBitmap != null && !qrBitmap.isRecycled) {
                    qrBitmap.recycle()
                }
            }
        }
    }

    fun generateAndSharePdf(
        context: Context,
        certificate: Certificate,
        platformConfig: PlatformConfig = PlatformConfig(),
        syllabus: List<String> = emptyList()
    ): Result<Uri> {
        return try {
            val outFile = generatePdfFile(context, certificate, platformConfig, syllabus).getOrThrow()
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Certificado FUTURE - ${certificate.courseTitle}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Compartilhar ou salvar certificado PDF")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)

            Result.success(uri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
