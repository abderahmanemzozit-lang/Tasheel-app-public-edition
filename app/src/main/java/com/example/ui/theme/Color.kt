package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// =============================================================================
// TASHEEL — PREMIUM MONOCHROME + VIOLET ACCENT + REFINED GLASSMORPHISM
// Dominant foundation: pure white / obsidian black / refined neutral grays.
// Single chromatic brand accent: restrained violet (#6657D9 light / #8B80F2 dark).
// Semantic colors strictly reserved for error/warning/success states.
// =============================================================================

@Immutable
data class TasheelPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceSecondary: Color,
    val surfaceTertiary: Color,
    val surfaceElevated: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val border: Color,
    val borderStrong: Color,
    // Primary monochrome action buttons (#171717 light / #FFFFFF dark)
    val accent: Color,
    val onAccent: Color,
    // Restrained Violet brand accent (single chromatic accent)
    val violet: Color,
    val violetStrong: Color,
    val violetSoft: Color,
    val violetTint: Color,
    val onViolet: Color,
    // Glassmorphism layers
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassBorder: Color,
    val glassHighlight: Color,
    val glassShadow: Color,
    // Floating navigation capsule
    val pillBackground: Color,
    val pillBorder: Color,
    val pillActiveBackground: Color,
    val pillActiveContent: Color,
    val pillInactiveContent: Color,
    // Activity grid (monochrome foundation + violet peak)
    val gridEmpty: Color,
    val gridLevel1: Color,
    val gridLevel2: Color,
    val gridLevel3: Color,
    val gridLevel4: Color,
    // Semantic status colors (sparingly used)
    val error: Color,
    val errorContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val success: Color,
    val successContainer: Color,
)

val QuietLightPalette = TasheelPalette(
    isDark = false,
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceSecondary = Color(0xFFF5F5F7),
    surfaceTertiary = Color(0xFFEFEFF2),
    surfaceElevated = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF171717),
    textSecondary = Color(0xFF777780),
    textMuted = Color(0xFFA1A1AA),
    border = Color(0xFFE7E7EB),
    borderStrong = Color(0xFFD2D2D8),
    accent = Color(0xFF171717),
    onAccent = Color(0xFFFFFFFF),
    violet = Color(0xFF6657D9),
    violetStrong = Color(0xFF5546C7),
    violetSoft = Color(0x1A6657D9),
    violetTint = Color(0xFFF0EDFF),
    onViolet = Color(0xFFFFFFFF),
    glassFill = Color(0xCCFFFFFF),        // 80% translucent white
    glassFillStrong = Color(0xE6FFFFFF),  // 90% translucent white for readability
    glassBorder = Color(0xBFFFFFFF),
    glassHighlight = Color(0x80FFFFFF),
    glassShadow = Color(0x14171717),
    pillBackground = Color(0xCCF5F5F7),   // frosted translucent light capsule
    pillBorder = Color(0xCCE7E7EB),
    pillActiveBackground = Color(0xFF6657D9),
    pillActiveContent = Color(0xFFFFFFFF),
    pillInactiveContent = Color(0xFF777780),
    gridEmpty = Color(0xFFEFEFF2),
    gridLevel1 = Color(0xFFDAD7F5),
    gridLevel2 = Color(0xFFB5AEEC),
    gridLevel3 = Color(0xFF8B80F2),
    gridLevel4 = Color(0xFF5546C7),
    error = Color(0xFFDC2626),
    errorContainer = Color(0xFFFEF2F2),
    warning = Color(0xFFB45309),
    warningContainer = Color(0xFFFFFBEB),
    success = Color(0xFF15803D),
    successContainer = Color(0xFFF0FDF4),
)

val QuietDarkPalette = TasheelPalette(
    isDark = true,
    background = Color(0xFF101014),
    surface = Color(0xFF1B1A21),
    surfaceSecondary = Color(0xFF17171D),
    surfaceTertiary = Color(0xFF24232B),
    surfaceElevated = Color(0xFF24232B),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA3A1AE),
    textMuted = Color(0xFF777580),
    border = Color(0xFF34323D),
    borderStrong = Color(0xFF454352),
    accent = Color(0xFFFFFFFF),
    onAccent = Color(0xFF101014),
    violet = Color(0xFF8B80F2),
    violetStrong = Color(0xFF9B91FF),
    violetSoft = Color(0x1A8B80F2),
    violetTint = Color(0xFF211E33),
    onViolet = Color(0xFF101014),
    glassFill = Color(0xB81B1A21),        // ~72% translucent graphite
    glassFillStrong = Color(0xDE1B1A21),  // ~87% translucent graphite for readability
    glassBorder = Color(0x3DFFFFFF),
    glassHighlight = Color(0x1AFFFFFF),
    glassShadow = Color(0x52000000),
    pillBackground = Color(0xC41B1A21),   // frosted translucent dark capsule
    pillBorder = Color(0xFF34323D),
    pillActiveBackground = Color(0xFF8B80F2),
    pillActiveContent = Color(0xFF101014),
    pillInactiveContent = Color(0xFFA3A1AE),
    gridEmpty = Color(0xFF1B1A21),
    gridLevel1 = Color(0xFF2E2A4A),
    gridLevel2 = Color(0xFF4A4280),
    gridLevel3 = Color(0xFF6B60C7),
    gridLevel4 = Color(0xFF9B91FF),
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF2C1518),
    warning = Color(0xFFFBBF24),
    warningContainer = Color(0xFF292112),
    success = Color(0xFF4ADE80),
    successContainer = Color(0xFF13261A),
)

object TasheelColors {
    val Light = QuietLightPalette
    val Dark = QuietDarkPalette
}
