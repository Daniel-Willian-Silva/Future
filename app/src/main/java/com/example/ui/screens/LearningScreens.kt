package com.example.ui.screens

import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material.icons.outlined.ZoomIn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.QuestionAnswer
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.core.formatTimestampPtBr
import com.example.domain.model.LessonQuestion
import com.example.core.FullscreenExoVideoDialog
import com.example.core.FutureCoverImage
import com.example.core.FutureImageViewerDialog
import com.example.core.InAppPdfViewerCard
import com.example.core.InputSecurity
import com.example.core.LessonMediaStore
import com.example.core.ResolvedLessonMedia
import com.example.core.UiState
import com.example.core.safeEnumValueOf
import com.example.core.unwrapFirestoreMessage
import com.example.data.repository.parseSyllabusEntry
import com.example.domain.model.Course
import com.example.domain.model.Enrollment
import com.example.domain.model.LessonAttendance
import com.example.domain.model.LessonContent
import com.example.domain.model.LessonContentType
import com.example.domain.model.LessonProgress
import com.example.domain.model.calculateCourseCertificateProgressPercent
import com.example.ui.theme.AnimatedEntrance
import com.example.ui.theme.FutureOutlinedButton
import com.example.ui.theme.FuturePrimaryButton
import com.example.ui.theme.FutureShimmerCard
import com.example.ui.theme.FutureTagChip
import com.example.ui.theme.NeonBorderCard
import com.example.ui.theme.futureColors
import kotlinx.coroutines.delay

