package com.arkai.aria.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arkai.aria.ui.theme.AriaShapes
import com.arkai.aria.ui.theme.AriaThemeAccessors

/**
 * KEDai Glass Card — Glassmorphic container.
 *
 * Uses theme-aware extended colors from AriaThemeAccessors
 * so it adapts to both light and dark themes.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    useGlassEffect: Boolean = true,
    cornerRadius: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val shape = if (cornerRadius == 16.dp) AriaShapes.cardShape
    else AriaShapes.largeCardShape

    val ext = AriaThemeAccessors.extendedColors

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (useGlassEffect) ext.glassBg else MaterialTheme.colorScheme.surfaceContainer
            )
            .border(
                width = 1.dp,
                color = ext.glassBorder,
                shape = shape,
            ),
        content = content,
    )
}

/**
 * Surface card — opaque variant for list items, settings rows, etc.
 */
@Composable
fun AriaCard(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .clip(AriaShapes.cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainer),
        content = content,
    )
}
