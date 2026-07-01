package com.arkai.aria.agent

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Global singleton to broadcast the agent's current task status.
 * This is used to drive the floating overlay when KEDai is operating outside the app.
 */
object AgentStatusNotifier {
    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    fun updateStatus(message: String?) {
        _status.value = message
    }
}
