package com.arkai.aria.ui.today

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.arkai.aria.data.context.TodaySnapshot
import com.arkai.aria.data.recommendations.Recommendation
import com.arkai.aria.agent.TodayPlan
import com.arkai.aria.agent.ScheduleBlock
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * AriaTodayScreen — The home screen of Aria.
 *
 * Replaces the generic Home tab. Two loading tiers:
 *   1. Snapshot cards appear instantly (Brain 1, no LLM)
 *   2. AI Priorities + Schedule appear once Brain 2 responds
 *
 * Capability State pattern: each card shows ✅ Connected, ⏳ Coming Soon,
 * or 🔒 Requires Permission — no fake placeholder data.
 */
@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AriaTodayScreen(
    onNavigateToChat: (String) -> Unit = {},
    viewModel: AriaTodayViewModel = hiltViewModel(),
) {
    val userName by viewModel.userName.collectAsState()
    val snapshot by viewModel.snapshot.collectAsState()
    val snapshotLoading by viewModel.snapshotLoading.collectAsState()
    val plan by viewModel.plan.collectAsState()
    val planLoading by viewModel.planLoading.collectAsState()
    val whyState by viewModel.whyExplanation.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val focusAction by viewModel.primaryAction.collectAsState()
    val topWin by viewModel.topWin.collectAsState()

    // ── Deep link intent check-in sheet trigger ───────────────
    val activity = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
    var showCheckInSheet by remember {
        mutableStateOf(activity?.intent?.action == "aria.action.OPEN_CHECKIN")
    }

    LaunchedEffect(showCheckInSheet) {
        if (showCheckInSheet) {
            activity?.intent?.action = null
        }
    }

    if (showCheckInSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCheckInSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            com.arkai.aria.ui.checkin.CheckInSheet(
                onComplete = { moodValue, moodLabel, obstacles ->
                    viewModel.logCheckIn(moodValue, moodLabel, obstacles)
                },
                onDismiss = { showCheckInSheet = false }
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            // ── Stale data banner ─────────────────────────────────
            item {
                AnimatedVisibility(
                    visible = isRefreshing || snapshot?.isStale == true,
                    enter = fadeIn(tween(300)) + slideInVertically(tween(300)),
                    exit = fadeOut(tween(300)),
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                            Text(
                                "Syncing today's data…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                }
            }

            // ── Greeting Header (Loads userName eagerly) ──────────
            item {
                GreetingHeader(
                    userName = userName,
                    snapshot = snapshot,
                    greeting = plan?.greeting,
                )
            }

            // ── Progress Celebration (Single win of the day) ──────
            topWin?.let { win ->
                item {
                    WinCard(
                        win = win,
                        onDismiss = { viewModel.dismissWin() }
                    )
                }
            }

            // ── Focus Card (Morning Focus Card Hero) ──────────────
            item {
                com.arkai.aria.ui.today.components.FocusCard(
                    action = focusAction,
                    onComplete = { viewModel.completeFocusAction(focusAction) },
                    onSkip = { viewModel.skipFocusAction(focusAction) },
                    onWhyClick = { viewModel.showWhyExplanationForFocusAction(focusAction) }
                )
            }

            // ── Today's Snapshot Cards ────────────────────────────
            item {
                AnimatedVisibility(
                    visible = !snapshotLoading,
                    enter = fadeIn(tween(400)) + slideInVertically(tween(400)),
                ) {
                    snapshot?.let { snap ->
                        SnapshotSection(snapshot = snap)
                    }
                }
                if (snapshotLoading) {
                    SnapshotSkeleton()
                }
            }

            // ── AI Priorities (Also suggested - drop primary action) ────
            item {
                Spacer(Modifier.height(20.dp))
                SectionHeader(
                    title = "Also suggested",
                    icon = Icons.Outlined.AutoAwesome,
                    isLoading = planLoading,
                )
            }

            if (planLoading) {
                items(2) { PriorityCardSkeleton() }
            } else if (plan?.priorities?.isNotEmpty() == true) {
                // Drop index 0 since it is displayed as FocusCard hero
                val secondaryRecs = plan!!.priorities.drop(1)
                items(secondaryRecs) { rec ->
                    PriorityCard(
                        recommendation = rec,
                        onWhyTap = { viewModel.showWhyExplanation(rec) },
                    )
                }
            } else if (!planLoading && plan == null && !snapshotLoading) {
                item { PlanUnavailableCard() }
            }

            // ── Suggested Schedule ────────────────────────────────
            if (plan?.scheduleBlocks?.isNotEmpty() == true) {
                item {
                    Spacer(Modifier.height(20.dp))
                    SectionHeader(title = "Suggested Schedule", icon = Icons.Outlined.Schedule)
                    ScheduleSection(
                        blocks = plan!!.scheduleBlocks,
                        onAccept = { viewModel.acceptSchedule() },
                        onModify = { viewModel.modifySchedule() },
                        onIgnore = { viewModel.ignoreSchedule() },
                    )
                }
            }

            // ── Continue Conversation ─────────────────────────────
            item {
                Spacer(Modifier.height(20.dp))
                ContinueConversationCard(
                    onTap = { onNavigateToChat("Good morning! What should I focus on today?") }
                )
                Spacer(Modifier.height(12.dp))
            }
        }

        // ── Why? Bottom Sheet ─────────────────────────────────────
        when (val state = whyState) {
            is AriaTodayViewModel.WhyState.Loading -> WhyLoadingSheet()
            is AriaTodayViewModel.WhyState.Shown -> {
                WhyExplanationSheet(
                    recommendation = state.recommendation,
                    explanation = state.explanation,
                    onDismiss = { viewModel.dismissWhyExplanation() },
                )
            }
            is AriaTodayViewModel.WhyState.Hidden -> Unit
        }
    }
}

// ── Greeting Header ───────────────────────────────────────────────

@Composable
private fun GreetingHeader(
    userName: String,
    snapshot: TodaySnapshot?,
    greeting: String?,
) {
    val timeGreeting = remember {
        val hour = LocalTime.now().hour
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        MaterialTheme.colorScheme.background,
                    )
                )
            )
            .padding(horizontal = 20.dp, vertical = 28.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting
                            ?: "$timeGreeting${if (userName.isNotEmpty()) ", $userName" else ""}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = remember {
                            java.time.LocalDate.now().format(
                                java.time.format.DateTimeFormatter.ofPattern("EEEE, MMMM d")
                            )
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                // Aria orb
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary,
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.AutoAwesome,
                        contentDescription = "Aria",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

// ── Snapshot Section ──────────────────────────────────────────────

@Composable
private fun SnapshotSection(snapshot: TodaySnapshot) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Your Day",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(bottom = 4.dp),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Sleep card
            SnapshotCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Bedtime,
                label = "Sleep",
                value = snapshot.sleepHours?.let { "${"%.1f".format(it)}h" } ?: "—",
                status = if (snapshot.sleepHours != null) CapabilityStatus.CONNECTED else CapabilityStatus.NO_DATA,
                iconTint = MaterialTheme.colorScheme.tertiary,
            )
            // Steps card
            SnapshotCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.DirectionsWalk,
                label = "Steps",
                value = snapshot.steps?.let { "%,d".format(it) } ?: "—",
                status = if (snapshot.steps != null) CapabilityStatus.CONNECTED else CapabilityStatus.NO_DATA,
                iconTint = MaterialTheme.colorScheme.primary,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // Tasks card
            SnapshotCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.CheckCircle,
                label = "Tasks",
                value = "${snapshot.tasksCompleted}/${snapshot.tasksTotal}",
                status = CapabilityStatus.CONNECTED,
                iconTint = MaterialTheme.colorScheme.secondary,
            )
            // Habits card
            SnapshotCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Loop,
                label = "Habits",
                value = "${snapshot.habitsCompleted}/${snapshot.habitsTotal}",
                status = CapabilityStatus.CONNECTED,
                iconTint = MaterialTheme.colorScheme.primary,
            )
        }

        // Email capability — driven by communication sub-snapshot
        val emailCount = snapshot?.communication?.unreadEmailCount
        CapabilityRow(
            icon = Icons.Outlined.Email,
            label = "Email",
            status = if (emailCount != null) CapabilityStatus.CONNECTED else CapabilityStatus.COMING_SOON,
            description = if (emailCount != null) "$emailCount unread" else "AI email summaries coming soon",
        )

        // Upcoming tasks
        if (snapshot.upcomingDueTasks.isNotEmpty()) {
            UpcomingTasksCard(tasks = snapshot.upcomingDueTasks)
        }
    }
}

