package com.arkai.aria.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.arkai.aria.ui.theme.AriaShapes
import com.arkai.aria.ui.theme.AriaTypography

/**
 * Quick Action Shortcuts — Suggested prompt cards.
 *
 * Displayed on the home screen like the reference design.
 * Each card taps to navigate to Chat with a pre-filled prompt.
 */

data class QuickAction(
    val icon: ImageVector,
    val label: String,
    val prompt: String,
)

val defaultQuickActions = listOf(
    QuickAction(Icons.Outlined.Schedule, "Plan my day", "Plan my day intelligently based on my calendar and habits"),
    QuickAction(Icons.Outlined.EditNote, "What are my tasks?", "What are my high-priority tasks for today?"),
    QuickAction(Icons.Outlined.Email, "Draft a message", "Help me draft a follow-up message"),
    QuickAction(Icons.Outlined.Lightbulb, "Give me insights", "Analyze my recent patterns and give me personalized insights"),
    QuickAction(Icons.Outlined.FitnessCenter, "Health summary", "Give me a summary of my health data this week"),
    QuickAction(Icons.Outlined.CalendarMonth, "Upcoming events", "What events do I have coming up this week?"),
)

@Composable
fun SuggestedActionsCard(
    action: QuickAction,
    onClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(AriaShapes.cardShape)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = AriaShapes.cardShape,
            )
            .clickable { onClick(action.prompt) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = action.icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = action.label,
            style = AriaTypography.bodyMD,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
fun SuggestedActionsSection(
    onActionClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    actions: List<QuickAction> = defaultQuickActions,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "SUGGESTED",
            style = AriaTypography.labelSM,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.height(4.dp))
        actions.forEach { action ->
            SuggestedActionsCard(
                action = action,
                onClick = onActionClick,
            )
        }
    }
}