@Composable
fun MyLearningScreen(
    enrollmentsState: UiState<List<Enrollment>>,
    courses: List<Course>,
    lessonAttendanceList: List<LessonAttendance> = emptyList(),
    onOpenLesson: (String, String) -> Unit,
    onOpenCourse: (String) -> Unit,
    onOpenAssessments: () -> Unit,
    onOpenCertificates: () -> Unit,
    onExploreCatalog: () -> Unit
) {
    val c = MaterialTheme.futureColors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AnimatedEntrance {
                    Text(
                        text = "Meus Estudos",
                        style = MaterialTheme.typography.headlineMedium,
                        color = c.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            item {
                AnimatedEntrance(delayMillis = 70) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickLearningChip(
                            label = "Avaliações",
                            icon = Icons.Outlined.AssignmentTurnedIn,
                            onClick = onOpenAssessments,
                            modifier = Modifier.weight(1f)
                        )
                        QuickLearningChip(
                            label = "Certificados",
                            icon = Icons.Outlined.WorkspacePremium,
                            onClick = onOpenCertificates,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            when (enrollmentsState) {
                is UiState.Loading -> {
                    items(2) {
                        FutureShimmerCard(height = 150.dp)
                    }
                }
                is UiState.Error -> item { Text(enrollmentsState.message, color = c.error) }
                is UiState.Success -> {
                    val active = enrollmentsState.data.filter { it.status == "ACTIVE" }
                    if (active.isEmpty()) {
                        item {
                            AnimatedEntrance(delayMillis = 120) {
                                NeonBorderCard(brightBorder = true) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.School, contentDescription = null, tint = c.accentGlow)
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "Nenhuma matrícula ativa.",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = c.textPrimary
                                        )
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    FuturePrimaryButton(text = "Explorar Catálogo", onClick = onExploreCatalog)
                                }
                            }
                        }
                    } else {
                        val avgProgress = (active.sumOf { it.progressPercent } / active.size).toInt()
                        item {
                            AnimatedEntrance(delayMillis = 110) {
                                NeonBorderCard(brightBorder = true) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${active.size} curso(s) ativo(s)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = c.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        FutureTagChip(label = "$avgProgress% média", selected = true)
                                    }
                                }
                            }
                        }

                        itemsIndexed(active, key = { _, item -> item.courseId }) { index, enrollment ->
                            val course = courses.firstOrNull { it.id == enrollment.courseId }
                            val firstLesson = course?.syllabus?.firstOrNull()?.let { parseSyllabusEntry(it, 0).lessonId } ?: "lesson_1"
                            val resumeLesson = enrollment.lastLessonId ?: firstLesson
                            val animatedProgress by animateFloatAsState(
                                targetValue = (enrollment.progressPercent / 100f).coerceIn(0f, 1f),
                                animationSpec = tween(700, easing = FastOutSlowInEasing),
                                label = "course_progress"
                            )
                            val requiredMinutes = course?.effectiveWorkloadMinutes ?: 60L
                            val studiedSeconds = lessonAttendanceList
                                .filter { it.courseId == enrollment.courseId }
                                .sumOf { it.attendedSeconds.coerceAtLeast(0L) }
                            val studiedMinutes = (studiedSeconds / 60L).coerceAtMost(requiredMinutes)
                            val liveCertProgress = maxOf(
                                enrollment.certificateProgressPercent,
                                calculateCourseCertificateProgressPercent(studiedSeconds, requiredMinutes)
                            )
                            val animatedCertProgress by animateFloatAsState(
                                targetValue = (liveCertProgress / 100f).coerceIn(0f, 1f),
                                animationSpec = tween(700, easing = FastOutSlowInEasing),
                                label = "cert_progress"
                            )

                            AnimatedEntrance(delayMillis = (index * 60).coerceAtMost(240)) {
                                NeonBorderCard(brightBorder = enrollment.progressPercent > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            enrollment.courseTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = c.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        FutureTagChip(
                                            label = "${enrollment.progressPercent}%",
                                            selected = enrollment.progressPercent == 100L
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    LinearProgressIndicator(
                                        progress = { animatedProgress },
                                        color = if (enrollment.progressPercent >= 100L) c.success else c.accentGlow,
                                        trackColor = c.divider,
                                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "${enrollment.completedLessonsCount} de ${enrollment.totalLessonsCount} aulas concluídas",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.textSecondary
                                    )

                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Tempo para Certificado (${course?.formatWorkloadShort() ?: "${requiredMinutes}min"})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = c.textSecondary
                                        )
                                        Text(
                                            text = "$liveCertProgress%",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (liveCertProgress >= 100L) c.success else c.accentGlow
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    LinearProgressIndicator(
                                        progress = { animatedCertProgress },
                                        color = if (liveCertProgress >= 100L) c.success else c.accentGlow,
                                        trackColor = c.divider,
                                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50))
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "$studiedMinutes de $requiredMinutes min estudados no curso",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = c.textMuted
                                    )

                                    Spacer(Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FuturePrimaryButton(
                                            text = if (enrollment.progressPercent > 0) "Continuar" else "Iniciar",
                                            onClick = { onOpenLesson(enrollment.courseId, resumeLesson) },
                                            modifier = Modifier.weight(1f)
                                        )
                                        FutureOutlinedButton(
                                            text = "Módulos",
                                            onClick = { onOpenCourse(enrollment.courseId) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LessonPlayerScreen(
    course: Course?,
    lessonId: String,
    lessonState: UiState<LessonContent>,
    lessonProgressList: List<LessonProgress>,
    lessonAttendanceList: List<LessonAttendance> = emptyList(),
    lessonQuestions: List<LessonQuestion> = emptyList(),
    onLoadLesson: (String, String) -> Unit,
    onToggleComplete: (Course, String, Boolean, Set<String>) -> Unit,
    onAttendanceHeartbeat: (Course, String, String, Long) -> Unit = { _, _, _, _ -> },
    onSavePlaybackPosition: (Course, String, Long) -> Unit = { _, _, _ -> },
    onAskQuestion: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onPortraitVideoActive: (Boolean) -> Unit = {},
    onSelectLesson: (String, String) -> Unit,
    onOpenAssessments: () -> Unit,
    onBack: () -> Unit
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(course?.id, lessonId) {
        course?.id?.let { onLoadLesson(it, lessonId) }
    }

    if (course == null) {
        Box(Modifier.fillMaxSize().background(Color.Transparent), contentAlignment = Alignment.Center) {
            Text("Curso não encontrado.", color = c.textSecondary)
        }
        return
    }

    val syllabus = course.syllabus.mapIndexed { idx, raw -> parseSyllabusEntry(raw, idx) }
    val completedSet = lessonProgressList
        .filter { it.courseId == course.id && it.completed }
        .map { it.lessonId }
        .toSet()
    val isCurrentCompleted = completedSet.contains(lessonId)
    val persistedPositionSeconds = lessonProgressList
        .firstOrNull { it.courseId == course.id && it.lessonId == lessonId }
        ?.lastPositionSeconds ?: 0L
    val currentIndex = syllabus.indexOfFirst { it.lessonId == lessonId }
    val nextLesson = syllabus.getOrNull(currentIndex + 1)

    // Foreground study timer counted against admin-configured course duration
    var isForeground by remember { mutableStateOf(true) }
    var unsyncedSeconds by remember(course.id, lessonId) { mutableLongStateOf(0L) }
    val persistedAttendance = lessonAttendanceList.firstOrNull {
        it.courseId == course.id && it.lessonId == lessonId
    }
    val persistedSeconds = persistedAttendance?.attendedSeconds ?: 0L
    val otherLessonsSeconds = lessonAttendanceList
        .filter { it.courseId == course.id && it.lessonId != lessonId }
        .sumOf { it.attendedSeconds.coerceAtLeast(0L) }
    val currentLessonTitle = (lessonState as? UiState.Success)?.data?.title
        ?: syllabus.getOrNull(currentIndex)?.title
        ?: "Aula"

    val latestCourse by rememberUpdatedState(course)
    val latestTitle by rememberUpdatedState(currentLessonTitle)
    val latestHeartbeat by rememberUpdatedState(onAttendanceHeartbeat)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isForeground = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val lessonLoaded = lessonState is UiState.Success
    LaunchedEffect(course.id, lessonId, isForeground, lessonLoaded) {
        if (!isForeground || !lessonLoaded) return@LaunchedEffect
        while (true) {
            delay(1000L)
            unsyncedSeconds++
            if (unsyncedSeconds >= 15L) {
                val delta = unsyncedSeconds
                unsyncedSeconds = 0L
                latestHeartbeat(latestCourse, lessonId, latestTitle, delta)
            }
        }
    }

    DisposableEffect(course.id, lessonId) {
        onDispose {
            if (unsyncedSeconds > 0L) {
                val delta = unsyncedSeconds
                unsyncedSeconds = 0L
                latestHeartbeat(latestCourse, lessonId, latestTitle, delta)
            }
        }
    }

    val totalCourseAttendedSeconds = otherLessonsSeconds + persistedSeconds + unsyncedSeconds
    val requiredCourseSeconds = course.requiredStudySeconds.coerceAtLeast(60L)
    val requiredCourseMinutes = course.effectiveWorkloadMinutes
    val studyCompleted = totalCourseAttendedSeconds >= requiredCourseSeconds
    val remainingCourseSeconds = (requiredCourseSeconds - totalCourseAttendedSeconds).coerceAtLeast(0L)
    val courseTimeProgressPct = calculateCourseCertificateProgressPercent(
        totalCourseAttendedSeconds = totalCourseAttendedSeconds,
        requiredCourseMinutes = requiredCourseMinutes
    )

    val safeVideoUrl = (lessonState as? UiState.Success)?.data?.videoUrl
        ?.trim()
        ?.takeIf { InputSecurity.isSafeLessonMediaUrl(it) }
    var videoIsPortrait by remember(safeVideoUrl) { mutableStateOf(false) }
    var fullScreenPhotoUrl by remember(lessonId) { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { onPortraitVideoActive(false) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        val isContainerPortrait = maxHeight > maxWidth
        val shouldUsePortraitVideoNav = safeVideoUrl != null && (videoIsPortrait || isContainerPortrait)

        LaunchedEffect(shouldUsePortraitVideoNav) {
            onPortraitVideoActive(shouldUsePortraitVideoNav)
        }

        Column(
            modifier = Modifier
                .widthIn(max = 780.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = c.textPrimary)
                }
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                FutureTagChip(
                    label = if (studyCompleted) "Tempo Concluído" else "$courseTimeProgressPct%",
                    selected = studyCompleted,
                    accentColor = if (studyCompleted) c.success else c.warning
                )
            }

            Spacer(Modifier.height(10.dp))

            // Real-time Course Study Minutes Card
            NeonBorderCard(contentPadding = PaddingValues(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.AccessTime, contentDescription = null, tint = c.accentGlow, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Tempo de Estudo • ${formatDurationHms(totalCourseAttendedSeconds)} / ${course.formatWorkloadShort()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = c.textPrimary
                            )
                            Text(
                                text = if (studyCompleted) {
                                    "Carga horária mínima de ${course.formatWorkloadFull()} concluída para o certificado."
                                } else {
                                    "Faltam ${formatDurationHms(remainingCourseSeconds)} em foco para completar os ${requiredCourseMinutes} min do certificado."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (totalCourseAttendedSeconds.toFloat() / requiredCourseSeconds.toFloat()).coerceIn(0f, 1f) },
                    color = if (studyCompleted) c.success else c.warning,
                    trackColor = c.divider,
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50))
                )
            }

            Spacer(Modifier.height(10.dp))

            when (lessonState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = c.textPrimary)
                    }
                }
                is UiState.Error -> {
                    NeonBorderCard(brightBorder = true) {
                        Text("Acesso Restrito", style = MaterialTheme.typography.titleMedium, color = c.error)
                        Spacer(Modifier.height(6.dp))
                        Text(lessonState.message, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                    }
                }
                is UiState.Success -> {
                    val lesson = lessonState.data
                    val typeEnum = safeEnumValueOf(lesson.contentType, LessonContentType.TEXT)

                    NeonBorderCard(brightBorder = true) {
                        FutureTagChip(label = "${lesson.moduleTitle} • ${typeEnum.label}", selected = true)
                        Spacer(Modifier.height(10.dp))
                        Text(lesson.title, style = MaterialTheme.typography.headlineMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))

                        if (safeVideoUrl != null) {
                            ProtectedInAppVideoPlayer(
                                courseId = course.id,
                                lessonId = lessonId,
                                videoUrl = safeVideoUrl,
                                initialPositionSeconds = persistedPositionSeconds,
                                isPortraitVideo = videoIsPortrait,
                                onVideoAspectDetected = { isPortrait -> videoIsPortrait = isPortrait },
                                onSavePosition = { posSec -> onSavePlaybackPosition(course, lessonId, posSec) },
                                onForegroundPaused = { }
                            )
                            Spacer(Modifier.height(12.dp))
                        } else if (!lesson.videoUrl.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = c.surfaceElevated,
                                border = BorderStroke(1.dp, c.borderSubtle),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "URL de vídeo inválida ou bloqueada por política de segurança.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = c.error,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                        }

                        val safeImageUrl = lesson.imageUrl?.trim()?.takeIf { InputSecurity.isSafeImageSource(it) }
                        if (safeImageUrl != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(230.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(c.surfaceDark)
                                    .border(1.dp, c.divider, RoundedCornerShape(12.dp))
                                    .clickable { fullScreenPhotoUrl = safeImageUrl }
                            ) {
                                FutureCoverImage(
                                    imageUrl = safeImageUrl,
                                    fallbackKey = course.coverKey,
                                    contentDescription = lesson.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ZoomIn,
                                            contentDescription = "Ampliar foto",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text("Ampliar", color = Color.White, fontSize = 11.sp)
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }

                        val safeMaterialUrl = lesson.materialUrl?.trim()
                            ?.takeIf { InputSecurity.isSafeLessonMediaUrl(it) }
                        if (safeMaterialUrl != null) {
                            if (InputSecurity.isSafeInternalLessonMediaRef(safeMaterialUrl)) {
                                LessonInternalPdfSection(
                                    courseId = course.id,
                                    lessonId = lessonId,
                                    mediaUrl = safeMaterialUrl,
                                    fallbackTitle = "${lesson.title}.pdf"
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = c.surfaceElevated,
                                    border = BorderStroke(1.dp, c.borderSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = c.accentGlow, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "Apostila PDF vinculada à aula",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.textPrimary
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                        }

                        if (safeVideoUrl != null || safeMaterialUrl != null) {
                            OfflineLessonControls(
                                courseId = course.id,
                                lessonId = lessonId,
                                videoUrl = safeVideoUrl,
                                pdfUrl = safeMaterialUrl
                            )
                            Spacer(Modifier.height(12.dp))
                        }

                        DisableSelection {
                            if (lesson.bodyText.isNotBlank()) {
                                Text(
                                    text = lesson.bodyText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = c.textPrimary
                                )
                            }

                            lesson.studyGuideText?.takeIf { it.isNotBlank() }?.let { guide ->
                                Spacer(Modifier.height(14.dp))
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = c.surfaceElevated,
                                    border = BorderStroke(1.dp, c.borderSubtle),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Outlined.Description, contentDescription = null, tint = c.textPrimary, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Guia de Estudo", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(guide, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        FuturePrimaryButton(
                            text = if (isCurrentCompleted) "Aula Concluída ✓" else "Marcar Aula como Concluída",
                            leadingIcon = { Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                onToggleComplete(course, lesson.id, !isCurrentCompleted, completedSet)
                            },
                            modifier = Modifier.testTag("lesson_complete_button")
                        )

                        if (nextLesson != null) {
                            Spacer(Modifier.height(8.dp))
                            FutureOutlinedButton(
                                text = "Próxima Aula: ${nextLesson.title}",
                                onClick = { onSelectLesson(course.id, nextLesson.lessonId) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Spacer(Modifier.height(8.dp))
                            FutureOutlinedButton(
                                text = "Ir para Avaliação Final",
                                onClick = onOpenAssessments,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Dúvidas da Aula (Q&A)
            var questionInput by remember(course.id, lessonId) { mutableStateOf("") }
            NeonBorderCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.QuestionAnswer, contentDescription = null, tint = c.accentGlow, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Dúvidas da Aula (${lessonQuestions.size})", style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = questionInput,
                        onValueChange = { questionInput = it },
                        label = { Text("Tire sua dúvida sobre esta aula") },
                        minLines = 1,
                        maxLines = 3,
                        colors = futureTextFieldColors(),
                        modifier = Modifier.weight(1f).testTag("lesson_qa_input")
                    )
                    IconButton(
                        onClick = {
                            val clean = questionInput.trim()
                            if (clean.length >= 4) {
                                onAskQuestion(course.id, lessonId, currentLessonTitle, clean)
                                questionInput = ""
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(c.primaryCtaBg)
                            .testTag("lesson_qa_send_button")
                    ) {
                        Icon(Icons.Outlined.Send, contentDescription = "Enviar dúvida", tint = c.textOnPrimaryCta)
                    }
                }
                if (lessonQuestions.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    lessonQuestions.forEach { q ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = c.surfaceElevated,
                            border = BorderStroke(1.dp, c.borderSubtle),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(q.authorName.ifBlank { "Aluno" }, style = MaterialTheme.typography.labelMedium, color = c.accentGlow, fontWeight = FontWeight.Bold)
                                    Text(formatTimestampPtBr(q.createdAt), style = MaterialTheme.typography.labelSmall, color = c.textMuted)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(q.questionText, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                                if (!q.answerText.isNullOrBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = c.success.copy(alpha = 0.12f),
                                        border = BorderStroke(1.dp, c.success.copy(alpha = 0.4f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(8.dp)) {
                                            Text(
                                                text = "Resposta (${q.answeredBy ?: "Equipe FUTURE"})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.success,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(q.answerText, style = MaterialTheme.typography.bodySmall, color = c.textPrimary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            NeonBorderCard {
                Text("Aulas deste curso", style = MaterialTheme.typography.titleMedium, color = c.textPrimary)
                Spacer(Modifier.height(8.dp))
                syllabus.forEach { item ->
                    val done = completedSet.contains(item.lessonId)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = if (done) c.success else c.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = item.title,
                            color = if (item.lessonId == lessonId) c.textPrimary else c.textSecondary,
                            fontWeight = if (item.lessonId == lessonId) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.weight(1f)
                        )
                        FutureTagChip(
                            label = if (item.lessonId == lessonId) "Atual" else "Abrir",
                            selected = item.lessonId == lessonId,
                            onClick = { onSelectLesson(course.id, item.lessonId) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    fullScreenPhotoUrl?.let { imgUrl ->
        FutureImageViewerDialog(
            imageUrl = imgUrl,
            title = currentLessonTitle,
            subtitle = course.title,
            onDismiss = { fullScreenPhotoUrl = null }
        )
    }
}

@Composable
private fun OfflineLessonControls(
    courseId: String,
    lessonId: String,
    videoUrl: String?,
    pdfUrl: String?
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var videoOffline by remember(courseId, lessonId) {
        mutableStateOf(LessonMediaStore.getOfflineFile(context, courseId, lessonId, "VIDEO") != null)
    }
    var pdfOffline by remember(courseId, lessonId) {
        mutableStateOf(LessonMediaStore.getOfflineFile(context, courseId, lessonId, "PDF") != null)
    }
    var busyKind by remember { mutableStateOf<String?>(null) }
    var dlProgress by remember { mutableFloatStateOf(0f) }
    var statusNote by remember { mutableStateOf<String?>(null) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = c.surfaceElevated,
        border = BorderStroke(1.dp, c.borderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CloudDownload, contentDescription = null, tint = c.accentGlow, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Modo Offline (Interno do App)", style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
            }
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (videoUrl != null) {
                    if (videoOffline) {
                        FutureTagChip(
                            label = "Vídeo Salvo Offline ✓",
                            selected = true,
                            accentColor = c.success,
                            onClick = {
                                LessonMediaStore.removeOfflineFile(context, courseId, lessonId, "VIDEO")
                                videoOffline = false
                                statusNote = "Vídeo removido do cache offline."
                            }
                        )
                    } else {
                        FutureTagChip(
                            label = if (busyKind == "VIDEO") "Baixando ${(dlProgress * 100).toInt()}%" else "Baixar Vídeo Offline",
                            selected = false,
                            onClick = {
                                if (busyKind == null) {
                                    busyKind = "VIDEO"
                                    dlProgress = 0f
                                    statusNote = null
                                    scope.launch {
                                        val res = LessonMediaStore.downloadForOffline(
                                            context = context,
                                            db = LessonMediaStore.getDatabase(context),
                                            courseId = courseId,
                                            lessonId = lessonId,
                                            kind = "VIDEO",
                                            mediaUrl = videoUrl,
                                            onProgress = { dlProgress = it }
                                        )
                                        busyKind = null
                                        res.onSuccess {
                                            videoOffline = true
                                            statusNote = "Videoaula disponível offline dentro do app!"
                                        }.onFailure { err ->
                                            statusNote = err.localizedMessage ?: "Falha no download offline."
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
                if (pdfUrl != null) {
                    if (pdfOffline) {
                        FutureTagChip(
                            label = "PDF Salvo Offline ✓",
                            selected = true,
                            accentColor = c.success,
                            onClick = {
                                LessonMediaStore.removeOfflineFile(context, courseId, lessonId, "PDF")
                                pdfOffline = false
                                statusNote = "Apostila removida do cache offline."
                            }
                        )
                    } else {
                        FutureTagChip(
                            label = if (busyKind == "PDF") "Baixando ${(dlProgress * 100).toInt()}%" else "Baixar PDF Offline",
                            selected = false,
                            onClick = {
                                if (busyKind == null) {
                                    busyKind = "PDF"
                                    dlProgress = 0f
                                    statusNote = null
                                    scope.launch {
                                        val res = LessonMediaStore.downloadForOffline(
                                            context = context,
                                            db = LessonMediaStore.getDatabase(context),
                                            courseId = courseId,
                                            lessonId = lessonId,
                                            kind = "PDF",
                                            mediaUrl = pdfUrl,
                                            onProgress = { dlProgress = it }
                                        )
                                        busyKind = null
                                        res.onSuccess {
                                            pdfOffline = true
                                            statusNote = "Apostila PDF salva para acesso offline!"
                                        }.onFailure { err ->
                                            statusNote = err.localizedMessage ?: "Falha no download do PDF."
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }
            if (busyKind != null) {
                LinearProgressIndicator(
                    progress = { dlProgress },
                    color = c.accentGlow,
                    trackColor = c.divider,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            statusNote?.let { note ->
                Text(note, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
            }
        }
    }
}

@Composable
private fun LessonInternalPdfSection(
    courseId: String,
    lessonId: String,
    mediaUrl: String,
    fallbackTitle: String
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    var resolved by remember(mediaUrl, courseId, lessonId) { mutableStateOf<ResolvedLessonMedia?>(null) }
    var progress by remember(mediaUrl) { mutableFloatStateOf(0f) }
    var errorMsg by remember(mediaUrl) { mutableStateOf<String?>(null) }
    var retryTick by remember(mediaUrl) { mutableIntStateOf(0) }

    LaunchedEffect(mediaUrl, retryTick, courseId, lessonId) {
        resolved = null
        errorMsg = null
        progress = 0f
        val offlineFile = LessonMediaStore.getOfflineFile(context, courseId, lessonId, "PDF")
        if (offlineFile != null) {
            progress = 1f
            resolved = ResolvedLessonMedia(
                file = offlineFile,
                fileName = fallbackTitle,
                mimeType = "application/pdf",
                byteSize = offlineFile.length()
            )
            return@LaunchedEffect
        }
        val res = LessonMediaStore.resolveLessonMediaFile(
            context = context,
            db = LessonMediaStore.getDatabase(context),
            mediaUrl = mediaUrl,
            onProgress = { progress = it }
        )
        res.onSuccess { resolved = it }
            .onFailure { err ->
                errorMsg = unwrapFirestoreMessage(err, err.localizedMessage ?: "Falha ao carregar PDF.")
            }
    }

    val media = resolved
    if (media != null) {
        InAppPdfViewerCard(
            file = media.file,
            fileName = media.fileName.ifBlank { fallbackTitle }
        )
    } else {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = c.surfaceElevated,
            border = BorderStroke(1.dp, c.borderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "Erro ao carregar PDF.",
                        style = MaterialTheme.typography.bodySmall,
                        color = c.error
                    )
                    TextButton(onClick = { retryTick++ }) {
                        Text("Tentar novamente", color = c.accentGlow)
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = c.accentGlow, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Carregando apostila PDF (${(progress * 100).toInt()}%)...",
                            style = MaterialTheme.typography.bodySmall,
                            color = c.textPrimary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        color = c.accentGlow,
                        trackColor = c.divider,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun ProtectedInAppVideoPlayer(
    courseId: String,
    lessonId: String,
    videoUrl: String,
    initialPositionSeconds: Long,
    isPortraitVideo: Boolean,
    onVideoAspectDetected: (Boolean) -> Unit,
    onSavePosition: (Long) -> Unit,
    onForegroundPaused: () -> Unit
) {
    val c = MaterialTheme.futureColors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isInternalMedia = InputSecurity.isSafeInternalLessonMediaRef(videoUrl)

    var resolvedUri by remember(videoUrl, courseId, lessonId) {
        val offline = LessonMediaStore.getOfflineFile(context, courseId, lessonId, "VIDEO")
        mutableStateOf(
            when {
                offline != null -> Uri.fromFile(offline).toString()
                !isInternalMedia -> videoUrl
                else -> null
            }
        )
    }
    var loadProgress by remember(videoUrl) { mutableFloatStateOf(0f) }
    var loadError by remember(videoUrl) { mutableStateOf<String?>(null) }
    var retryTick by remember(videoUrl) { mutableIntStateOf(0) }
    var isFullScreen by remember(videoUrl) { mutableStateOf(false) }
    var playbackSpeed by remember(videoUrl) { mutableFloatStateOf(1.0f) }

    LaunchedEffect(videoUrl, retryTick, courseId, lessonId) {
        val offline = LessonMediaStore.getOfflineFile(context, courseId, lessonId, "VIDEO")
        if (offline != null) {
            resolvedUri = Uri.fromFile(offline).toString()
            return@LaunchedEffect
        }
        if (!isInternalMedia) {
            resolvedUri = videoUrl
            return@LaunchedEffect
        }
        resolvedUri = null
        loadError = null
        loadProgress = 0f
        val res = LessonMediaStore.resolveLessonMediaFile(
            context = context,
            db = LessonMediaStore.getDatabase(context),
            mediaUrl = videoUrl,
            onProgress = { loadProgress = it }
        )
        res.onSuccess { media ->
            resolvedUri = Uri.fromFile(media.file).toString()
        }.onFailure { err ->
            loadError = unwrapFirestoreMessage(err, err.localizedMessage ?: "Falha ao carregar videoaula.")
        }
    }

    val playbackUri = resolvedUri
    if (playbackUri == null) {
        Box(
            modifier = Modifier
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
                        text = "Carregando videoaula (${(loadProgress * 100).toInt()}%)...",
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

    val latestSavePosition by rememberUpdatedState(onSavePosition)
    val exoPlayer = remember(playbackUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(playbackUri))
            if (initialPositionSeconds > 3L) {
                seekTo(initialPositionSeconds * 1000L)
            }
            prepare()
            playWhenReady = false
        }
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            delay(10_000L)
            if (exoPlayer.isPlaying) {
                val sec = exoPlayer.currentPosition / 1000L
                if (sec > 0L) latestSavePosition(sec)
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    onVideoAspectDetected(videoSize.height >= videoSize.width)
                }
            }
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
                val sec = exoPlayer.currentPosition / 1000L
                if (sec > 0L) latestSavePosition(sec)
                onForegroundPaused()
            }
        }
        exoPlayer.addListener(listener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            val sec = exoPlayer.currentPosition / 1000L
            if (sec > 0L) latestSavePosition(sec)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    val playerModifier = if (isPortraitVideo) {
        Modifier
            .fillMaxWidth()
            .height(360.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
    }

    Box(
        modifier = playerModifier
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
                    .background(Color.Black.copy(alpha = 0.62f))
                    .testTag("lesson_video_fullscreen_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Fullscreen,
                    contentDescription = "Assistir vídeo em tela cheia",
                    tint = Color.White
                )
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(Icons.Outlined.Speed, contentDescription = null, tint = c.accentGlow, modifier = Modifier.size(16.dp))
        Text("Velocidade:", style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
        listOf(0.75f to "0.75x", 1.0f to "1x", 1.25f to "1.25x", 1.5f to "1.5x", 2.0f to "2x").forEach { (spd, label) ->
            FutureTagChip(
                label = label,
                selected = kotlin.math.abs(playbackSpeed - spd) < 0.05f,
                onClick = {
                    playbackSpeed = spd
                    exoPlayer.setPlaybackSpeed(spd)
                }
            )
        }
    }

    if (isFullScreen) {
        FullscreenExoVideoDialog(
            exoPlayer = exoPlayer,
            isPortraitVideo = isPortraitVideo,
            onDismiss = {
                playbackSpeed = exoPlayer.playbackParameters.speed
                isFullScreen = false
            }
        )
    }
}

@Composable
private fun QuickLearningChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.futureColors
    NeonBorderCard(
        modifier = modifier.heightIn(min = 66.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        onClick = onClick
    ) {
        Icon(icon, contentDescription = label, tint = c.textPrimary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = c.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatDurationHms(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val h = safe / 3600L
    val m = (safe % 3600L) / 60L
    val s = safe % 60L
    return if (h > 0L) "%dh %02dm %02ds".format(h, m, s) else "%02dm %02ds".format(m, s)
}

