package com.example.core

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.drawable.ColorDrawable
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import com.example.R
import com.example.ui.theme.futureColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

enum class SupportedImageFormat(val mimeType: String, val extension: String) {
    JPEG("image/jpeg", "jpg"),
    PNG("image/png", "png"),
    WEBP("image/webp", "webp"),
    GIF("image/gif", "gif")
}

data class ValidatedImageResult(
    val format: SupportedImageFormat,
    val dataUri: String,
    val width: Int,
    val height: Int,
    val byteSize: Int,
    val safeToDisplay: Boolean = true
)

/**
 * Inspects true file magic bytes instead of relying on filename extensions or MIME hints.
 */
fun detectImageFormat(bytes: ByteArray): SupportedImageFormat? {
    if (bytes.size < 12) return null

    // JPEG: FF D8 FF
    if ((bytes[0].toInt() and 0xFF) == 0xFF &&
        (bytes[1].toInt() and 0xFF) == 0xD8 &&
        (bytes[2].toInt() and 0xFF) == 0xFF
    ) {
        return SupportedImageFormat.JPEG
    }

    // PNG: 89 50 4E 47 0D 0A 1A 0A
    if ((bytes[0].toInt() and 0xFF) == 0x89 &&
        bytes[1] == 0x50.toByte() &&
        bytes[2] == 0x4E.toByte() &&
        bytes[3] == 0x47.toByte() &&
        bytes[4] == 0x0D.toByte() &&
        bytes[5] == 0x0A.toByte() &&
        bytes[6] == 0x1A.toByte() &&
        bytes[7] == 0x0A.toByte()
    ) {
        return SupportedImageFormat.PNG
    }

    // GIF: GIF87a or GIF89a
    if (bytes[0] == 'G'.code.toByte() &&
        bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() &&
        bytes[3] == '8'.code.toByte() &&
        (bytes[4] == '7'.code.toByte() || bytes[4] == '9'.code.toByte()) &&
        bytes[5] == 'a'.code.toByte()
    ) {
        return SupportedImageFormat.GIF
    }

    // WEBP: RIFF....WEBP
    if (bytes[0] == 'R'.code.toByte() &&
        bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() &&
        bytes[3] == 'F'.code.toByte() &&
        bytes[8] == 'W'.code.toByte() &&
        bytes[9] == 'E'.code.toByte() &&
        bytes[10] == 'B'.code.toByte() &&
        bytes[11] == 'P'.code.toByte()
    ) {
        return SupportedImageFormat.WEBP
    }

    return null
}

@Volatile
private var cachedImageLoader: ImageLoader? = null

fun futureImageLoader(context: Context): ImageLoader {
    val existing = cachedImageLoader
    if (existing != null) return existing
    return synchronized(FutureImageLoaderLock) {
        cachedImageLoader ?: ImageLoader.Builder(context.applicationContext)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(true)
            .build()
            .also { cachedImageLoader = it }
    }
}

private object FutureImageLoaderLock

/**
 * Resolves a built-in banner key to a bundled drawable resource ID.
 */
fun resolveBannerDrawable(key: String): Int = when (key) {
    "img_feed_rhythm" -> R.drawable.img_feed_rhythm
    "img_feed_horizon" -> R.drawable.img_feed_horizon
    else -> R.drawable.img_feed_hardware
}

/**
 * Validates format (JPEG, PNG, WEBP, GIF via magic bytes), dimensions, and file integrity.
 * Preserves animated GIFs natively when within the Firestore document budget.
 */
suspend fun compressPickedImageToDataUri(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int = 960,
    maxChars: Int = 340_000,
    allowAnimatedGif: Boolean = true
): Result<String> = validateAndPrepareImage(
    context = context,
    uri = uri,
    maxDimensionPx = maxDimensionPx,
    maxChars = maxChars,
    allowAnimatedGif = allowAnimatedGif
).map { it.dataUri }

