package com.arkai.aria.ui.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.arkai.aria.agent.AgentLoop
import com.arkai.aria.ui.components.AriaTopAppBar
import com.arkai.aria.ui.components.MenuItem
import com.arkai.aria.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * Screen 6: Chat Assistant — LIVE VERSION
 *
 * Now wired to the real AgentLoop via ChatViewModel:
 * - Messages come from AgentLoop.messages StateFlow
 * - Agent state (thinking, executing, confirmation) drives UI
 * - User input → ViewModel.sendMessage → AgentLoop.processMessage
 * - Confirmation chips → ViewModel.confirmAction / cancelAction
 */
@Composable
fun ChatScreen(
    initialPrompt: String? = null,
    viewModel: ChatViewModel = hiltViewModel(),
    homeViewModel: com.arkai.aria.ui.home.HomeViewModel = hiltViewModel(),
    onNavigateToSettings: () -> Unit = {},
    onNavigateToPlanner: () -> Unit = {},
    onNavigateToHealth: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    onNavigateToRoutines: () -> Unit = {},
    onNavigateToTasks: () -> Unit = {},
    onNavigateToBrowser: () -> Unit = {},
    onMinimize: () -> Unit = {},
) {
    var inputText by remember { mutableStateOf("") }
    val agentState by viewModel.agentState.collectAsState()
    val agentMessages by viewModel.messages.collectAsState()
    val chatMode by viewModel.chatMode.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var isListening by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current

    // Speech recognizer
    val speechLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        isListening = false
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull() ?: ""
            if (spoken.isNotBlank()) {
                inputText = spoken
            }
        }
    }

    // Auto-send pre-filled prompt from shortcuts
    LaunchedEffect(initialPrompt) {
        if (!initialPrompt.isNullOrBlank()) {
            viewModel.sendMessage(initialPrompt)
        }
    }

    // Auto-scroll to bottom when new messages arrive
    LaunchedEffect(agentMessages.size) {
        if (agentMessages.isNotEmpty()) {
            listState.animateScrollToItem(agentMessages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
    ) {
        // ── Drag Handle (Gemini bottom sheet style) ──
        Box(modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp), contentAlignment = Alignment.Center) {
            Box(modifier = Modifier.width(32.dp).height(4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outlineVariant))
        }

        // ── Top Bar Actions ──
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // MCP Settings button
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp),
                onClick = { /* navigate to mcp settings or open modal */ }
            ) {
                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Hub, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("MCP Tools", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            
            IconButton(onClick = { viewModel.resetConversation() }) {
                Icon(Icons.Outlined.RestartAlt, "New chat", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // ── Mode Toggle Pill ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(0.4f), RoundedCornerShape(24.dp))
                    .padding(4.dp),
            ) {
                Row {
                    ModeChip(
                        label = "💬 Chat",
                        selected = chatMode == "assistant",
                        onClick = { viewModel.setChatMode("assistant") },
                    )
                    ModeChip(
                        label = "🤖 Agent",
                        selected = chatMode == "agent",
                        onClick = { viewModel.setChatMode("agent") },
                    )
                }
            }
        }

        // No timestamp or encryption badge to save space and match Gemini overlay

        // ── Message List ──
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
        ) {
            // Welcome message if empty
            // Welcome dashboard if empty
            if (agentMessages.isEmpty()) {
                item { 
                    com.arkai.aria.ui.home.HomeDashboardContent(
                        onNavigateToPlanner = onNavigateToPlanner,
                        onNavigateToHealth = onNavigateToHealth,
                        onNavigateToNotifications = onNavigateToNotifications,
                        onNavigateToSettings = onNavigateToSettings,
                        onNavigateToChatWithPrompt = { viewModel.sendMessage(it) },
                        onNavigateToTasks = onNavigateToTasks,
                        onNavigateToBrowser = onNavigateToBrowser,
                        onNavigateToRoutines = onNavigateToRoutines,
                        viewModel = homeViewModel,
                    )
                }
            }

            items(agentMessages) { message ->
                when (message.role) {
                    "user" -> UserBubble(message)
                    "assistant" -> AssistantBubble(
                        message = message,
                        onConfirm = { viewModel.confirmAction() },
                        onCancel = { viewModel.cancelAction() },
                        isWaitingConfirmation = agentState is AgentLoop.AgentState.WaitingConfirmation,
                        onChipClick = { chip ->
                            // Auto-send chip text as next user message
                            val isConfirm = chip.contains("Confirm", true) || chip.contains("✅", true)
                            val isCancel = chip.contains("Cancel", true) || chip.contains("❌", true)
                            when {
                                isConfirm && agentState is AgentLoop.AgentState.WaitingConfirmation -> viewModel.confirmAction()
                                isCancel && agentState is AgentLoop.AgentState.WaitingConfirmation -> viewModel.cancelAction()
                                else -> viewModel.sendMessage(chip.replace(Regex("^[^ -~]+\\s*"), ""))
                            }
                        },
                    )
                    "thinking" -> ThinkingBubble(message)
                    "tool_result" -> ToolResultBubble(message)
                }
            }

            // Thinking indicator when agent is processing
            if (agentState is AgentLoop.AgentState.Thinking) {
                item { ThinkingIndicator() }
            }
        }

        // ── Execution Status Bar ──
        ExecutionBar(agentState)

        // ── Input Area ──
        ChatInputArea(
            inputText = inputText,
            onInputChange = { inputText = it },
            isProcessing = agentState !is AgentLoop.AgentState.Idle &&
                           agentState !is AgentLoop.AgentState.Error,
            isListening = isListening,
            onSend = {
                if (inputText.isNotBlank()) {
                    val text = inputText.trim()
                    inputText = ""
                    viewModel.sendMessage(text)
                }
            },
            onVoice = {
                if (!isListening) {
                    isListening = true
                    val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Speak to KEDai...")
                    }
                    try {
                        speechLauncher.launch(intent)
                    } catch (_: Exception) {
                        isListening = false
                    }
                }
            },
        )
    }
}

