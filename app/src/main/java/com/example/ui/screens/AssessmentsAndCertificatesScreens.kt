package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.ui.platform.LocalUriHandler
import com.example.domain.model.PlatformConfig
import com.example.core.UiState
import com.example.core.formatTimestampPtBr
import com.example.domain.model.Assessment
import com.example.domain.model.AssessmentAttempt
import com.example.domain.model.Certificate
import com.example.domain.model.CertificateValidation
import com.example.domain.model.Course
import com.example.domain.model.Enrollment
import com.example.domain.model.LessonAttendance
import com.example.domain.model.UserProfile
import com.example.domain.model.calculateCourseCertificateProgressPercent
import com.example.domain.service.CertificatePdfGenerator
import com.example.ui.theme.AnimatedEntrance
import com.example.ui.theme.FutureLogoWordmark
import com.example.ui.theme.FutureOutlinedButton
import com.example.ui.theme.FuturePrimaryButton
import com.example.ui.theme.FutureShimmerCard
import com.example.ui.theme.FutureTagChip
import com.example.ui.theme.NeonBorderCard
import com.example.ui.theme.futureColors
import kotlinx.coroutines.delay

@Composable
fun AssessmentsScreen(
    courses: List<Course>,
    enrollments: List<Enrollment>,
    attemptsState: UiState<List<AssessmentAttempt>>,
    activeAssessmentsState: UiState<List<Assessment>>,
    onLoadAssessments: (String) -> Unit,
    onSubmitAssessment: (Course, Assessment, Map<String, Int>, String) -> Unit
) {
    val c = MaterialTheme.futureColors
    val enrolledIds = enrollments.filter { it.status == "ACTIVE" }.map { it.courseId }.toSet()
    val myCourses = courses.filter { it.id in enrolledIds }
    var selectedCourse by remember(myCourses) { mutableStateOf(myCourses.firstOrNull()) }

    LaunchedEffect(selectedCourse?.id) {
        selectedCourse?.id?.let { onLoadAssessments(it) }
    }

    var activeExam by remember { mutableStateOf<Assessment?>(null) }
    val selectedAnswers = remember { mutableStateMapOf<String, Int>() }
    var essayAnswer by remember { mutableStateOf("") }
    var secondsLeft by remember { mutableIntStateOf(0) }

    LaunchedEffect(activeExam?.id) {
        val exam = activeExam ?: return@LaunchedEffect
        secondsLeft = (exam.timeLimitMinutes * 60).toInt()
        while (secondsLeft > 0 && activeExam != null) {
            delay(1000L)
            secondsLeft--
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Avaliações",
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (myCourses.isEmpty()) {
                item {
                    NeonBorderCard {
                        Text("Matricule-se em um curso para realizar suas avaliações.", color = c.textSecondary)
                    }
                }
            } else {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(myCourses, key = { it.id }) { courseItem ->
                            FutureTagChip(
                                label = courseItem.title.take(24),
                                selected = selectedCourse?.id == courseItem.id,
                                onClick = {
                                    activeExam = null
                                    selectedCourse = courseItem
                                }
                            )
                        }
                    }
                }

                if (activeExam != null && selectedCourse != null) {
                    val exam = activeExam!!
                    item {
                        val renderedQuestions = remember(exam.id, exam.shuffleQuestions) {
                            if (exam.shuffleQuestions) exam.questions.shuffled() else exam.questions
                        }
                        NeonBorderCard(brightBorder = true) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(exam.title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, modifier = Modifier.weight(1f))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Timer, contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${secondsLeft / 60}:${(secondsLeft % 60).toString().padStart(2, '0')}", color = c.textPrimary)
                                }
                            }

                            if (!exam.instructions.isNullOrBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = c.surfaceDark,
                                    border = BorderStroke(1.dp, c.divider),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = exam.instructions,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            renderedQuestions.forEachIndexed { idx, q ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${q.prompt}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = c.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${q.points} pts",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.accentGlow
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                q.options.forEachIndexed { optIdx, optText ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .minimumInteractiveComponentSize()
                                            .clickable { selectedAnswers[q.id] = optIdx }
                                            .padding(vertical = 2.dp)
                                    ) {
                                        RadioButton(
                                            selected = selectedAnswers[q.id] == optIdx,
                                            onClick = { selectedAnswers[q.id] = optIdx },
                                            colors = RadioButtonDefaults.colors(selectedColor = c.textPrimary, unselectedColor = c.textSecondary)
                                        )
                                        Text(
                                            text = optText,
                                            color = c.textSecondary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                HorizontalDivider(color = c.divider, modifier = Modifier.padding(vertical = 8.dp))
                            }

                            if (exam.allowEssay) {
                                Text(
                                    text = exam.essayPrompt?.takeIf { it.isNotBlank() }
                                        ?: "Questão Discursiva (corrigida pelo professor):",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.textPrimary
                                )
                                Spacer(Modifier.height(6.dp))
                                OutlinedTextField(
                                    value = essayAnswer,
                                    onValueChange = { essayAnswer = it },
                                    label = { Text("Escreva sua resposta discursiva") },
                                    minLines = 3,
                                    colors = futureTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(12.dp))
                            }

                            val canSubmit = exam.questions.isNotEmpty() || essayAnswer.isNotBlank()
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FutureOutlinedButton(
                                    text = "Cancelar",
                                    onClick = { activeExam = null }
                                )
                                FuturePrimaryButton(
                                    text = "Enviar Avaliação",
                                    enabled = canSubmit,
                                    onClick = {
                                        onSubmitAssessment(selectedCourse!!, exam, selectedAnswers.toMap(), essayAnswer)
                                        activeExam = null
                                        selectedAnswers.clear()
                                        essayAnswer = ""
                                    },
                                    modifier = Modifier.weight(1f).testTag("assessment_submit_button")
                                )
                            }
                        }
                    }
                } else if (activeAssessmentsState is UiState.Success) {
                    items(activeAssessmentsState.data, key = { it.id }) { assessment ->
                        val attemptsForExam = (attemptsState as? UiState.Success)?.data
                            ?.filter { it.assessmentId == assessment.id && it.courseId == assessment.courseId }
                            .orEmpty()
                        val remaining = (assessment.maxAttempts - attemptsForExam.size).coerceAtLeast(0L)
                        val cooldownRemainMin = remember(attemptsForExam, assessment.cooldownHours) {
                            if (assessment.cooldownHours <= 0L) 0L
                            else {
                                val lastTime = attemptsForExam.firstOrNull()?.createdAt?.toDate()?.time
                                if (lastTime == null) 0L
                                else {
                                    val cdMs = assessment.cooldownHours * 3600L * 1000L
                                    val elapsed = System.currentTimeMillis() - lastTime
                                    if (elapsed < cdMs) ((cdMs - elapsed) / 60_000L).coerceAtLeast(1L) else 0L
                                }
                            }
                        }
                        var showExplanations by remember(assessment.id) { mutableStateOf(false) }

                        NeonBorderCard {
                            Text(assessment.title, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Nota mínima: ${assessment.passingScore}% • Tempo: ${assessment.timeLimitMinutes} min • Tentativas restantes: $remaining",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            FuturePrimaryButton(
                                text = when {
                                    remaining <= 0L -> "Limite de Tentativas Atingido"
                                    cooldownRemainMin > 0L -> "Aguarde $cooldownRemainMin min (Intervalo)"
                                    else -> "Iniciar Avaliação"
                                },
                                enabled = remaining > 0L && cooldownRemainMin == 0L,
                                onClick = {
                                    selectedAnswers.clear()
                                    essayAnswer = ""
                                    activeExam = assessment
                                }
                            )
                            if (attemptsForExam.isNotEmpty() && assessment.questions.any { !it.explanation.isNullOrBlank() }) {
                                Spacer(Modifier.height(6.dp))
                                FutureOutlinedButton(
                                    text = if (showExplanations) "Ocultar Gabarito Comentado" else "Ver Gabarito Comentado",
                                    onClick = { showExplanations = !showExplanations },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                if (showExplanations) {
                                    Spacer(Modifier.height(8.dp))
                                    assessment.questions.filter { !it.explanation.isNullOrBlank() }.forEachIndexed { idx, q ->
                                        Text("${idx + 1}. ${q.prompt}", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                                        Text("Explicação: ${q.explanation}", style = MaterialTheme.typography.bodySmall, color = c.accentGlow)
                                        Spacer(Modifier.height(4.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Histórico de Tentativas", style = MaterialTheme.typography.titleLarge, color = c.textPrimary)
                }
                if (attemptsState is UiState.Success) {
                    if (attemptsState.data.isEmpty()) {
                        item { Text("Nenhuma tentativa registrada ainda.", color = c.textSecondary) }
                    } else {
                        items(attemptsState.data, key = { it.id }) { attempt ->
                            NeonBorderCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(attempt.assessmentTitle, style = MaterialTheme.typography.titleMedium, color = c.textPrimary, modifier = Modifier.weight(1f))
                                    Spacer(Modifier.width(8.dp))
                                    FutureTagChip(
                                        label = "${attempt.finalScore}%",
                                        selected = attempt.passed
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(attempt.feedback ?: attempt.status, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                                Text(formatTimestampPtBr(attempt.createdAt), style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CertificatesScreen(
    certificatesState: UiState<List<Certificate>>,
    enrollments: List<Enrollment>,
    courses: List<Course>,
    lessonAttendanceList: List<LessonAttendance> = emptyList(),
    validationResult: Pair<Boolean, CertificateValidation?>?,
    platformConfig: PlatformConfig = PlatformConfig(),
    onIssueEligible: (Course) -> Unit,
    onVerifyCode: (String) -> Unit,
    profile: UserProfile? = null,
    onRequestConfirmCertificateName: () -> Unit = {}
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var codeInput by remember { mutableStateOf("") }
    var pdfMessage by remember { mutableStateOf<String?>(null) }

    val activeEnrollments = enrollments.filter { it.status == "ACTIVE" }
    val completedEnrollments = activeEnrollments.filter { it.progressPercent >= 100L }
    val issuedCourseIds = (certificatesState as? UiState.Success)?.data?.map { it.courseId }?.toSet().orEmpty()
    val pendingCertCourses = courses.filter { courseItem ->
        completedEnrollments.any { it.courseId == courseItem.id } && courseItem.id !in issuedCourseIds
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .imePadding(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Certificados",
                    style = MaterialTheme.typography.headlineMedium,
                    color = c.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (profile != null) {
                item {
                    NeonBorderCard(brightBorder = !profile.certificateNameConfirmed) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = if (profile.certificateNameConfirmed) c.success else c.warning)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (profile.certificateNameConfirmed) "Titular Oficial Confirmado" else "Nome Definitivo do Certificado Pendente",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (profile.certificateNameConfirmed && !profile.certificateFullName.isNullOrBlank()) {
                                        "${profile.certificateFullName} (imutável)"
                                    } else {
                                        "Cadastre e confirme seu nome completo definitivo para emitir seus certificados."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.textSecondary
                                )
                            }
                        }
                        if (!profile.certificateNameConfirmed) {
                            Spacer(Modifier.height(10.dp))
                            FuturePrimaryButton(
                                text = "Registrar Nome no Certificado",
                                onClick = onRequestConfirmCertificateName,
                                modifier = Modifier.testTag("cert_register_name_button")
                            )
                        }
                    }
                }
            }

            // Read-only automatic Certificate Progress Bar (tracked against admin-configured course minutes)
            if (activeEnrollments.isNotEmpty()) {
                item {
                    NeonBorderCard {
                        Text(
                            text = "Progresso para Certificação",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        activeEnrollments.forEachIndexed { idx, enrollment ->
                            if (idx > 0) {
                                HorizontalDivider(color = c.divider, modifier = Modifier.padding(vertical = 8.dp))
                            }
                            val matchedCourse = courses.firstOrNull { it.id == enrollment.courseId }
                            val requiredMinutes = matchedCourse?.effectiveWorkloadMinutes ?: 60L
                            val studiedSeconds = lessonAttendanceList
                                .filter { it.courseId == enrollment.courseId }
                                .sumOf { it.attendedSeconds.coerceAtLeast(0L) }
                            val studiedMinutes = (studiedSeconds / 60L).coerceAtMost(requiredMinutes)
                            val liveCertPct = maxOf(
                                enrollment.certificateProgressPercent,
                                calculateCourseCertificateProgressPercent(studiedSeconds, requiredMinutes)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = enrollment.courseTitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                FutureTagChip(
                                    label = "$liveCertPct%",
                                    selected = liveCertPct >= 100L,
                                    accentColor = if (liveCertPct >= 100L) c.success else c.accentGlow
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { (liveCertPct / 100f).coerceIn(0f, 1f) },
                                color = if (liveCertPct >= 100L) c.success else c.accentGlow,
                                trackColor = c.divider,
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tempo: $studiedMinutes / $requiredMinutes min (${matchedCourse?.formatWorkloadShort() ?: "${requiredMinutes}min"}) • Aulas concluídas: ${enrollment.progressPercent}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                        }
                    }
                }
            }

            if (pendingCertCourses.isNotEmpty()) {
                items(pendingCertCourses, key = { "pending_${it.id}" }) { courseItem ->
                    val enrollmentForCourse = activeEnrollments.firstOrNull { it.courseId == courseItem.id }
                    val studiedSeconds = lessonAttendanceList
                        .filter { it.courseId == courseItem.id }
                        .sumOf { it.attendedSeconds.coerceAtLeast(0L) }
                    val requiredMinutes = courseItem.effectiveWorkloadMinutes
                    val studiedMinutes = (studiedSeconds / 60L).coerceAtMost(requiredMinutes)
                    val timeDone = (enrollmentForCourse?.certificateProgressPercent ?: 0L) >= 100L ||
                        studiedSeconds >= courseItem.requiredStudySeconds

                    NeonBorderCard(brightBorder = true) {
                        Text("Curso 100% concluído: ${courseItem.title}", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (timeDone) {
                                "Carga horária cumprida: ${courseItem.formatWorkloadFull()}."
                            } else {
                                "Tempo estudado: $studiedMinutes de $requiredMinutes min (faltam ${(requiredMinutes - studiedMinutes).coerceAtLeast(1L)} min para liberar)."
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (timeDone) c.success else c.warning
                        )
                        Spacer(Modifier.height(8.dp))
                        if (profile?.certificateNameConfirmed == true) {
                            FuturePrimaryButton(
                                text = "Verificar Requisitos e Emitir Certificado",
                                onClick = { onIssueEligible(courseItem) }
                            )
                        } else {
                            FutureOutlinedButton(
                                text = "Confirmar Nome Completo para Emitir",
                                onClick = onRequestConfirmCertificateName,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            when (certificatesState) {
                is UiState.Success -> {
                    if (certificatesState.data.isEmpty()) {
                        item {
                            NeonBorderCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.WorkspacePremium, contentDescription = null, tint = c.textPrimary)
                                    Spacer(Modifier.width(10.dp))
                                    Text("Você ainda não possui certificados emitidos.", color = c.textSecondary)
                                }
                            }
                        }
                    } else {
                        itemsIndexed(certificatesState.data, key = { _, item -> item.id }) { index, cert ->
                            AnimatedEntrance(delayMillis = (index * 70).coerceAtMost(220)) {
                                NeonBorderCard(brightBorder = true) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    colors = listOf(c.surfaceHighlight, c.surfaceDark, c.surfaceHighlight.copy(alpha = 0.7f))
                                                )
                                            )
                                            .border(1.dp, c.borderSubtle, RoundedCornerShape(12.dp))
                                            .padding(14.dp)
                                    ) {
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                FutureLogoWordmark(modifier = Modifier.weight(1f))
                                                Spacer(Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = Icons.Outlined.WorkspacePremium,
                                                    contentDescription = "Selo Digital FUTURE",
                                                    tint = c.accentGlow,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            }
                                            Spacer(Modifier.height(12.dp))
                                            Text("CERTIFICADO DIGITAL OFICIAL", style = MaterialTheme.typography.labelMedium, color = c.accentGlow)
                                            Spacer(Modifier.height(2.dp))
                                            Text(cert.studentName, style = MaterialTheme.typography.headlineMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
                                            Spacer(Modifier.height(4.dp))
                                            Text("Curso: ${cert.courseTitle}", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                                            Text(
                                                "Carga horária: ${cert.formatWorkloadFull()} • Nota final: ${cert.finalScore}% • Emissão: ${cert.issuedAtLabel}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = c.textSecondary
                                            )
                                            Spacer(Modifier.height(8.dp))
                                            FutureTagChip(label = "ID: ${cert.validationCode}", selected = true)
                                        }
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    val matchingSyllabus = courses.firstOrNull { it.id == cert.courseId }?.syllabus.orEmpty()
                                    FuturePrimaryButton(
                                        text = "Visualizar / Baixar PDF (QR + Verso)",
                                        leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            val res = CertificatePdfGenerator.generateAndSharePdf(
                                                context = context,
                                                certificate = cert,
                                                platformConfig = platformConfig,
                                                syllabus = matchingSyllabus
                                            )
                                            pdfMessage = if (res.isSuccess) "PDF oficial com QR Code e Conteúdo Programático gerado!" else "Erro ao gerar PDF: ${res.exceptionOrNull()?.localizedMessage}"
                                        },
                                        modifier = Modifier.testTag("download_pdf_${cert.id}")
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    FutureOutlinedButton(
                                        text = "Validar Online (QR Web)",
                                        onClick = {
                                            val url = CertificatePdfGenerator.buildValidationUrl(cert.validationCode, platformConfig.publicWebUrl)
                                            runCatching { uriHandler.openUri(url) }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
                is UiState.Error -> item { Text(certificatesState.message, color = c.error) }
                is UiState.Loading -> items(2) { FutureShimmerCard(height = 180.dp) }
            }

            pdfMessage?.let { msg ->
                item { Text(msg, color = c.textPrimary, style = MaterialTheme.typography.bodyMedium) }
            }

            item {
                NeonBorderCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Verified, contentDescription = null, tint = c.textPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text("Validador Público", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it },
                        label = { Text("Código (ex: FUT-A1B2C3D4)") },
                        singleLine = true,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("certificate_verify_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    FuturePrimaryButton(
                        text = "Validar Certificado",
                        onClick = { onVerifyCode(codeInput) },
                        modifier = Modifier.testTag("certificate_verify_button")
                    )

                    validationResult?.let { (isValid, data) ->
                        Spacer(Modifier.height(12.dp))
                        if (isValid && data != null) {
                            Text("✓ CERTIFICADO AUTÊNTICO", color = c.success, fontWeight = FontWeight.Bold)
                            Text("Aluno: ${data.studentDisplayName}", color = c.textPrimary)
                            Text("Curso: ${data.courseTitle} (${data.formatWorkloadShort()})", color = c.textSecondary)
                            Text("Emitido em: ${data.issuedAtLabel}", color = c.textSecondary)
                        } else {
                            Text("✗ Código não encontrado ou inválido.", color = c.error, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

