package com.arkai.aria.ui.insights

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.arkai.aria.ui.components.AriaTopAppBar
import com.arkai.aria.ui.components.GlassCard
import com.arkai.aria.ui.components.MenuItem
import com.arkai.aria.ui.theme.*
import androidx.compose.runtime.collectAsState
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * Screen 12: Insights / Weekly Review
 * Wired to InsightsViewModel for live usage analytics.
 */
@Composable
fun InsightsScreen(
    onNavigateToMemory: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToChatWithPrompt: (String) -> Unit = {},
    viewModel: InsightsViewModel = hiltViewModel(),
) {
    val insights by viewModel.insights.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("This Week", "Productivity", "Health")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val context = androidx.compose.ui.platform.LocalContext.current
        AriaTopAppBar(
            title = "KEDai",
            menuItems = listOf(
                MenuItem("Export Report", Icons.Outlined.FileDownload) {
                    onNavigateToChatWithPrompt("Generate a weekly insights report and export it.")
                },
                MenuItem("Settings", Icons.Outlined.Settings) { onNavigateToSettings() },
            ),
        )

        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Date picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Insights", style = AriaTypography.displayXL, color = MaterialTheme.colorScheme.onSurface)
                Box(
                    modifier = Modifier
                        .clip(AriaShapes.chipShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text("Jun 16–22", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Tab bar
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.background,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {},
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = {
                            Text(title, style = AriaTypography.labelSM,
                                color = if (selectedTab == index) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        },
                    )
                }
            }

            // Tab content
            when (selectedTab) {
                0 -> ThisWeekTab(insights = insights, onNavigateToChatWithPrompt = onNavigateToChatWithPrompt)
                1 -> ProductivityTab(insights = insights)
                2 -> HealthTab(viewModel = viewModel)
            }
        }
    }
}

// ─── THIS WEEK TAB ───────────────────────────────────────────
@Composable
private fun ThisWeekTab(
    insights: InsightsViewModel.InsightsData,
    onNavigateToChatWithPrompt: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                if (insights.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                } else {
                    Text(
                        if (insights.totalActionsWeek > 0) "${insights.totalActionsWeek} actions this week · ${(insights.successRate * 100).toInt()}% success"
                        else "No activity yet — start using KEDai!",
                        style = AriaTypography.displayLG,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatChip("${insights.totalActionsToday} Today", MaterialTheme.colorScheme.primary)
                        StatChip("${insights.timeSavedMinutes}m Saved", MaterialTheme.colorScheme.secondary)
                        StatChip("${insights.currentStreak}d Streak", MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("Total Actions", "${insights.totalActionsWeek}", "this week", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
            MetricCard("Success Rate", "${(insights.successRate * 100).toInt()}%", "all tools", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            MetricCard("Time Saved", "${insights.timeSavedMinutes}m", "estimated", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
            MetricCard("Streak", "${insights.currentStreak}d", "consecutive", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
        }
        SuggestedActionCard(onNavigateToChatWithPrompt)
    }
}

// ─── PRODUCTIVITY TAB ────────────────────────────────────────
@Composable
private fun ProductivityTab(insights: InsightsViewModel.InsightsData) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Top Tools", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (insights.topTools.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                Text("No tool usage yet", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            insights.topTools.forEachIndexed { i, tool ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AriaShapes.cardShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("${i + 1}", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(Modifier.weight(1f)) {
                        Text(tool.name, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
                        Text(tool.category, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${tool.count}×", style = AriaTypography.bodyLG, color = MaterialTheme.colorScheme.primary)
                }
            }
        }

        if (insights.categoryBreakdown.isNotEmpty()) {
            Text("By Category", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
            insights.categoryBreakdown.entries.sortedByDescending { it.value }.forEach { (cat, count) ->
                val total = insights.categoryBreakdown.values.sum().coerceAtLeast(1)
                CategoryBar(label = cat.replaceFirstChar { it.uppercase() }, value = count, maxValue = total)
            }
        }
    }
}

// ─── HEALTH TAB ──────────────────────────────────────────────
@Composable
private fun HealthTab(viewModel: InsightsViewModel) {
    val healthSummary by viewModel.healthSummary.collectAsState()
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        GlassCard(Modifier.fillMaxWidth()) {
            if (healthSummary == null) {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(8.dp))
                        Text("Loading health data...", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(20.dp), Arrangement.SpaceEvenly) {
                    HealthStat("Steps", String.format("%,d", healthSummary!!.steps), MaterialTheme.colorScheme.secondary)
                    HealthStat("Sleep", "${healthSummary!!.sleepHours.toInt()}h", MaterialTheme.colorScheme.tertiary)
                    HealthStat("Heart", if (healthSummary!!.heartRateAvg > 0) "${healthSummary!!.heartRateAvg} BPM" else "--", MaterialTheme.colorScheme.primary)
                }
            }
        }
        Text("Open the Health screen for full details.", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HealthStat(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(value, style = AriaTypography.displayLG, color = color)
    }
}

@Composable
private fun CategoryBar(label: String, value: Int, maxValue: Int) {
    val fraction = value.toFloat() / maxValue.coerceAtLeast(1)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.width(100.dp))
        Box(Modifier.weight(1f).height(8.dp).clip(AriaShapes.smallShape).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(MaterialTheme.colorScheme.primary))
        }
        Text("$value", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SuggestedActionCard(onNavigateToChatWithPrompt: (String) -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.BarChart,
                        contentDescription = "Weekly Summary",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Weekly Summary", style = AriaTypography.bodyLG, color = MaterialTheme.colorScheme.onSurface)
                }
                Text("Ask KEDai to analyze your week", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = { onNavigateToChatWithPrompt("Give me a detailed analysis of my activity this week.") }) {
                Text("Ask")
            }
        }
    }
}


@Composable
private fun StatChip(text: String, color: androidx.compose.ui.graphics.Color) {
    Box(
        modifier = Modifier
            .clip(AriaShapes.chipShape)
            .background(color.copy(alpha = 0.1f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text, style = AriaTypography.labelSM, color = color)
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    trend: String,
    trendColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(AriaShapes.cardShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(16.dp),
    ) {
        Column {
            Text(label, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Text(value, style = AriaTypography.displayLG, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(trend, style = AriaTypography.labelSM, color = trendColor)
        }
    }
}