// ── Capability Status ─────────────────────────────────────────────

enum class CapabilityStatus { CONNECTED, NO_DATA, REQUIRES_PERMISSION, COMING_SOON }

@Composable
private fun SnapshotCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    status: CapabilityStatus,
    iconTint: Color,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                Text(label, style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                StatusDot(status)
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun StatusDot(status: CapabilityStatus) {
    val (color, symbol) = when (status) {
        CapabilityStatus.CONNECTED -> Pair(Color(0xFF4CAF50), "✓")
        CapabilityStatus.NO_DATA -> Pair(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), "–")
        CapabilityStatus.REQUIRES_PERMISSION -> Pair(Color(0xFFFF9800), "🔒")
        CapabilityStatus.COMING_SOON -> Pair(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), "⏳")
    }
    Text(symbol, fontSize = 10.sp, color = color)
}

@Composable
private fun CapabilityRow(
    icon: ImageVector,
    label: String,
    status: CapabilityStatus,
    description: String,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface)
                Text(description, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusDot(status)
        }
    }
}

@Composable
private fun UpcomingTasksCard(tasks: List<String>) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.Schedule, null,
                    tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                Text("Due Soon", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error)
            }
            Spacer(Modifier.height(6.dp))
            tasks.forEach { task ->
                Text("• $task",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(vertical = 1.dp))
            }
        }
    }
}

