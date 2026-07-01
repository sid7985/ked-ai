package com.arkai.aria.ml

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Gemini API data models for the generativelanguage.googleapis.com REST API.
 * Supports function calling (tool use) which is the core of the ReAct loop.
 */

// ═══════════════════════════════════════════════════════════════
// Request Models
// ═══════════════════════════════════════════════════════════════

@Serializable
data class GeminiRequest(
    val contents: List<Content>,
    val tools: List<Tool>? = null,
    @SerialName("system_instruction") val systemInstruction: Content? = null,
    @SerialName("generation_config") val generationConfig: GenerationConfig? = null,
)

@Serializable
data class Content(
    val role: String? = null, // "user", "model", "system"
    val parts: List<Part>,
)

@Serializable
data class Part(
    val text: String? = null,
    @SerialName("inlineData") val inlineData: InlineData? = null,
    @SerialName("functionCall") val functionCall: FunctionCall? = null,
    @SerialName("functionResponse") val functionResponse: FunctionResponse? = null,
    @SerialName("thoughtSignature") val thoughtSignature: String? = null,
)

@Serializable
data class InlineData(
    @SerialName("mimeType") val mimeType: String,
    val data: String,
)

@Serializable
data class FunctionCall(
    val name: String,
    val args: Map<String, kotlinx.serialization.json.JsonElement> = emptyMap(),
)

@Serializable
data class FunctionResponse(
    val name: String,
    val response: Map<String, kotlinx.serialization.json.JsonElement>,
)

@Serializable
data class GenerationConfig(
    val temperature: Float = 0.7f,
    @SerialName("top_p") val topP: Float = 0.95f,
    @SerialName("top_k") val topK: Int = 40,
    @SerialName("max_output_tokens") val maxOutputTokens: Int = 4096,
)

// ═══════════════════════════════════════════════════════════════
// Tool / Function Declaration
// ═══════════════════════════════════════════════════════════════

@Serializable
data class Tool(
    @SerialName("function_declarations") val functionDeclarations: List<FunctionDeclaration>,
)

@Serializable
data class FunctionDeclaration(
    val name: String,
    val description: String,
    val parameters: ParameterSchema,
)

@Serializable
data class ParameterSchema(
    val type: String = "OBJECT",
    val properties: Map<String, PropertySchema> = emptyMap(),
    val required: List<String> = emptyList(),
)

@Serializable
data class PropertySchema(
    val type: String, // STRING, INTEGER, BOOLEAN, NUMBER, ARRAY
    val description: String,
    val enum: List<String>? = null,
)

// ═══════════════════════════════════════════════════════════════
// Response Models
// ═══════════════════════════════════════════════════════════════

@Serializable
data class GeminiResponse(
    val candidates: List<Candidate>? = null,
    val error: GeminiError? = null,
)

@Serializable
data class Candidate(
    val content: Content? = null,
    @SerialName("finishReason") val finishReason: String? = null,
)

@Serializable
data class GeminiError(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null,
)
