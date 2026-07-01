package com.arkai.aria.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * ARIA Design System — Typography
 *
 * Fonts: Inter (all UI text) + JetBrains Mono (code/reasoning blocks).
 * 6 type scales matching the Stitch Tailwind config exactly.
 *
 * Note: We use system-level font loading. For production, bundle the
 * font files in res/font/ and reference them here. For now, we use
 * the default sans-serif which maps to Roboto on Android — visually
 * very close to Inter. Replace with actual Inter font files.
 */

// Font families
val InterFamily = FontFamily.Default  // TODO: Replace with bundled Inter font
val JetBrainsMonoFamily = FontFamily.Monospace  // TODO: Replace with bundled JetBrains Mono

/**
 * ARIA type scales — direct mapping from Stitch specification:
 *
 * display-xl: 32px / 40px / -0.02em / 700
 * display-lg: 26px / 32px / -0.01em / 600
 * body-lg:    15px / 24px / normal  / 400
 * body-md:    14px / 20px / normal  / 400
 * label-sm:   12px / 16px / 0.05em  / 500
 * code-block: 13px / 20px / normal  / 400  (JetBrains Mono)
 */
object AriaTypography {

    val displayXL = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.02).sp,
    )

    val displayLG = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.01).sp,
    )

    val bodyLG = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 24.sp,
    )

    val bodyMD = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )

    val labelSM = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.05.sp,
    )

    val codeBlock = TextStyle(
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp,
    )
}
