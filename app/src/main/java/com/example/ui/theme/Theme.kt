package com.example.ui.theme

import android.provider.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

val LocalTasheelPalette = staticCompositionLocalOf { QuietLightPalette }
val LocalReducedMotion = staticCompositionLocalOf { false }

private val TasheelLightColorScheme = lightColorScheme(
    primary = QuietLightPalette.violet,
    onPrimary = QuietLightPalette.onViolet,
    primaryContainer = QuietLightPalette.violetTint,
    onPrimaryContainer = QuietLightPalette.violetStrong,
    secondary = QuietLightPalette.accent,
    onSecondary = QuietLightPalette.onAccent,
    secondaryContainer = QuietLightPalette.surfaceSecondary,
    onSecondaryContainer = QuietLightPalette.textPrimary,
    tertiary = QuietLightPalette.textSecondary,
    onTertiary = QuietLightPalette.onAccent,
    tertiaryContainer = QuietLightPalette.surfaceTertiary,
    onTertiaryContainer = QuietLightPalette.textPrimary,
    background = QuietLightPalette.background,
    onBackground = QuietLightPalette.textPrimary,
    surface = QuietLightPalette.surface,
    onSurface = QuietLightPalette.textPrimary,
    surfaceVariant = QuietLightPalette.surfaceSecondary,
    onSurfaceVariant = QuietLightPalette.textSecondary,
    surfaceContainerLowest = QuietLightPalette.surface,
    surfaceContainerLow = QuietLightPalette.surfaceSecondary,
    surfaceContainer = QuietLightPalette.surfaceSecondary,
    surfaceContainerHigh = QuietLightPalette.surfaceTertiary,
    surfaceContainerHighest = QuietLightPalette.border,
    outline = QuietLightPalette.textMuted,
    outlineVariant = QuietLightPalette.border,
    error = QuietLightPalette.error,
    errorContainer = QuietLightPalette.errorContainer,
    onErrorContainer = QuietLightPalette.error,
)

private val TasheelDarkColorScheme = darkColorScheme(
    primary = QuietDarkPalette.violet,
    onPrimary = QuietDarkPalette.onViolet,
    primaryContainer = QuietDarkPalette.violetTint,
    onPrimaryContainer = QuietDarkPalette.violetStrong,
    secondary = QuietDarkPalette.accent,
    onSecondary = QuietDarkPalette.onAccent,
    secondaryContainer = QuietDarkPalette.surfaceSecondary,
    onSecondaryContainer = QuietDarkPalette.textPrimary,
    tertiary = QuietDarkPalette.textSecondary,
    onTertiary = QuietDarkPalette.onAccent,
    tertiaryContainer = QuietDarkPalette.surfaceTertiary,
    onTertiaryContainer = QuietDarkPalette.textPrimary,
    background = QuietDarkPalette.background,
    onBackground = QuietDarkPalette.textPrimary,
    surface = QuietDarkPalette.surface,
    onSurface = QuietDarkPalette.textPrimary,
    surfaceVariant = QuietDarkPalette.surfaceSecondary,
    onSurfaceVariant = QuietDarkPalette.textSecondary,
    surfaceContainerLowest = QuietDarkPalette.background,
    surfaceContainerLow = QuietDarkPalette.surfaceSecondary,
    surfaceContainer = QuietDarkPalette.surface,
    surfaceContainerHigh = QuietDarkPalette.surfaceElevated,
    surfaceContainerHighest = QuietDarkPalette.border,
    outline = QuietDarkPalette.textMuted,
    outlineVariant = QuietDarkPalette.border,
    error = QuietDarkPalette.error,
    errorContainer = QuietDarkPalette.errorContainer,
    onErrorContainer = QuietDarkPalette.error,
)

object TasheelThemeTokens {
    val palette: TasheelPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalTasheelPalette.current

    val reducedMotion: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalReducedMotion.current
}

/**
 * Light Mode is the explicit default for new installations.
 * Users can switch freely between "light", "dark", and "system".
 */
fun resolveDarkTheme(themeMode: String, systemDark: Boolean): Boolean = when (themeMode) {
    "dark" -> true
    "system" -> systemDark
    else -> false // "light" default
}

@Composable
fun TasheelTheme(
    darkTheme: Boolean = false,
    isArabic: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }

    val colorScheme = if (darkTheme) TasheelDarkColorScheme else TasheelLightColorScheme
    val palette = if (darkTheme) QuietDarkPalette else QuietLightPalette
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalTasheelPalette provides palette,
        LocalReducedMotion provides reducedMotion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = tasheelTypography(isArabic),
            shapes = TasheelShapes,
            content = content,
        )
    }
}
