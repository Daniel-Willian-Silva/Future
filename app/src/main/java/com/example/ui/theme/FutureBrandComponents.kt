package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay

/**
 * Emblema oficial FUTURE com a letra "F" estilizada da marca.
 */
@Composable
fun FutureBrandFLogo(
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    tint: Color = MaterialTheme.futureColors.textPrimary,
    framed: Boolean = false
) {
    val c = MaterialTheme.futureColors
    if (framed) {
        val frameShape = CutCornerShape(topStart = 10.dp, bottomEnd = 10.dp, topEnd = 4.dp, bottomStart = 4.dp)
        Box(
            modifier = modifier
                .size(size)
                .clip(frameShape)
                .background(if (c.isDark) PureBlack else c.primaryCtaBg)
                .border(1.2.dp, if (c.isDark) LuminousWhite.copy(alpha = 0.72f) else c.primaryCtaBg, frameShape)
                .padding((size.value * 0.22f).dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_future_logo_f),
                contentDescription = "Logo FUTURE",
                colorFilter = ColorFilter.tint(Color.White),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth()
            )
        }
    } else {
        Image(
            painter = painterResource(id = R.drawable.ic_future_logo_f),
            contentDescription = "Logo FUTURE",
            colorFilter = ColorFilter.tint(tint),
            contentScale = ContentScale.Fit,
            modifier = modifier.size(size)
        )
    }
}