suspend fun validateAndPrepareImage(
    context: Context,
    uri: Uri,
    maxDimensionPx: Int = 960,
    maxChars: Int = 340_000,
    allowAnimatedGif: Boolean = true
): Result<ValidatedImageResult> = withContext(Dispatchers.IO) {
    runCatching {
        val resolver = context.contentResolver
        val rawBytes = resolver.openInputStream(uri)?.use { stream ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(16_384)
            var total = 0
            while (true) {
                val read = stream.read(chunk)
                if (read <= 0) break
                total += read
                require(total <= 8 * 1024 * 1024) {
                    "Arquivo de imagem excede o limite máximo de 8 MB."
                }
                buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
        } ?: error("Não foi possível ler o arquivo selecionado.")

        val detected = detectImageFormat(rawBytes)
            ?: error("Formato não suportado. Utilize arquivos válidos em JPEG, PNG, WEBP ou GIF.")

        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, boundsOpts)
        val srcWidth = boundsOpts.outWidth
        val srcHeight = boundsOpts.outHeight
        require(srcWidth >= 16 && srcHeight >= 16) {
            "A imagem selecionada é muito pequena ou está corrompida."
        }
        require(srcWidth <= 8192 && srcHeight <= 8192) {
            "Resolução da imagem excede o máximo permitido (8192px)."
        }

        // Preserve animated GIFs without flattening into static bitmap
        if (detected == SupportedImageFormat.GIF) {
            require(allowAnimatedGif) {
                "GIF animado não é permitido neste campo; selecione JPEG, PNG ou WEBP."
            }
            val gifBase64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
            val dataUri = "data:image/gif;base64,$gifBase64"
            require(dataUri.length <= maxChars) {
                "GIF animado excede ~240 KB para armazenamento direto. Use um GIF menor ou informe uma URL HTTPS (.gif)."
            }
            return@runCatching ValidatedImageResult(
                format = SupportedImageFormat.GIF,
                dataUri = dataUri,
                width = srcWidth,
                height = srcHeight,
                byteSize = rawBytes.size,
                safeToDisplay = true
            )
        }

        var inSampleSize = 1
        val longest = max(srcWidth, srcHeight)
        if (longest > maxDimensionPx) {
            var half = longest / 2
            while (half / inSampleSize >= maxDimensionPx) {
                inSampleSize *= 2
            }
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
            ?: error("A imagem está corrompida e não pôde ser decodificada.")

        val oriented = rotateIfNeeded(context, uri, decoded)
        val scaled = scaleDownIfNeeded(oriented, maxDimensionPx)

        val output = ByteArrayOutputStream()
        val compressFormat = when (detected) {
            SupportedImageFormat.PNG -> Bitmap.CompressFormat.PNG
            SupportedImageFormat.WEBP -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            }
            else -> Bitmap.CompressFormat.JPEG
        }

        var encodedBase64 = ""
        var outMime = detected.mimeType
        var finalWidth = scaled.width
        var finalHeight = scaled.height

        if (compressFormat == Bitmap.CompressFormat.PNG) {
            scaled.compress(Bitmap.CompressFormat.PNG, 100, output)
            encodedBase64 = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
            if (encodedBase64.length + 26 > maxChars) {
                // Fallback to high quality JPEG when PNG transparency file exceeds document limit
                outMime = SupportedImageFormat.JPEG.mimeType
                var q = 84
                while (q >= 45) {
                    output.reset()
                    scaled.compress(Bitmap.CompressFormat.JPEG, q, output)
                    encodedBase64 = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
                    if (encodedBase64.length + 26 <= maxChars) break
                    q -= 10
                }
            }
        } else {
            var q = 84
            while (q >= 42) {
                output.reset()
                scaled.compress(compressFormat, q, output)
                encodedBase64 = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
                if (encodedBase64.length + 26 <= maxChars) break
                q -= 10
            }
        }

        if (scaled.width > 560 && encodedBase64.length + 26 > maxChars) {
            val smaller = scaleDownIfNeeded(scaled, 560)
            output.reset()
            outMime = SupportedImageFormat.JPEG.mimeType
            smaller.compress(Bitmap.CompressFormat.JPEG, 60, output)
            encodedBase64 = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
            finalWidth = smaller.width
            finalHeight = smaller.height
            if (smaller != scaled) smaller.recycle()
        }

        val finalBytes = output.size()
        if (scaled != oriented) scaled.recycle()
        if (oriented != decoded) oriented.recycle()
        decoded.recycle()

        val dataUri = "data:$outMime;base64,$encodedBase64"
        require(dataUri.length <= maxChars) {
            "A imagem selecionada excede o limite permitido mesmo após otimização."
        }
        ValidatedImageResult(
            format = detected,
            dataUri = dataUri,
            width = finalWidth,
            height = finalHeight,
            byteSize = finalBytes,
            safeToDisplay = true
        )
    }
}