// ── AI Priorities Section ─────────────────────────────────────────

@Composable
private fun SectionHeader(
    title: String,
    icon: ImageVector,
    isLoading: Boolean = false,
) {
    Row(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.weight(1f),
        )
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
        }
    }
}

@Composable
private fun PriorityCard(
    recommendation: Recommendation,
    onWhyTap: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Priority number badge
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "${recommendation.priority}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    recommendation.text,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (recommendation.rationale.isNotBlank()) {
                    Text(
                        recommendation.rationale,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Why? button
            TextButton(
                onClick = onWhyTap,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    "Why?",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun PlanUnavailableCard() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Outlined.AutoAwesome, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(8.dp))
            Text("Add your Gemini API key in Settings to enable AI priorities.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

// ── Schedule Section ──────────────────────────────────────────────

@Composable
private fun ScheduleSection(
    blocks: List<ScheduleBlock>,
    onAccept: () -> Unit,
    onModify: () -> Unit,
    onIgnore: () -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                blocks.forEach { block ->
                    ScheduleBlockRow(block)
                    if (block != blocks.last()) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 6.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Action buttons
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onAccept,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
            ) {
                Icon(Icons.Outlined.Check, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Accept")
            }
            OutlinedButton(
                onClick = onModify,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Modify")
            }
            TextButton(
                onClick = onIgnore,
                modifier = Modifier.weight(0.7f),
            ) {
                Text("Ignore", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ScheduleBlockRow(block: ScheduleBlock) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "${block.startTime}",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(48.dp),
        )
        Column {
            Text(
                block.activity,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (block.endTime.isNotBlank()) {
                Text(
                    "until ${block.endTime}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

// ── Continue Conversation ─────────────────────────────────────────

@Composable
private fun ContinueConversationCard(onTap: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clickable(onClick = onTap),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                Icons.Outlined.Chat,
                null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                "Ask Aria anything…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Icon(
                Icons.Filled.ArrowForward,
                null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

// ── Skeleton / Loading States ─────────────────────────────────────

@Composable
private fun SnapshotSkeleton() {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(80.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun PriorityCardSkeleton() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)),
    )
}

// ── Why? Sheets ───────────────────────────────────────────────────

@Composable
private fun WhyLoadingSheet() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f)),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Box(
                modifier = Modifier.padding(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        }
    }
}

@Composable
private fun WhyExplanationSheet(
    recommendation: Recommendation,
    explanation: String,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                // Handle
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                        .align(Alignment.CenterHorizontally),
                )

                Spacer(Modifier.height(20.dp))

                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Info, null,
                        tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text("Why Aria recommended this",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                }

                Spacer(Modifier.height(12.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                ) {
                    Text(
                        recommendation.text,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 22.sp,
                )

                Spacer(Modifier.height(24.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Got it")
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/**
 * WinCard — Celebrates a single, high-priority user milestone for the day.
 * Dismissible, visually rich, and keeps users motivated.
 */
@Composable
fun WinCard(
    win: com.arkai.aria.data.wins.Win,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Circle Avatar for Win Emoji
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = win.emoji, fontSize = 22.sp)
            }

            Spacer(modifier = Modifier.width(16.dp))

            // Headlines and Facts
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = win.headline,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = win.supportingFact,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                )
            }

            // Close Action
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss win celebration",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