// ═══════════════════════════════════════════════════════════
// SUB-COMPONENTS
// ═══════════════════════════════════════════════════════════

@Composable
private fun ModelBadge(state: AgentLoop.AgentState) {
    val badgeText = when (state) {
        is AgentLoop.AgentState.Thinking -> "Thinking..."
        is AgentLoop.AgentState.Executing -> "Executing"
        is AgentLoop.AgentState.WaitingConfirmation -> "Awaiting approval"
        else -> "On-device"
    }
    val badgeColor = when (state) {
        is AgentLoop.AgentState.Thinking -> MaterialTheme.colorScheme.primary
        is AgentLoop.AgentState.Executing -> MaterialTheme.colorScheme.tertiary
        is AgentLoop.AgentState.WaitingConfirmation -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.secondary
    }

    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(AriaShapes.pillShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Pulsing dot when active
                if (state !is AgentLoop.AgentState.Idle) {
                    val infiniteTransition = rememberInfiniteTransition(label = "badge")
                    val alpha by infiniteTransition.animateFloat(
                        initialValue = 0.4f, targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            tween(800), RepeatMode.Reverse
                        ), label = "pulse",
                    )
                    Box(
                        modifier = Modifier.size(8.dp).clip(CircleShape)
                            .background(badgeColor.copy(alpha = alpha)),
                    )
                } else {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(badgeColor))
                }
                Spacer(Modifier.width(6.dp))
                Text(badgeText, style = AriaTypography.labelSM, color = badgeColor)
            }
        }
    }
}