private fun rotateIfNeeded(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
    val orientation = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }
    }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (degrees == 0f) return bitmap

    val matrix = Matrix().apply { postRotate(degrees) }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
    val w = bitmap.width
    val h = bitmap.height
    val longest = max(w, h)
    if (longest <= maxDim || longest <= 0) return bitmap
    val ratio = maxDim.toFloat() / longest.toFloat()
    val targetW = (w * ratio).roundToInt().coerceAtLeast(1)
    val targetH = (h * ratio).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
}

/**
 * Renders an image from:
 * 1) Base64 data URI ("data:image/...;base64,...") including animated GIF, WEBP, PNG, JPEG via Coil
 * 2) Remote HTTPS URL via Coil (also supporting animated GIFs)
 * 3) Fallback bundled drawable resolved from [fallbackKey]
 */
@Composable
fun FutureCoverImage(
    imageUrl: String?,
    fallbackKey: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { futureImageLoader(context) }
    val fallbackPainter = painterResource(id = resolveBannerDrawable(fallbackKey))
    val trimmedUrl = imageUrl?.trim().orEmpty()

    when {
        trimmedUrl.startsWith("data:image", ignoreCase = true) -> {
            val decodedBytes = remember(trimmedUrl) {
                runCatching {
                    val base64Part = trimmedUrl.substringAfter("base64,", "")
                    if (base64Part.isBlank()) null
                    else Base64.decode(base64Part, Base64.DEFAULT).takeIf { detectImageFormat(it) != null }
                }.getOrNull()
            }
            if (decodedBytes != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(decodedBytes)
                        .crossfade(true)
                        .build(),
                    imageLoader = imageLoader,
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    placeholder = fallbackPainter,
                    error = fallbackPainter,
                    modifier = modifier
                )
            } else {
                Image(
                    painter = fallbackPainter,
                    contentDescription = contentDescription,
                    contentScale = contentScale,
                    modifier = modifier
                )
            }
        }
        InputSecurity.isSafeHttpsUrl(trimmedUrl) -> {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(trimmedUrl)
                    .crossfade(true)
                    .build(),
                imageLoader = imageLoader,
                contentDescription = contentDescription,
                contentScale = contentScale,
                placeholder = fallbackPainter,
                error = fallbackPainter,
                modifier = modifier
            )
        }
        else -> {
            Image(
                painter = fallbackPainter,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
    }
}

data class VideoMetadataInspection(
    val durationMs: Long,
    val durationMinutes: Long,
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long? = null
) {
    val fileSizeMbText: String?
        get() = fileSizeBytes?.takeIf { it > 0L }?.let { bytes ->
            val mb = bytes / (1024.0 * 1024.0)
            if (mb >= 1024.0) String.format(java.util.Locale.US, "%.2f GB", mb / 1024.0)
            else String.format(java.util.Locale.US, "%.1f MB", mb)
        }
}

suspend fun inspectLocalVideoMetadata(
    context: Context,
    uri: Uri
): Result<VideoMetadataInspection> = withContext(Dispatchers.IO) {
    runCatching {
        val fileSizeBytes = runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else null
                } else null
            }
        }.getOrNull()

        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            require(durationMs > 0L) {
                "Não foi possível ler a duração do vídeo selecionado."
            }
            val durationMinutes = (durationMs / 60_000L).coerceAtLeast(1L)
            VideoMetadataInspection(
                durationMs = durationMs,
                durationMinutes = durationMinutes,
                width = width,
                height = height,
                fileSizeBytes = fileSizeBytes
            )
        } finally {
            runCatching { retriever.release() }
        }
    }
}

/**
 * Full-screen zoomable image viewer for inspecting support attachments, lesson slides, and previews.
 */
