package com.arkai.aria.agent.mcp

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * McpManager — HTTP client for Model Context Protocol (MCP).
 *
 * Implements JSON-RPC 2.0 over HTTP:
 *  - tools/list  → discover available tools from a server
 *  - tools/call  → invoke a tool with arguments
 *
 * Used by ToolExecutor to route MCP tool calls to the correct server.
 */
@Singleton
class McpManager @Inject constructor(
    private val okHttpClient: OkHttpClient,
) {
    companion object {
        private const val TAG = "McpManager"
        private val JSON = "application/json".toMediaType()
    }

    /**
     * Connect to an MCP server and list its available tools.
     * Returns updated McpServer with status and discovered tools.
     */
    suspend fun connectAndListTools(server: McpServer): McpServer = withContext(Dispatchers.IO) {
        return@withContext try {
            val tools = listTools(server)
            server.copy(
                status = McpServerStatus.CONNECTED,
                tools = tools,
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to connect to ${server.name}", e)
            server.copy(status = McpServerStatus.ERROR)
        }
    }

    /**
     * List all tools from a server via tools/list JSON-RPC call.
     */
    suspend fun listTools(server: McpServer): List<McpTool> = withContext(Dispatchers.IO) {
        val responseBody = jsonRpcRequest(
            server = server,
            method = "tools/list",
            params = buildJsonObject {},
        )

        val toolsArray = responseBody["result"]
            ?.jsonObject?.get("tools")
            ?.jsonArray ?: return@withContext emptyList()

        toolsArray.mapNotNull { element ->
            try {
                val obj = element.jsonObject
                val name = obj["name"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val description = obj["description"]?.jsonPrimitive?.content ?: ""
                val schemaObj = obj["inputSchema"]?.jsonObject

                val properties = schemaObj?.get("properties")?.jsonObject?.mapValues { (_, v) ->
                    val propObj = v.jsonObject
                    McpPropertySchema(
                        type = propObj["type"]?.jsonPrimitive?.content ?: "string",
                        description = propObj["description"]?.jsonPrimitive?.content ?: "",
                    )
                } ?: emptyMap()

                val required = schemaObj?.get("required")?.jsonArray
                    ?.map { it.jsonPrimitive.content } ?: emptyList()

                McpTool(
                    name = name,
                    description = description,
                    inputSchema = McpInputSchema(properties = properties, required = required),
                    serverUrl = server.url,
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to parse tool", e)
                null
            }
        }
    }

    /**
     * Call a tool on a specific MCP server.
     * Returns the text result of the tool call.
     */
    suspend fun callTool(
        server: McpServer,
        toolName: String,
        arguments: Map<String, String>,
    ): String = withContext(Dispatchers.IO) {
        return@withContext try {
            val params = buildJsonObject {
                put("name", toolName)
                putJsonObject("arguments") {
                    arguments.forEach { (k, v) -> put(k, v) }
                }
            }

            val responseBody = jsonRpcRequest(
                server = server,
                method = "tools/call",
                params = params,
            )

            // Extract text content from result
            val contentArray = responseBody["result"]
                ?.jsonObject?.get("content")
                ?.jsonArray

            contentArray?.joinToString("\n") { item ->
                item.jsonObject["text"]?.jsonPrimitive?.content ?: ""
            } ?: responseBody["result"]?.toString() ?: "No result"
        } catch (e: Exception) {
            Log.e(TAG, "MCP tool call failed: $toolName on ${server.name}", e)
            "MCP tool call failed: ${e.message}"
        }
    }

    private fun jsonRpcRequest(
        server: McpServer,
        method: String,
        params: JsonObject,
    ): JsonObject {
        val requestBody = buildJsonObject {
            put("jsonrpc", "2.0")
            put("id", UUID.randomUUID().toString())
            put("method", method)
            put("params", params)
        }

        val request = Request.Builder()
            .url(server.url)
            .post(requestBody.toString().toRequestBody(JSON))
            .apply {
                if (server.apiKey.isNotBlank()) {
                    header("Authorization", "Bearer ${server.apiKey}")
                }
                header("Content-Type", "application/json")
            }
            .build()

        val response = okHttpClient.newCall(request).execute()
        val bodyStr = response.body?.string() ?: throw Exception("Empty response from MCP server")
        return Json.parseToJsonElement(bodyStr).jsonObject
    }
}
