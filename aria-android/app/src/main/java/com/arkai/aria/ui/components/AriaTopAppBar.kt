package com.arkai.aria.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BubbleChart
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.arkai.aria.ui.theme.AriaTypography

/**
 * KEDai TopAppBar — Clean header with optional 3-dot overflow menu.
 *
 * Features:
 * - Left: back button or navigation icon
 * - Center: title
 * - Right: custom trailing icon OR 3-dot menu (or both)
 */

data class MenuItem(
    val label: String,
    val icon: ImageVector? = null,
    val onClick: () -> Unit,
)

@Composable
fun AriaTopAppBar(
    title: String = "KEDai",
    modifier: Modifier = Modifier,
    showBackButton: Boolean = false,
    onBack: () -> Unit = {},
    navigationIcon: ImageVector = Icons.Outlined.BubbleChart,
    trailingIcon: @Composable (() -> Unit)? = null,
    menuItems: List<MenuItem> = emptyList(),
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawBehind {
                // Bottom border
                drawLine(
                    color = borderColor,
                    start = androidx.compose.ui.geometry.Offset(0f, size.height),
                    end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .statusBarsPadding()
            .height(64.dp)
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier.matchParentSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left — Navigation
            if (showBackButton) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                Icon(
                    imageVector = navigationIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }

            // Center — Title
            Text(
                text = title,
                style = AriaTypography.displayLG,
                color = MaterialTheme.colorScheme.primary,
            )

            // Right — Trailing action + 3-dot menu
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (trailingIcon != null) {
                    trailingIcon()
                }

                if (menuItems.isNotEmpty()) {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(
                                Icons.Outlined.MoreVert,
                                contentDescription = "More options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                        ) {
                            menuItems.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text(item.label) },
                                    onClick = {
                                        menuExpanded = false
                                        item.onClick()
                                    },
                                    leadingIcon = if (item.icon != null) {
                                        { Icon(item.icon, contentDescription = null) }
                                    } else null,
                                )
                            }
                        }
                    }
                } else if (trailingIcon == null) {
                    // Placeholder for layout balance
                    Box(modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}