@Composable
fun FutureImageViewerDialog(
    imageUrl: String,
    title: String = "Visualizar Imagem",
    subtitle: String? = null,
    onDismiss: () -> Unit
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    val imageLoader = remember(context) { futureImageLoader(context) }
    var scale by remember(imageUrl) { mutableFloatStateOf(1f) }
    var offset by remember(imageUrl) { mutableStateOf(Offset.Zero) }

    val decodedBytes = remember(imageUrl) {
        if (imageUrl.startsWith("data:image", ignoreCase = true)) {
            runCatching {
                val base64Part = imageUrl.substringAfter("base64,", "")
                if (base64Part.isBlank()) null
                else Base64.decode(base64Part, Base64.DEFAULT).takeIf { detectImageFormat(it) != null }
            }.getOrNull()
        } else null
    }
    val modelData: Any? = when {
        decodedBytes != null -> decodedBytes
        InputSecurity.isSafeHttpsUrl(imageUrl.trim()) -> imageUrl.trim()
        else -> null
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        val density = LocalDensity.current
        val layoutDirection = LocalLayoutDirection.current
        val activity = remember(context) { context.findActivity() }

        SideEffect {
            val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
            if (dialogWindow != null) {
                WindowCompat.setDecorFitsSystemWindows(dialogWindow, false)
                dialogWindow.setLayout(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                dialogWindow.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    @Suppress("DEPRECATION")
                    dialogWindow.statusBarColor = android.graphics.Color.TRANSPARENT
                    @Suppress("DEPRECATION")
                    dialogWindow.navigationBarColor = android.graphics.Color.TRANSPARENT
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    dialogWindow.isNavigationBarContrastEnforced = false
                }
                WindowInsetsControllerCompat(dialogWindow, dialogView).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }

        val dialogSafePadding = WindowInsets.safeDrawing.asPaddingValues()
        val gesturePadding = WindowInsets.mandatorySystemGestures.asPaddingValues()
        val activityInsets = activity?.window?.decorView?.let { decor ->
            ViewCompat.getRootWindowInsets(decor)?.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                    WindowInsetsCompat.Type.displayCutout() or
                    WindowInsetsCompat.Type.mandatorySystemGestures()
            )
        }
        val topInset = maxOf(
            dialogSafePadding.calculateTopPadding(),
            with(density) { (activityInsets?.top ?: 0).toDp() },
            8.dp
        )
        val bottomInset = maxOf(
            dialogSafePadding.calculateBottomPadding(),
            gesturePadding.calculateBottomPadding(),
            with(density) { (activityInsets?.bottom ?: 0).toDp() },
            28.dp
        ) + 28.dp
        val startInset = maxOf(
            dialogSafePadding.calculateStartPadding(layoutDirection),
            with(density) { (activityInsets?.left ?: 0).toDp() }
        )
        val endInset = maxOf(
            dialogSafePadding.calculateEndPadding(layoutDirection),
            with(density) { (activityInsets?.right ?: 0).toDp() }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.86f))
                    .padding(start = startInset + 14.dp, end = endInset + 14.dp, top = topInset + 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            color = Color.White.copy(alpha = 0.72f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .testTag("image_viewer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Fechar imagem",
                        tint = Color.White
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = startInset, end = endInset)
                    .clipToBounds()
                    .pointerInput(imageUrl) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4.5f)
                            scale = newScale
                            offset = if (newScale > 1.02f) {
                                Offset(offset.x + pan.x, offset.y + pan.y)
                            } else {
                                Offset.Zero
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (modelData != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(modelData)
                            .crossfade(true)
                            .build(),
                        imageLoader = imageLoader,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                    )
                } else {
                    Text(
                        text = "Não foi possível carregar esta imagem.",
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.88f))
                    .padding(start = startInset + 12.dp, end = endInset + 12.dp, top = 10.dp, bottom = bottomInset),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color(0xFF14171F),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier.testTag("image_viewer_bottom_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ZoomIn,
                            contentDescription = null,
                            tint = Color(0xFFE4ECF7),
                            modifier = Modifier.size(16.dp)
                        )
                        listOf(1f to "1x", 2f to "2x", 3f to "3x").forEach { (targetScale, label) ->
                            val active = kotlin.math.abs(scale - targetScale) < 0.25f
                            TextButton(
                                onClick = {
                                    scale = targetScale
                                    if (targetScale <= 1f) offset = Offset.Zero
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 48.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) Color(0xFFE4ECF7) else Color.White,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                scale = 1f
                                offset = Offset.Zero
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ZoomOutMap,
                                contentDescription = "Centralizar zoom",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Resetar", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(UnstableApi::class)
@Composable
fun FullscreenExoVideoDialog(
    exoPlayer: ExoPlayer,
    isPortraitVideo: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var forceLandscape by remember(isPortraitVideo) { mutableStateOf(!isPortraitVideo) }

    DisposableEffect(activity, forceLandscape) {
        if (activity != null) {
            activity.requestedOrientation = if (forceLandscape) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .systemBarsPadding()
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setFullscreenButtonClickListener { onDismiss() }
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            var currentSpeed by remember(exoPlayer) { mutableFloatStateOf(exoPlayer.playbackParameters.speed) }
            val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

            Surface(
                color = Color.Black.copy(alpha = 0.65f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clickable {
                        val nextIdx = (speeds.indexOfFirst { kotlin.math.abs(it - currentSpeed) < 0.05f } + 1) % speeds.size
                        val next = speeds[nextIdx]
                        currentSpeed = next
                        exoPlayer.setPlaybackSpeed(next)
                    }
                    .testTag("video_fullscreen_speed_button")
            ) {
                Text(
                    text = "${if (currentSpeed % 1f == 0f) currentSpeed.toInt().toString() else currentSpeed.toString()}x",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { forceLandscape = !forceLandscape },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .testTag("video_rotate_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ScreenRotation,
                        contentDescription = "Girar tela",
                        tint = Color.White
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        .testTag("video_exit_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FullscreenExit,
                        contentDescription = "Sair da tela cheia",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
fun FutureVideoPreviewPlayer(
    mediaUriOrUrl: String,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isInternalMedia = InputSecurity.isSafeInternalLessonMediaRef(mediaUriOrUrl)

    var resolvedUri by remember(mediaUriOrUrl) {
        mutableStateOf(if (isInternalMedia) null else mediaUriOrUrl)
    }
    var loadProgress by remember(mediaUriOrUrl) { mutableFloatStateOf(0f) }
    var loadError by remember(mediaUriOrUrl) { mutableStateOf<String?>(null) }
    var retryTick by remember(mediaUriOrUrl) { mutableIntStateOf(0) }
    var isPortraitVideo by remember(mediaUriOrUrl) { mutableStateOf(false) }
    var isFullScreen by remember(mediaUriOrUrl) { mutableStateOf(false) }

    LaunchedEffect(mediaUriOrUrl, retryTick) {
        if (!isInternalMedia) {
            resolvedUri = mediaUriOrUrl
            return@LaunchedEffect
        }
        loadError = null
        loadProgress = 0f
        resolvedUri = null
        val res = LessonMediaStore.resolveLessonMediaFile(
            context = context,
            db = LessonMediaStore.getDatabase(context),
            mediaUrl = mediaUriOrUrl,
            onProgress = { loadProgress = it }
        )
        res.onSuccess { media ->
            resolvedUri = Uri.fromFile(media.file).toString()
        }.onFailure { err ->
            loadError = unwrapFirestoreMessage(err, err.localizedMessage ?: "Falha ao carregar prévia do vídeo.")
        }
    }

    val playbackUri = resolvedUri
    if (playbackUri == null) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, c.divider, RoundedCornerShape(12.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            if (loadError != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(
                        text = loadError ?: "Erro ao carregar vídeo.",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { retryTick++ }) {
                        Text("Tentar novamente", color = c.accentGlow)
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    CircularProgressIndicator(color = c.accentGlow, modifier = Modifier.size(28.dp))
                    Text(
                        text = "Carregando vídeo (${(loadProgress * 100).toInt()}%)...",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelMedium
                    )
                    LinearProgressIndicator(
                        progress = { loadProgress },
                        color = c.accentGlow,
                        trackColor = Color.White.copy(alpha = 0.2f),
                        modifier = Modifier.width(160.dp)
                    )
                }
            }
        }
        return
    }

    val exoPlayer = remember(playbackUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(playbackUri))
            prepare()
            playWhenReady = false
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    isPortraitVideo = videoSize.height >= videoSize.width
                }
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
            }
        }
        exoPlayer.addListener(listener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, c.divider, RoundedCornerShape(12.dp))
            .background(Color.Black)
    ) {
        if (!isFullScreen) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = true
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setFullscreenButtonClickListener { isFullScreen = true }
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
            IconButton(
                onClick = { isFullScreen = true },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .testTag("preview_video_fullscreen_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Fullscreen,
                    contentDescription = "Assistir em tela cheia",
                    tint = Color.White
                )
            }
        }
    }

    if (isFullScreen) {
        FullscreenExoVideoDialog(
            exoPlayer = exoPlayer,
            isPortraitVideo = isPortraitVideo,
            onDismiss = { isFullScreen = false }
        )
    }
}
