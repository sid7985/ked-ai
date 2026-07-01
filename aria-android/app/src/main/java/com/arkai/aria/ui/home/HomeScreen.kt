package com.arkai.aria.ui.home

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.arkai.aria.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import com.arkai.aria.ui.home.EmailTriageSheet
import com.arkai.aria.ui.home.FocusBlockSheet

/**
 * Gemini-Style Home Screen
 *
 * Layout:
 *  - Full-bleed animated gradient background
 *  - Centered greeting (multicolor "Good morning, Name")
 *  - Large glowing chat input bar
 *  - AI-generated suggestion chips
 *  - Recent conversations list
 */
@Composable
fun HomeDashboardContent(
    onNavigateToPlanner: () -> Unit = {},
    onNavigateToHealth: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onNavigateToAuditLog: () -> Unit = {},
    onNavigateToChatWithPrompt: (String) -> Unit = {},
    onNavigateToSearch: (String) -> Unit = {},
    onNavigateToTasks: () -> Unit = {},
    onNavigateToBrowser: () -> Unit = {},
    onNavigateToRoutines: () -> Unit = {},
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val userName by viewModel.userName.collectAsState()
    val recentActions by viewModel.recentActions.collectAsState()
    val context = androidx.compose.ui.platform.LocalContext.current
    var showEmailTriage by remember { mutableStateOf(false) }
    var showFocusBlock by remember { mutableStateOf(false) }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    // Animated shimmer for gradient background
    val infiniteTransition = rememberInfiniteTransition(label = "bg")
    val shimmerAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            tween(3000, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "shimmer"
    )

    // Pulsing glow for input bar
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(
            tween(2000, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "glow"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Gradient background
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = shimmerAlpha * 0.15f),
                            MaterialTheme.colorScheme.background,
                            MaterialTheme.colorScheme.background,
                        )
                    )
                )
        )

        // Ambient glow orb (top-left)
        Box(
            modifier = Modifier
                .size(300.dp)
                .offset(x = (-60).dp, y = (-60).dp)
                .blur(80.dp)
                .background(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.08f * shimmerAlpha),
                    CircleShape
                )
        )

        // Ambient glow orb (top-right)
        Box(
            modifier = Modifier
                .size(200.dp)
                .align(Alignment.TopEnd)
                .offset(x = 40.dp, y = 20.dp)
                .blur(60.dp)
                .background(
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.06f * shimmerAlpha),
                    CircleShape
                )
        )

        Column(
            modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp),
        ) {
            // Top bar
            Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "KEDai",
                        style = AriaTypography.labelSM.copy(fontSize = 13.sp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = onNavigateToNotifications) {
                            Icon(Icons.Outlined.Notifications, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                        }
                        IconButton(onClick = onNavigateToRoutines) {
                            Icon(Icons.Outlined.AutoGraph, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                        }
                        IconButton(onClick = onNavigateToSettings) {
                            Box(
                                modifier = Modifier.size(32.dp).clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    userName.take(1).uppercase(),
                                    style = AriaTypography.labelSM,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                }

            // Greeting
            Spacer(Modifier.height(24.dp))
            Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) {
                                append("$greeting, ")
                            }
                            withStyle(SpanStyle(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.tertiary,
                                    )
                                )
                            )) {
                                append(userName.ifBlank { "there" })
                            }
                        },
                        style = AriaTypography.displayXL.copy(fontSize = 30.sp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = SimpleDateFormat("EEEE, MMMM d", Locale.US).format(Date()),
                        style = AriaTypography.bodyMD,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

            // Animated Avatar
            Spacer(Modifier.height(16.dp))
            com.arkai.aria.ui.components.AnimatedAvatar(
                    agentState = com.arkai.aria.agent.AgentLoop.AgentState.Idle,
                    modifier = Modifier.fillMaxWidth()
                )


            // Suggestion chips
            Spacer(Modifier.height(20.dp))
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text(
                        "Try asking",
                        style = AriaTypography.labelSM,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val suggestions = listOf(
                        "Plan my day" to Icons.Outlined.CalendarToday,
                        "Triage emails" to Icons.Outlined.Email,
                        "Start focus block" to Icons.Outlined.Timer,
                        "Health check" to Icons.Outlined.FavoriteBorder,
                        "Quick note" to Icons.Outlined.Edit,
                        "Search the web" to Icons.Outlined.Search,
                    )
                    items(suggestions) { (text, icon) ->
                        SuggestionPill(
                            text = text,
                            icon = icon,
                            onClick = { 
                                when {
                                    text.contains("Triage emails") -> showEmailTriage = true
                                    text.contains("Plan my day") -> onNavigateToPlanner()
                                    text.contains("Start focus") -> showFocusBlock = true
                                    text.contains("Health check") -> onNavigateToHealth()
                                    else -> onNavigateToChatWithPrompt(text)
                                }
                            },
                        )
                    }
                }

            // Quick actions row
            Spacer(Modifier.height(24.dp))
            Text(
                    "Quick Actions",
                    style = AriaTypography.labelSM,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    QuickActionTile(
                        icon = Icons.Outlined.CalendarToday,
                        label = "Day Plan",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToPlanner,
                    )
                    QuickActionTile(
                        icon = Icons.Outlined.CheckCircle,
                        label = "Tasks",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToTasks,
                    )
                    QuickActionTile(
                        icon = Icons.Outlined.Flight,
                        label = "Flight",
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToChatWithPrompt("Open Chrome and book a flight to Tokyo") }
                    )
                    QuickActionTile(
                        icon = Icons.Outlined.Public,
                        label = "Browser",
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToBrowser,
                    )
                }

            // Recent activity
            if (recentActions.isNotEmpty()) {
                Spacer(Modifier.height(24.dp))
                Text(
                        "Recent Activity",
                        style = AriaTypography.labelSM,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                
                recentActions.take(5).forEach { action ->
                    RecentActivityRow(
                        icon = when (action.actionCategory) {
                            "communication" -> Icons.Outlined.ChatBubbleOutline
                            "calendar" -> Icons.Outlined.Event
                            "health" -> Icons.Outlined.FavoriteBorder
                            "browser" -> Icons.Outlined.Public
                            else -> Icons.Outlined.Bolt
                        },
                        title = action.actionType.replace("_", " ").replaceFirstChar { it.uppercase() },
                        subtitle = action.outputJson?.take(55) ?: "Completed",
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                    )
                }
            } else {
                Spacer(Modifier.height(24.dp))
                EmptyActivityCard()
            }
        }
    }

    if (showEmailTriage) {
        EmailTriageSheet(
            onDismiss = { showEmailTriage = false },
            onDelegateToAgent = { 
                showEmailTriage = false
                onNavigateToChatWithPrompt("Triage my emails") 
            }
        )
    }

    if (showFocusBlock) {
        FocusBlockSheet(
            onDismiss = { showFocusBlock = false },
            onStartFocus = { minutes ->
                showFocusBlock = false
                onNavigateToChatWithPrompt("Start a focus block for $minutes minutes")
            }
        )
    }
}

@Composable
private fun SuggestionPill(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(0.4f), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Text(text, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun QuickActionTile(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text(label, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RecentActivityRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EmptyActivityCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(12.dp))
            Text("No activity yet", style = AriaTypography.bodyLG, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text("Ask KEDai something to get started", style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
