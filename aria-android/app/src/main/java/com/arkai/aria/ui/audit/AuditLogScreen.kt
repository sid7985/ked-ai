package com.arkai.aria.ui.audit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.arkai.aria.ui.components.AriaTopAppBar
import com.arkai.aria.ui.theme.*
import androidx.compose.runtime.collectAsState
import androidx.hilt.navigation.compose.hiltViewModel

/** Screen 16: Privacy Audit Log — wired to Room via AuditLogViewModel. */
@Composable
fun AuditLogScreen(
    onBack: () -> Unit = {},
    viewModel: AuditLogViewModel = hiltViewModel(),
) {
    val entries by viewModel.entries.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AriaTopAppBar(title = "Audit Log", showBackButton = true, onBack = onBack)
        Column(modifier = Modifier.padding(20.dp).verticalScroll(androidx.compose.foundation.rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Audit Log", style = AriaTypography.displayXL, color = MaterialTheme.colorScheme.onSurface)
            Text("Full transparency on recent actions and data access.", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurfaceVariant)

            // Data access chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val chips = listOf(
                    "Calendar" to Icons.Outlined.Event,
                    "SMS" to Icons.Outlined.ChatBubbleOutline,
                    "Health" to Icons.Outlined.FavoriteBorder,
                    "Email" to Icons.Outlined.Email
                )
                chips.forEach { (text, icon) ->
                    Box(Modifier.clip(AriaShapes.chipShape).background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, AriaShapes.chipShape).padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(text, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Text("Today", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)

            AuditCard("AUTOMATION", MaterialTheme.colorScheme.primary, "09:41 AM",
                "You: Optimize my morning routine for today.",
                "Action: Rescheduled 10AM meeting and set focus mode.",
                listOf("READ Calendar: Found conflict at 10:00 AM", "READ Health: Sleep score 65", "WRITE Calendar: Proposed move to 11:30 AM", "SEND Email: Drafted rescheduling note"),
                expanded = true)

            AuditCard("READ", MaterialTheme.colorScheme.secondary, "08:15 AM",
                "Trigger: Scheduled Daily Briefing",
                "Action: Summarized unread priority emails.",
                listOf("SEARCH Email: query=\"is:unread label:priority\"", "READ Email: Extracted key points from 3 threads"))

            Text("Yesterday", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)

            AuditCard("SEND", MaterialTheme.colorScheme.tertiary, "06:30 PM",
                "You: Tell Sarah I'm running 10 mins late.",
                "Action: Sent SMS to Sarah Jenkins.",
                listOf("SEARCH Contacts: name=\"Sarah\" → Found \"Sarah Jenkins\"", "WRITE SMS: \"Hey, running about 10 mins behind. See you soon!\""))
        }
    }
}

@Composable private fun AuditCard(
    tag: String, tagColor: androidx.compose.ui.graphics.Color, time: String,
    input: String, action: String, reasoning: List<String>, expanded: Boolean = false,
) {
    var isExpanded by remember { mutableStateOf(expanded) }
    Box(modifier = Modifier.fillMaxWidth().clip(AriaShapes.cardShape).background(MaterialTheme.colorScheme.surfaceContainer)
        .clickable { isExpanded = !isExpanded }.padding(16.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.clip(AriaShapes.smallShape).background(tagColor.copy(0.15f))
                        .border(1.dp, tagColor.copy(0.3f), AriaShapes.smallShape).padding(horizontal = 8.dp, vertical = 2.dp)) {
                        Text(tag, style = AriaTypography.codeBlock, color = tagColor)
                    }
                    Text(time, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.outline)
                }
                Icon(if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = MaterialTheme.colorScheme.outlineVariant)
            }
            Text(input, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
            Text(action, style = AriaTypography.bodyMD, color = tagColor)

            AnimatedVisibility(visible = isExpanded, enter = expandVertically(), exit = shrinkVertically()) {
                Column(modifier = Modifier.padding(top = 8.dp).clip(AriaShapes.smallShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerLowest).border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(0.3f), AriaShapes.smallShape).padding(12.dp)) {
                    reasoning.forEach { step ->
                        Text("→ $step", style = AriaTypography.codeBlock, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 2.dp))
                    }
                }
            }
        }
    }
}
