package com.example.core

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.FutureOutlinedButton
import com.example.ui.theme.futureColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

private class PdfRenderSession(file: File) {
    private val mutex = Mutex()
    private var descriptor: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    private var closed = false

    val pageCount: Int

    init {
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        val pdf = PdfRenderer(pfd)
        descriptor = pfd
        renderer = pdf
        pageCount = pdf.pageCount
    }

    suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (closed) return@withLock null
            val pdf = renderer ?: return@withLock null
            if (pdf.pageCount <= 0) return@withLock null
            val safeIndex = pageIndex.coerceIn(0, pdf.pageCount - 1)
            pdf.openPage(safeIndex).use { page ->
                val pageW = page.width.coerceAtLeast(1)
                val pageH = page.height.coerceAtLeast(1)
                val widthPx = targetWidthPx.coerceIn(360, 1800)
                val heightPx = ((widthPx.toDouble() / pageW.toDouble()) * pageH.toDouble())
                    .roundToInt()
                    .coerceIn(360, 2600)
                val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
                Canvas(bmp).drawColor(AndroidColor.WHITE)
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                bmp
            }
        }
    }

    suspend fun close() = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (closed) return@withLock
            closed = true
            runCatching { renderer?.close() }
            runCatching { descriptor?.close() }
            renderer = null
            descriptor = null
        }
    }
}

