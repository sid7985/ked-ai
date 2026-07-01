package com.arkai.aria.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/**
 * ARIA Design System — Shape Tokens
 *
 * Border radius values from the Stitch Tailwind config:
 * - Cards: 16dp–24dp
 * - Buttons: 14dp
 * - Chips: 12dp
 * - Pills / FAB: 50% (CircleShape)
 * - Inputs: 12dp
 */
object AriaShapes {
    /** Small elements: chips, tags, small badges */
    val chipShape = RoundedCornerShape(12.dp)

    /** Buttons, input fields */
    val buttonShape = RoundedCornerShape(14.dp)

    /** Standard cards */
    val cardShape = RoundedCornerShape(16.dp)

    /** Large cards, bottom sheets */
    val largeCardShape = RoundedCornerShape(24.dp)

    /** Top of bottom sheets, top nav rounded corners */
    val sheetTopShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

    /** Bottom nav bar top corners */
    val navBarShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)

    /** Pill / fully rounded (toggle switches, FABs, avatars) */
    val pillShape = RoundedCornerShape(50)

    /** Small radius for code blocks, inline elements */
    val smallShape = RoundedCornerShape(8.dp)
}