@Composable
fun FutureLogoWordmark(
    modifier: Modifier = Modifier,
    titleSize: TextUnit = 24.sp,
    subtitleSize: TextUnit = 8.sp,
    centered: Boolean = false,
    showEmblem: Boolean = true,
    showSubtitle: Boolean = true
) {
    val c = MaterialTheme.futureColors
    val emblemSize = when {
        titleSize.value >= 34f -> 68.dp
        titleSize.value >= 24f -> 38.dp
        else -> 28.dp
    }

    if (centered) {
        Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (showEmblem) {
                FutureBrandFLogo(
                    size = emblemSize,
                    framed = titleSize.value >= 24f
                )
                Spacer(Modifier.height(if (titleSize.value >= 34f) 14.dp else 8.dp))
            }
            Text(
                text = "FUTURE",
                fontFamily = ChakraPetchFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = titleSize,
                letterSpacing = if (titleSize.value >= 30f) 5.sp else 3.2.sp,
                color = c.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showSubtitle) {
                Text(
                    text = "VISION FUTURE OF TECHNOLOGY",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = subtitleSize,
                    letterSpacing = 2.0.sp,
                    color = c.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (showEmblem) {
                FutureBrandFLogo(
                    size = emblemSize,
                    framed = true
                )
                Spacer(Modifier.width(8.dp))
            }
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = "FUTURE",
                    fontFamily = ChakraPetchFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = titleSize,
                    letterSpacing = 2.4.sp,
                    color = c.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showSubtitle) {
                    Text(
                        text = "VISION FUTURE OF TECHNOLOGY",
                        fontFamily = ChakraPetchFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = subtitleSize,
                        letterSpacing = 1.2.sp,
                        color = c.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Fundo com feixe luminoso diagonal e linhas arquitetônicas inspiradas nas artes FUTURE.
 */
@Composable
fun PlanetaryArcBackdrop(
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.futureColors
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // 1. Rich multi-stop atmospheric base gradient (Obsidian Cosmos in Dark / Porcelain Ice in Light)
        drawRect(
            brush = Brush.linearGradient(
                colors = if (c.isDark) {
                    listOf(
                        Color(0xFF020409),
                        Color(0xFF071122),
                        Color(0xFF060B16),
                        Color(0xFF020307)
                    )
                } else {
                    listOf(
                        Color(0xFFF8FBFF),
                        Color(0xFFE4EEFC),
                        Color(0xFFEDF3FC),
                        Color(0xFFF6F9FF)
                    )
                },
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        // 2. Volumetric liquid refraction aurora pools (give Liquid Glass cards depth to frost over)
        val topOrbRadius = (w * 0.95f).coerceAtLeast(1f)
        val topOrbCenter = Offset(w * 0.86f, h * 0.11f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (c.isDark) {
                    listOf(
                        AccentCyan.copy(alpha = 0.24f),
                        AccentBlue.copy(alpha = 0.14f),
                        Color.Transparent
                    )
                } else {
                    listOf(
                        AccentCyan.copy(alpha = 0.30f),
                        AccentBlue.copy(alpha = 0.16f),
                        Color.Transparent
                    )
                },
                center = topOrbCenter,
                radius = topOrbRadius
            ),
            radius = topOrbRadius,
            center = topOrbCenter
        )

        val midOrbRadius = (w * 0.88f).coerceAtLeast(1f)
        val midOrbCenter = Offset(w * 0.10f, h * 0.48f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (c.isDark) {
                    listOf(
                        AccentBlue.copy(alpha = 0.20f),
                        AccentViolet.copy(alpha = 0.12f),
                        Color.Transparent
                    )
                } else {
                    listOf(
                        AccentBlue.copy(alpha = 0.22f),
                        AccentViolet.copy(alpha = 0.14f),
                        Color.Transparent
                    )
                },
                center = midOrbCenter,
                radius = midOrbRadius
            ),
            radius = midOrbRadius,
            center = midOrbCenter
        )

        val lowOrbRadius = (w * 0.80f).coerceAtLeast(1f)
        val lowOrbCenter = Offset(w * 0.82f, h * 0.86f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = if (c.isDark) {
                    listOf(
                        AccentCyan.copy(alpha = 0.16f),
                        AccentEmerald.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                } else {
                    listOf(
                        AccentCyan.copy(alpha = 0.22f),
                        AccentEmerald.copy(alpha = 0.10f),
                        Color.Transparent
                    )
                },
                center = lowOrbCenter,
                radius = lowOrbRadius
            ),
            radius = lowOrbRadius,
            center = lowOrbCenter
        )

        // 3. Sweeping FUTURE planetary horizon arc & outer atmospheric corona
        val arcPath = Path().apply {
            moveTo(-w * 0.18f, h * 0.31f)
            cubicTo(
                w * 0.22f, h * 0.12f,
                w * 0.68f, h * 0.14f,
                w * 1.16f, h * 0.40f
            )
        }
        drawPath(
            path = arcPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    (if (c.isDark) AccentCyan else AccentBlue).copy(alpha = if (c.isDark) 0.18f else 0.16f),
                    (if (c.isDark) LuminousWhite else Color.White).copy(alpha = if (c.isDark) 0.22f else 0.45f),
                    Color.Transparent
                )
            ),
            style = Stroke(width = 24f, cap = StrokeCap.Round)
        )
        drawPath(
            path = arcPath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    (if (c.isDark) LuminousWhite else AccentBlue).copy(alpha = if (c.isDark) 0.42f else 0.34f),
                    (if (c.isDark) AccentCyan else Color.White).copy(alpha = if (c.isDark) 0.55f else 0.72f),
                    Color.Transparent
                )
            ),
            style = Stroke(width = 2.4f, cap = StrokeCap.Round)
        )

        val secondaryOrbit = Path().apply {
            moveTo(-w * 0.10f, h * 0.74f)
            cubicTo(
                w * 0.26f, h * 0.58f,
                w * 0.76f, h * 0.62f,
                w * 1.12f, h * 0.82f
            )
        }
        drawPath(
            path = secondaryOrbit,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    (if (c.isDark) AccentBlue else AccentViolet).copy(alpha = if (c.isDark) 0.20f else 0.16f),
                    Color.Transparent
                )
            ),
            style = Stroke(width = 1.6f, cap = StrokeCap.Round)
        )

        // 4. Precision architectural light beams
        val beamColor = if (c.isDark) LuminousWhite else AccentBlue
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    beamColor.copy(alpha = if (c.isDark) 0.10f else 0.12f),
                    Color.Transparent
                ),
                start = Offset(w * 0.08f, 0f),
                end = Offset(w * 0.96f, h * 0.48f)
            ),
            start = Offset(w * 0.08f, 0f),
            end = Offset(w * 0.96f, h * 0.48f),
            strokeWidth = 1.4f,
            cap = StrokeCap.Round
        )
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    beamColor.copy(alpha = if (c.isDark) 0.08f else 0.10f),
                    Color.Transparent
                ),
                start = Offset(w * 0.78f, 0f),
                end = Offset(0f, h * 0.42f)
            ),
            start = Offset(w * 0.78f, 0f),
            end = Offset(0f, h * 0.42f),
            strokeWidth = 1.1f,
            cap = StrokeCap.Round
        )

        // 5. Subtle starlight / pearlescent bokeh specks for glass texture contrast
        val specks = listOf(
            Triple(0.14f, 0.14f, 2.0f),
            Triple(0.32f, 0.09f, 1.5f),
            Triple(0.62f, 0.18f, 2.4f),
            Triple(0.88f, 0.24f, 1.8f),
            Triple(0.24f, 0.38f, 1.6f),
            Triple(0.76f, 0.46f, 2.2f),
            Triple(0.18f, 0.68f, 2.0f),
            Triple(0.54f, 0.78f, 1.5f),
            Triple(0.86f, 0.66f, 2.1f),
            Triple(0.42f, 0.90f, 1.8f)
        )
        specks.forEach { (fx, fy, r) ->
            drawCircle(
                color = (if (c.isDark) LuminousWhite else Color.White)
                    .copy(alpha = if (c.isDark) 0.28f else 0.65f),
                radius = r,
                center = Offset(w * fx, h * fy)
            )
        }
    }
}

@Composable
fun AnimatedEntrance(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }

    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "entrance_alpha"
    )
    val offsetY by animateFloatAsState(
        targetValue = if (visible) 0f else 24f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "entrance_y"
    )

    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
            translationY = offsetY
        }
    ) {
        content()
    }
}

