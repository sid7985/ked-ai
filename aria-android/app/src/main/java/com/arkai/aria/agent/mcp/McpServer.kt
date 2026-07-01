package com.arkai.aria.agent.mcp

import kotlinx.serialization.Serializable

/**
 * McpServer — Data model for a connected MCP server.
 *
 * MCP (Model Context Protocol) allows KEDai to discover and call
 * tools exposed by remote servers via JSON-RPC 2.0 over HTTP.
 */
@Serializable
data class McpServer(
    val id: String,
    val name: String,
    val url: String,            // e.g. https://my-n8n.example.com/mcp
    val apiKey: String = "",    // Bearer token or empty
    val status: McpServerStatus = McpServerStatus.DISCONNECTED,
    val tools: List<McpTool> = emptyList(),
)

@Serializable
enum class McpServerStatus {
    CONNECTED,
    DISCONNECTED,
    ERROR,
    CONNECTING,
}

@Serializable
data class McpTool(
    val name: String,
    val description: String,
    val inputSchema: McpInputSchema = McpInputSchema(),
    val serverUrl: String = "",
)

@Serializable
data class McpInputSchema(
    val type: String = "object",
    val properties: Map<String, McpPropertySchema> = emptyMap(),
    val required: List<String> = emptyList(),
)

@Serializable
data class McpPropertySchema(
    val type: String = "string",
    val description: String = "",
)
