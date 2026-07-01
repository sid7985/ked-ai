package com.arkai.aria.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * ARIA Design System — Color Tokens
 *
 * Extracted from all 18 Stitch ARIA UI specification HTML files.
 * Maps directly to Material Design 3 dark color scheme with custom
 * surface-container variants via AriaColorScheme.
 */

// ═══════════════════════════════════════════════════════════════
// Primary
// ═══════════════════════════════════════════════════════════════
val AriaPrimary = Color(0xFFC5C0FF)
val AriaOnPrimary = Color(0xFF2500A2)
val AriaPrimaryContainer = Color(0xFF8A80FF)
val AriaOnPrimaryContainer = Color(0xFF1F008F)
val AriaPrimaryFixed = Color(0xFFE3DFFF)
val AriaPrimaryFixedDim = Color(0xFFC5C0FF)
val AriaOnPrimaryFixed = Color(0xFF140067)
val AriaOnPrimaryFixedVariant = Color(0xFF3C28BF)
val AriaInversePrimary = Color(0xFF5546D7)

// ═══════════════════════════════════════════════════════════════
// Secondary (Teal/Cyan — health, success, positive states)
// ═══════════════════════════════════════════════════════════════
val AriaSecondary = Color(0xFF45F0CF)
val AriaOnSecondary = Color(0xFF00382E)
val AriaSecondaryContainer = Color(0xFF00D3B3)
val AriaOnSecondaryContainer = Color(0xFF005547)
val AriaSecondaryFixed = Color(0xFF55FCDA)
val AriaSecondaryFixedDim = Color(0xFF27DFBE)
val AriaOnSecondaryFixed = Color(0xFF00201A)
val AriaOnSecondaryFixedVariant = Color(0xFF005143)

// ═══════════════════════════════════════════════════════════════
// Tertiary (Amber/Gold — warnings, running automations, dates)
// ═══════════════════════════════════════════════════════════════
val AriaTertiary = Color(0xFFFFB950)
val AriaOnTertiary = Color(0xFF452B00)
val AriaTertiaryContainer = Color(0xFFC28418)
val AriaOnTertiaryContainer = Color(0xFF3C2500)
val AriaTertiaryFixed = Color(0xFFFFDDB3)
val AriaTertiaryFixedDim = Color(0xFFFFB950)
val AriaOnTertiaryFixed = Color(0xFF291800)
val AriaOnTertiaryFixedVariant = Color(0xFF633F00)

// ═══════════════════════════════════════════════════════════════
// Error
// ═══════════════════════════════════════════════════════════════
val AriaError = Color(0xFFFFB4AB)
val AriaOnError = Color(0xFF690005)
val AriaErrorContainer = Color(0xFF93000A)
val AriaOnErrorContainer = Color(0xFFFFDAD6)

// ═══════════════════════════════════════════════════════════════
// Background & Surface
// ═══════════════════════════════════════════════════════════════
val AriaBackground = Color(0xFF10131B)
val AriaOnBackground = Color(0xFFE0E2ED)
val AriaSurface = Color(0xFF10131B)
val AriaOnSurface = Color(0xFFE0E2ED)
val AriaOnSurfaceVariant = Color(0xFFC8C4D7)
val AriaSurfaceVariant = Color(0xFF32353D)
val AriaSurfaceTint = Color(0xFFC5C0FF)

// ═══════════════════════════════════════════════════════════════
// Surface Containers (M3 extended — custom tokens)
// ═══════════════════════════════════════════════════════════════
val AriaSurfaceDim = Color(0xFF10131B)
val AriaSurfaceBright = Color(0xFF363941)
val AriaSurfaceContainerLowest = Color(0xFF0B0E15)
val AriaSurfaceContainerLow = Color(0xFF181B23)
val AriaSurfaceContainer = Color(0xFF1D2027)
val AriaSurfaceContainerHigh = Color(0xFF272A32)
val AriaSurfaceContainerHighest = Color(0xFF32353D)

