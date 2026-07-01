package com.arkai.aria.ui.routines

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.arkai.aria.ui.components.AriaToggle
import com.arkai.aria.ui.components.AriaTopAppBar
import com.arkai.aria.ui.components.MenuItem
import com.arkai.aria.ui.theme.*
import androidx.compose.runtime.collectAsState
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * Screen 11: Routines & Automations — wired to Room via RoutinesViewModel.
 */
@Composable
fun RoutinesScreen(
    onNavigateToSettings: () -> Unit = {},
    onNavigateToChatWithPrompt: (String) -> Unit = {},
    viewModel: RoutinesViewModel = hiltViewModel(),
) {
    val allRoutines by viewModel.allRoutines.collectAsState()
    val activeRoutines by viewModel.activeRoutines.collectAsState()
    val logs by viewModel.recentLogs.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Active (${activeRoutines.size})", "Library", "Logs")
    val context = androidx.compose.ui.platform.LocalContext.current

    // Map Room entities to UI model for display
    val routines = remember(allRoutines) {
        allRoutines.map { entity ->
            Routine(
                emoji = if (entity.isActive) "⚡" else "⏸️",
                name = entity.name,
                type = "Automation",
                schedule = entity.triggerJson.substringAfter("\"description\":\"").substringBefore("\"").ifEmpty { "Manual" },
                isActive = entity.isActive,
                error = null,
                entityId = entity.id,
            )
        }.ifEmpty {
            // Show demo routines when DB is empty
            listOf(
                Routine("☀️", "Morning startup", "System Init", "Every weekday @ 7:00 AM", true, null),
                Routine("🧠", "Deep work sprint", "Focus Sequence", "Manual trigger", false, null),
                Routine("☁️", "Nightly Backup", "Cloud Sync", "Every day @ 11:30 PM", true, "⚠️ Auth required"),
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            AriaTopAppBar(
                title = "KEDai",
                menuItems = listOf(
                    MenuItem("Create Routine", Icons.Outlined.Add) {
                        onNavigateToChatWithPrompt("Create a new routine")
                    },
                    MenuItem("Settings", Icons.Outlined.Settings) { onNavigateToSettings() },
                ),
            )

            // Tab bar
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {},
                modifier = Modifier.padding(horizontal = 20.dp),
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(
                                title,
                                style = AriaTypography.labelSM,
                                color = if (selectedTab == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                    )
                }
            }

            when (selectedTab) {
                0 -> // Active Tab
                    LazyColumn(
                        modifier = Modifier.weight(1f).padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 20.dp),
                    ) {
                        if (routines.isEmpty()) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    Text("No routines yet. Create one!", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        items(routines) { routine ->
                            RoutineCard(routine) { _ ->
                                val entity = allRoutines.find { it.id == routine.entityId }
                                if (entity != null) viewModel.toggleRoutine(entity)
                            }
                        }
                    }

                1 -> // Library Tab — pre-built templates
                    LazyColumn(
                        modifier = Modifier.weight(1f).padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 20.dp),
                    ) {
                        val templates = listOf(
                            Triple(Icons.Outlined.WbSunny, "Morning Startup", "Wake alarm → Read calendar → Check notifications"),
                            Triple(Icons.Outlined.Psychology, "Deep Work Sprint", "Enable DND → 90-min focus block → Block social apps"),
                            Triple(Icons.Outlined.NightsStay, "Wind-Down Routine", "Dim brightness → Play ambient → Set sleep alarm"),
                            Triple(Icons.Outlined.FitnessCenter, "Workout Mode", "Open health app → Start timer → Log activity"),
                            Triple(Icons.Outlined.Email, "Email Triage", "Open Gmail → Sort unread → Draft replies"),
                            Triple(Icons.Outlined.Autorenew, "Weekly Review", "Open tasks → Generate summary → Plan next week"),
                        )
                        items(templates) { (icon, name, desc) ->
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(AriaShapes.cardShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .padding(16.dp),
                            ) {
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(12.dp))
                                        Column {
                                            Text(name, style = AriaTypography.bodyLG, color = MaterialTheme.colorScheme.onSurface)
                                            Text(desc, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    TextButton(onClick = { onNavigateToChatWithPrompt("Create a routine called '$name': $desc") }) {
                                        Text("Add")
                                    }
                                }
                            }
                        }
                    }

                2 -> // Logs Tab — execution history
                    LazyColumn(
                        modifier = Modifier.weight(1f).padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 20.dp),
                    ) {
                        if (logs.isEmpty()) {
                            item {
                                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    Text("No routine executions yet", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        items(logs) { log ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(AriaShapes.smallShape)
                                    .background(MaterialTheme.colorScheme.surfaceContainerLowest)
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (log.status == "success") {
                                    Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                } else {
                                    Icon(Icons.Outlined.Cancel, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(log.actionType.replace("_", " ").replaceFirstChar { it.uppercase() }, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
                                    Text(log.outputJson?.take(60) ?: log.status, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
            }
        }

        // FAB — opens Create Routine dialog
        var showCreateDialog by remember { mutableStateOf(false) }
        if (showCreateDialog) {
            CreateRoutineDialog(
                onDismiss = { showCreateDialog = false },
                onCreate = { name, trigger ->
                    onNavigateToChatWithPrompt("Create a routine called '$name' triggered by: $trigger")
                    showCreateDialog = false
                },
            )
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp),
        ) {
            Icon(Icons.Filled.Add, "Create new")
        }
    }
}

@Composable
private fun CreateRoutineDialog(
    onDismiss: () -> Unit,
    onCreate: (name: String, trigger: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var trigger by remember { mutableStateOf("Manual") }
    val triggers = listOf("Manual", "Every morning at 7am", "Every evening at 9pm", "When I open the app", "Every weekday")
    var expanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Routine") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Routine name") },
                    placeholder = { Text("e.g. Morning Startup") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                )
                Text("Trigger", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                triggers.forEach { t ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { trigger = t }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = trigger == t, onClick = { trigger = t })
                        Spacer(Modifier.width(8.dp))
                        Text(t, style = AriaTypography.bodyMD)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onCreate(name, trigger) },
                enabled = name.isNotBlank(),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}


@Composable
private fun RoutineCard(routine: Routine, onToggle: (Boolean) -> Unit) {
    val hasError = routine.error != null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AriaShapes.cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .then(
                if (hasError) Modifier.border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f), AriaShapes.cardShape)
                else Modifier
            )
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Text(routine.emoji, style = AriaTypography.displayLG)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(routine.name, style = AriaTypography.bodyLG, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(4.dp))
                    Text(routine.schedule, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (hasError) {
                        Spacer(Modifier.height(4.dp))
                        Text(routine.error!!, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
            AriaToggle(checked = routine.isActive, onCheckedChange = onToggle)
        }
    }
}

private data class Routine(
    val emoji: String,
    val name: String,
    val type: String,
    val schedule: String,
    val isActive: Boolean,
    val error: String?,
    val entityId: Int = -1,
)