@Composable
private fun EncryptionBadge() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 40.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier.clip(AriaShapes.pillShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Shield, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("End-to-end encrypted locally", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun WelcomeCard(onSuggestionClick: (String) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(64.dp).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.BlurOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text("How can I help?", style = AriaTypography.displayLG, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(8.dp))
        Text(
            "Ask me to plan your day, send messages,\nmanage your schedule, or control apps.",
            style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )

        Spacer(Modifier.height(24.dp))

        // AI Suggestion Chips (Horizontal Scroll)
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val suggestions = listOf(
                "Plan my day" to Icons.Outlined.CalendarToday,
                "What are my tasks today?" to Icons.Outlined.CheckCircle,
                "Draft a message/email" to Icons.Outlined.Edit,
                "Provide insights and recommendations" to Icons.Outlined.Lightbulb,
                "Health summary" to Icons.Outlined.FavoriteBorder,
                "Schedule tasks" to Icons.Outlined.Timer,
                "Show upcoming events" to Icons.Outlined.Event
            )
            items(suggestions) { (text, icon) ->
                SuggestionChip(text, icon) { onSuggestionClick(text) }
            }
        }
    }
}

@Composable
private fun SuggestionChip(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(AriaShapes.chipShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, AriaShapes.chipShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
            Text(text, style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun ExecutionBar(state: AgentLoop.AgentState) {
    if (state is AgentLoop.AgentState.Executing) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(AriaShapes.chipShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f), AriaShapes.chipShape)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val infiniteTransition = rememberInfiniteTransition(label = "exec")
                    val alpha by infiniteTransition.animateFloat(
                        0.3f, 1f,
                        infiniteRepeatable(tween(600), RepeatMode.Reverse),
                        label = "execPulse",
                    )
                    Box(Modifier.size(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.tertiary.copy(alpha = alpha)))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        state.description.take(45) + if (state.description.length > 45) "..." else "",
                        style = AriaTypography.codeBlock,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatInputArea(
    inputText: String,
    onInputChange: (String) -> Unit,
    isProcessing: Boolean,
    isListening: Boolean = false,
    onSend: () -> Unit,
    onVoice: () -> Unit = {},
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    
    // Pulse animation for listening state
    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "listeningPulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.2f else 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(800, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "pulseScale",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp)
            ) {
                // Attachment Icon
                IconButton(
                    onClick = { android.widget.Toast.makeText(context, "Attach Images/PDFs coming soon", android.widget.Toast.LENGTH_SHORT).show() },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(Icons.Outlined.Add, "Attach File", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
                }
                
                androidx.compose.foundation.text.BasicTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    enabled = !isProcessing,
                    textStyle = AriaTypography.bodyMD.copy(color = MaterialTheme.colorScheme.onSurface),
                    modifier = Modifier.weight(1f).padding(vertical = 16.dp, horizontal = 4.dp).testTag("chat_input").semantics { contentDescription = "ChatInput" },
                    decorationBox = { innerTextField ->
                        if (inputText.isEmpty()) {
                            Text(
                                if (isListening) "Listening..." else if (isProcessing) "Working..." else "Ask me anything...",
                                style = AriaTypography.bodyMD, color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        innerTextField()
                    }
                )

                if (inputText.isBlank()) {
                    IconButton(
                        onClick = { android.widget.Toast.makeText(context, "Camera coming soon", android.widget.Toast.LENGTH_SHORT).show() },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.Outlined.CameraAlt, "Camera", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                    IconButton(
                        onClick = onVoice,
                        modifier = Modifier.size(40.dp).scale(pulseScale)
                    ) {
                        Icon(
                            Icons.Filled.Mic, "Voice", 
                            tint = if (isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary, 
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    IconButton(
                        onClick = onSend,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, "Send", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
// MESSAGE BUBBLES
// ═══════════════════════════════════════════════════════════

@Composable
private fun UserBubble(message: AgentLoop.AgentMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(
            horizontalAlignment = Alignment.End,
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 300.dp)
                    .clip(RoundedCornerShape(20.dp, 20.dp, 4.dp, 20.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            )
                        )
                    )
                    .padding(14.dp),
            ) {
                Text(
                    text = message.content,
                    style = AriaTypography.bodyLG,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            Text(
                text = "Delivered",
                style = AriaTypography.labelSM,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(top = 4.dp, end = 4.dp),
            )
        }
        Spacer(Modifier.width(8.dp))
        // User avatar
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Outlined.Person, null,
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun AssistantBubble(
    message: AgentLoop.AgentMessage,
    onConfirm: () -> Unit = {},
    onCancel: () -> Unit = {},
    isWaitingConfirmation: Boolean = false,
    onChipClick: (String) -> Unit = {},
) {
    var showReasoning by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
    ) {
        // Avatar + Name
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(32.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.BlurOn, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text("KEDai", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .clip(RoundedCornerShape(4.dp, 20.dp, 20.dp, 20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(16.dp),
        ) {
            Column {
                // Reasoning card
                if (!message.reasoning.isNullOrEmpty()) {
                    ReasoningCard(
                        steps = message.reasoning,
                        expanded = showReasoning,
                        onToggle = { showReasoning = !showReasoning },
                    )
                    Spacer(Modifier.height(12.dp))
                }

                Text(text = message.content, style = AriaTypography.bodyLG, color = MaterialTheme.colorScheme.onSurface)

                // Action chips (confirmation or general)
                if (!message.actionChips.isNullOrEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        message.actionChips.forEach { label ->
                            val isConfirm = label.contains("Confirm", ignoreCase = true) ||
                                            label.contains("✅", ignoreCase = true)
                            val isCancel = label.contains("Cancel", ignoreCase = true) ||
                                           label.contains("❌", ignoreCase = true)

                            Box(
                                modifier = Modifier
                                    .clip(AriaShapes.chipShape)
                                    .background(
                                        when {
                                            isConfirm -> MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                            isCancel -> MaterialTheme.colorScheme.error.copy(alpha = 0.1f)
                                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                                        }
                                    )
                                    .border(
                                        1.dp,
                                        when {
                                            isConfirm -> MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                            isCancel -> MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        },
                                        AriaShapes.chipShape,
                                    )
                                    .clickable { onChipClick(label) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    label, style = AriaTypography.labelSM,
                                    color = when {
                                        isConfirm -> MaterialTheme.colorScheme.primary
                                        isCancel -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.primary
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinkingBubble(message: AgentLoop.AgentMessage) {
    // Internal thinking step — displayed differently
    Box(
        modifier = Modifier
            .fillMaxWidth(0.85f)
            .clip(AriaShapes.smallShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f), AriaShapes.smallShape)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Psychology, null, tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(message.content, style = AriaTypography.codeBlock, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ToolResultBubble(message: AgentLoop.AgentMessage) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.85f)
            .clip(AriaShapes.smallShape)
            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.05f))
            .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f), AriaShapes.smallShape)
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Outlined.Terminal, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(message.content, style = AriaTypography.codeBlock, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// ═══════════════════════════════════════════════════════════
// SHARED COMPONENTS
// ═══════════════════════════════════════════════════════════

@Composable
fun ReasoningCard(
    steps: List<String>,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AriaShapes.smallShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), AriaShapes.smallShape)
            .clickable(onClick = onToggle)
            .padding(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.AccountTree, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("See KEDai's reasoning", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp),
            )
        }

        AnimatedVisibility(visible = expanded, enter = expandVertically(), exit = shrinkVertically()) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                steps.forEach { step ->
                    Text(step, style = AriaTypography.codeBlock, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 2.dp))
                }
            }
        }
    }
}

@Composable
fun ThinkingIndicator() {
    val infiniteTransition = rememberInfiniteTransition(label = "thinking")
    val primaryColor = MaterialTheme.colorScheme.primary
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(start = 40.dp, top = 8.dp),
    ) {
        repeat(3) { index ->
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.3f, targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, delayMillis = index * 200),
                    repeatMode = RepeatMode.Reverse,
                ), label = "dot$index",
            )
            Box(
                modifier = Modifier.size(8.dp).clip(CircleShape)
                    .background(primaryColor.copy(alpha = alpha)),
            )
        }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else androidx.compose.ui.graphics.Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style = AriaTypography.labelSM,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
