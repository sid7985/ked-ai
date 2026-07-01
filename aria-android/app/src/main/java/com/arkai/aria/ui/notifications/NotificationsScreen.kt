package com.arkai.aria.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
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

/** Screen 14: Notifications — wired to NotificationsViewModel for live captured notifications. */
@Composable
fun NotificationsScreen(
    onBack: () -> Unit = {},
    viewModel: NotificationsViewModel = hiltViewModel(),
) {
    val groups by viewModel.groups.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AriaTopAppBar(title = "Notifications", showBackButton = true, onBack = onBack)
        TabRow(selectedTabIndex = selectedTab, containerColor = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.primary, divider = {},
            modifier = Modifier.padding(horizontal = 20.dp)) {
            listOf("From KEDai", "Notifications").forEachIndexed { i, t ->
                Tab(selected = selectedTab == i, onClick = { selectedTab = i }, text = {
                    Text(t, style = AriaTypography.labelSM, color = if (selectedTab == i) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                })
            }
        }
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (groups.isEmpty()) {
                Text("No recent notifications", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                groups.forEach { group ->
                    Text(group.appName, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    group.notifications.forEach { notif ->
                        val timeStr = android.text.format.DateUtils.getRelativeTimeSpanString(notif.postTime, System.currentTimeMillis(), android.text.format.DateUtils.MINUTE_IN_MILLIS).toString()
                        NotifCard(
                            icon = Icons.Outlined.Notifications,
                            title = notif.title,
                            body = notif.text,
                            time = timeStr,
                            accentColor = MaterialTheme.colorScheme.primary,
                            onDismiss = { viewModel.deleteNotification(notif.id) }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable private fun NotifCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String, time: String,
    accentColor: androidx.compose.ui.graphics.Color,
    onDismiss: () -> Unit = {},
) {
    Box(modifier = Modifier.fillMaxWidth().clip(AriaShapes.cardShape).background(MaterialTheme.colorScheme.surfaceContainer)
        .border(1.dp, accentColor.copy(0.15f), AriaShapes.cardShape).padding(16.dp)) {
        Column {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(title, style = AriaTypography.bodyLG, color = MaterialTheme.colorScheme.onSurface)
                }
                Text(time, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.outline)
            }
            Spacer(Modifier.height(8.dp))
            Text(body, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurfaceVariant)
            
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.clip(AriaShapes.chipShape).background(MaterialTheme.colorScheme.primary.copy(0.1f)).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text("Create shortcut", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.primary)
                }
                Box(Modifier.clickable { onDismiss() }.clip(AriaShapes.chipShape).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(horizontal = 12.dp, vertical = 6.dp)) {
                    Text("Dismiss", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