@Composable
fun NeonBorderCard(
    modifier: Modifier = Modifier,
    brightBorder: Boolean = false,
    cornerRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val c = MaterialTheme.futureColors
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "card_press_scale"
    )

    val glassBrush = if (brightBorder) {
        Brush.verticalGradient(
            colors = listOf(c.glassElevatedTop, c.glassElevatedBottom)
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(c.glassTop, c.glassBottom)
        )
    }

    val specularSheenBrush = Brush.linearGradient(
        colors = listOf(
            c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.12f else 0.46f),
            Color.Transparent,
            (if (c.isDark) AccentCyan else Color.White).copy(alpha = if (c.isDark) 0.06f else 0.18f)
        )
    )

    val borderBrush = if (brightBorder) {
        Brush.linearGradient(
            colors = listOf(
                c.glassBorderHighlight,
                c.borderSubtle,
                c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.48f else 0.85f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.52f else 0.95f),
                c.borderSubtle,
                c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.22f else 0.60f)
            )
        )
    }

    val cardModifier = modifier
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clip(shape)
        .background(brush = glassBrush, shape = shape)
        .drawBehind {
            drawRect(brush = specularSheenBrush)
        }
        .let { m ->
            if (onClick != null) {
                m.clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(color = c.textPrimary),
                    onClick = onClick
                )
            } else m
        }

    Card(
        modifier = cardModifier,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            c.glassBorderHighlight.copy(alpha = if (brightBorder) 0.72f else 0.45f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Cartão Liquid Glass para cursos e destaques FUTURE.
 */
@Composable
fun Future3DCourseCard(
    modifier: Modifier = Modifier,
    featured: Boolean = false,
    cornerRadius: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(12.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val c = MaterialTheme.futureColors
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "course_card_scale"
    )

    val glassBrush = if (featured) {
        Brush.verticalGradient(listOf(c.glassElevatedTop, c.glassElevatedBottom))
    } else {
        Brush.verticalGradient(listOf(c.glassTop, c.glassBottom))
    }

    val specularSheenBrush = Brush.linearGradient(
        colors = listOf(
            c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.14f else 0.48f),
            Color.Transparent,
            (if (c.isDark) AccentCyan else Color.White).copy(alpha = if (c.isDark) 0.06f else 0.20f)
        )
    )

    val borderBrush = if (featured) {
        Brush.linearGradient(
            colors = listOf(
                c.glassBorderHighlight,
                c.borderSubtle,
                c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.48f else 0.85f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.48f else 0.92f),
                c.borderSubtle,
                c.glassBorderHighlight.copy(alpha = if (c.isDark) 0.22f else 0.58f)
            )
        )
    }

    Card(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(brush = glassBrush, shape = shape)
            .drawBehind {
                drawRect(brush = specularSheenBrush)
            }
            .let { m ->
                if (onClick != null) {
                    m.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(color = c.accentGlow),
                        onClick = onClick
                    )
                } else m
            },
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, borderBrush)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            c.glassBorderHighlight.copy(alpha = if (featured) 0.65f else 0.40f),
                            Color.Transparent
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun FuturePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    showArrow: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val c = MaterialTheme.futureColors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.98f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "btn_scale"
    )

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = c.primaryCtaBg,
            contentColor = c.textOnPrimaryCta,
            disabledContainerColor = c.textMuted.copy(alpha = 0.35f),
            disabledContentColor = c.textSecondary
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = c.textOnPrimaryCta,
                strokeWidth = 2.5.dp
            )
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (leadingIcon != null) {
                    leadingIcon()
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (showArrow) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun FutureOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val c = MaterialTheme.futureColors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "outlined_scale"
    )

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (enabled) c.borderBright.copy(alpha = 0.55f) else c.divider),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = c.surfaceGlass,
            contentColor = c.textPrimary,
            disabledContentColor = c.textMuted
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FutureTagChip(
    label: String,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    accentColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.futureColors
    val activeBg = accentColor ?: c.primaryCtaBg
    val activeFg = if (accentColor != null) Color.White else c.textOnPrimaryCta

    val bg by animateColorAsState(
        targetValue = if (selected) activeBg else c.surfaceGlass,
        animationSpec = tween(220),
        label = "chip_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) activeFg else c.textPrimary,
        animationSpec = tween(220),
        label = "chip_fg"
    )
    val borderColor = if (selected) activeBg else (accentColor?.copy(alpha = 0.55f) ?: c.borderSubtle)

    Box(
        modifier = modifier.let { base ->
            if (onClick != null) {
                base.minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onClick)
            } else {
                base
            }
        },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(bg)
                .border(1.dp, borderColor, RoundedCornerShape(50))
                .padding(horizontal = 13.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FutureShimmerCard(
    height: Dp = 140.dp,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.futureColors
    val infinite = rememberInfiniteTransition(label = "shimmer")
    val xShift by infinite.animateFloat(
        initialValue = -300f,
        targetValue = 900f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )
    val brush = Brush.linearGradient(
        colors = listOf(
            c.surfaceDark,
            c.surfaceHighlight.copy(alpha = 0.85f),
            c.surfaceDark
        ),
        start = Offset(xShift, 0f),
        end = Offset(xShift + 350f, 180f)
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(16.dp))
            .background(brush)
            .border(1.dp, c.borderSubtle, RoundedCornerShape(16.dp))
    )
}
