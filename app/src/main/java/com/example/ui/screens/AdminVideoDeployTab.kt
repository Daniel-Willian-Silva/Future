package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.FutureVideoPreviewPlayer
import com.example.core.InputSecurity
import com.example.core.LessonMediaStore
import com.example.core.PdfMetadataInspection
import com.example.core.VideoMetadataInspection
import com.example.core.inspectLocalVideoMetadata
import com.example.core.safeEnumValueOf
import com.example.domain.model.Course
import com.example.domain.model.LessonContent
import com.example.domain.model.LessonContentType
import com.example.ui.theme.FutureOutlinedButton
import com.example.ui.theme.FuturePrimaryButton
import com.example.ui.theme.FutureTagChip
import com.example.ui.theme.NeonBorderCard
import com.example.ui.theme.futureColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminVideoDeployTab(
    coursesList: List<Course>,
    selectedCourseId: String?,
    onSelectCourse: (String?) -> Unit,
    lessons: List<LessonContent>,
    isBusy: Boolean,
    uploadProgress: Float? = null,
    onDeployVideoLesson: (courseId: String, lesson: LessonContent, localVideoUri: Uri?, localPdfUri: Uri?, onSuccess: () -> Unit) -> Unit,
    onDeleteVideoLesson: (courseId: String, lessonId: String) -> Unit,
    onShowMessage: (String) -> Unit,
    onRequestCreateCourse: () -> Unit
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val activeCourse = remember(coursesList, selectedCourseId) {
        coursesList.firstOrNull { it.id == selectedCourseId } ?: coursesList.firstOrNull()
    }

    LaunchedEffect(activeCourse?.id) {
        if (activeCourse != null && activeCourse.id != selectedCourseId) {
            onSelectCourse(activeCourse.id)
        }
    }

    var editingLessonId by remember { mutableStateOf<String?>(null) }
    var existingVideoUrl by remember { mutableStateOf<String?>(null) }
    var existingMaterialUrl by remember { mutableStateOf<String?>(null) }
    var moduleOrderInput by remember { mutableStateOf("1") }
    var moduleTitleInput by remember { mutableStateOf("Módulo 1") }
    var lessonOrderInput by remember { mutableStateOf("1") }
    var titleInput by remember { mutableStateOf("") }
    var durationInput by remember { mutableStateOf("30") }
    var descriptionInput by remember { mutableStateOf("") }
    var studyGuideInput by remember { mutableStateOf("") }
    var previewFree by remember { mutableStateOf(false) }

    var pickedLocalUri by remember { mutableStateOf<Uri?>(null) }
    var localInspection by remember { mutableStateOf<VideoMetadataInspection?>(null) }
    var inspectingVideo by remember { mutableStateOf(false) }
    var inspectionError by remember { mutableStateOf<String?>(null) }
    var showPreviewPlayer by remember { mutableStateOf(false) }

    var pickedPdfUri by remember { mutableStateOf<Uri?>(null) }
    var pdfInspection by remember { mutableStateOf<PdfMetadataInspection?>(null) }
    var inspectingPdf by remember { mutableStateOf(false) }
    var pdfError by remember { mutableStateOf<String?>(null) }

    val resetForm: (List<LessonContent>) -> Unit = { currentLessons ->
        editingLessonId = null
        existingVideoUrl = null
        existingMaterialUrl = null
        moduleOrderInput = "1"
        moduleTitleInput = "Módulo 1"
        lessonOrderInput = (currentLessons.size + 1).coerceIn(1, 200).toString()
        titleInput = ""
        durationInput = "30"
        descriptionInput = ""
        studyGuideInput = ""
        previewFree = false
        pickedLocalUri = null
        localInspection = null
        inspectionError = null
        showPreviewPlayer = false
        pickedPdfUri = null
        pdfInspection = null
        pdfError = null
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                inspectingVideo = true
                inspectionError = null
                pickedLocalUri = uri
                val res = inspectLocalVideoMetadata(context, uri)
                inspectingVideo = false
                res.onSuccess { meta ->
                    if (meta.fileSizeBytes != null && meta.fileSizeBytes > LessonMediaStore.MAX_VIDEO_UPLOAD_BYTES) {
                        pickedLocalUri = null
                        localInspection = null
                        showPreviewPlayer = false
                        inspectionError = "O vídeo selecionado excede o limite de 80 MB."
                    } else {
                        localInspection = meta
                        durationInput = meta.durationMinutes.coerceIn(1L, 600L).toString()
                        val sizeNote = meta.fileSizeMbText?.let { " • $it" }.orEmpty()
                        onShowMessage("Vídeo selecionado: ${meta.durationMinutes} min (${meta.width}x${meta.height}$sizeNote).")
                        showPreviewPlayer = true
                    }
                }.onFailure { err ->
                    pickedLocalUri = null
                    localInspection = null
                    inspectionError = err.localizedMessage ?: "Não foi possível ler o arquivo de vídeo."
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
                    pickedPdfUri = uri
                    pdfInspection = meta
                }.onFailure { err ->
                    pickedPdfUri = null
                    pdfInspection = null
                    pdfError = err.localizedMessage ?: "Não foi possível ler o PDF selecionado."
                }
            }
        }
    }

    val durationMinutes = durationInput.toLongOrNull() ?: 0L
    val isDurationValid = durationMinutes in 1L..600L
    val hasVideoReady = pickedLocalUri != null || InputSecurity.isSafeLessonMediaUrl(existingVideoUrl.orEmpty())
    val hasPdfReady = pickedPdfUri != null || InputSecurity.isSafeLessonMediaUrl(existingMaterialUrl.orEmpty())
    val previewSource = pickedLocalUri?.toString()
        ?: existingVideoUrl?.takeIf { InputSecurity.isSafeLessonMediaUrl(it) }
    val videoLessons = remember(lessons) {
        lessons.filter {
            safeEnumValueOf(it.contentType, LessonContentType.TEXT) == LessonContentType.VIDEO ||
                !it.videoUrl.isNullOrBlank()
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 820.dp)
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Curso de destino
            item {
                NeonBorderCard {
                    Text(
                        text = "Curso",
                        style = MaterialTheme.typography.titleSmall,
                        color = c.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (coursesList.isEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Nenhum curso cadastrado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textSecondary
                        )
                        Spacer(Modifier.height(8.dp))
                        FuturePrimaryButton(
                            text = "Criar Curso",
                            leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                            onClick = onRequestCreateCourse,
                            modifier = Modifier.testTag("admin_video_create_course_button")
                        )
                    } else {
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(coursesList, key = { it.id }) { item ->
                                FutureTagChip(
                                    label = item.title,
                                    selected = item.id == activeCourse?.id,
                                    onClick = {
                                        onSelectCourse(item.id)
                                        resetForm(emptyList())
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Videoaula form (always visible)
            item {
                NeonBorderCard(brightBorder = true) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (editingLessonId != null) "Editar Videoaula" else "Videoaula",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (editingLessonId != null) {
                            TextButton(onClick = { resetForm(lessons) }) {
                                Text("Cancelar", color = c.accentGlow)
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    FutureOutlinedButton(
                        text = when {
                            inspectingVideo -> "Carregando vídeo..."
                            pickedLocalUri != null || !existingVideoUrl.isNullOrBlank() -> "Trocar vídeo do celular"
                            else -> "Selecionar vídeo do celular *"
                        },
                        enabled = !inspectingVideo && !isBusy,
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_video_inspect_picker_button")
                    )

                    localInspection?.let { meta ->
                        Spacer(Modifier.height(6.dp))
                        val sizeLabel = meta.fileSizeMbText?.let { " • $it" }.orEmpty()
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = c.success,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${meta.durationMinutes} min • ${meta.width}x${meta.height}$sizeLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.success,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } ?: existingVideoUrl?.takeIf { InputSecurity.isSafeLessonMediaUrl(it) }?.let {
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = c.success,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Vídeo publicado carregado",
                                style = MaterialTheme.typography.labelMedium,
                                color = c.success,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    inspectionError?.let { err ->
                        Spacer(Modifier.height(4.dp))
                        Text(err, color = c.error, style = MaterialTheme.typography.labelSmall)
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = moduleOrderInput,
                            onValueChange = { moduleOrderInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Módulo") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = futureTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = lessonOrderInput,
                            onValueChange = { lessonOrderInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Aula") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = futureTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = moduleTitleInput,
                        onValueChange = { moduleTitleInput = it },
                        label = { Text("Nome do módulo") },
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text("Título *") },
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_video_deploy_title")
                    )
                    Spacer(Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(15 to "15 min", 30 to "30 min", 60 to "60 min", 90 to "90 min").forEach { (mins, label) ->
                            FutureTagChip(
                                label = label,
                                selected = durationMinutes == mins.toLong(),
                                onClick = { durationInput = mins.toString() }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = durationInput,
                        onValueChange = { durationInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Duração (min)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        isError = durationInput.isNotBlank() && !isDurationValid,
                        colors = futureTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_video_deploy_duration")
                    )
                    if (durationInput.isNotBlank() && !isDurationValid) {
                        Text(
                            text = "Entre 1 e 600 min.",
                            color = c.error,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = descriptionInput,
                        onValueChange = { descriptionInput = it },
                        label = { Text("Descrição (opcional)") },
                        minLines = 2,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = studyGuideInput,
                        onValueChange = { studyGuideInput = it },
                        label = { Text("Guia de estudo (opcional)") },
                        minLines = 2,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FutureOutlinedButton(
                            text = when {
                                inspectingPdf -> "Validando PDF..."
                                hasPdfReady -> "Trocar PDF do celular"
                                else -> "Anexar PDF do celular (opcional)"
                            },
                            enabled = !inspectingPdf && !isBusy,
                            onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                            modifier = Modifier.weight(1f)
                        )
                        if (hasPdfReady) {
                            FutureOutlinedButton(
                                text = "Remover",
                                enabled = !isBusy,
                                onClick = {
                                    pickedPdfUri = null
                                    pdfInspection = null
                                    existingMaterialUrl = null
                                    pdfError = null
                                }
                            )
                        }
                    }
                    pdfInspection?.let { meta ->
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "${meta.fileName} • ${meta.fileSizeMbText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.success
                        )
                    } ?: existingMaterialUrl?.takeIf { InputSecurity.isSafeLessonMediaUrl(it) && pickedPdfUri == null }?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "PDF salvo na aula carregado",
                            style = MaterialTheme.typography.labelSmall,
                            color = c.success
                        )
                    }
                    pdfError?.let { err ->
                        Spacer(Modifier.height(4.dp))
                        Text(err, color = c.error, style = MaterialTheme.typography.labelSmall)
                    }

                    Spacer(Modifier.height(6.dp))
                    ModalSwitchRow("Prévia gratuita", previewFree) { previewFree = it }

                    if (previewSource != null) {
                        Spacer(Modifier.height(8.dp))
                        FutureOutlinedButton(
                            text = if (showPreviewPlayer) "Ocultar prévia" else "Pré-visualizar",
                            onClick = { showPreviewPlayer = !showPreviewPlayer },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (showPreviewPlayer) {
                            Spacer(Modifier.height(8.dp))
                            FutureVideoPreviewPlayer(mediaUriOrUrl = previewSource)
                        }
                    }

                    if (uploadProgress != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Enviando vídeo: ${(uploadProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = c.accentGlow,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { uploadProgress },
                            modifier = Modifier.fillMaxWidth(),
                            color = c.accentGlow,
                            trackColor = c.divider
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    FuturePrimaryButton(
                        text = if (uploadProgress != null) {
                            "Enviando..."
                        } else if (editingLessonId != null) {
                            "Atualizar"
                        } else {
                            "Publicar"
                        },
                        enabled = !isBusy &&
                            !inspectingVideo &&
                            !inspectingPdf &&
                            activeCourse != null &&
                            titleInput.trim().length >= 2 &&
                            hasVideoReady &&
                            isDurationValid,
                        onClick = {
                            val targetCourse = activeCourse ?: return@FuturePrimaryButton
                            val existingBase = lessons.firstOrNull { it.id == editingLessonId }
                            val lessonToSave = (existingBase ?: LessonContent(courseId = targetCourse.id)).copy(
                                courseId = targetCourse.id,
                                moduleOrder = (moduleOrderInput.toLongOrNull() ?: 1L).coerceIn(1L, 50L),
                                moduleTitle = moduleTitleInput.trim().ifBlank { "Módulo 1" },
                                lessonOrder = (lessonOrderInput.toLongOrNull() ?: 1L).coerceIn(1L, 200L),
                                title = titleInput.trim(),
                                contentType = LessonContentType.VIDEO.name,
                                durationMinutes = durationMinutes.coerceIn(1L, 600L),
                                bodyText = descriptionInput.trim(),
                                studyGuideText = studyGuideInput.trim().takeIf { it.isNotBlank() },
                                videoUrl = existingVideoUrl?.takeIf { InputSecurity.isSafeLessonMediaUrl(it) },
                                materialUrl = existingMaterialUrl?.takeIf { InputSecurity.isSafeLessonMediaUrl(it) },
                                preview = previewFree
                            )
                            onDeployVideoLesson(targetCourse.id, lessonToSave, pickedLocalUri, pickedPdfUri) {
                                resetForm(lessons)
                            }
                        },
                        modifier = Modifier.testTag("admin_video_deploy_button")
                    )
                }
            }

            if (activeCourse != null) {
                item {
                    Text(
                        text = "Publicadas (${videoLessons.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (videoLessons.isEmpty()) {
                    item {
                        NeonBorderCard {
                            Text(
                                text = "Nenhuma videoaula publicada.",
                                color = c.textSecondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    items(videoLessons, key = { it.id }) { vLesson ->
                        NeonBorderCard(brightBorder = true, contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayCircle,
                                    contentDescription = null,
                                    tint = c.accentGlow,
                                    modifier = Modifier.size(30.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${vLesson.moduleOrder}.${vLesson.lessonOrder} • ${vLesson.title}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = c.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Outlined.AccessTime,
                                            contentDescription = null,
                                            tint = c.success,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = "${vLesson.durationMinutes} min • ${vLesson.moduleTitle}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.success
                                        )
                                    }
                                    if (!vLesson.videoUrl.isNullOrBlank()) {
                                        Text(
                                            text = "Vídeo pronto",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.textSecondary
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        editingLessonId = vLesson.id
                                        existingVideoUrl = vLesson.videoUrl
                                        existingMaterialUrl = vLesson.materialUrl
                                        moduleOrderInput = vLesson.moduleOrder.toString()
                                        moduleTitleInput = vLesson.moduleTitle.ifBlank { "Módulo 1" }
                                        lessonOrderInput = vLesson.lessonOrder.toString()
                                        titleInput = vLesson.title
                                        durationInput = vLesson.durationMinutes.coerceIn(1L, 600L).toString()
                                        descriptionInput = vLesson.bodyText
                                        studyGuideInput = vLesson.studyGuideText.orEmpty()
                                        previewFree = vLesson.preview
                                        pickedLocalUri = null
                                        localInspection = null
                                        pickedPdfUri = null
                                        pdfInspection = null
                                        showPreviewPlayer = false
                                    }
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Editar videoaula", tint = c.textPrimary)
                                }
                                IconButton(
                                    onClick = { onDeleteVideoLesson(activeCourse.id, vLesson.id) }
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Excluir videoaula", tint = c.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
