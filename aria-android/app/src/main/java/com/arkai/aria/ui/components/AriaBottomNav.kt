package com.arkai.aria.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.arkai.aria.navigation.Screen
import com.arkai.aria.ui.theme.AriaShapes
import com.arkai.aria.ui.theme.AriaTypography

/**
 * ARIA Bottom Navigation Bar — Gemini-style 5-tab floating nav.
 *
 * Tabs: Home | Chat | Visual | Tasks | Insights
 * - Active: primaryContainer bg + filled icon
 * - Inactive: onSurfaceVariant outlined icon
 */
@Composable
fun AriaBottomNav(
    currentRoute: String,
    onNavigate: (Screen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = listOf(
        NavTab("Today", Screen.Home, Icons.Outlined.AutoAwesome, Icons.Filled.AutoAwesome),
        NavTab("Chat", Screen.Chat, Icons.Outlined.Chat, Icons.Filled.Chat),
        NavTab("Tasks", Screen.Tasks, Icons.Outlined.CheckCircle, Icons.Filled.CheckCircle),
        NavTab("Routines", Screen.Routines, Icons.Outlined.Bolt, Icons.Filled.Bolt),
        NavTab("Settings", Screen.Settings, Icons.Outlined.Settings, Icons.Filled.Settings),
    )

    val tertiaryBorder = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(AriaShapes.navBarShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
            .drawBehind {
                drawLine(
                    color = tertiaryBorder,
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            .navigationBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                // Chat tab matches any route that starts with "chat"
                val isSelected = when (tab.screen) {
                    Screen.Chat -> currentRoute?.startsWith("chat") == true
                    else -> currentRoute == tab.screen.route
                }
                NavTabItem(
                    tab = tab,
                    isSelected = isSelected,
                    onClick = { onNavigate(tab.screen) },
                )
            }
        }
    }
}

@Composable
private fun NavTabItem(
    tab: NavTab,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant
    val containerColor = MaterialTheme.colorScheme.primaryContainer

    val iconTint by animateColorAsState(
        targetValue = if (isSelected) primaryColor else surfaceVariantColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navIconTint",
    )

    val bgColor by animateColorAsState(
        targetValue = if (isSelected) containerColor.copy(alpha = 0.25f)
        else androidx.compose.ui.graphics.Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "navBgColor",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(AriaShapes.chipShape)
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        // Visual tab gets a special lens-ring indicator
        if (tab.screen == Screen.Visual && isSelected) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .border(1.5.dp, primaryColor, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = tab.filledIcon,
                    contentDescription = tab.label,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp),
                )
            }
        } else {
            Icon(
                imageVector = if (isSelected) tab.filledIcon else tab.outlinedIcon,
                contentDescription = tab.label,
                tint = iconTint,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = tab.label,
            style = AriaTypography.labelSM,
            color = iconTint,
        )
    }
}

private data class NavTab(
    val label: String,
    val screen: Screen,
    val outlinedIcon: ImageVector,
    val filledIcon: ImageVector,
)