@Composable
fun InAppPdfViewerCard(
    file: File,
    fileName: String,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.futureColors
    var session by remember(file.absolutePath) { mutableStateOf<PdfRenderSession?>(null) }
    var openError by remember(file.absolutePath) { mutableStateOf<String?>(null) }
    var currentPage by remember(file.absolutePath) { mutableIntStateOf(0) }
    var pageBitmap by remember(file.absolutePath) { mutableStateOf<Bitmap?>(null) }
    var rendering by remember(file.absolutePath) { mutableStateOf(true) }
    var showFullScreen by remember(file.absolutePath) { mutableStateOf(false) }

    LaunchedEffect(file.absolutePath) {
        openError = null
        rendering = true
        val created = withContext(Dispatchers.IO) {
            runCatching { PdfRenderSession(file) }
        }
        created.onSuccess { s ->
            session = s
        }.onFailure { err ->
            openError = err.localizedMessage ?: "Não foi possível abrir o PDF."
            rendering = false
        }
    }

    DisposableEffect(session) {
        val currentSession = session
        onDispose {
            if (currentSession != null) {
                kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launchClose(currentSession)
            }
        }
    }

    val activeSession = session
    val totalPages = activeSession?.pageCount ?: 0

    LaunchedEffect(activeSession, currentPage) {
        if (activeSession == null) return@LaunchedEffect
        rendering = true
        val bmp = runCatching { activeSession.renderPage(currentPage, 1080) }.getOrNull()
        pageBitmap = bmp
        rendering = false
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = c.surfaceElevated,
        border = BorderStroke(1.dp, c.borderSubtle),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.PictureAsPdf,
                    contentDescription = null,
                    tint = c.accentGlow,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = c.textPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (totalPages > 0) {
                        Text(
                            text = "Página ${currentPage + 1} de $totalPages",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.textSecondary
                        )
                    }
                }
                if (totalPages > 0) {
                    IconButton(
                        onClick = { showFullScreen = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("pdf_fullscreen_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fullscreen,
                            contentDescription = "Abrir PDF em tela cheia",
                            tint = c.accentGlow
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            if (openError != null) {
                Text(
                    text = openError ?: "Erro ao renderizar PDF.",
                    style = MaterialTheme.typography.bodySmall,
                    color = c.error
                )
            } else {
                val bmp = pageBitmap
                val aspect = if (bmp != null && bmp.height > 0) {
                    (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.62f, 1.5f)
                } else {
                    0.75f
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(aspect)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .border(1.dp, c.divider, RoundedCornerShape(10.dp))
                        .clickable(enabled = totalPages > 0) { showFullScreen = true },
                    contentAlignment = Alignment.Center
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "$fileName página ${currentPage + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (rendering) {
                        CircularProgressIndicator(
                            color = c.accentGlow,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                if (totalPages > 1) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            enabled = currentPage > 0,
                            onClick = { currentPage = (currentPage - 1).coerceAtLeast(0) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = "Página anterior",
                                tint = if (currentPage > 0) c.textPrimary else c.divider
                            )
                        }
                        Text(
                            text = "${currentPage + 1} / $totalPages",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        IconButton(
                            enabled = currentPage < totalPages - 1,
                            onClick = { currentPage = (currentPage + 1).coerceAtMost(totalPages - 1) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Próxima página",
                                tint = if (currentPage < totalPages - 1) c.textPrimary else c.divider
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                FutureOutlinedButton(
                    text = "Ler PDF em tela cheia",
                    onClick = { showFullScreen = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_open_fullscreen_button")
                )
            }
        }
    }

    if (showFullScreen) {
        InAppPdfViewerDialog(
            file = file,
            title = fileName,
            initialPage = currentPage,
            onDismiss = { showFullScreen = false }
        )
    }
}

@Composable
fun InAppPdfViewerDialog(
    file: File,
    title: String,
    initialPage: Int = 0,
    onDismiss: () -> Unit
) {
    val c = MaterialTheme.futureColors
    var session by remember(file.absolutePath) { mutableStateOf<PdfRenderSession?>(null) }
    var currentPage by remember(file.absolutePath) { mutableIntStateOf(initialPage.coerceAtLeast(0)) }
    var pageBitmap by remember(file.absolutePath) { mutableStateOf<Bitmap?>(null) }
    var rendering by remember(file.absolutePath) { mutableStateOf(true) }
    var openError by remember(file.absolutePath) { mutableStateOf<String?>(null) }
    var scale by remember(file.absolutePath, currentPage) { mutableFloatStateOf(1f) }
    var offset by remember(file.absolutePath, currentPage) { mutableStateOf(Offset.Zero) }

    LaunchedEffect(file.absolutePath) {
        openError = null
        val created = withContext(Dispatchers.IO) {
            runCatching { PdfRenderSession(file) }
        }
        created.onSuccess { s ->
            session = s
            if (s.pageCount > 0) {
                currentPage = currentPage.coerceIn(0, s.pageCount - 1)
            }
        }.onFailure { err ->
            openError = err.localizedMessage ?: "Falha ao abrir documento PDF."
            rendering = false
        }
    }

    DisposableEffect(session) {
        val currentSession = session
        onDispose {
            if (currentSession != null) {
                kotlinx.coroutines.CoroutineScope(Dispatchers.IO).launchClose(currentSession)
            }
        }
    }

    val activeSession = session
    val totalPages = activeSession?.pageCount ?: 0

    LaunchedEffect(activeSession, currentPage) {
        if (activeSession == null) return@LaunchedEffect
        rendering = true
        val bmp = runCatching { activeSession.renderPage(currentPage, 1440) }.getOrNull()
        pageBitmap = bmp
        rendering = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .systemBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.86f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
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
                    if (totalPages > 0) {
                        Text(
                            text = "Página ${currentPage + 1} de $totalPages",
                            color = Color.White.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.labelSmall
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
                        .testTag("pdf_viewer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Fechar PDF",
                        tint = Color.White
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .pointerInput(file.absolutePath, currentPage) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = nextScale
                            offset = if (nextScale > 1.02f) {
                                Offset(offset.x + pan.x, offset.y + pan.y)
                            } else {
                                Offset.Zero
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val bmp = pageBitmap
                if (openError != null) {
                    Text(
                        text = openError ?: "Não foi possível exibir o PDF.",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(20.dp)
                    )
                } else if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "$title página ${currentPage + 1}",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            }
                    )
                }
                if (rendering && openError == null) {
                    CircularProgressIndicator(color = c.accentGlow)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.88f))
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = Color(0xFF14171F),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier.testTag("pdf_viewer_bottom_bar")
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            enabled = currentPage > 0,
                            onClick = { currentPage = (currentPage - 1).coerceAtLeast(0) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = "Página anterior",
                                tint = if (currentPage > 0) Color.White else Color.White.copy(alpha = 0.3f)
                            )
                        }
                        Text(
                            text = if (totalPages > 0) "${currentPage + 1}/$totalPages" else "-",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            enabled = totalPages > 0 && currentPage < totalPages - 1,
                            onClick = { currentPage = (currentPage + 1).coerceAtMost((totalPages - 1).coerceAtLeast(0)) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Próxima página",
                                tint = if (totalPages > 0 && currentPage < totalPages - 1) Color.White else Color.White.copy(alpha = 0.3f)
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.ZoomIn,
                            contentDescription = null,
                            tint = Color(0xFFE4ECF7),
                            modifier = Modifier
                                .padding(start = 4.dp, end = 2.dp)
                                .size(16.dp)
                        )
                        listOf(1f to "1x", 1.5f to "1.5x", 2.5f to "2.5x").forEach { (targetScale, label) ->
                            val active = abs(scale - targetScale) < 0.2f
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
                    }
                }
            }
        }
    }
}

private fun kotlinx.coroutines.CoroutineScope.launchClose(session: PdfRenderSession) {
    launch(Dispatchers.IO) {
        session.close()
    }
}
