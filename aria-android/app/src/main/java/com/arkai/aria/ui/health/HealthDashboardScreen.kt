package com.arkai.aria.ui.health

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.scale
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.unit.dp
import com.arkai.aria.ui.components.AriaToggle
import com.arkai.aria.ui.components.AriaTopAppBar
import com.arkai.aria.ui.components.GlassCard
import com.arkai.aria.ui.theme.*
import androidx.compose.runtime.collectAsState
import androidx.hilt.navigation.compose.hiltViewModel

/** Screen 8: Health & Wellness — wired to Health Connect via HealthViewModel. */
@Composable
fun HealthDashboardScreen(
    onBack: () -> Unit = {},
    viewModel: HealthViewModel = hiltViewModel(),
) {
    val snapshot by viewModel.snapshot.collectAsState()

    // Format values
    val stepsStr = String.format("%,d", snapshot.steps)
    val sleepHours = snapshot.sleepHours.toInt()
    val sleepMins = ((snapshot.sleepHours - sleepHours) * 60).toInt()
    val sleepStr = "${sleepHours}h ${sleepMins}m"
    val hrStr = if (snapshot.heartRateAvg > 0) "${snapshot.heartRateAvg}" else "--"

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        AriaTopAppBar(title = "Health", showBackButton = true, onBack = onBack)

        Column(
            modifier = Modifier.padding(horizontal = 20.dp).fillMaxSize()
                .then(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(8.dp))
            Text("Your Health", style = AriaTypography.displayXL, color = MaterialTheme.colorScheme.onSurface)

            // Today's Snapshot
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                if (snapshot.isLoading) {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary, strokeWidth = 2.dp)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        HealthStat("Steps", stepsStr, "/10,000", MaterialTheme.colorScheme.secondary)
                        HealthStat("Sleep", sleepStr, "deep/light", MaterialTheme.colorScheme.tertiary)
                        HealthStat("Heart Rate", hrStr, "BPM", MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // ── KEDai Pet (Cute Avatar) ──
            val isHealthy = snapshot.steps > 5000 && snapshot.sleepHours >= 6.0
            val avatarMsg = if (isHealthy) "I feel amazing today! Let's conquer the world!" else "I'm a little sleepy... let's take a walk to wake up!"
            val taskMsg = if (isHealthy) "Playful Task: Do 10 jumping jacks!" else "Playful Task: Drink a glass of water!"
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AriaShapes.cardShape)
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.tertiaryContainer,
                            )
                        )
                    )
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "petBounce")
                    val scale by infiniteTransition.animateFloat(
                        initialValue = 0.95f, targetValue = 1.05f,
                        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                            animation = androidx.compose.animation.core.tween(1000, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                        ), label = "petScale"
                    )
                    
                    androidx.compose.foundation.Image(
                        painter = androidx.compose.ui.res.painterResource(id = if (isHealthy) com.arkai.aria.R.drawable.avatar_jumping else com.arkai.aria.R.drawable.avatar_idle),
                        contentDescription = "Cute Health Avatar",
                        modifier = Modifier
                            .size(80.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .scale(scale)
                    )
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(avatarMsg, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(taskMsg, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            // KEDai Insights
            Text("KEDai Insights", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
            InsightCard(Icons.Outlined.DirectionsWalk, "Walk 2,800 more steps to hit your daily goal.", MaterialTheme.colorScheme.secondary)
            InsightCard(Icons.Outlined.Bedtime, "Consider a lighter afternoon — recovery is below baseline.", MaterialTheme.colorScheme.tertiary)

            // Habit Streaks
            Text("Habit Streaks", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
            HabitRow("Morning Meditation", 4, 7)
            HabitRow("No Sugar", 5, 7)

            // Active Reminders
            Text("Active Reminders", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ReminderRow(Icons.Outlined.WaterDrop, "Drink water", true)
            ReminderRow(Icons.Outlined.SelfImprovement, "Stretch break", true)
            ReminderRow(Icons.Outlined.NightsStay, "Wind-down routine", false)
            Spacer(Modifier.height(80.dp))
        }
    }
}

@Composable private fun HealthStat(label: String, value: String, sub: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text(value, style = AriaTypography.displayLG, color = color)
        Text(sub, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.outline)
    }
}

@Composable private fun InsightCard(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: androidx.compose.ui.graphics.Color) {
    Box(modifier = Modifier.fillMaxWidth().clip(AriaShapes.cardShape).background(MaterialTheme.colorScheme.surfaceContainer)
        .border(1.dp, color.copy(alpha = 0.2f), AriaShapes.cardShape).padding(16.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Text(text, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable private fun HabitRow(name: String, done: Int, total: Int) {
    Box(modifier = Modifier.fillMaxWidth().clip(AriaShapes.cardShape).background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(name, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(total) { i ->
                    Box(Modifier.size(10.dp).clip(androidx.compose.foundation.shape.CircleShape)
                        .background(if (i < done) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerHighest))
                }
            }
        }
    }
}

@Composable private fun ReminderRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean) {
    var isOn by remember { mutableStateOf(enabled) }
    Box(modifier = Modifier.fillMaxWidth().clip(AriaShapes.cardShape).background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(12.dp))
                Text(label, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
            }
            AriaToggle(checked = isOn, onCheckedChange = { isOn = it })
        }
    }
}
