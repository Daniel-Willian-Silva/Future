package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Surface
import com.example.core.FutureCoverImage
import com.example.core.UiState
import com.example.core.formatBrlFromCents
import com.example.domain.model.Course
import com.example.domain.model.CourseCategory
import com.example.domain.model.FeedComment
import com.example.domain.model.FeedPost
import com.example.ui.theme.AnimatedEntrance
import com.example.ui.theme.Future3DCourseCard
import com.example.ui.theme.FutureBrandFLogo
import com.example.ui.theme.FutureChamferShape
import com.example.ui.theme.FutureShimmerCard
import com.example.ui.theme.FutureTagChip
import com.example.ui.theme.NeonBorderCard
import com.example.ui.theme.futureColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    studentName: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    feedPostsState: UiState<List<FeedPost>>,
    coursesState: UiState<List<Course>>,
    likedPostIds: Set<String>,
    activeComments: List<FeedComment>,
    onExploreCourses: () -> Unit,
    onSelectCategory: (CourseCategory) -> Unit,
    onOpenCourse: (String) -> Unit,
    onToggleLike: (FeedPost) -> Unit,
    onOpenComments: (FeedPost?) -> Unit,
    onSendComment: (FeedPost, String) -> Unit
) {
    val c = MaterialTheme.futureColors
    var commentingPost by remember { mutableStateOf<FeedPost?>(null) }
    var commentDraft by remember { mutableStateOf("") }

    val allCourses = (coursesState as? UiState.Success)?.data.orEmpty()
    val maxContentWidth = 840.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Editorial Masthead, Search & Category Pills
            item {
                AnimatedEntrance(
                    delayMillis = 20,
                    modifier = Modifier.widthIn(max = maxContentWidth).fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        NeonBorderCard(
                            brightBorder = true,
                            cornerRadius = 16.dp,
                            contentPadding = PaddingValues(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = c.primaryCtaBg
                                        ) {
                                            Text(
                                                text = "VISION FUTURE",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = c.textOnPrimaryCta,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        if (studentName.isNotBlank()) {
                                            Text(
                                                text = "Olá, ${studentName.substringBefore(" ")}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = c.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "VOCÊ PRECISA EVOLUIR",
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = c.textPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "O futuro começa aqui — escolha sua próxima formação profissional.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = c.textSecondary
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                FutureBrandFLogo(
                                    size = 52.dp,
                                    framed = true
                                )
                            }
                        }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = { Text("Buscar cursos...", color = c.textSecondary) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "Buscar cursos",
                                    tint = c.textPrimary
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = futureTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_search_input")
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(CourseCategory.entries) { cat ->
                                FutureTagChip(
                                    label = cat.label,
                                    onClick = { onSelectCategory(cat) }
                                )
                            }
                        }
                    }
                }
            }

        // Courses Highlight Carousel (Destaques, Populares & Ofertas)
        if (coursesState is UiState.Success) {
            val filtered = if (searchQuery.isBlank()) allCourses
            else allCourses.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                    it.subcategory.contains(searchQuery, ignoreCase = true) ||
                    it.category.contains(searchQuery, ignoreCase = true)
            }

            if (filtered.isNotEmpty()) {
                item {
                    AnimatedEntrance(
                        delayMillis = 140,
                        modifier = Modifier.widthIn(max = maxContentWidth).fillMaxWidth()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeaderRow(
                                title = if (searchQuery.isBlank()) "Destaques & Promoções" else "Resultados da busca",
                                actionLabel = "Ver catálogo",
                                onAction = onExploreCourses
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(filtered, key = { it.id }) { course ->
                                    CompactCourseShowcaseCard(
                                        course = course,
                                        onClick = { onOpenCourse(course.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    NeonBorderCard(modifier = Modifier.widthIn(max = maxContentWidth).fillMaxWidth()) {
                        Text(
                            text = if (allCourses.isEmpty()) "Nenhum curso publicado." else "Nenhum curso encontrado.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary
                        )
                    }
                }
            }
        }

        // Editorial Feed Cards (only shown when loading, error, or non-empty)
        val hasFeedContent = feedPostsState !is UiState.Success || feedPostsState.data.isNotEmpty()
        if (hasFeedContent) {
            item {
                Box(modifier = Modifier.widthIn(max = maxContentWidth).fillMaxWidth()) {
                    Text(
                        text = "Novidades",
                        style = MaterialTheme.typography.titleMedium,
                        color = c.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        when (feedPostsState) {
            is UiState.Loading -> {
                item {
                    Column(
                        modifier = Modifier.widthIn(max = maxContentWidth).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FutureShimmerCard(height = 136.dp)
                        FutureShimmerCard(height = 136.dp)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    NeonBorderCard(modifier = Modifier.widthIn(max = maxContentWidth).fillMaxWidth()) {
                        Text(feedPostsState.message, color = c.textSecondary)
                    }
                }
            }
            is UiState.Success -> {
                if (feedPostsState.data.isNotEmpty()) {
                    items(feedPostsState.data, key = { it.id }) { post ->
                        val isLiked = likedPostIds.contains(post.id)
                        Box(modifier = Modifier.widthIn(max = maxContentWidth).fillMaxWidth()) {
                            EditorialFeedCard(
                                post = post,
                                isLiked = isLiked,
                                onCardClick = {
                                    post.courseId?.let { onOpenCourse(it) } ?: onExploreCourses()
                                },
                                onLikeClick = { onToggleLike(post) },
                                onCommentClick = {
                                    commentingPost = post
                                    onOpenComments(post)
                                }
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(10.dp)) }
        }
    }

    if (commentingPost != null) {
        val currentPost = commentingPost!!
        ModalBottomSheet(
            onDismissRequest = {
                commentingPost = null
                onOpenComments(null)
            },
            containerColor = c.surfaceElevated,
            contentColor = c.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Comentários — ${currentPost.title}",
                    style = MaterialTheme.typography.titleMedium,
                    color = c.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (activeComments.isEmpty()) {
                        Text(
                            text = "Seja o primeiro a comentar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = c.textSecondary
                        )
                    } else {
                        activeComments.forEach { comment ->
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Text(
                                    text = comment.authorName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = c.textPrimary
                                )
                                Text(
                                    text = comment.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = c.textSecondary
                                )
                            }
                            HorizontalDivider(color = c.divider)
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = commentDraft,
                        onValueChange = { commentDraft = it },
                        placeholder = { Text("Escreva um comentário...") },
                        colors = futureTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (commentDraft.isNotBlank()) {
                                onSendComment(currentPost, commentDraft)
                                commentDraft = ""
                            }
                        }
                    ) {
                        Icon(Icons.Outlined.Send, contentDescription = "Enviar comentário", tint = c.textPrimary)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun EditorialFeedCard(
    post: FeedPost,
    isLiked: Boolean,
    onCardClick: () -> Unit,
    onLikeClick: () -> Unit,
    onCommentClick: () -> Unit
) {
    val c = MaterialTheme.futureColors
    val heartScale by animateFloatAsState(
        targetValue = if (isLiked) 1.24f else 1.0f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium),
        label = "heart_pop"
    )

    NeonBorderCard(
        brightBorder = false,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(0.dp),
        onClick = onCardClick,
        modifier = Modifier.testTag("feed_card_${post.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
        ) {
            FutureCoverImage(
                imageUrl = post.imageUrl,
                fallbackKey = post.imageKey,
                contentDescription = post.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.45f),
                                Color.Black.copy(alpha = 0.92f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = post.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = post.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = c.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = c.divider)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onLikeClick)
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Curtir",
                        tint = if (isLiked) c.accentGlow else c.textPrimary,
                        modifier = Modifier
                            .size(17.dp)
                            .graphicsLayer {
                                scaleX = heartScale
                                scaleY = heartScale
                            }
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Curtir (${post.likesCount})",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textPrimary,
                        fontWeight = if (isLiked) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                VerticalDivider(
                    modifier = Modifier.height(18.dp),
                    color = c.divider
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onCommentClick)
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ChatBubbleOutline,
                        contentDescription = "Comentar",
                        tint = c.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "Comentar (${post.commentsCount})",
                        style = MaterialTheme.typography.labelMedium,
                        color = c.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactCourseShowcaseCard(
    course: Course,
    onClick: () -> Unit
) {
    val c = MaterialTheme.futureColors
    val hasPromo = course.promoPriceCents != null && course.promoPriceCents < course.priceCents
    val discountPct = if (hasPromo && course.priceCents > 0) {
        (((course.priceCents - (course.promoPriceCents ?: course.priceCents)) * 100) / course.priceCents).toInt()
    } else 0

    Future3DCourseCard(
        modifier = Modifier.width(178.dp),
        featured = course.featured,
        cornerRadius = 14.dp,
        contentPadding = PaddingValues(0.dp),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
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
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (hasPromo && discountPct > 0) {
                    Box(
                        modifier = Modifier
                            .clip(FutureChamferShape)
                            .background(c.success)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "-$discountPct% OFF",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                } else if (course.featured) {
                    Box(
                        modifier = Modifier
                            .clip(FutureChamferShape)
                            .background(Color.White)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "DESTAQUE",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                }
            }
            Text(
                text = course.formatWorkloadShort(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
            )
        }

        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = course.subcategory,
                style = MaterialTheme.typography.labelSmall,
                color = c.accentGlow,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = course.title,
                style = MaterialTheme.typography.labelLarge,
                color = c.textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatBrlFromCents(course.effectivePriceCents),
                    style = MaterialTheme.typography.titleSmall,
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
        }
    }
}

@Composable
private fun SectionHeaderRow(title: String, actionLabel: String, onAction: () -> Unit) {
    val c = MaterialTheme.futureColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = c.textPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "$actionLabel →",
            style = MaterialTheme.typography.labelMedium,
            color = c.accentGlow,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onAction)
                .padding(horizontal = 8.dp, vertical = 10.dp)
        )
    }
}
