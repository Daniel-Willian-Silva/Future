package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.FutureCoverImage
import com.example.core.compressPickedImageToDataUri
import com.example.core.safeEnumValueOf
import com.example.domain.model.BillingCycle
import com.example.domain.model.Course
import com.example.domain.model.CourseCategory
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.FeedPost
import com.example.domain.model.SubscriptionPlan
import com.example.domain.model.formatWorkloadMinutesFull
import com.example.ui.theme.FutureOutlinedButton
import com.example.ui.theme.FutureTagChip
import com.example.ui.theme.futureColors
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToLong

private val presetBanners = listOf(
    "img_feed_hardware" to "Tecnologia",
    "img_feed_rhythm" to "Estudos",
    "img_feed_horizon" to "Gestão"
)

private fun formatCentsInput(cents: Long?): String {
    if (cents == null) return ""
    return String.format(Locale.US, "%.2f", cents / 100.0)
}

private fun parseBrlToCents(raw: String): Long? {
    val clean = raw.trim().replace("R$", "").replace(" ", "").replace(",", ".")
    if (clean.isBlank()) return null
    val valDouble = clean.toDoubleOrNull() ?: return null
    return (valDouble * 100.0).roundToLong().coerceIn(0L, 10_000_000L)
}

@Composable
fun CourseEditorDialog(
    initial: Course?,
    onDismiss: () -> Unit,
    onSave: (Course) -> Unit,
    onOpenLessons: (() -> Unit)? = null,
    onOpenAssessments: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = MaterialTheme.futureColors

    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var subtitle by remember { mutableStateOf(initial?.subtitle.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var category by remember { mutableStateOf(safeEnumValueOf(initial?.category, CourseCategory.INFORMATICA)) }
    var subcategory by remember { mutableStateOf(initial?.subcategory?.ifBlank { category.subcategories.first() } ?: category.subcategories.first()) }
    var difficulty by remember { mutableStateOf(safeEnumValueOf(initial?.difficulty, DifficultyLevel.INICIANTE)) }
    val initialTotalMinutes = initial?.effectiveWorkloadMinutes ?: 1200L
    var workloadHoursInput by remember { mutableStateOf((initialTotalMinutes / 60L).toString()) }
    var workloadMinutesInput by remember { mutableStateOf((initialTotalMinutes % 60L).toString()) }
    var priceBrl by remember { mutableStateOf(formatCentsInput(initial?.priceCents ?: 9900L)) }
    var promoPriceBrl by remember { mutableStateOf(formatCentsInput(initial?.promoPriceCents)) }
    var instructor by remember { mutableStateOf(initial?.instructorName.orEmpty()) }
    var targetAudience by remember { mutableStateOf(initial?.targetAudience.orEmpty()) }
    var prerequisites by remember { mutableStateOf(initial?.prerequisites.orEmpty()) }
    var minScore by remember { mutableStateOf((initial?.minPassingScore ?: 70L).toString()) }
    var objectivesText by remember { mutableStateOf(initial?.objectives?.joinToString("\n").orEmpty()) }

    var coverKey by remember { mutableStateOf(initial?.coverKey?.ifBlank { "img_feed_hardware" } ?: "img_feed_hardware") }
    var coverImageUrl by remember { mutableStateOf(initial?.coverImageUrl.orEmpty()) }
    var urlInput by remember {
        mutableStateOf(
            initial?.coverImageUrl?.takeUnless { it.startsWith("data:image", ignoreCase = true) }.orEmpty()
        )
    }
    var imageLoading by remember { mutableStateOf(false) }
    var imageError by remember { mutableStateOf<String?>(null) }

    var playProductId by remember { mutableStateOf(initial?.playProductId.orEmpty()) }
    var includedInSub by remember { mutableStateOf(initial?.includedInSubscription ?: true) }
    var featured by remember { mutableStateOf(initial?.featured ?: false) }
    var popular by remember { mutableStateOf(initial?.popular ?: false) }
    var published by remember { mutableStateOf(initial?.published ?: true) }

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
                    coverImageUrl = dataUri
                    urlInput = ""
                }.onFailure { err ->
                    imageError = err.localizedMessage ?: "Falha ao processar a imagem."
                }
            }
        }
    }

    AdminFullWidthModal(
        title = if (initial == null) "Novo Curso FUTURE" else "Editar Curso",
        subtitle = initial?.title,
        icon = Icons.Outlined.Edit,
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Cancelar", color = c.textSecondary)
                }
                Spacer(Modifier.width(8.dp))
                TextButton(
                    enabled = title.trim().length >= 2 && !imageLoading,
                    onClick = {
                        val regularCents = parseBrlToCents(priceBrl) ?: 0L
                        val promoCents = parseBrlToCents(promoPriceBrl)?.takeIf { it in 1 until regularCents }
                        val finalImageUrl = coverImageUrl.trim().takeIf { it.isNotBlank() }
                            ?: urlInput.trim().takeIf { it.startsWith("http", ignoreCase = true) }
                        val objectives = objectivesText.lines().map { it.trim() }.filter { it.isNotBlank() }.take(20)
                        val hoursPart = (workloadHoursInput.toLongOrNull() ?: 0L).coerceIn(0L, 1000L)
                        val minsPart = (workloadMinutesInput.toLongOrNull() ?: 0L).coerceIn(0L, 60_000L)
                        val totalCourseMinutes = (hoursPart * 60L + minsPart).coerceIn(1L, 60_000L)
                        val derivedWorkloadHours = ((totalCourseMinutes + 59L) / 60L).coerceIn(1L, 1000L)

                        val course = (initial ?: Course()).copy(
                            title = title.trim(),
                            subtitle = subtitle.trim().ifBlank { "Formação FUTURE" },
                            description = description.trim().ifBlank { "Curso profissional completo da plataforma FUTURE." },
                            category = category.name,
                            subcategory = subcategory.trim().ifBlank { category.subcategories.first() },
                            objectives = objectives,
                            workloadHours = derivedWorkloadHours,
                            workloadMinutes = totalCourseMinutes,
                            difficulty = difficulty.name,
                            targetAudience = targetAudience.trim().ifBlank { "Alunos a partir de 6 anos" },
                            prerequisites = prerequisites.trim().ifBlank { "Nenhum" },
                            priceCents = regularCents,
                            promoPriceCents = promoCents,
                            includedInSubscription = includedInSub,
                            instructorName = instructor.trim().ifBlank { "Equipe FUTURE" },
                            minPassingScore = (minScore.toLongOrNull() ?: 70L).coerceIn(0L, 100L),
                            featured = featured,
                            popular = popular,
                            published = published,
                            coverKey = coverKey,
                            coverImageUrl = finalImageUrl,
                            playProductId = playProductId.trim().take(120).takeIf { it.isNotBlank() }
                        )
                        onSave(course)
                    },
                    modifier = Modifier.testTag("admin_course_save_button")
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = c.textPrimary)
                    Spacer(Modifier.width(4.dp))
                    Text("Salvar Curso", color = c.textPrimary)
                }
            }
        }
    ) {
                // Live Image Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(c.surfaceDark)
                        .border(1.dp, c.borderSubtle, RoundedCornerShape(12.dp))
                ) {
                    FutureCoverImage(
                        imageUrl = coverImageUrl.ifBlank { urlInput.takeIf { it.startsWith("http", ignoreCase = true) } },
                        fallbackKey = coverKey,
                        contentDescription = "Prévia da capa do curso",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth().height(130.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FutureOutlinedButton(
                        text = if (imageLoading) "Processando..." else "Escolher Foto / GIF",
                        enabled = !imageLoading,
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).testTag("admin_course_pick_image")
                    )
                    if (coverImageUrl.isNotBlank() || urlInput.isNotBlank()) {
                        FutureOutlinedButton(
                            text = "Remover Foto",
                            onClick = {
                                coverImageUrl = ""
                                urlInput = ""
                                imageError = null
                            }
                        )
                    }
                }
                imageError?.let { Text(it, color = c.error, style = MaterialTheme.typography.labelMedium) }

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = {
                        urlInput = it
                        if (it.trim().startsWith("http", ignoreCase = true) || it.isBlank()) {
                            coverImageUrl = it.trim()
                        }
                    },
                    label = { Text("URL da imagem (HTTPS)") },
                    singleLine = true,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Tema", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(presetBanners) { (key, label) ->
                        FutureTagChip(label = label, selected = coverKey == key, onClick = { coverKey = key })
                    }
                }

                HorizontalDivider(color = c.divider, modifier = Modifier.padding(vertical = 4.dp))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Nome *") },
                    singleLine = true,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("admin_course_title_input")
                )
                OutlinedTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it },
                    label = { Text("Subtítulo") },
                    singleLine = true,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Descrição completa") },
                    minLines = 3,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Categoria", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(CourseCategory.entries) { cat ->
                        FutureTagChip(
                            label = cat.label,
                            selected = category == cat,
                            onClick = {
                                category = cat
                                subcategory = cat.subcategories.first()
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = subcategory,
                    onValueChange = { subcategory = it },
                    label = { Text("Subcategoria") },
                    singleLine = true,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Dificuldade", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(DifficultyLevel.entries) { lvl ->
                        FutureTagChip(
                            label = lvl.label,
                            selected = difficulty == lvl,
                            onClick = { difficulty = lvl }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceBrl,
                        onValueChange = { priceBrl = it },
                        label = { Text("Preço (R$) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.weight(1f).testTag("admin_course_price_input")
                    )
                    OutlinedTextField(
                        value = promoPriceBrl,
                        onValueChange = { promoPriceBrl = it },
                        label = { Text("Promoção (R$)") },
                        placeholder = { Text("Opcional") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.weight(1f).testTag("admin_course_promo_input")
                    )
                }

                val previewHours = (workloadHoursInput.toLongOrNull() ?: 0L).coerceIn(0L, 1000L)
                val previewMinutes = (workloadMinutesInput.toLongOrNull() ?: 0L).coerceIn(0L, 60_000L)
                val previewTotalMinutes = (previewHours * 60L + previewMinutes).coerceIn(1L, 60_000L)

                Text(
                    text = "Tempo do curso para certificado",
                    style = MaterialTheme.typography.labelLarge,
                    color = c.textPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = workloadHoursInput,
                        onValueChange = { workloadHoursInput = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Horas") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.weight(1f).testTag("admin_course_hours_input")
                    )
                    OutlinedTextField(
                        value = workloadMinutesInput,
                        onValueChange = { workloadMinutesInput = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text("Minutos") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.weight(1f).testTag("admin_course_minutes_input")
                    )
                    OutlinedTextField(
                        value = minScore,
                        onValueChange = { minScore = it.filter { ch -> ch.isDigit() }.take(3) },
                        label = { Text("Nota mín. (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "Contagem p/ certificado: $previewTotalMinutes min (${formatWorkloadMinutesFull(previewTotalMinutes)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.accentGlow
                )

                OutlinedTextField(
                    value = instructor,
                    onValueChange = { instructor = it },
                    label = { Text("Instrutor / Professor") },
                    singleLine = true,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetAudience,
                    onValueChange = { targetAudience = it },
                    label = { Text("Público-alvo") },
                    singleLine = true,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = prerequisites,
                    onValueChange = { prerequisites = it },
                    label = { Text("Pré-requisitos") },
                    singleLine = true,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = objectivesText,
                    onValueChange = { objectivesText = it },
                    label = { Text("Objetivos (1 por linha)") },
                    minLines = 2,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = playProductId,
                    onValueChange = { playProductId = it.take(120) },
                    label = { Text("ID Produto Google Play (opcional)") },
                    placeholder = { Text("Ex: future_curso_excel", color = c.textMuted) },
                    singleLine = true,
                    colors = futureTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                AdminSwitchRow("Publicado para alunos", published) { published = it }
                AdminSwitchRow("Incluído na Assinatura VIP", includedInSub) { includedInSub = it }
                AdminSwitchRow("Destaque na Tela Inicial", featured) { featured = it }
                AdminSwitchRow("Marcar como Popular", popular) { popular = it }
    }
}

@Composable
fun FeedPostEditorDialog(
    initial: FeedPost?,
    courses: List<Course>,
    onDismiss: () -> Unit,
    onSave: (FeedPost) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = MaterialTheme.futureColors

    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var subtitle by remember { mutableStateOf(initial?.subtitle.orEmpty()) }
    var imageKey by remember { mutableStateOf(initial?.imageKey?.ifBlank { "img_feed_rhythm" } ?: "img_feed_rhythm") }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl.orEmpty()) }
    var urlInput by remember {
        mutableStateOf(
            initial?.imageUrl?.takeUnless { it.startsWith("data:image", ignoreCase = true) }.orEmpty()
        )
    }
    var selectedCourseId by remember { mutableStateOf(initial?.courseId) }
    var displayOrder by remember { mutableStateOf((initial?.displayOrder ?: 1L).toString()) }
    var published by remember { mutableStateOf(initial?.published ?: true) }
    var imageLoading by remember { mutableStateOf(false) }
    var imageError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                imageLoading = true
                imageError = null
                compressPickedImageToDataUri(context, uri)
                    .onSuccess {
                        imageUrl = it
                        urlInput = ""
                    }
                    .onFailure {
                        imageError = it.localizedMessage ?: "Erro ao carregar imagem."
                    }
                imageLoading = false
            }
        }
    }

    AdminFullWidthModal(
        title = if (initial == null) "Novo Banner na Home" else "Editar Banner da Home",
        subtitle = initial?.title,
        icon = Icons.Outlined.Image,
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("Cancelar", color = c.textSecondary) }
                Spacer(Modifier.width(8.dp))
                TextButton(
                    enabled = title.trim().length >= 2 && !imageLoading,
                    onClick = {
                        val finalUrl = imageUrl.trim().takeIf { it.isNotBlank() }
                            ?: urlInput.trim().takeIf { it.startsWith("http", ignoreCase = true) }
                        onSave(
                            (initial ?: FeedPost()).copy(
                                title = title.trim(),
                                subtitle = subtitle.trim().ifBlank { "Novidade FUTURE" },
                                imageKey = imageKey,
                                imageUrl = finalUrl,
                                courseId = selectedCourseId,
                                displayOrder = (displayOrder.toLongOrNull() ?: 1L).coerceAtLeast(0L),
                                published = published
                            )
                        )
                    }
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = c.textPrimary)
                    Spacer(Modifier.width(4.dp))
                    Text("Salvar Banner", color = c.textPrimary)
                }
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(c.surfaceDark)
                .border(1.dp, c.borderSubtle, RoundedCornerShape(12.dp))
        ) {
            FutureCoverImage(
                imageUrl = imageUrl.ifBlank { urlInput.takeIf { it.startsWith("http", ignoreCase = true) } },
                fallbackKey = imageKey,
                contentDescription = "Prévia do banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(130.dp)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FutureOutlinedButton(
                text = if (imageLoading) "Processando..." else "Escolher Foto / GIF",
                enabled = !imageLoading,
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier.weight(1f)
            )
            if (imageUrl.isNotBlank() || urlInput.isNotBlank()) {
                FutureOutlinedButton(
                    text = "Limpar",
                    onClick = {
                        imageUrl = ""
                        urlInput = ""
                    }
                )
            }
        }
        imageError?.let { Text(it, color = c.error, style = MaterialTheme.typography.labelMedium) }

        OutlinedTextField(
            value = urlInput,
            onValueChange = {
                urlInput = it
                if (it.trim().startsWith("http", ignoreCase = true) || it.isBlank()) {
                    imageUrl = it.trim()
                }
            },
            label = { Text("Ou URL da imagem (https://...)") },
            singleLine = true,
            colors = futureTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(presetBanners) { (key, label) ->
                FutureTagChip(label = label, selected = imageKey == key, onClick = { imageKey = key })
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Título do destaque *") },
            singleLine = true,
            colors = futureTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = subtitle,
            onValueChange = { subtitle = it },
            label = { Text("Subtítulo") },
            minLines = 2,
            colors = futureTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = displayOrder,
            onValueChange = { displayOrder = it.filter { c -> c.isDigit() } },
            label = { Text("Ordem de exibição") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            colors = futureTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )

        if (courses.isNotEmpty()) {
            Text("Vincular a um curso (ao tocar no card):", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FutureTagChip(label = "Nenhum", selected = selectedCourseId == null, onClick = { selectedCourseId = null })
                }
                items(courses) { c ->
                    FutureTagChip(
                        label = c.title.take(20),
                        selected = selectedCourseId == c.id,
                        onClick = { selectedCourseId = c.id }
                    )
                }
            }
        }

        AdminSwitchRow("Banner publicado", published) { published = it }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubscriptionPlanEditorDialog(
    initial: SubscriptionPlan?,
    onDismiss: () -> Unit,
    onSave: (SubscriptionPlan) -> Unit
) {
    val c = MaterialTheme.futureColors
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var cycle by remember { mutableStateOf(safeEnumValueOf(initial?.billingCycle, BillingCycle.MONTHLY)) }
    var priceBrl by remember { mutableStateOf(formatCentsInput(initial?.priceCents ?: 4990L)) }
    var maxCourses by remember { mutableStateOf((initial?.maxCourses ?: 50L).toString()) }
    var benefitsText by remember { mutableStateOf(initial?.benefits?.joinToString("\n").orEmpty()) }
    var playProductId by remember { mutableStateOf(initial?.playProductId.orEmpty()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }

    AdminFullWidthModal(
        title = if (initial == null) "Novo Plano de Assinatura" else "Editar Plano",
        subtitle = initial?.name,
        icon = Icons.Outlined.PhotoLibrary,
        onDismiss = onDismiss,
        footer = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("Cancelar", color = c.textSecondary) }
                Spacer(Modifier.width(8.dp))
                TextButton(
                    enabled = name.trim().length >= 2,
                    onClick = {
                        val cents = parseBrlToCents(priceBrl) ?: 4990L
                        val benefits = benefitsText.lines().map { it.trim() }.filter { it.isNotBlank() }.take(15)
                        onSave(
                            (initial ?: SubscriptionPlan()).copy(
                                name = name.trim(),
                                description = description.trim().ifBlank { "Acesso recorrente aos cursos FUTURE." },
                                billingCycle = cycle.name,
                                priceCents = cents,
                                benefits = benefits,
                                maxCourses = (maxCourses.toLongOrNull() ?: 50L).coerceIn(1L, 500L),
                                active = active,
                                playProductId = playProductId.trim().take(120).takeIf { it.isNotBlank() }
                            )
                        )
                    }
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = c.textPrimary)
                    Spacer(Modifier.width(4.dp))
                    Text("Salvar Plano", color = c.textPrimary)
                }
            }
        }
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nome do plano *") },
            singleLine = true,
            colors = futureTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Descrição") },
            minLines = 2,
            colors = futureTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        Text("Ciclo de cobrança", color = c.textPrimary, style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BillingCycle.entries.forEach { b ->
                FutureTagChip(label = b.label, selected = cycle == b, onClick = { cycle = b })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = priceBrl,
                onValueChange = { priceBrl = it },
                label = { Text("Preço (R$) *") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                colors = futureTextFieldColors(),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = maxCourses,
                onValueChange = { maxCourses = it.filter { c -> c.isDigit() } },
                label = { Text("Limite cursos") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = futureTextFieldColors(),
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = benefitsText,
            onValueChange = { benefitsText = it },
            label = { Text("Benefícios (1 por linha)") },
            minLines = 3,
            colors = futureTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = playProductId,
            onValueChange = { playProductId = it.take(120) },
            label = { Text("ID Assinatura Google Play (opcional)") },
            placeholder = { Text("Ex: future_vip_mensal", color = c.textMuted) },
            singleLine = true,
            colors = futureTextFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
        AdminSwitchRow("Plano ativo para venda", active) { active = it }
    }
}

@Composable
private fun AdminSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val c = MaterialTheme.futureColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = c.textPrimary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
