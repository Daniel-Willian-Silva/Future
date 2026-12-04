package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.FutureCoverImage
import com.example.core.FutureVideoPreviewPlayer
import com.example.core.InputSecurity
import com.example.core.LessonMediaStore
import com.example.core.PdfMetadataInspection
import com.example.core.VideoMetadataInspection
import com.example.core.compressPickedImageToDataUri
import com.example.core.inspectLocalVideoMetadata
import com.example.core.safeEnumValueOf
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentQuestion
import com.example.domain.model.Course
import com.example.domain.model.LessonContent
import com.example.domain.model.LessonContentType
import com.example.domain.model.QuestionType
import com.example.ui.theme.FutureOutlinedButton
import com.example.ui.theme.FuturePrimaryButton
import com.example.ui.theme.FutureTagChip
import com.example.ui.theme.futureColors
import kotlinx.coroutines.launch

@Composable
internal fun AdminFullWidthModal(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    onDismiss: () -> Unit,
    footer: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = MaterialTheme.futureColors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = c.surfaceElevated,
            border = BorderStroke(1.dp, c.borderSubtle),
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.90f)
                .imePadding()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(icon, contentDescription = null, tint = c.accentGlow)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = c.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = c.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Fechar", tint = c.textPrimary)
                    }
                }
                HorizontalDivider(color = c.divider)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content
                )

                HorizontalDivider(color = c.divider)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    footer()
                }
            }
        }
    }
}

