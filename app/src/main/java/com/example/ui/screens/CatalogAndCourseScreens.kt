package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.FutureCoverImage
import com.example.core.UiState
import com.example.core.formatBrlFromCents
import com.example.core.formatTimestampPtBr
import com.example.core.safeEnumValueOf
import com.example.data.repository.parseSyllabusEntry
import com.example.domain.model.BillingMode
import com.example.domain.model.Course
import com.example.domain.model.CourseCategory
import com.example.domain.model.CourseReview
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Enrollment
import com.example.domain.model.Subscription
import com.example.domain.model.SubscriptionStatus
import com.example.ui.theme.AnimatedEntrance
import com.example.ui.theme.Future3DCourseCard
import com.example.ui.theme.FutureOutlinedButton
import com.example.ui.theme.FuturePrimaryButton
import com.example.ui.theme.FutureShimmerCard
import com.example.ui.theme.FutureTagChip
import com.example.ui.theme.NeonBorderCard
import com.example.ui.theme.futureColors
import java.util.Locale

@Composable
fun CatalogScreen(
    coursesState: UiState<List<Course>>,
    searchQuery: String,
    selectedCategory: String?,
    selectedSubcategory: String?,
    favoriteCourseIds: Set<String> = emptySet(),
    onlyFavorites: Boolean = false,
    onToggleOnlyFavorites: (Boolean) -> Unit = {},
    onToggleFavorite: (String) -> Unit = {},
    onSearchChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit,
    onSelectSubcategory: (String?) -> Unit,
    onOpenCourse: (String) -> Unit
) {
    val c = MaterialTheme.futureColors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        AnimatedEntrance {
            Text(
                text = "Catálogo",
                style = MaterialTheme.typography.headlineMedium,
                color = c.textPrimary,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Buscar por curso ou tema", color = c.textSecondary) },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = c.textPrimary) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = futureTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("catalog_search_input")
        )

        Spacer(Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FutureTagChip(
                    label = "Todos",
                    selected = selectedCategory == null && !onlyFavorites,
                    onClick = {
                        onToggleOnlyFavorites(false)
                        onSelectCategory(null)
                    }
                )
            }
            item {
                FutureTagChip(
                    label = "Favoritos (${favoriteCourseIds.size})",
                    selected = onlyFavorites,
                    accentColor = c.warning,
                    onClick = { onToggleOnlyFavorites(!onlyFavorites) }
                )
            }
            items(CourseCategory.entries) { cat ->
                FutureTagChip(
                    label = cat.label,
                    selected = selectedCategory == cat.name,
                    onClick = { onSelectCategory(cat.name) }
                )
            }
        }

        val activeCategoryEnum = CourseCategory.entries.firstOrNull { it.name == selectedCategory }
        if (activeCategoryEnum != null) {
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FutureTagChip(
                        label = "Todas subáreas",
                        selected = selectedSubcategory == null,
                        onClick = { onSelectSubcategory(null) }
                    )
                }
                items(activeCategoryEnum.subcategories) { sub ->
                    FutureTagChip(
                        label = sub,
                        selected = selectedSubcategory == sub,
                        onClick = { onSelectSubcategory(sub) }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        when (coursesState) {
            is UiState.Loading -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FutureShimmerCard(height = 106.dp)
                    FutureShimmerCard(height = 106.dp)
                    FutureShimmerCard(height = 106.dp)
                }
            }
            is UiState.Error -> {
                NeonBorderCard {
                    Text(coursesState.message, color = c.textSecondary)
                }
            }
            is UiState.Success -> {
                val filtered = coursesState.data.filter { course ->
                    (!onlyFavorites || course.id in favoriteCourseIds) &&
                        (selectedCategory == null || course.category == selectedCategory) &&
                        (selectedSubcategory == null || course.subcategory.equals(selectedSubcategory, ignoreCase = true) || course.title.contains(selectedSubcategory, ignoreCase = true)) &&
                        (searchQuery.isBlank() || course.title.contains(searchQuery, ignoreCase = true) || course.description.contains(searchQuery, ignoreCase = true) || course.subcategory.contains(searchQuery, ignoreCase = true))
                }

                if (filtered.isEmpty()) {
                    NeonBorderCard {
                        Text(
                            text = if (coursesState.data.isEmpty()) {
                                "Nenhum curso publicado."
                            } else if (onlyFavorites) {
                                "Você ainda não favoritou nenhum curso."
                            } else {
                                "Nenhum curso encontrado."
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary
                        )
                    }
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val columns = when {
                            maxWidth >= 820.dp -> 3
                            maxWidth >= 520.dp -> 2
                            else -> 1
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 18.dp)
                        ) {
                            items(filtered, key = { it.id }) { course ->
                                CatalogCourseCard(
                                    course = course,
                                    isFavorite = course.id in favoriteCourseIds,
                                    onToggleFavorite = { onToggleFavorite(course.id) },
                                    onClick = { onOpenCourse(course.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CourseDetailScreen(
    course: Course?,
    enrollment: Enrollment?,
    subscription: Subscription?,
    inCart: Boolean,
    isFavorite: Boolean = false,
    billingMode: BillingMode = BillingMode.ASAAS_DIRECT,
    reviews: List<CourseReview> = emptyList(),
    onOpenReviewsLoad: (String) -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    onSubmitReview: (Long, String) -> Unit = { _, _ -> },
    onPlayBillingBuy: (Course) -> Unit = {},
    onBack: () -> Unit,
    onAddToCart: (Course) -> Unit,
    onBuyNow: (Course) -> Unit,
    onEnrollViaSubscription: (Course) -> Unit,
    onOpenLesson: (String, String) -> Unit
) {
    val c = MaterialTheme.futureColors

    if (course == null) {
        Box(Modifier.fillMaxSize().background(Color.Transparent), contentAlignment = Alignment.Center) {
            Text("Curso não encontrado.", color = c.textSecondary)
        }
        return
    }

    LaunchedEffect(course.id) {
        onOpenReviewsLoad(course.id)
    }

    val isEnrolled = enrollment != null && enrollment.status == "ACTIVE"
    val hasActiveSub = subscription?.status == SubscriptionStatus.ACTIVE.name && course.includedInSubscription
    val difficultyLabel = safeEnumValueOf(course.difficulty, DifficultyLevel.INICIANTE).label
    val categoryLabel = safeEnumValueOf(course.category, CourseCategory.INFORMATICA).label
    val syllabusItems = course.syllabus.mapIndexed { i, s -> parseSyllabusEntry(s, i) }
    val avgRating = if (reviews.isNotEmpty()) reviews.map { it.rating }.average() else course.ratingAverage
    val totalRatings = if (reviews.isNotEmpty()) reviews.size else course.ratingCount.toInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
    ) {
        // Immersive Hero Cover Header (keeps dark overlay gradient + white text over image)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
        ) {
            FutureCoverImage(
                imageUrl = course.coverImageUrl,
                fallbackKey = course.coverKey,
                contentDescription = course.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.36f),
                                Color.Black.copy(alpha = 0.56f),
                                Color.Black.copy(alpha = 0.88f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar", tint = Color.White)
                    }
                }
                Spacer(Modifier.width(8.dp))
                FutureTagChip(
                    label = "$categoryLabel • ${course.subcategory}",
                    selected = true,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remover dos favoritos" else "Favoritar curso",
                            tint = if (isFavorite) c.warning else Color.White
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = course.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            @OptIn(ExperimentalLayoutApi::class)
            Column(
                modifier = Modifier
                    .widthIn(max = 780.dp)
                    .fillMaxWidth()
                    .padding(14.dp)
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InfoPill(Icons.Outlined.AccessTime, course.formatWorkloadShort())
                    InfoPill(Icons.Outlined.Person, course.instructorName)
                    InfoPill(Icons.Outlined.Verified, difficultyLabel)
                    if (totalRatings > 0) {
                        InfoPill(
                            Icons.Filled.Star,
                            "${String.format(Locale.US, "%.1f", avgRating)} ($totalRatings)"
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                AnimatedEntrance(delayMillis = 60) {
                    NeonBorderCard(brightBorder = true, cornerRadius = 18.dp) {
                        if (isEnrolled) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = c.success)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Você já está matriculado (${enrollment!!.progressPercent}%)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = c.success,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            val targetLesson = enrollment.lastLessonId ?: syllabusItems.firstOrNull()?.lessonId ?: "lesson_1"
                            FuturePrimaryButton(
                                text = if (enrollment.progressPercent > 0) "Continuar de onde parou" else "Iniciar Curso",
                                onClick = { onOpenLesson(course.id, targetLesson) },
                                modifier = Modifier.testTag("course_continue_button")
                            )
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = formatBrlFromCents(course.effectivePriceCents),
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = c.textPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (course.promoPriceCents != null && course.promoPriceCents < course.priceCents) {
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = formatBrlFromCents(course.priceCents),
                                                color = c.textSecondary,
                                                textDecoration = TextDecoration.LineThrough
                                            )
                                        }
                                    }
                                }
                                if (course.includedInSubscription) {
                                    Spacer(Modifier.width(8.dp))
                                    FutureTagChip(label = "Na Assinatura", selected = true)
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            if (hasActiveSub) {
                                FuturePrimaryButton(
                                    text = "Liberar pela Assinatura",
                                    onClick = { onEnrollViaSubscription(course) },
                                    modifier = Modifier.testTag("course_sub_enroll_button")
                                )
                                Spacer(Modifier.height(8.dp))
                            }

                            when (billingMode) {
                                BillingMode.CONSUMPTION_ONLY -> {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = c.surfaceElevated,
                                        border = BorderStroke(1.dp, c.borderSubtle),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Modo Assinante Externo: matrículas e aquisições deste curso são gerenciadas pela sua conta institucional ou equipe FUTURE.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = c.textSecondary,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }
                                BillingMode.PLAY_BILLING -> {
                                    val playConfigured = !course.playProductId.isNullOrBlank()
                                    FuturePrimaryButton(
                                        text = if (playConfigured) "Comprar pelo Google Play" else "Produto Google Play em configuração",
                                        enabled = playConfigured,
                                        onClick = { onPlayBillingBuy(course) },
                                        modifier = Modifier.testTag("course_play_billing_buy_button")
                                    )
                                }
                                BillingMode.ASAAS_DIRECT -> {
                                    FuturePrimaryButton(
                                        text = "Comprar Agora",
                                        onClick = { onBuyNow(course) },
                                        modifier = Modifier.testTag("course_buy_now_button")
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    FutureOutlinedButton(
                                        text = if (inCart) "Já está no Carrinho" else "Adicionar ao Carrinho",
                                        enabled = !inCart,
                                        onClick = { onAddToCart(course) },
                                        modifier = Modifier.fillMaxWidth().testTag("course_add_cart_button")
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                AnimatedEntrance(delayMillis = 120) {
                    NeonBorderCard {
                        Text("Sobre o curso", style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(course.description, style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        Spacer(Modifier.height(10.dp))
                        Text("Público indicado: ${course.targetAudience}", style = MaterialTheme.typography.bodyMedium, color = c.textPrimary)
                        Text("Pré-requisitos: ${course.prerequisites}", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                        Text("Critério para certificado: 100% das aulas + ${course.formatWorkloadFull()} de estudo + nota mínima ${course.minPassingScore}%", style = MaterialTheme.typography.bodyMedium, color = c.accentGlow)

                        if (course.objectives.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text("O que você vai dominar", style = MaterialTheme.typography.titleMedium, color = c.textPrimary, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            course.objectives.forEach { obj ->
                                Text("• $obj", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                AnimatedEntrance(delayMillis = 160) {
                    NeonBorderCard {
                        Text(
                            text = "Conteúdo Programático (${course.moduleCount} módulos • ${course.lessonCount} aulas)",
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        if (syllabusItems.isEmpty()) {
                            Text(
                                text = "Conteúdo programático em preparação. As aulas serão publicadas em breve.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = c.textSecondary
                            )
                        }
                        syllabusItems.forEach { item ->
                            val canOpen = isEnrolled || item.preview
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(if (canOpen) c.primaryCtaBg else c.surfaceHighlight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (canOpen) Icons.Outlined.PlayArrow else Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = if (canOpen) c.textOnPrimaryCta else c.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.moduleTitle, style = MaterialTheme.typography.labelSmall, color = c.textSecondary)
                                    Text(item.title, style = MaterialTheme.typography.bodyMedium, color = c.textPrimary, fontWeight = FontWeight.Medium)
                                    Text(
                                        "${item.contentType.label} • ${item.durationMinutes} min${if (item.preview) " • Aula Gratuita" else ""}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = c.accentGlow
                                    )
                                }
                                if (canOpen) {
                                    FutureTagChip(
                                        label = if (isEnrolled) "Abrir" else "Prévia",
                                        selected = isEnrolled,
                                        onClick = { onOpenLesson(course.id, item.lessonId) }
                                    )
                                }
                            }
                            HorizontalDivider(color = c.divider)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                AnimatedEntrance(delayMillis = 190) {
                    var myRating by remember(course.id) { mutableLongStateOf(5L) }
                    var myComment by remember(course.id) { mutableStateOf("") }
                    NeonBorderCard {
                        Text(
                            text = if (totalRatings > 0) {
                                "Avaliações dos Alunos (${String.format(Locale.US, "%.1f", avgRating)} ★ • $totalRatings)"
                            } else {
                                "Avaliações dos Alunos"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        if (isEnrolled || hasActiveSub) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Sua nota:", style = MaterialTheme.typography.labelMedium, color = c.textSecondary)
                                (1L..5L).forEach { star ->
                                    IconButton(
                                        onClick = { myRating = star },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (star <= myRating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                            contentDescription = "$star estrelas",
                                            tint = if (star <= myRating) c.warning else c.textMuted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = myComment,
                                onValueChange = { myComment = it },
                                label = { Text("Conte o que achou do curso") },
                                minLines = 2,
                                colors = futureTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            FutureOutlinedButton(
                                text = "Publicar Avaliação",
                                onClick = {
                                    onSubmitReview(myRating, myComment.trim())
                                    myComment = ""
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                        }

                        if (reviews.isEmpty()) {
                            Text("Ainda não há avaliações neste curso.", style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                        } else {
                            reviews.forEach { rev ->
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
                                            Text(rev.authorName.ifBlank { "Aluno" }, style = MaterialTheme.typography.labelLarge, color = c.textPrimary)
                                            Text("${"★".repeat(rev.rating.toInt().coerceIn(1, 5))} • ${formatTimestampPtBr(rev.createdAt)}", style = MaterialTheme.typography.labelSmall, color = c.warning)
                                        }
                                        if (rev.comment.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = c.textSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))
            }
        }
    }
}

@Composable
private fun CatalogCourseCard(
    course: Course,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    val c = MaterialTheme.futureColors
    val categoryLabel = safeEnumValueOf(course.category, CourseCategory.INFORMATICA).label
    val difficultyLabel = safeEnumValueOf(course.difficulty, DifficultyLevel.INICIANTE).label
    val hasPromo = course.promoPriceCents != null && course.promoPriceCents < course.priceCents

    Future3DCourseCard(
        featured = course.featured,
        cornerRadius = 14.dp,
        onClick = onClick,
        contentPadding = PaddingValues(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                FutureCoverImage(
                    imageUrl = course.coverImageUrl,
                    fallbackKey = course.coverKey,
                    contentDescription = course.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (hasPromo) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(c.success)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "OFERTA",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$categoryLabel • ${course.subcategory}",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.accentGlow,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = c.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${course.formatWorkloadShort()} • $difficultyLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = c.textSecondary,
                    maxLines = 1
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatBrlFromCents(course.effectivePriceCents),
                            style = MaterialTheme.typography.titleMedium,
                            color = c.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        if (hasPromo) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = formatBrlFromCents(course.priceCents),
                                style = MaterialTheme.typography.labelSmall,
                                color = c.textSecondary,
                                textDecoration = TextDecoration.LineThrough
                            )
                        }
                    }
                    if (course.includedInSubscription) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = c.surfaceElevated,
                            border = BorderStroke(1.dp, c.borderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.AddShoppingCart, contentDescription = null, tint = c.accentGlow, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("VIP", style = MaterialTheme.typography.labelSmall, color = c.textPrimary)
                            }
                        }
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remover favorito" else "Favoritar",
                            tint = if (isFavorite) c.warning else c.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoPill(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    val c = MaterialTheme.futureColors
    Surface(
        shape = RoundedCornerShape(50),
        color = c.surfaceElevated,
        border = BorderStroke(1.dp, c.borderSubtle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = c.accentGlow, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = c.textPrimary)
        }
    }
}

