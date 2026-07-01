package com.arkai.aria.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * KEDai Design System — Theme
 *
 * Supports 3 modes: "dark", "light", "system"
 * Wraps Material 3 color schemes with extended tokens
 * for glassmorphism and glow effects.
 */

// ═══════════════════════════════════════════════════════════════
// Material 3 Dark Color Scheme
// ═══════════════════════════════════════════════════════════════
private val AriaDarkColorScheme = darkColorScheme(
    primary = AriaPrimary,
    onPrimary = AriaOnPrimary,
    primaryContainer = AriaPrimaryContainer,
    onPrimaryContainer = AriaOnPrimaryContainer,
    inversePrimary = AriaInversePrimary,

    secondary = AriaSecondary,
    onSecondary = AriaOnSecondary,
    secondaryContainer = AriaSecondaryContainer,
    onSecondaryContainer = AriaOnSecondaryContainer,

    tertiary = AriaTertiary,
    onTertiary = AriaOnTertiary,
    tertiaryContainer = AriaTertiaryContainer,
    onTertiaryContainer = AriaOnTertiaryContainer,

    error = AriaError,
    onError = AriaOnError,
    errorContainer = AriaErrorContainer,
    onErrorContainer = AriaOnErrorContainer,

    background = AriaBackground,
    onBackground = AriaOnBackground,

    surface = AriaSurface,
    onSurface = AriaOnSurface,
    onSurfaceVariant = AriaOnSurfaceVariant,
    surfaceVariant = AriaSurfaceVariant,
    surfaceTint = AriaSurfaceTint,

    outline = AriaOutline,
    outlineVariant = AriaOutlineVariant,

    inverseSurface = AriaInverseSurface,
    inverseOnSurface = AriaInverseOnSurface,

    surfaceDim = AriaSurfaceDim,
    surfaceBright = AriaSurfaceBright,
    surfaceContainerLowest = AriaSurfaceContainerLowest,
    surfaceContainerLow = AriaSurfaceContainerLow,
    surfaceContainer = AriaSurfaceContainer,
    surfaceContainerHigh = AriaSurfaceContainerHigh,
    surfaceContainerHighest = AriaSurfaceContainerHighest,
)

// ═══════════════════════════════════════════════════════════════
// Material 3 Light Color Scheme
// ═══════════════════════════════════════════════════════════════
private val AriaLightColorScheme = lightColorScheme(
    primary = AriaLightPrimary,
    onPrimary = AriaLightOnPrimary,
    primaryContainer = AriaLightPrimaryContainer,
    onPrimaryContainer = AriaLightOnPrimaryContainer,
    inversePrimary = AriaLightInversePrimary,

    secondary = AriaLightSecondary,
    onSecondary = AriaLightOnSecondary,
    secondaryContainer = AriaLightSecondaryContainer,
    onSecondaryContainer = AriaLightOnSecondaryContainer,

    tertiary = AriaLightTertiary,
    onTertiary = AriaLightOnTertiary,
    tertiaryContainer = AriaLightTertiaryContainer,
    onTertiaryContainer = AriaLightOnTertiaryContainer,

    error = AriaLightError,
    onError = AriaLightOnError,
    errorContainer = AriaLightErrorContainer,
    onErrorContainer = AriaLightOnErrorContainer,

    background = AriaLightBackground,
    onBackground = AriaLightOnBackground,

    surface = AriaLightSurface,
    onSurface = AriaLightOnSurface,
    onSurfaceVariant = AriaLightOnSurfaceVariant,
    surfaceVariant = AriaLightSurfaceVariant,
    surfaceTint = AriaLightSurfaceTint,

    outline = AriaLightOutline,
    outlineVariant = AriaLightOutlineVariant,

    inverseSurface = AriaLightInverseSurface,
    inverseOnSurface = AriaLightInverseOnSurface,

    surfaceDim = AriaLightSurfaceDim,
    surfaceBright = AriaLightSurfaceBright,
    surfaceContainerLowest = AriaLightSurfaceContainerLowest,
    surfaceContainerLow = AriaLightSurfaceContainerLow,
    surfaceContainer = AriaLightSurfaceContainer,
    surfaceContainerHigh = AriaLightSurfaceContainerHigh,
    surfaceContainerHighest = AriaLightSurfaceContainerHighest,
)

// ═══════════════════════════════════════════════════════════════
// Extended Color Scheme (glassmorphism, glows, fixed variants)
// ═══════════════════════════════════════════════════════════════
@Immutable
data class AriaExtendedColors(
    val glassBg: Color = AriaGlassBg,
    val glassBorder: Color = AriaGlassBorder,
    val primaryGlow: Color = AriaPrimaryGlow,
    val primaryGlowStrong: Color = AriaPrimaryGlowStrong,
    val primaryFixed: Color = AriaPrimaryFixed,
    val primaryFixedDim: Color = AriaPrimaryFixedDim,
    val secondaryFixed: Color = AriaSecondaryFixed,
    val secondaryFixedDim: Color = AriaSecondaryFixedDim,
    val tertiaryFixed: Color = AriaTertiaryFixed,
    val tertiaryFixedDim: Color = AriaTertiaryFixedDim,
)

private val DarkExtendedColors = AriaExtendedColors()

private val LightExtendedColors = AriaExtendedColors(
    glassBg = AriaLightGlassBg,
    glassBorder = AriaLightGlassBorder,
    primaryGlow = AriaLightPrimaryGlow,
    primaryGlowStrong = AriaLightPrimaryGlowStrong,
    primaryFixed = AriaLightPrimaryContainer,
    primaryFixedDim = AriaLightPrimary,
    secondaryFixed = AriaLightSecondaryContainer,
    secondaryFixedDim = AriaLightSecondary,
    tertiaryFixed = AriaLightTertiaryContainer,
    tertiaryFixedDim = AriaLightTertiary,
)

val LocalAriaColors = staticCompositionLocalOf { AriaExtendedColors() }

// ═══════════════════════════════════════════════════════════════
// Spacing Tokens (from Stitch Tailwind config)
// ═══════════════════════════════════════════════════════════════
@Immutable
data class AriaSpacing(
    val base: Int = 4,
    val xs: Int = 8,
    val sm: Int = 12,
    val md: Int = 16,
    val lg: Int = 24,
    val xl: Int = 32,
    val gutter: Int = 16,
    val marginMobile: Int = 20,
)

val LocalAriaSpacing = staticCompositionLocalOf { AriaSpacing() }

// ═══════════════════════════════════════════════════════════════
// Theme Composable
// ═══════════════════════════════════════════════════════════════
@Composable
fun AriaTheme(
    themeMode: String = "dark",
    content: @Composable () -> Unit,
) {
    val useDark = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme() // "system"
    }

    val colorScheme = if (useDark) AriaDarkColorScheme else AriaLightColorScheme
    val extendedColors = if (useDark) DarkExtendedColors else LightExtendedColors
    val spacing = AriaSpacing()

    CompositionLocalProvider(
        LocalAriaColors provides extendedColors,
        LocalAriaSpacing provides spacing,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content,
        )
    }
}

// ═══════════════════════════════════════════════════════════════
// Convenience Accessors
// ═══════════════════════════════════════════════════════════════
object AriaThemeAccessors {
    val extendedColors: AriaExtendedColors
        @Composable get() = LocalAriaColors.current

    val spacing: AriaSpacing
        @Composable get() = LocalAriaSpacing.current
}
