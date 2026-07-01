package com.arkai.aria.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arkai.aria.agent.AgentLoop
import com.arkai.aria.data.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Chat ViewModel — bridges the AgentLoop to the Chat UI.
 *
 * Exposes:
 * - Agent state (idle, thinking, executing, waiting confirmation)
 * - Message history
 * - Chat mode: "assistant" (plain AI chat) | "agent" (full ReAct loop)
 * - User actions (send, confirm, cancel, toggle mode)
 */
@HiltViewModel
class ChatViewModel @Inject constructor(
    private val agentLoop: AgentLoop,
    private val userPreferences: UserPreferences,
) : ViewModel() {

    val agentState = agentLoop.state.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AgentLoop.AgentState.Idle,
    )

    val messages = agentLoop.messages.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    /** "assistant" = plain conversational AI; "agent" = full tool-use ReAct loop */
    val chatMode: StateFlow<String> = userPreferences.chatMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "assistant")

    fun sendMessage(text: String) {
        viewModelScope.launch {
            agentLoop.processMessage(text)
        }
    }

    fun confirmAction() {
        viewModelScope.launch {
            agentLoop.confirmAction()
        }
    }

    fun cancelAction() {
        viewModelScope.launch {
            agentLoop.cancelAction()
        }
    }

    fun resetConversation() {
        agentLoop.reset()
    }

    fun toggleChatMode() {
        viewModelScope.launch {
            val current = userPreferences.chatMode.first()
            userPreferences.setChatMode(if (current == "agent") "assistant" else "agent")
        }
    }

    fun setChatMode(mode: String) {
        viewModelScope.launch {
            userPreferences.setChatMode(mode)
        }
    }
}
