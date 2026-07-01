package com.arkai.aria.ui.memory

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.arkai.aria.ui.components.AriaTopAppBar
import com.arkai.aria.ui.theme.*
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

/** Screen 13: AI Memory / Knowledge Base — wired to ContentIndexer via MemoryViewModel. */
@Composable
fun MemoryScreen(
    onBack: () -> Unit = {},
    viewModel: MemoryViewModel = hiltViewModel(),
) {
    val stats by viewModel.stats.collectAsState()

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AriaTopAppBar(title = "Memory", showBackButton = true, onBack = onBack)
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Knowledge Graph", style = AriaTypography.displayXL, color = MaterialTheme.colorScheme.onSurface)
            Text("Manage the contextual facts KEDai has learned.", style = AriaTypography.bodyLG, color = MaterialTheme.colorScheme.onSurfaceVariant)

            // Graph stats
            Box(modifier = Modifier.fillMaxWidth().height(200.dp).clip(AriaShapes.cardShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center) {
                if (stats.isLoading) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.Hub, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("${stats.totalEntries} Entities Indexed", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text("${stats.contactCount} contacts · ${stats.appCount} apps", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Fact categories
            FactCategory("Preferences", Icons.Outlined.Tune, MaterialTheme.colorScheme.secondary, listOf(
                Fact("Prefers dark roast coffee", "Learned from chat 2 days ago"),
                Fact("Morning productivity peak", "Inferred from task completion rates"),
            ))
            FactCategory("Contacts", Icons.Outlined.Group, MaterialTheme.colorScheme.tertiary, listOf(
                Fact("Sarah is your design mentor", "Explicitly told"),
            ))
            FactCategory("History", Icons.Outlined.History, AriaSecondaryContainer, listOf(
                Fact("Recently traveled to Tokyo", "Extracted from email itinerary"),
            ))
        }
    }
}

@Composable private fun FactCategory(title: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: androidx.compose.ui.graphics.Color, facts: List<Fact>) {
    Column(modifier = Modifier.fillMaxWidth().clip(AriaShapes.cardShape).background(MaterialTheme.colorScheme.surfaceContainer)) {
        Row(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, style = AriaTypography.bodyLG, color = MaterialTheme.colorScheme.onSurface)
        }
        facts.forEach { fact ->
            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(fact.text, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
                    Text(fact.source, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.outline)
                }
                Row {
                    IconButton(onClick = {}) { Icon(Icons.Outlined.Edit, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = {}) { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp)) }
                }
            }
        }
    }
}

private data class Fact(val text: String, val source: String)