// ═══════════════════════════════════════════════════════════════
// Outline
// ═══════════════════════════════════════════════════════════════
val AriaOutline = Color(0xFF928FA0)
val AriaOutlineVariant = Color(0xFF474554)

// ═══════════════════════════════════════════════════════════════
// Inverse
// ═══════════════════════════════════════════════════════════════
val AriaInverseSurface = Color(0xFFE0E2ED)
val AriaInverseOnSurface = Color(0xFF2D3038)

// ═══════════════════════════════════════════════════════════════
// Glassmorphism & Glow (used by custom Modifiers)
// ═══════════════════════════════════════════════════════════════
val AriaGlassBg = Color(0xB31D2027)           // rgba(29,32,39, 0.70)
val AriaGlassBorder = Color(0x33928FA0)        // outline at 20% alpha
val AriaPrimaryGlow = Color(0x33C5C0FF)        // primary at 20% alpha
val AriaPrimaryGlowStrong = Color(0x66C5C0FF)  // primary at 40% alpha

// ═══════════════════════════════════════════════════════════════
// LIGHT THEME COLORS (clean white/lavender with purple accents)
// ═══════════════════════════════════════════════════════════════
val AriaLightPrimary = Color(0xFF6C5CE7)
val AriaLightOnPrimary = Color(0xFFFFFFFF)
val AriaLightPrimaryContainer = Color(0xFFE8E4FF)
val AriaLightOnPrimaryContainer = Color(0xFF1F008F)
val AriaLightInversePrimary = Color(0xFFC5C0FF)

val AriaLightSecondary = Color(0xFF00B894)
val AriaLightOnSecondary = Color(0xFFFFFFFF)
val AriaLightSecondaryContainer = Color(0xFFD4FFF2)
val AriaLightOnSecondaryContainer = Color(0xFF00382E)

val AriaLightTertiary = Color(0xFFE17055)
val AriaLightOnTertiary = Color(0xFFFFFFFF)
val AriaLightTertiaryContainer = Color(0xFFFFE0D6)
val AriaLightOnTertiaryContainer = Color(0xFF3C1800)

val AriaLightError = Color(0xFFD63031)
val AriaLightOnError = Color(0xFFFFFFFF)
val AriaLightErrorContainer = Color(0xFFFFDAD6)
val AriaLightOnErrorContainer = Color(0xFF690005)

val AriaLightBackground = Color(0xFFF5F5FA)
val AriaLightOnBackground = Color(0xFF1A1A2E)
val AriaLightSurface = Color(0xFFFFFFFF)
val AriaLightOnSurface = Color(0xFF1A1A2E)
val AriaLightOnSurfaceVariant = Color(0xFF6B7280)
val AriaLightSurfaceVariant = Color(0xFFE8E8F0)
val AriaLightSurfaceTint = Color(0xFF6C5CE7)

val AriaLightSurfaceDim = Color(0xFFECECF4)
val AriaLightSurfaceBright = Color(0xFFFFFFFF)
val AriaLightSurfaceContainerLowest = Color(0xFFFFFFFF)
val AriaLightSurfaceContainerLow = Color(0xFFF8F8FC)
val AriaLightSurfaceContainer = Color(0xFFF0F0F8)
val AriaLightSurfaceContainerHigh = Color(0xFFE8E8F0)
val AriaLightSurfaceContainerHighest = Color(0xFFDFDFE8)

val AriaLightOutline = Color(0xFFB0B0C0)
val AriaLightOutlineVariant = Color(0xFFD8D8E4)

val AriaLightInverseSurface = Color(0xFF2D3038)
val AriaLightInverseOnSurface = Color(0xFFF0F0F8)

val AriaLightGlassBg = Color(0xCCFFFFFF)           // white at 80%
val AriaLightGlassBorder = Color(0x33B0B0C0)       // outline at 20%
val AriaLightPrimaryGlow = Color(0x336C5CE7)       // primary at 20%
val AriaLightPrimaryGlowStrong = Color(0x666C5CE7) // primary at 40%

