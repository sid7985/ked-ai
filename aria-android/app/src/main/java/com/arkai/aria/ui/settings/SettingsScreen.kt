package com.arkai.aria.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.arkai.aria.ui.components.AriaToggle
import com.arkai.aria.ui.components.AriaTopAppBar
import com.arkai.aria.ui.theme.*
import androidx.compose.runtime.collectAsState
import androidx.hilt.navigation.compose.hiltViewModel

/** Screen 15: Settings & Customization — wired to DataStore via SettingsViewModel */
@Composable
fun SettingsScreen(
    onNavigateToAuditLog: () -> Unit,
    onNavigateToApiSetup: () -> Unit,
    onNavigateToMcp: () -> Unit = {},
    onBack: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val userName by viewModel.userName.collectAsState()
    val tone by viewModel.communicationTone.collectAsState()
    val verbosity by viewModel.responseVerbosity.collectAsState()
    val cloudEnabled by viewModel.cloudProcessingEnabled.collectAsState()
    val confirmEnabled by viewModel.requireConfirmation.collectAsState()
    val visionEnabled by viewModel.visionModeEnabled.collectAsState()
    val currentTheme by viewModel.themeMode.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    var isExporting by remember { mutableStateOf(false) }

    // JSON Export Launcher
    val exportJsonLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            isExporting = true
            viewModel.exportDataToJson(uri) { result ->
                isExporting = false
                if (result.isSuccess) {
                    android.widget.Toast.makeText(context, "Exported successfully", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(context, "Export failed", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // CSV Export Launcher
    val exportCsvLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            isExporting = true
            viewModel.exportTasksToCsv(uri) { result ->
                isExporting = false
                if (result.isSuccess) {
                    android.widget.Toast.makeText(context, "Exported successfully", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(context, "Export failed", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val healthPermissions = setOf(
        "android.permission.health.READ_STEPS",
        "android.permission.health.READ_SLEEP",
        "android.permission.health.READ_HEART_RATE",
        "android.permission.health.READ_EXERCISE",
        "android.permission.health.READ_DISTANCE"
    )
    var healthConnected by remember { mutableStateOf(false) }

    val healthPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.health.connect.client.PermissionController.createRequestPermissionResultContract()
    ) { grantedPermissions ->
        if (grantedPermissions.containsAll(healthPermissions)) {
            healthConnected = true
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState())) {
        AriaTopAppBar(title = "Settings", showBackButton = true, onBack = onBack)

        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            // Profile card
            Box(modifier = Modifier.fillMaxWidth().clip(AriaShapes.cardShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
                        Text(
                            userName.take(2).uppercase(),
                            style = AriaTypography.displayLG,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(userName, style = AriaTypography.bodyLG, color = MaterialTheme.colorScheme.onSurface)
                        Text("Tap to edit profile", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {}) { Icon(Icons.Outlined.Edit, null, tint = MaterialTheme.colorScheme.primary) }
                }
            }

            // Theme Picker
            SectionLabel("Appearance")
            SettingsGroup {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf("dark" to "Dark", "light" to "Light", "system" to "System").forEach { (mode, label) ->
                        val isSelected = currentTheme == mode
                        FilledTonalButton(
                            onClick = { viewModel.setThemeMode(mode) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        ) {
                            Text(label, style = AriaTypography.labelSM)
                        }
                    }
                }
            }

            // Assistant Behavior
            SectionLabel("Assistant Behavior")
            SettingsGroup {
                SettingsRow("Communication Tone", Icons.Outlined.RecordVoiceOver, trailing = tone.replaceFirstChar { it.uppercase() })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f))
                @Suppress("DEPRECATION")
                SettingsRow("Response Verbosity", Icons.Outlined.Sort, trailing = verbosity.replaceFirstChar { it.uppercase() })
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f))
                SettingsToggleRow(
                    "Action Confirmations", Icons.Outlined.CheckCircle,
                    "Require approval before executing", confirmEnabled,
                    onToggle = { viewModel.toggleRequireConfirmation() },
                )
            }

            // Capabilities
            SectionLabel("Capabilities & Integrations")
            SettingsGroup {
                SettingsToggleRow(
                    "Vision Mode (NanoClaw)", Icons.Outlined.Visibility,
                    "Allow KEDai to see the screen", visionEnabled,
                    onToggle = { viewModel.toggleVisionMode() },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f))
                SettingsToggleRow("Smart Home Control", Icons.Outlined.Smartphone, checked = true)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f))
                SettingsToggleRow("Calendar Sync", Icons.Outlined.CalendarMonth, checked = true)
            }

            // Health Connect
            SectionLabel("Health Connect")
            SettingsGroup {
                // Connection status
                val context = androidx.compose.ui.platform.LocalContext.current

                Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.MonitorHeart, null, tint = if (healthConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Health Connect", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    if (healthConnected) "Connected — syncing data" else "Not connected",
                                    style = AriaTypography.labelSM,
                                    color = if (healthConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                if (healthConnected) {
                                    healthConnected = false
                                } else {
                                    try {
                                        if (androidx.health.connect.client.HealthConnectClient.getSdkStatus(context) == androidx.health.connect.client.HealthConnectClient.SDK_AVAILABLE) {
                                            healthPermissionLauncher.launch(healthPermissions)
                                        } else {
                                            val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                                                data = android.net.Uri.parse("market://details?id=com.google.android.apps.healthdata")
                                                addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                            }
                                            context.startActivity(intent)
                                        }
                                    } catch (_: Exception) { }
                                }
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (healthConnected) MaterialTheme.colorScheme.errorContainer
                                else MaterialTheme.colorScheme.primaryContainer,
                            ),
                        ) {
                            Text(
                                if (healthConnected) "Disconnect" else "Connect",
                                style = AriaTypography.labelSM,
                            )
                        }
                    }
                }

                // Data types syncing
                if (healthConnected) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f))
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text("Syncing Data", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        listOf(
                            Icons.Outlined.DirectionsRun to "Steps", 
                            Icons.Outlined.Bedtime to "Sleep", 
                            Icons.Outlined.MonitorHeart to "Heart Rate", 
                            Icons.Outlined.FitnessCenter to "Exercise", 
                            Icons.Outlined.WaterDrop to "Hydration"
                        ).forEach { (icon, dataType) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(dataType, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
                                Spacer(Modifier.weight(1f))
                                Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            // MCP Integrations
            SectionLabel("MCP Integrations")
            SettingsGroup {
                Box(modifier = Modifier.fillMaxWidth().clickable { onNavigateToMcp() }.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Hub, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Connect MCP Server", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
                            Text("n8n, Zapier, or any MCP-compatible server", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Export & Backup
            SectionLabel("Export & Backup")
            SettingsGroup {
                Box(modifier = Modifier.fillMaxWidth().clickable { exportJsonLauncher.launch("kedai_export.json") }.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.FileDownload, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Export all data (JSON)", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
                            Text("Tasks, Habits, and Conversations", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isExporting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            @Suppress("DEPRECATION")
                            Icon(Icons.Outlined.OpenInNew, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f))
                Box(modifier = Modifier.fillMaxWidth().clickable { exportCsvLauncher.launch("kedai_tasks.csv") }.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.FileDownload, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Export Tasks (CSV)", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
                            Text("Spreadsheet compatible format", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isExporting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            @Suppress("DEPRECATION")
                            Icon(Icons.Outlined.OpenInNew, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Privacy
            SectionLabel("Privacy & Security")
            SettingsGroup {
                Box(modifier = Modifier.fillMaxWidth().clickable { onNavigateToApiSetup() }.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Key, null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(12.dp))
                        Text("Gemini API Setup", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f))
                SettingsToggleRow(
                    "Cloud Processing", Icons.Outlined.CloudSync,
                    "Enhance AI with cloud models", cloudEnabled,
                    onToggle = { viewModel.toggleCloudProcessing() },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f))
                Box(modifier = Modifier.fillMaxWidth().clickable(onClick = onNavigateToAuditLog).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        Text("View Audit Log", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                        @Suppress("DEPRECATION")
                        Icon(Icons.Outlined.OpenInNew, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(0.3f))
                Box(modifier = Modifier.fillMaxWidth().clickable { }.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.DeleteForever, null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(12.dp))
                        Text("Clear Local Data", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable private fun SectionLabel(text: String) {
    Text(text, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp))
}

@Composable private fun SettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().clip(AriaShapes.cardShape).background(MaterialTheme.colorScheme.surfaceContainerHigh), content = content)
}

@Composable private fun SettingsRow(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, trailing: String? = null) {
    Box(modifier = Modifier.fillMaxWidth().clickable { }.padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Text(label, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
            }
            if (trailing != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(trailing, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable private fun SettingsToggleRow(
    label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, subtitle: String? = null, checked: Boolean = false,
    onToggle: ((Boolean) -> Unit)? = null,
) {
    var isOn by remember(checked) { mutableStateOf(checked) }
    Box(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(label, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
                    if (subtitle != null) Text(subtitle, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            AriaToggle(checked = isOn, onCheckedChange = {
                isOn = it
                onToggle?.invoke(it)
            })
        }
    }
}
