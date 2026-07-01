package com.arkai.aria.agent

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.arkai.aria.ml.GeminiClient
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Model Router — decides between on-device and cloud LLM.
 *
 * Decision matrix:
 * ┌──────────────────┬─────────────┬───────────────┐
 * │ Scenario         │ Online      │ Offline       │
 * ├──────────────────┼─────────────┼───────────────┤
 * │ Simple intent    │ Gemini Nano │ Gemini Nano   │
 * │ Quick reply      │ Gemini Nano │ Gemini Nano   │
 * │ Health analysis  │ Gemini Nano │ Gemini Nano   │
 * │ Complex planning │ Gemini Flash│ Nano fallback │
 * │ Multi-step task  │ Gemini Flash│ Nano fallback │
 * │ Deep analysis    │ Gemini Pro  │ Flash fallback│
 * │ Trajectory eval  │ Gemini Pro  │ Not available │
 * └──────────────────┴─────────────┴───────────────┘
 *
 * Sprint 1-8: Cloud only (Flash → Pro fallback)
 * Sprint 9+: Hybrid with on-device Gemini Nano
 */
@Singleton
class ModelRouter @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    enum class ModelTier {
        NANO,   // On-device (Sprint 9+)
        FLASH,  // Cloud — fast, cheap
        PRO,    // Cloud — powerful, expensive
    }

    enum class TaskComplexity {
        SIMPLE,   // Intent classification, quick replies
        MODERATE, // Standard planning, function calling
        COMPLEX,  // Multi-step reasoning, deep analysis
    }

    /**
     * Select the appropriate model for a given task.
     */
    fun selectModel(complexity: TaskComplexity): String {
        val isOnline = isNetworkAvailable()

        return when {
            // Simple tasks → try Nano first (when available), else Flash
            complexity == TaskComplexity.SIMPLE && isOnline -> GeminiClient.MODEL_FLASH
            complexity == TaskComplexity.SIMPLE && !isOnline -> GeminiClient.MODEL_FLASH // TODO: Nano

            // Moderate → Flash
            complexity == TaskComplexity.MODERATE && isOnline -> GeminiClient.MODEL_FLASH
            complexity == TaskComplexity.MODERATE && !isOnline -> GeminiClient.MODEL_FLASH // TODO: Nano

            // Complex → Pro
            complexity == TaskComplexity.COMPLEX && isOnline -> GeminiClient.MODEL_PRO
            complexity == TaskComplexity.COMPLEX && !isOnline -> GeminiClient.MODEL_FLASH // Fallback

            else -> GeminiClient.MODEL_FLASH
        }
    }

    /**
     * Classify task complexity from user input.
     * Simple heuristic for now — will be replaced by Nano classifier in Sprint 9.
     */
    fun classifyComplexity(userInput: String): TaskComplexity {
        val input = userInput.lowercase()

        // Complex: multi-step, planning, analysis
        val complexKeywords = listOf(
            "plan my day", "optimize", "analyze", "compare",
            "workflow", "routine", "step by step", "research",
        )
        if (complexKeywords.any { input.contains(it) }) return TaskComplexity.COMPLEX

        // Moderate: actions that need function calling
        val moderateKeywords = listOf(
            "send", "open", "create", "schedule", "set reminder",
            "search", "find", "message", "email", "call",
        )
        if (moderateKeywords.any { input.contains(it) }) return TaskComplexity.MODERATE

        // Simple: questions, greetings, confirmations
        return TaskComplexity.SIMPLE
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
