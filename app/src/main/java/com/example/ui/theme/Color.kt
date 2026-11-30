package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// =========================================================================
// FUTURE BRAND PALETTE — Obsidian Monochrome, Titanium Silver & Light-Break
// =========================================================================

// Dark Theme Tokens (Images 1, 2, 3, 4: Void Black + Stark White + Brushed Graphite)
val PureBlack = Color(0xFF030406)
val SurfaceDark = Color(0xFF0B0D11)
val SurfaceElevated = Color(0xFF13161D)
val SurfaceHighlight = Color(0xFF1E222B)
val SurfaceCardGlass = Color(0xEE0C0E13)

val LuminousWhite = Color(0xFFFFFFFF)
val SoftWhite = Color(0xFFF3F5F8)
val SilverText = Color(0xFFC2C8D4)
val MutedGray = Color(0xFF7B8393)

val IceGlow = Color(0xFFE4ECF7)
val NeonBorderBright = Color(0xE6FFFFFF)
val NeonBorderSubtle = Color(0x3DFFFFFF)
val DividerDark = Color(0xFF222631)

val ErrorRed = Color(0xFFFF5252)
val SuccessGreen = Color(0xFF34D399)
val WarningAmber = Color(0xFFFBBF24)

// Expressive Study & Interactive Accents (Notas, Tarefas, Checklists, Gráficos)
val AccentCyan = Color(0xFF38BDF8)
val AccentBlue = Color(0xFF3B82F6)
val AccentViolet = Color(0xFF8B5CF6)
val AccentEmerald = Color(0xFF10B981)
val AccentAmber = Color(0xFFF59E0B)
val AccentRose = Color(0xFFF43F5E)

@Immutable
data class FutureColors(
    val isDark: Boolean,
    val background: Color,
    val surfaceDark: Color,
    val surfaceElevated: Color,
    val surfaceHighlight: Color,
    val surfaceGlass: Color,
    val glassTop: Color,
    val glassBottom: Color,
    val glassElevatedTop: Color,
    val glassElevatedBottom: Color,
    val glassBorderHighlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textOnPrimaryCta: Color,
    val primaryCtaBg: Color,
    val accentGlow: Color,
    val borderBright: Color,
    val borderSubtle: Color,
    val divider: Color,
    val error: Color,
    val success: Color,
    val warning: Color
)

val DarkFutureColors = FutureColors(
    isDark = true,
    background = PureBlack,
    surfaceDark = SurfaceDark,
    surfaceElevated = SurfaceElevated,
    surfaceHighlight = SurfaceHighlight,
    surfaceGlass = Color(0x780F1726),
    glassTop = Color(0x2EFFFFFF),
    glassBottom = Color(0x160A111E),
    glassElevatedTop = Color(0x3DFFFFFF),
    glassElevatedBottom = Color(0x24131E30),
    glassBorderHighlight = Color(0x99FFFFFF),
    textPrimary = LuminousWhite,
    textSecondary = SilverText,
    textMuted = MutedGray,
    textOnPrimaryCta = PureBlack,
    primaryCtaBg = LuminousWhite,
    accentGlow = IceGlow,
    borderBright = NeonBorderBright,
    borderSubtle = NeonBorderSubtle,
    divider = DividerDark,
    error = ErrorRed,
    success = SuccessGreen,
    warning = WarningAmber
)

val LightFutureColors = FutureColors(
    isDark = false,
    background = Color(0xFFF3F7FD),
    surfaceDark = Color(0xCCF8FBFF),
    surfaceElevated = Color(0xA6FFFFFF),
    surfaceHighlight = Color(0x88DCE7F7),
    surfaceGlass = Color(0x78FFFFFF),
    glassTop = Color(0x9EFFFFFF),
    glassBottom = Color(0x52DDE9F8),
    glassElevatedTop = Color(0xBFFFFFFF),
    glassElevatedBottom = Color(0x6CE4EEFA),
    glassBorderHighlight = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF07090D),
    textSecondary = Color(0xFF273244),
    textMuted = Color(0xFF566378),
    textOnPrimaryCta = Color(0xFFFFFFFF),
    primaryCtaBg = Color(0xFF0B1220),
    accentGlow = Color(0xFF0284C7),
    borderBright = Color(0xFF0B1220),
    borderSubtle = Color(0x330F172A),
    divider = Color(0x4794A3B8),
    error = Color(0xFFDC2626),
    success = Color(0xFF059669),
    warning = Color(0xFFD97706)
)

val LocalFutureColors = staticCompositionLocalOf { DarkFutureColors }