@Composable
internal fun ModalSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = MaterialTheme.futureColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = c.textPrimary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun CourseLessonsManagerDialog(
    course: Course,
    lessons: List<LessonContent>,
    isBusy: Boolean = false,
    uploadProgress: Float? = null,
    onSaveLesson: (LessonContent, Uri?, Uri?, onDone: () -> Unit) -> Unit,
    onMoveLesson: (index: Int, delta: Int) -> Unit,
    onDeleteLesson: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = MaterialTheme.futureColors

    var editingLesson by remember { mutableStateOf<LessonContent?>(null) }
    var showForm by remember { mutableStateOf(false) }

    AdminFullWidthModal(
        title = if (showForm) {
            if (editingLesson?.id.isNullOrBlank()) "Nova Aula" else "Editar Aula"
        } else {
            "Aulas & Conteúdo"
        },
        subtitle = course.title,
        icon = Icons.Outlined.School,
        onDismiss = onDismiss,
        footer = {
            if (!showForm) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Fechar", color = c.textPrimary)
                    }
                }
            }
        }
    ) {
        if (!showForm) {
            FuturePrimaryButton(
                text = "Nova Aula",
                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                onClick = {
                    val lastLesson = lessons.lastOrNull()
                    val nextMod = lastLesson?.moduleOrder ?: 1L
                    val nextModTitle = lastLesson?.moduleTitle?.ifBlank { "Módulo 1" } ?: "Módulo 1"
                    val nextOrderInMod = lessons.count { it.moduleOrder == nextMod } + 1L
                    editingLesson = LessonContent(
                        courseId = course.id,
                        moduleOrder = nextMod,
                        moduleTitle = nextModTitle,
                        lessonOrder = nextOrderInMod,
                        contentType = LessonContentType.VIDEO.name,
                        durationMinutes = 15L,
                        preview = lessons.isEmpty()
                    )
                    showForm = true
                },
                modifier = Modifier.testTag("admin_add_lesson_button")
            )

            if (lessons.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.surfaceDark,
                    border = BorderStroke(1.dp, c.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nenhuma aula cadastrada.",
                        color = c.textSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                lessons.forEachIndexed { idx, lesson ->
                    val typeLabel = safeEnumValueOf(lesson.contentType, LessonContentType.TEXT).label
                    val extras = buildList {
                        if (lesson.preview) add("Prévia")
                        if (!lesson.imageUrl.isNullOrBlank()) add("Foto")
                        if (!lesson.videoUrl.isNullOrBlank()) add("Vídeo")
                        if (!lesson.materialUrl.isNullOrBlank()) add("Material/PDF")
                    }.joinToString(" • ")

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = c.surfaceDark,
                        border = BorderStroke(1.dp, c.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (!lesson.imageUrl.isNullOrBlank()) {
                                    FutureCoverImage(
                                        imageUrl = lesson.imageUrl,
                                        fallbackKey = course.coverKey,
                                        contentDescription = lesson.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "M${lesson.moduleOrder}.${lesson.lessonOrder} • ${lesson.title}",
                                        color = c.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "${lesson.moduleTitle} • $typeLabel (${lesson.durationMinutes} min)",
                                        color = c.textSecondary,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                    if (extras.isNotBlank()) {
                                        Text(
                                            text = extras,
                                            color = c.accentGlow,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = { onMoveLesson(idx, -1) }
                                ) {
                                    Icon(
                                        Icons.Outlined.ArrowUpward,
                                        contentDescription = "Mover aula para cima",
                                        tint = if (idx > 0) c.textPrimary else c.divider
                                    )
                                }
                                IconButton(
                                    enabled = idx < lessons.lastIndex,
                                    onClick = { onMoveLesson(idx, 1) }
                                ) {
                                    Icon(
                                        Icons.Outlined.ArrowDownward,
                                        contentDescription = "Mover aula para baixo",
                                        tint = if (idx < lessons.lastIndex) c.textPrimary else c.divider
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        editingLesson = lesson
                                        showForm = true
                                    },
                                    modifier = Modifier.testTag("admin_edit_lesson_${lesson.id}")
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Editar aula", tint = c.textPrimary)
                                }
                                IconButton(
                                    onClick = { onDeleteLesson(lesson.id) },
                                    modifier = Modifier.testTag("admin_delete_lesson_${lesson.id}")
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir aula", tint = c.error)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val base = editingLesson ?: LessonContent(
                courseId = course.id,
                contentType = LessonContentType.VIDEO.name
            )
            val allowedTypes = remember {
                listOf(LessonContentType.VIDEO, LessonContentType.IMAGE, LessonContentType.PDF)
            }
            val initialType = remember(base) {
                when (safeEnumValueOf(base.contentType, LessonContentType.VIDEO)) {
                    LessonContentType.VIDEO -> LessonContentType.VIDEO
                    LessonContentType.IMAGE -> LessonContentType.IMAGE
                    LessonContentType.PDF -> LessonContentType.PDF
                    else -> when {
                        !base.videoUrl.isNullOrBlank() -> LessonContentType.VIDEO
                        !base.imageUrl.isNullOrBlank() -> LessonContentType.IMAGE
                        !base.materialUrl.isNullOrBlank() -> LessonContentType.PDF
                        else -> LessonContentType.VIDEO
                    }
                }
            }
            var moduleOrder by remember(base) { mutableStateOf(base.moduleOrder.toString()) }
            var moduleTitle by remember(base) { mutableStateOf(base.moduleTitle.ifBlank { "Módulo 1" }) }
            var lessonOrder by remember(base) { mutableStateOf(base.lessonOrder.toString()) }
            var lessonTitle by remember(base) { mutableStateOf(base.title) }
            var contentType by remember(base) { mutableStateOf(initialType) }
            var duration by remember(base) { mutableStateOf(base.durationMinutes.toString()) }
            var bodyText by remember(base) { mutableStateOf(base.bodyText) }
            var studyGuide by remember(base) { mutableStateOf(base.studyGuideText.orEmpty()) }
            var existingVideoUrl by remember(base) { mutableStateOf(base.videoUrl.orEmpty()) }
            var existingMaterialUrl by remember(base) { mutableStateOf(base.materialUrl.orEmpty()) }
            var lessonImageUrl by remember(base) { mutableStateOf(base.imageUrl.orEmpty()) }

            var imageLoading by remember(base) { mutableStateOf(false) }
            var imageError by remember(base) { mutableStateOf<String?>(null) }

            var videoUriPreview by remember(base) { mutableStateOf<Uri?>(null) }
            var videoInspection by remember(base) { mutableStateOf<VideoMetadataInspection?>(null) }
            var inspectingVideo by remember(base) { mutableStateOf(false) }
            var videoError by remember(base) { mutableStateOf<String?>(null) }
            var showVideoPreview by remember(base) { mutableStateOf(false) }

            var pdfUriPreview by remember(base) { mutableStateOf<Uri?>(null) }
            var pdfInspection by remember(base) { mutableStateOf<PdfMetadataInspection?>(null) }
            var inspectingPdf by remember(base) { mutableStateOf(false) }
            var pdfError by remember(base) { mutableStateOf<String?>(null) }

            var preview by remember(base) { mutableStateOf(base.preview) }

            val videoPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri: Uri? ->
                if (uri != null) {
                    scope.launch {
                        inspectingVideo = true
                        videoError = null
                        videoUriPreview = uri
                        val res = inspectLocalVideoMetadata(context, uri)
                        inspectingVideo = false
                        res.onSuccess { meta ->
                            val maxVideoBytes = LessonMediaStore.MAX_VIDEO_UPLOAD_BYTES
                            if (meta.fileSizeBytes != null && meta.fileSizeBytes > maxVideoBytes) {
                                videoUriPreview = null
                                videoInspection = null
                                showVideoPreview = false
                                videoError = "O vídeo selecionado excede o limite de 80 MB."
                            } else {
                                videoInspection = meta
                                duration = meta.durationMinutes.coerceIn(1L, 600L).toString()
                                showVideoPreview = true
                            }
                        }.onFailure { err ->
                            videoUriPreview = null
                            videoInspection = null
                            videoError = err.localizedMessage ?: "Falha ao ler o vídeo do celular."
                        }
                    }
                }
            }

            val photoPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri: Uri? ->
                if (uri != null) {
                    scope.launch {
                        imageLoading = true
                        imageError = null
                        val res = compressPickedImageToDataUri(context, uri)
                        imageLoading = false
                        res.onSuccess { dataUri ->
                            lessonImageUrl = dataUri
                        }.onFailure { err ->
                            imageError = err.localizedMessage ?: "Falha ao processar a foto."
                        }
                    }
                }
            }

            val pdfPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    scope.launch {
                        inspectingPdf = true
                        pdfError = null
                        val res = LessonMediaStore.inspectLocalPdf(context, uri)
                        inspectingPdf = false
                        res.onSuccess { meta ->
                            pdfUriPreview = uri
                            pdfInspection = meta
                        }.onFailure { err ->
                            pdfUriPreview = null
                            pdfInspection = null
                            pdfError = err.localizedMessage ?: "Falha ao ler o PDF selecionado."
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = moduleOrder,
                    onValueChange = { moduleOrder = it.filter { c -> c.isDigit() } },
                    label = { Text("Módulo Nº") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lessonOrder,
                    onValueChange = { lessonOrder = it.filter { c -> c.isDigit() } },
                    label = { Text("Ordem Aula") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = moduleTitle,
                onValueChange = { moduleTitle = it },
                label = { Text("Nome do módulo") },
                singleLine = true,
                colors = futureTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = lessonTitle,
                onValueChange = { lessonTitle = it },
                label = { Text("Título da aula *") },
                singleLine = true,
                colors = futureTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_lesson_title_input")
            )
            Text("Tipo de Mídia", color = c.textPrimary, style = MaterialTheme.typography.labelLarge)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(allowedTypes) { type ->
                    val chipLabel = when (type) {
                        LessonContentType.VIDEO -> "Vídeo"
                        LessonContentType.IMAGE -> "Foto"
                        LessonContentType.PDF -> "PDF"
                        else -> type.label
                    }
                    FutureTagChip(
                        label = chipLabel,
                        selected = contentType == type,
                        onClick = { contentType = type }
                    )
                }
            }
            OutlinedTextField(
                value = duration,
                onValueChange = { duration = it.filter { ch -> ch.isDigit() } },
                label = { Text("Duração (min)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = futureTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )

            val hasVideoSelected = videoUriPreview != null || InputSecurity.isSafeLessonMediaUrl(existingVideoUrl.trim())
            val effectiveVideoPreview = videoUriPreview?.toString()
                ?: existingVideoUrl.trim().takeIf { InputSecurity.isSafeLessonMediaUrl(it) }
            val hasPhotoSelected = InputSecurity.isSafeImageSource(lessonImageUrl)
            val hasPdfSelected = pdfUriPreview != null || InputSecurity.isSafeLessonMediaUrl(existingMaterialUrl.trim())

            HorizontalDivider(color = c.divider)
            Text(
                text = if (contentType == LessonContentType.VIDEO) "Vídeo do Celular *" else "Vídeo do Celular (opcional)",
                color = c.textPrimary,
                style = MaterialTheme.typography.labelLarge
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FutureOutlinedButton(
                    text = when {
                        inspectingVideo -> "Carregando vídeo..."
                        hasVideoSelected -> "Trocar Vídeo do Celular"
                        else -> "Anexar Vídeo do Celular"
                    },
                    enabled = !inspectingVideo && !isBusy,
                    onClick = {
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_lesson_pick_video")
                )
                if (hasVideoSelected) {
                    FutureOutlinedButton(
                        text = "Remover",
                        enabled = !isBusy,
                        onClick = {
                            videoUriPreview = null
                            videoInspection = null
                            existingVideoUrl = ""
                            showVideoPreview = false
                            videoError = null
                        }
                    )
                }
            }
            videoInspection?.let { meta ->
                val sizeText = meta.fileSizeMbText?.let { " • $it" }.orEmpty()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = c.success, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${meta.durationMinutes} min • ${meta.width}x${meta.height}$sizeText",
                        color = c.success,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            } ?: existingVideoUrl.trim().takeIf { InputSecurity.isSafeLessonMediaUrl(it) && videoUriPreview == null }?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = c.success, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Vídeo publicado carregado",
                        color = c.success,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            videoError?.let { Text(it, color = c.error, style = MaterialTheme.typography.labelSmall) }
            if (effectiveVideoPreview != null) {
                FutureOutlinedButton(
                    text = if (showVideoPreview) "Ocultar prévia" else "Pré-visualizar vídeo",
                    onClick = { showVideoPreview = !showVideoPreview },
                    modifier = Modifier.fillMaxWidth()
                )
                if (showVideoPreview) {
                    FutureVideoPreviewPlayer(mediaUriOrUrl = effectiveVideoPreview)
                }
            }

            HorizontalDivider(color = c.divider)
            Text(
                text = if (contentType == LessonContentType.IMAGE) "Foto do Celular *" else "Foto do Celular (opcional)",
                color = c.textPrimary,
                style = MaterialTheme.typography.labelLarge
            )
            if (hasPhotoSelected) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surfaceDark)
                        .border(1.dp, c.borderSubtle, RoundedCornerShape(12.dp))
                ) {
                    FutureCoverImage(
                        imageUrl = lessonImageUrl,
                        fallbackKey = course.coverKey,
                        contentDescription = "Prévia da foto da aula",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FutureOutlinedButton(
                    text = when {
                        imageLoading -> "Processando foto..."
                        hasPhotoSelected -> "Trocar Foto do Celular"
                        else -> "Anexar Foto do Celular"
                    },
                    enabled = !imageLoading && !isBusy,
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_lesson_pick_image")
                )
                if (hasPhotoSelected) {
                    FutureOutlinedButton(
                        text = "Remover",
                        enabled = !isBusy,
                        onClick = {
                            lessonImageUrl = ""
                            imageError = null
                        }
                    )
                }
            }
            imageError?.let { Text(it, color = c.error, style = MaterialTheme.typography.labelMedium) }

            HorizontalDivider(color = c.divider)
            Text(
                text = if (contentType == LessonContentType.PDF) "PDF do Celular *" else "PDF do Celular (opcional)",
                color = c.textPrimary,
                style = MaterialTheme.typography.labelLarge
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FutureOutlinedButton(
                    text = when {
                        inspectingPdf -> "Validando PDF..."
                        hasPdfSelected -> "Trocar PDF do Celular"
                        else -> "Anexar PDF do Celular"
                    },
                    enabled = !inspectingPdf && !isBusy,
                    onClick = {
                        pdfPicker.launch(arrayOf("application/pdf"))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_lesson_pick_pdf")
                )
                if (hasPdfSelected) {
                    FutureOutlinedButton(
                        text = "Remover",
                        enabled = !isBusy,
                        onClick = {
                            pdfUriPreview = null
                            pdfInspection = null
                            existingMaterialUrl = ""
                            pdfError = null
                        }
                    )
                }
            }
            pdfInspection?.let { meta ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = c.success, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${meta.fileName} • ${meta.fileSizeMbText}",
                        color = c.success,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } ?: existingMaterialUrl.trim().takeIf { InputSecurity.isSafeLessonMediaUrl(it) && pdfUriPreview == null }?.let {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = c.success, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "PDF salvo na aula carregado",
                        color = c.success,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            pdfError?.let { Text(it, color = c.error, style = MaterialTheme.typography.labelSmall) }

            HorizontalDivider(color = c.divider)
            OutlinedTextField(
                value = bodyText,
                onValueChange = { bodyText = it },
                label = { Text("Descrição da aula (opcional)") },
                minLines = 2,
                colors = futureTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_lesson_body_input")
            )
            OutlinedTextField(
                value = studyGuide,
                onValueChange = { studyGuide = it },
                label = { Text("Guia de estudo (opcional)") },
                minLines = 2,
                colors = futureTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            ModalSwitchRow("Prévia gratuita", preview) { preview = it }

            if (uploadProgress != null) {
                Text(
                    text = "Enviando mídia da aula: ${(uploadProgress * 100).toInt()}%",
                    color = c.accentGlow,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LinearProgressIndicator(
                    progress = { uploadProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = c.accentGlow,
                    trackColor = c.divider
                )
            }

            val hasRequiredMediaForType = when (contentType) {
                LessonContentType.VIDEO -> hasVideoSelected
                LessonContentType.IMAGE -> hasPhotoSelected
                LessonContentType.PDF -> hasPdfSelected
                else -> hasVideoSelected || hasPhotoSelected || hasPdfSelected
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FutureOutlinedButton(
                    text = "Voltar",
                    enabled = !isBusy,
                    onClick = { showForm = false },
                    modifier = Modifier.weight(1f)
                )
                FuturePrimaryButton(
                    text = if (uploadProgress != null) "Enviando..." else "Salvar Aula",
                    enabled = !isBusy &&
                        !inspectingVideo &&
                        !imageLoading &&
                        !inspectingPdf &&
                        lessonTitle.trim().length >= 2 &&
                        hasRequiredMediaForType,
                    onClick = {
                        onSaveLesson(
                            base.copy(
                                courseId = course.id,
                                moduleOrder = (moduleOrder.toLongOrNull() ?: 1L).coerceIn(1L, 50L),
                                moduleTitle = moduleTitle.trim().ifBlank { "Módulo 1" },
                                lessonOrder = (lessonOrder.toLongOrNull() ?: 1L).coerceIn(1L, 200L),
                                title = lessonTitle.trim(),
                                contentType = contentType.name,
                                durationMinutes = (duration.toLongOrNull() ?: 15L).coerceIn(1L, 600L),
                                bodyText = bodyText.trim(),
                                studyGuideText = studyGuide.trim().takeIf { it.isNotBlank() },
                                videoUrl = existingVideoUrl.trim().takeIf { InputSecurity.isSafeLessonMediaUrl(it) },
                                imageUrl = lessonImageUrl.trim().takeIf { InputSecurity.isSafeImageSource(it) },
                                materialUrl = existingMaterialUrl.trim().takeIf { InputSecurity.isSafeLessonMediaUrl(it) },
                                preview = preview
                            ),
                            videoUriPreview,
                            pdfUriPreview
                        ) {
                            showForm = false
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_save_lesson_button")
                )
            }
        }
    }
}

@Composable
fun CourseAssessmentsManagerDialog(
    course: Course,
    assessments: List<Assessment>,
    onSaveAssessment: (Assessment) -> Unit,
    onDeleteAssessment: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val c = MaterialTheme.futureColors
    var editingExam by remember { mutableStateOf<Assessment?>(null) }
    var showForm by remember { mutableStateOf(false) }

    AdminFullWidthModal(
        title = if (showForm) {
            if (editingExam?.id.isNullOrBlank()) "Nova Avaliação / Prova" else "Editar Avaliação"
        } else {
            "Provas & Avaliações"
        },
        subtitle = course.title,
        icon = Icons.Outlined.Quiz,
        onDismiss = onDismiss,
        footer = {
            if (!showForm) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Fechar", color = c.textPrimary)
                    }
                }
            }
        }
    ) {
        if (!showForm) {
            FuturePrimaryButton(
                text = "Nova Prova",
                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                onClick = {
                    editingExam = Assessment(
                        courseId = course.id,
                        title = "Avaliação Final — ${course.title}",
                        passingScore = course.minPassingScore,
                        timeLimitMinutes = 25L,
                        maxAttempts = 3L,
                        allowEssay = true
                    )
                    showForm = true
                },
                modifier = Modifier.testTag("admin_add_assessment_button")
            )

            if (assessments.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = c.surfaceDark,
                    border = BorderStroke(1.dp, c.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Nenhuma prova cadastrada.",
                        color = c.textSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                assessments.forEach { exam ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = c.surfaceDark,
                        border = BorderStroke(1.dp, c.borderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exam.title, color = c.textPrimary, fontWeight = FontWeight.Bold)
                                Text(
                                    text = "${exam.questions.size} objetiva(s)${if (exam.allowEssay) " + Discursiva" else ""} • Mín ${exam.passingScore}% • ${exam.timeLimitMinutes} min • ${exam.maxAttempts} tent.",
                                    color = c.textSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            IconButton(
                                onClick = {
                                    editingExam = exam
                                    showForm = true
                                },
                                modifier = Modifier.testTag("admin_edit_assessment_${exam.id}")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Editar avaliação", tint = c.textPrimary)
                            }
                            IconButton(
                                onClick = { onDeleteAssessment(exam.id) },
                                modifier = Modifier.testTag("admin_delete_assessment_${exam.id}")
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir avaliação", tint = c.error)
                            }
                        }
                    }
                }
            }
        } else {
            val base = editingExam ?: Assessment(courseId = course.id)
            var title by remember(base) { mutableStateOf(base.title) }
            var instructions by remember(base) { mutableStateOf(base.instructions.orEmpty()) }
            var passingScore by remember(base) { mutableStateOf(base.passingScore.toString()) }
            var timeLimit by remember(base) { mutableStateOf(base.timeLimitMinutes.toString()) }
            var maxAttempts by remember(base) { mutableStateOf(base.maxAttempts.toString()) }
            var allowEssay by remember(base) { mutableStateOf(base.allowEssay) }
            var essayPrompt by remember(base) { mutableStateOf(base.essayPrompt.orEmpty()) }
            var shuffleQuestions by remember(base) { mutableStateOf(base.shuffleQuestions) }
            var cooldownHours by remember(base) { mutableStateOf(base.cooldownHours.toString()) }
            val questions = remember(base) { mutableStateListOf<AssessmentQuestion>().apply { addAll(base.questions) } }

            // Inline Question Editor (handles BOTH Adding & Editing existing questions)
            var editingQuestionIndex by remember(base) { mutableStateOf<Int?>(null) }
            var qType by remember(base) { mutableStateOf(QuestionType.MULTIPLE_CHOICE) }
            var qPrompt by remember(base) { mutableStateOf("") }
            var qPoints by remember(base) { mutableStateOf("25") }
            var qOpt1 by remember(base) { mutableStateOf("") }
            var qOpt2 by remember(base) { mutableStateOf("") }
            var qOpt3 by remember(base) { mutableStateOf("") }
            var qOpt4 by remember(base) { mutableStateOf("") }
            var qCorrectIdx by remember(base) { mutableIntStateOf(0) }
            var qExplanation by remember(base) { mutableStateOf("") }

            fun clearQuestionDraft() {
                editingQuestionIndex = null
                qType = QuestionType.MULTIPLE_CHOICE
                qPrompt = ""
                qPoints = "25"
                qOpt1 = ""
                qOpt2 = ""
                qOpt3 = ""
                qOpt4 = ""
                qCorrectIdx = 0
                qExplanation = ""
            }

            fun loadQuestionIntoEditor(index: Int, q: AssessmentQuestion) {
                editingQuestionIndex = index
                val resolvedType = safeEnumValueOf(q.type, QuestionType.MULTIPLE_CHOICE)
                qType = if (resolvedType == QuestionType.ESSAY) QuestionType.MULTIPLE_CHOICE else resolvedType
                qPrompt = q.prompt
                qPoints = q.points.coerceIn(1L, 100L).toString()
                qOpt1 = q.options.getOrNull(0).orEmpty()
                qOpt2 = q.options.getOrNull(1).orEmpty()
                qOpt3 = q.options.getOrNull(2).orEmpty()
                qOpt4 = q.options.getOrNull(3).orEmpty()
                qCorrectIdx = q.correctIndex.toInt().coerceIn(0, 3)
                qExplanation = q.explanation.orEmpty()
            }

            fun buildDraftQuestionOrNull(): AssessmentQuestion? {
                if (qPrompt.trim().isBlank()) return null
                val rawOpts = if (qType == QuestionType.TRUE_FALSE) {
                    listOf(
                        qOpt1.trim().ifBlank { "Verdadeiro" },
                        qOpt2.trim().ifBlank { "Falso" }
                    )
                } else {
                    listOf(qOpt1, qOpt2, qOpt3, qOpt4).map { it.trim() }.filter { it.isNotBlank() }
                }
                if (rawOpts.size < 2) return null
                val safeCorrect = qCorrectIdx.coerceIn(0, rawOpts.lastIndex)
                val existingId = editingQuestionIndex?.let { questions.getOrNull(it)?.id }
                return AssessmentQuestion(
                    id = existingId?.takeIf { it.isNotBlank() } ?: "q_${System.currentTimeMillis()}_${questions.size + 1}",
                    prompt = qPrompt.trim(),
                    type = qType.name,
                    options = rawOpts,
                    correctIndex = safeCorrect.toLong(),
                    points = (qPoints.toLongOrNull() ?: 25L).coerceIn(1L, 100L),
                    explanation = qExplanation.trim().take(600).takeIf { it.isNotBlank() }
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Título da prova *") },
                singleLine = true,
                colors = futureTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_assessment_title_input")
            )
            OutlinedTextField(
                value = instructions,
                onValueChange = { instructions = it },
                label = { Text("Orientações / instruções ao aluno (opcional)") },
                minLines = 2,
                colors = futureTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = passingScore,
                    onValueChange = { passingScore = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("Nota (%)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = timeLimit,
                    onValueChange = { timeLimit = it.filter { c -> c.isDigit() } },
                    label = { Text("Tempo (m)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = maxAttempts,
                    onValueChange = { maxAttempts = it.filter { c -> c.isDigit() } },
                    label = { Text("Tentativas") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = cooldownHours,
                onValueChange = { cooldownHours = it.filter { ch -> ch.isDigit() }.take(3) },
                label = { Text("Intervalo entre tentativas (horas, 0 = imediato)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = futureTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            ModalSwitchRow("Embaralhar ordem das questões", shuffleQuestions) { shuffleQuestions = it }

            ModalSwitchRow("Incluir questão discursiva (aberta)", allowEssay) { allowEssay = it }
            if (allowEssay) {
                OutlinedTextField(
                    value = essayPrompt,
                    onValueChange = { essayPrompt = it },
                    label = { Text("Enunciado da questão discursiva") },
                    placeholder = { Text("Ex: Explique com suas palavras como aplicaria o conteúdo.", color = c.textSecondary) },
                    minLines = 2,
                    colors = futureTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_assessment_essay_prompt_input")
                )
            }

            HorizontalDivider(color = c.divider)
            val totalPoints = questions.sumOf { it.points }
            Text(
                text = "Questões Objetivas (${questions.size}) • Total: $totalPoints pts",
                color = c.textPrimary,
                fontWeight = FontWeight.Bold
            )

            questions.forEachIndexed { idx, q ->
                val isBeingEdited = editingQuestionIndex == idx
                val typeLabel = safeEnumValueOf(q.type, QuestionType.MULTIPLE_CHOICE).label
                val correctOptionText = q.options.getOrNull(q.correctIndex.toInt()).orEmpty()

                Surface(
                    color = c.surfaceDark,
                    border = BorderStroke(1.dp, if (isBeingEdited) c.accentGlow else c.divider),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "${idx + 1}. ${q.prompt}",
                            color = c.textPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "$typeLabel • ${q.points} pts • Correta: Opção ${q.correctIndex + 1}${if (correctOptionText.isNotBlank()) " ($correctOptionText)" else ""}",
                            color = c.accentGlow,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                enabled = idx > 0,
                                onClick = {
                                    val moving = questions.removeAt(idx)
                                    questions.add(idx - 1, moving)
                                    editingQuestionIndex = when (editingQuestionIndex) {
                                        idx -> idx - 1
                                        idx - 1 -> idx
                                        else -> editingQuestionIndex
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.ArrowUpward,
                                    contentDescription = "Subir questão",
                                    tint = if (idx > 0) c.textPrimary else c.divider
                                )
                            }
                            IconButton(
                                enabled = idx < questions.lastIndex,
                                onClick = {
                                    val moving = questions.removeAt(idx)
                                    questions.add(idx + 1, moving)
                                    editingQuestionIndex = when (editingQuestionIndex) {
                                        idx -> idx + 1
                                        idx + 1 -> idx
                                        else -> editingQuestionIndex
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Outlined.ArrowDownward,
                                    contentDescription = "Descer questão",
                                    tint = if (idx < questions.lastIndex) c.textPrimary else c.divider
                                )
                            }
                            IconButton(
                                onClick = { loadQuestionIntoEditor(idx, q) },
                                modifier = Modifier.testTag("admin_edit_question_$idx")
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Editar questão", tint = c.textPrimary)
                            }
                            IconButton(
                                onClick = {
                                    questions.removeAt(idx)
                                    when {
                                        editingQuestionIndex == idx -> clearQuestionDraft()
                                        editingQuestionIndex != null && editingQuestionIndex!! > idx -> {
                                            editingQuestionIndex = editingQuestionIndex!! - 1
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("admin_delete_question_$idx")
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remover questão", tint = c.error)
                            }
                        }
                    }
                }
            }

            // Highlighted Add / Edit Question Panel
            Surface(
                color = c.surfaceDark,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (editingQuestionIndex != null) c.accentGlow else c.borderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (editingQuestionIndex != null) {
                                "Editando Questão #${editingQuestionIndex!! + 1}"
                            } else {
                                "Adicionar Nova Questão"
                            },
                            color = if (editingQuestionIndex != null) c.accentGlow else c.textPrimary,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (editingQuestionIndex != null) {
                            Spacer(Modifier.width(8.dp))
                            TextButton(onClick = { clearQuestionDraft() }) {
                                Text("Cancelar Edição", color = c.textSecondary)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(QuestionType.MULTIPLE_CHOICE, QuestionType.TRUE_FALSE).forEach { typeOption ->
                            FutureTagChip(
                                label = typeOption.label,
                                selected = qType == typeOption,
                                onClick = {
                                    qType = typeOption
                                    if (typeOption == QuestionType.TRUE_FALSE) {
                                        if (qOpt1.isBlank()) qOpt1 = "Verdadeiro"
                                        if (qOpt2.isBlank()) qOpt2 = "Falso"
                                        qCorrectIdx = qCorrectIdx.coerceIn(0, 1)
                                    }
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = qPrompt,
                        onValueChange = { qPrompt = it },
                        label = { Text("Enunciado da questão *") },
                        minLines = 2,
                        colors = futureTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_question_prompt_input")
                    )

                    OutlinedTextField(
                        value = qPoints,
                        onValueChange = { qPoints = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Pontos / peso da questão") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Alternativas (marque a opção correta):",
                        color = c.textSecondary,
                        style = MaterialTheme.typography.labelMedium
                    )

                    QuestionOptionInputRow(
                        index = 0,
                        label = if (qType == QuestionType.TRUE_FALSE) "Opção 1 (ex: Verdadeiro) *" else "Opção 1 *",
                        value = qOpt1,
                        isCorrect = qCorrectIdx == 0,
                        onValueChange = { qOpt1 = it },
                        onSelectCorrect = { qCorrectIdx = 0 }
                    )
                    QuestionOptionInputRow(
                        index = 1,
                        label = if (qType == QuestionType.TRUE_FALSE) "Opção 2 (ex: Falso) *" else "Opção 2 *",
                        value = qOpt2,
                        isCorrect = qCorrectIdx == 1,
                        onValueChange = { qOpt2 = it },
                        onSelectCorrect = { qCorrectIdx = 1 }
                    )
                    if (qType == QuestionType.MULTIPLE_CHOICE) {
                        QuestionOptionInputRow(
                            index = 2,
                            label = "Opção 3 (opcional)",
                            value = qOpt3,
                            isCorrect = qCorrectIdx == 2,
                            onValueChange = { qOpt3 = it },
                            onSelectCorrect = { qCorrectIdx = 2 }
                        )
                        QuestionOptionInputRow(
                            index = 3,
                            label = "Opção 4 (opcional)",
                            value = qOpt4,
                            isCorrect = qCorrectIdx == 3,
                            onValueChange = { qOpt4 = it },
                            onSelectCorrect = { qCorrectIdx = 3 }
                        )
                    }

                    OutlinedTextField(
                        value = qExplanation,
                        onValueChange = { qExplanation = it.take(600) },
                        label = { Text("Gabarito comentado / explicação (opcional)") },
                        minLines = 2,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val canCommitQuestion = qPrompt.isNotBlank() &&
                        (qType == QuestionType.TRUE_FALSE || (qOpt1.isNotBlank() && qOpt2.isNotBlank()))
                    FutureOutlinedButton(
                        text = if (editingQuestionIndex != null) "Aplicar Alterações na Questão" else "Incluir Questão na Prova",
                        enabled = canCommitQuestion && (editingQuestionIndex != null || questions.size < 25),
                        onClick = {
                            val built = buildDraftQuestionOrNull() ?: return@FutureOutlinedButton
                            val editIdx = editingQuestionIndex
                            if (editIdx != null && editIdx in questions.indices) {
                                questions[editIdx] = built
                            } else {
                                questions.add(built)
                            }
                            clearQuestionDraft()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_question_commit_button")
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FutureOutlinedButton(text = "Voltar", onClick = { showForm = false }, modifier = Modifier.weight(1f))
                FuturePrimaryButton(
                    text = "Salvar Prova",
                    leadingIcon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    enabled = title.trim().length >= 2 && (questions.isNotEmpty() || allowEssay),
                    onClick = {
                        // If admin left an active question edit open, apply it cleanly before saving
                        val editIdx = editingQuestionIndex
                        if (editIdx != null && editIdx in questions.indices) {
                            buildDraftQuestionOrNull()?.let { questions[editIdx] = it }
                        }
                        onSaveAssessment(
                            base.copy(
                                courseId = course.id,
                                title = title.trim(),
                                instructions = instructions.trim().takeIf { it.isNotBlank() },
                                passingScore = (passingScore.toLongOrNull() ?: 70L).coerceIn(0L, 100L),
                                timeLimitMinutes = (timeLimit.toLongOrNull() ?: 25L).coerceIn(5L, 240L),
                                maxAttempts = (maxAttempts.toLongOrNull() ?: 3L).coerceIn(1L, 20L),
                                allowEssay = allowEssay,
                                essayPrompt = essayPrompt.trim().takeIf { it.isNotBlank() },
                                shuffleQuestions = shuffleQuestions,
                                cooldownHours = (cooldownHours.toLongOrNull() ?: 0L).coerceIn(0L, 720L),
                                questions = questions.toList()
                            )
                        )
                        showForm = false
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_save_assessment_button")
                )
            }
        }
    }
}

@Composable
private fun QuestionOptionInputRow(
    index: Int,
    label: String,
    value: String,
    isCorrect: Boolean,
    onValueChange: (String) -> Unit,
    onSelectCorrect: () -> Unit
) {
    val c = MaterialTheme.futureColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = isCorrect,
            onClick = onSelectCorrect,
            colors = RadioButtonDefaults.colors(selectedColor = c.accentGlow, unselectedColor = c.textSecondary),
            modifier = Modifier.testTag("admin_question_correct_radio_$index")
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(if (isCorrect) "$label • Correta ✓" else label) },
            singleLine = true,
            colors = futureTextFieldColors(),
            modifier = Modifier.weight(1f)
        )
    }
}
