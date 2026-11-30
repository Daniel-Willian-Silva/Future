package com.example.ui.theme

import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.dp

private val FutureDarkColorScheme = darkColorScheme(
    primary = DarkFutureColors.primaryCtaBg,
    onPrimary = DarkFutureColors.textOnPrimaryCta,
    primaryContainer = DarkFutureColors.surfaceElevated,
    onPrimaryContainer = DarkFutureColors.textPrimary,
    secondary = SoftWhite,
    onSecondary = PureBlack,
    secondaryContainer = DarkFutureColors.surfaceElevated,
    onSecondaryContainer = SoftWhite,
    tertiary = DarkFutureColors.accentGlow,
    onTertiary = PureBlack,
    background = DarkFutureColors.background,
    onBackground = DarkFutureColors.textPrimary,
    surface = DarkFutureColors.surfaceDark,
    onSurface = DarkFutureColors.textPrimary,
    surfaceVariant = DarkFutureColors.surfaceElevated,
    onSurfaceVariant = DarkFutureColors.textSecondary,
    outline = DarkFutureColors.borderSubtle,
    outlineVariant = DarkFutureColors.divider,
    error = DarkFutureColors.error,
    onError = PureBlack
)

private val FutureLightColorScheme = lightColorScheme(
    primary = LightFutureColors.primaryCtaBg,
    onPrimary = LightFutureColors.textOnPrimaryCta,
    primaryContainer = LightFutureColors.surfaceElevated,
    onPrimaryContainer = LightFutureColors.textPrimary,
    secondary = ColorTokens.SlateSecondary,
    onSecondary = LuminousWhite,
    secondaryContainer = LightFutureColors.surfaceHighlight,
    onSecondaryContainer = LightFutureColors.textPrimary,
    tertiary = LightFutureColors.accentGlow,
    onTertiary = LuminousWhite,
    background = LightFutureColors.background,
    onBackground = LightFutureColors.textPrimary,
    surface = LightFutureColors.surfaceDark,
    onSurface = LightFutureColors.textPrimary,
    surfaceVariant = LightFutureColors.surfaceElevated,
    onSurfaceVariant = LightFutureColors.textSecondary,
    outline = LightFutureColors.borderSubtle,
    outlineVariant = LightFutureColors.divider,
    error = LightFutureColors.error,
    onError = LuminousWhite
)

private object ColorTokens {
    val SlateSecondary = androidx.compose.ui.graphics.Color(0xFF1F2937)
}

private val FutureShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

val FutureChamferShape = CutCornerShape(topEnd = 14.dp, bottomStart = 14.dp)

val MaterialTheme.futureColors: FutureColors
    @Composable
    @ReadOnlyComposable
    get() = LocalFutureColors.current

@Composable
fun FutureTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkFutureColors else LightFutureColors
    val colorScheme = if (darkTheme) FutureDarkColorScheme else FutureLightColorScheme

    CompositionLocalProvider(LocalFutureColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FutureTypography,
            shapes = FutureShapes,
            content = content
        )
    }
}
