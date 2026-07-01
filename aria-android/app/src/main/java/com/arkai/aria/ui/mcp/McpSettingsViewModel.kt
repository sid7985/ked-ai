package com.arkai.aria.ui.mcp

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arkai.aria.agent.mcp.McpManager
import com.arkai.aria.agent.mcp.McpServer
import com.arkai.aria.agent.mcp.McpServerStatus
import com.arkai.aria.data.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class McpSettingsViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
    private val mcpManager: McpManager,
) : ViewModel() {

    private val json = Json { ignoreUnknownKeys = true }

    val servers: StateFlow<List<McpServer>> = userPreferences.mcpServersJson
        .map { jsonStr ->
            runCatching { json.decodeFromString<List<McpServer>>(jsonStr) }.getOrDefault(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _connecting = MutableStateFlow<String?>(null)
    val connecting: StateFlow<String?> = _connecting.asStateFlow()

    fun addServer(name: String, url: String, apiKey: String) {
        val server = McpServer(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            url = url.trim(),
            apiKey = apiKey.trim(),
            status = McpServerStatus.CONNECTING,
        )
        viewModelScope.launch {
            val currentList = servers.value.toMutableList()
            currentList.add(server)
            saveServers(currentList)

            // Connect and discover tools
            _connecting.value = server.id
            val connected = mcpManager.connectAndListTools(server)
            val updated = currentList.map { if (it.id == server.id) connected else it }
            saveServers(updated)
            _connecting.value = null
        }
    }

    fun removeServer(serverId: String) {
        viewModelScope.launch {
            val updated = servers.value.filter { it.id != serverId }
            saveServers(updated)
        }
    }

    fun testServer(serverId: String) {
        viewModelScope.launch {
            val server = servers.value.find { it.id == serverId } ?: return@launch
            _connecting.value = serverId
            val updated = mcpManager.connectAndListTools(server)
            val newList = servers.value.map { if (it.id == serverId) updated else it }
            saveServers(newList)
            _connecting.value = null
        }
    }

    private suspend fun saveServers(list: List<McpServer>) {
        userPreferences.setMcpServersJson(json.encodeToString(list))
    }
}
