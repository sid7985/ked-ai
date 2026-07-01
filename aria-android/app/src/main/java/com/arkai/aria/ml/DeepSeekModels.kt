package com.arkai.aria.ml

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * DeepSeek API models — OpenAI-compatible chat completions format.
 * Base URL: https://api.deepseek.com/
 *
 * Used as an alternative cloud LLM when Gemini is unavailable
 * or for specific reasoning tasks where DeepSeek R1 excels.
 */

@Serializable
data class DeepSeekRequest(
    val model: String = "deepseek-chat",
    val messages: List<DeepSeekMessage>,
    val tools: List<DeepSeekTool>? = null,
    @SerialName("tool_choice") val toolChoice: String? = "auto",
    val temperature: Float = 0.7f,
    @SerialName("max_tokens") val maxTokens: Int = 4096,
    val stream: Boolean = false,
)

@Serializable
data class DeepSeekMessage(
    val role: String, // system, user, assistant, tool
    val content: String? = null,
    @SerialName("tool_calls") val toolCalls: List<DeepSeekToolCall>? = null,
    @SerialName("tool_call_id") val toolCallId: String? = null,
)

@Serializable
data class DeepSeekTool(
    val type: String = "function",
    val function: DeepSeekFunction,
)

@Serializable
data class DeepSeekFunction(
    val name: String,
    val description: String,
    val parameters: kotlinx.serialization.json.JsonObject,
)

@Serializable
data class DeepSeekToolCall(
    val id: String,
    val type: String = "function",
    val function: DeepSeekFunctionCall,
)

@Serializable
data class DeepSeekFunctionCall(
    val name: String,
    val arguments: String, // JSON string
)

@Serializable
data class DeepSeekResponse(
    val id: String? = null,
    val choices: List<DeepSeekChoice>? = null,
    val error: DeepSeekError? = null,
)

@Serializable
data class DeepSeekChoice(
    val message: DeepSeekMessage? = null,
    @SerialName("finish_reason") val finishReason: String? = null,
)

@Serializable
data class DeepSeekError(
    val message: String? = null,
    val type: String? = null,
)
