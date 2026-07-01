package com.arkai.aria.ml

import android.util.Log
import com.arkai.aria.BuildConfig
import com.arkai.aria.data.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

/**
 * High-level Gemini client wrapping the Retrofit service.
 *
 * Handles:
 * - Model selection (flash vs pro)
 * - API key injection
 * - Function call extraction from responses
 * - Error handling with retry and fallback
 */
@Singleton
class GeminiClient @Inject constructor(
    private val apiService: GeminiApiService,
    private val userPreferences: UserPreferences,
) {
    companion object {
        private const val TAG = "GeminiClient"
        const val MODEL_FLASH = "gemini-3.5-flash"
        const val MODEL_PRO = "gemini-1.5-pro"
    }

    /**
     * Send a chat request with optional function calling tools.
     * Returns the raw GeminiResponse for the agent loop to process.
     */
    suspend fun chat(
        contents: List<Content>,
        systemInstruction: Content? = null,
        tools: List<Tool>? = null,
        model: String = MODEL_FLASH,
        config: GenerationConfig = GenerationConfig(),
    ): GeminiResponse {
        val request = GeminiRequest(
            contents = contents,
            systemInstruction = systemInstruction,
            tools = tools,
            generationConfig = config,
        )

        val apiKey = userPreferences.geminiApiKey.first().takeIf { it.isNotBlank() } ?: BuildConfig.GEMINI_API_KEY

        return try {
            val response = apiService.generateContent(model, apiKey, request)
            Log.d(TAG, "Gemini Response RAW: $response")

            if (response.error != null) {
                Log.e(TAG, "Gemini error: ${response.error.message}")
                if (model == MODEL_FLASH) {
                    Log.w(TAG, "Falling back to $MODEL_PRO")
                    return apiService.generateContent(MODEL_PRO, apiKey, request)
                }
            }

            response
        } catch (e: Exception) {
            Log.e(TAG, "Gemini request failed", e)
            GeminiResponse(
                error = GeminiError(
                    code = -1,
                    message = e.message ?: "Unknown error",
                    status = "NETWORK_ERROR",
                ),
            )
        }
    }

    fun extractText(response: GeminiResponse): String? {
        return response.candidates?.firstOrNull()?.content?.parts?.firstOrNull { it.text != null }?.text
    }

    fun extractFunctionCalls(response: GeminiResponse): List<FunctionCall> {
        return response.candidates?.firstOrNull()?.content?.parts?.mapNotNull { it.functionCall } ?: emptyList()
    }

    fun buildFunctionResponsePart(functionName: String, result: Map<String, Any>): Part {
        val jsonResult = result.mapValues { (_, v) ->
            when (v) {
                is String -> JsonPrimitive(v)
                is Int -> JsonPrimitive(v)
                is Long -> JsonPrimitive(v)
                is Double -> JsonPrimitive(v)
                is Boolean -> JsonPrimitive(v)
                else -> JsonPrimitive(v.toString())
            }
        }
        return Part(
            functionResponse = FunctionResponse(
                name = functionName,
                response = jsonResult,
            )
        )
    }
}
