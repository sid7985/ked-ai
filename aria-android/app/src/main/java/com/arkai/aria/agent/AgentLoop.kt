package com.arkai.aria.agent

import android.util.Log
import com.arkai.aria.data.db.dao.ActionLogDao
import com.arkai.aria.data.db.dao.AuditLogDao
import com.arkai.aria.data.db.entities.ActionLogEntity
import com.arkai.aria.data.db.entities.AuditLogEntity
import com.arkai.aria.data.UserPreferences
import com.arkai.aria.ml.*
import com.arkai.aria.perception.AriaAccessibilityService
import com.arkai.aria.perception.ScreenshotHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

/**
 * ARIA ReAct Agent Loop — The cognitive core.
 *
 * Implements the ReAct (Reasoning + Acting) cycle:
 *   1. OBSERVE  → Capture screen state + user request
 *   2. THINK    → LLM reasons about what to do (may emit function calls)
 *   3. ACT      → Execute function calls locally on device
 *   4. OBSERVE  → Feed results back to LLM
 *   5. REPEAT   → Until task complete or max steps reached
 *
 * Key safety features:
 * - Human-in-the-loop: destructive actions require user confirmation
 * - Max step limit (10) prevents infinite loops
 * - Every action logged to ActionLog and AuditLog tables
 * - Banking/payment apps excluded at perception layer
 */
@Singleton
class AgentLoop @Inject constructor(
    private val geminiClient: GeminiClient,
    private val contextManager: ContextManager,
    private val toolExecutor: ToolExecutor,
    private val actionLogDao: ActionLogDao,
    private val auditLogDao: AuditLogDao,
    private val userPreferences: UserPreferences,
) {
    companion object {
        private const val TAG = "AgentLoop"
        private const val MAX_STEPS = 10
    }

    /** Observable state for the UI to react to */
    sealed class AgentState {
        data object Idle : AgentState()
        data object Thinking : AgentState()
        data class Executing(val toolName: String, val description: String) : AgentState()
        data class WaitingConfirmation(val action: PendingAction) : AgentState()
        data class Responding(val text: String) : AgentState()
        data class Error(val message: String) : AgentState()
    }

    data class PendingAction(
        val toolName: String,
        val args: Map<String, String>,
        val description: String,
    )

    data class AgentMessage(
        val role: String, // "user", "assistant", "thinking", "tool_result"
        val content: String,
        val reasoning: List<String>? = null,
        val actionChips: List<String>? = null,
    )

    private val _state = MutableStateFlow<AgentState>(AgentState.Idle)
    val state: StateFlow<AgentState> = _state.asStateFlow()

    private val _messages = MutableStateFlow<List<AgentMessage>>(emptyList())
    val messages: StateFlow<List<AgentMessage>> = _messages.asStateFlow()

    private var pendingAction: PendingAction? = null
    @Volatile private var shouldStop = false

    /**
     * Stop the current execution loop safely.
     */
    fun stop() {
        shouldStop = true
        _state.value = AgentState.Idle
        addMessage(AgentMessage("assistant", "Agent stopped by user."))
    }

    /**
     * Process a user message through the ReAct loop.
     * In "assistant" mode: skip tools, device access, and ReAct — pure conversational AI.
     * In "agent" mode: full ReAct loop with tool execution.
     */
    suspend fun processMessage(userInput: String) {
        shouldStop = false
        // Add user message
        addMessage(AgentMessage("user", userInput))
        contextManager.saveMessage("user", userInput)

        _state.value = AgentState.Thinking

        // Check current chat mode
        val mode = userPreferences.chatMode.first()

        if (mode == "assistant") {
            // ASSISTANT MODE: plain conversational response — no tools, no screen capture
            val (systemInstruction, history) = contextManager.buildContext(screenState = null)
            val fullHistory = history + Content(role = "user", parts = listOf(Part(text = userInput)))
            val response = geminiClient.chat(
                contents = fullHistory,
                systemInstruction = systemInstruction,
                tools = null, // No tools in assistant mode
            )
            val text = geminiClient.extractText(response) ?: "I'm here to help. What would you like to know?"
            contextManager.saveMessage("assistant", text)
            addMessage(AgentMessage(
                role = "assistant",
                content = text,
                actionChips = parseChoices(text),
            ))
            _state.value = AgentState.Idle
            return
        }

        // Capture current screen state if accessibility service is running
        val screenState = AriaAccessibilityService.instance?.captureScreenState()

        // Build context
        val (systemInstruction, history) = contextManager.buildContext(screenState = screenState)

        // Add the new user message to history
        val userParts = mutableListOf<Part>(Part(text = userInput))
        
        // Take a screenshot if accessibility service is running AND vision mode is enabled
        val visionEnabled = userPreferences.visionModeEnabled.first()
        if (visionEnabled) {
            AriaAccessibilityService.instance?.let { service ->
                val base64Image = ScreenshotHelper.captureScreenshotBase64(service)
                if (base64Image != null) {
                    Log.d(TAG, "Captured screenshot for vision context")
                    userParts.add(Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64Image)))
                }
            }
        }

        val fullHistory = history + Content(
            role = "user",
            parts = userParts,
        )

        // ReAct loop
        var step = 0
        var currentHistory = fullHistory
        val reasoningSteps = mutableListOf<String>()

        while (step < MAX_STEPS) {
            if (shouldStop) {
                Log.d(TAG, "AgentLoop stopped by user flag")
                return
            }

            step++
            Log.d(TAG, "ReAct step $step / $MAX_STEPS")

            // THINK — send to LLM
            val response = geminiClient.chat(
                contents = currentHistory,
                systemInstruction = systemInstruction,
                tools = ToolRegistry.geminiTools,
            )

            // Check for errors
            if (response.error != null) {
                val errorMsg = response.error.message ?: "Unknown AI error"
                _state.value = AgentState.Error(errorMsg)
                addMessage(AgentMessage("assistant", "Sorry, I encountered an error: $errorMsg"))
                return
            }

            if (shouldStop) return

            // Extract response parts
            val functionCalls = geminiClient.extractFunctionCalls(response)
            val textResponse = geminiClient.extractText(response)

            // If LLM returned text only (no function calls), we're done
            if (functionCalls.isEmpty()) {
                val finalText = textResponse ?: "I'm not sure how to help with that."
                contextManager.saveMessage("assistant", finalText)
                addMessage(AgentMessage(
                    role = "assistant",
                    content = finalText,
                    reasoning = if (reasoningSteps.isNotEmpty()) reasoningSteps.toList() else null,
                    actionChips = parseChoices(finalText),
                ))
                _state.value = AgentState.Idle
                AgentStatusNotifier.updateStatus(null)
                return
            }

            // ACT — execute function calls
            val functionResponseParts = mutableListOf<Part>()

            for (functionCall in functionCalls) {
                if (shouldStop) return

                val toolName = functionCall.name
                val args = functionCall.args.mapValues { it.value.jsonPrimitive.content }

                Log.d(TAG, "Executing tool: $toolName with args: $args")
                reasoningSteps.add("> calling $toolName(${args.entries.joinToString { "${it.key}=${it.value}" }})")
                val description = toolExecutor.describeAction(toolName, args)
                _state.value = AgentState.Executing(toolName, description)
                AgentStatusNotifier.updateStatus(description)

                // Check if action needs user confirmation
                if (toolExecutor.requiresConfirmation(toolName)) {
                    val description = toolExecutor.describeAction(toolName, args)
                    pendingAction = PendingAction(toolName, args, description)
                    _state.value = AgentState.WaitingConfirmation(pendingAction!!)
                    AgentStatusNotifier.updateStatus(null)

                    // Pause and wait for user confirmation
                    // The UI will call confirmAction() or cancelAction()
                    addMessage(AgentMessage(
                        role = "assistant",
                        content = "I need your confirmation to proceed:\n\n**$description**",
                        reasoning = reasoningSteps.toList(),
                        actionChips = listOf("✅ Confirm", "❌ Cancel"),
                    ))
                    return
                }

                // Execute the tool
                val result = executeAndLog(toolName, args)
                if (shouldStop) return
                
                reasoningSteps.add("> result: ${result.take(200)}")

                // Build function response for next LLM turn
                functionResponseParts.add(
                    geminiClient.buildFunctionResponsePart(toolName, mapOf("result" to result))
                )
                AgentStatusNotifier.updateStatus(null)
            }

            // OBSERVE — feed results back to LLM
            // Add the model's function call response
            val modelContent = response.candidates?.firstOrNull()?.content ?: Content(
                role = "model",
                parts = functionCalls.map { Part(functionCall = it) },
            )

            // Add tool results
            val toolContent = Content(
                role = "user",
                parts = functionResponseParts,
            )

            currentHistory = currentHistory + modelContent + toolContent
        }

        // Max steps reached
        _state.value = AgentState.Error("Max steps ($MAX_STEPS) reached")
        addMessage(AgentMessage(
            "assistant",
            "I've reached the maximum number of steps. Here's what I've done so far.",
            reasoning = reasoningSteps,
        ))
    }

    /**
     * User confirmed a pending action.
     */
    suspend fun confirmAction() {
        val action = pendingAction ?: return
        pendingAction = null

        _state.value = AgentState.Executing(action.toolName, action.description)
        val result = executeAndLog(action.toolName, action.args, userConfirmed = true)

        addMessage(AgentMessage("assistant", "Done! $result"))
        contextManager.saveMessage("assistant", "Done! $result")
        _state.value = AgentState.Idle
    }

    /**
     * User cancelled a pending action.
     */
    suspend fun cancelAction() {
        val action = pendingAction ?: return
        pendingAction = null

        logAction(action.toolName, "Communication", "cancelled", action.args.toString(), "Cancelled by user")
        addMessage(AgentMessage("assistant", "Action cancelled. What else can I help with?"))
        contextManager.saveMessage("assistant", "Action cancelled.")
        _state.value = AgentState.Idle
    }

    /**
     * Execute a tool and log the result.
     */
    private suspend fun executeAndLog(
        toolName: String,
        args: Map<String, String>,
        userConfirmed: Boolean = false,
    ): String {
        val startTime = System.currentTimeMillis()

        return try {
            val result = toolExecutor.execute(toolName, args)
            val duration = System.currentTimeMillis() - startTime

            logAction(
                toolName = toolName,
                category = toolExecutor.getCategory(toolName),
                status = "success",
                input = args.toString(),
                output = result,
                userConfirmed = userConfirmed,
                durationMs = duration,
            )

            result
        } catch (e: Exception) {
            val duration = System.currentTimeMillis() - startTime
            val errorMsg = e.message ?: "Unknown error"

            logAction(
                toolName = toolName,
                category = toolExecutor.getCategory(toolName),
                status = "failed",
                input = args.toString(),
                output = null,
                error = errorMsg,
                durationMs = duration,
            )

            "Error executing $toolName: $errorMsg"
        }
    }

    private suspend fun logAction(
        toolName: String,
        category: String,
        status: String,
        input: String,
        output: String?,
        error: String? = null,
        userConfirmed: Boolean = false,
        durationMs: Long? = null,
    ) {
        actionLogDao.insert(
            ActionLogEntity(
                actionType = toolName,
                actionCategory = category,
                status = status,
                inputJson = input,
                outputJson = output,
                errorMessage = error,
                userConfirmed = userConfirmed,
                executionTimeMs = durationMs,
            )
        )

        auditLogDao.insert(
            AuditLogEntity(
                eventType = "action_executed",
                eventCategory = "automation",
                description = "$toolName: $status",
                detailsJson = """{"tool":"$toolName","status":"$status","input":"$input"}""",
                userInitiated = userConfirmed,
            )
        )
    }

    private fun addMessage(message: AgentMessage) {
        _messages.value = _messages.value + message
    }

    /**
     * Parse AI response text for numbered/lettered choices or Yes/No options.
     * Returns a list of quick-reply chips if choices are detected.
     */
    private fun parseChoices(text: String): List<String>? {
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }

        // Detect numbered list: "1. Option", "2. Option"
        val numberedOptions = lines.filter { it.matches(Regex("""^\d+\.\s+.+""")) }
            .take(4)
            .map { it.replace(Regex("""^\d+\.\s+"""), "").take(40) }
        if (numberedOptions.size >= 2) return numberedOptions

        // Detect A/B/C lettered list
        val letteredOptions = lines.filter { it.matches(Regex("""^[A-Da-d][.):]\s+.+""")) }
            .take(4)
            .map { it.replace(Regex("""^[A-Da-d][.):]\s+"""), "").take(40) }
        if (letteredOptions.size >= 2) return letteredOptions

        // Detect Yes/No question pattern in last sentence
        val lastSentence = text.trimEnd().substringAfterLast('.').trim()
        if (lastSentence.contains("?") &&
            (text.contains("yes or no", ignoreCase = true) ||
             text.contains("would you like", ignoreCase = true) ||
             text.contains("shall i", ignoreCase = true) ||
             text.contains("do you want", ignoreCase = true))) {
            return listOf("✅ Yes", "❌ No")
        }

        return null
    }

    /** Clear conversation state. */
    fun reset() {
        _messages.value = emptyList()
        _state.value = AgentState.Idle
        pendingAction = null
        contextManager.resetConversation()
    }

    // ══════════════════════════════════════════════════════════════
    // Brain 2 — Aria Today Entry Points
    //
    // Architectural boundary: these methods receive typed LifeContext
    // from Brain 1. PromptBuilder handles all string formatting.
    // AgentLoop never reads from Room directly.
    // ══════════════════════════════════════════════════════════════

    /**
     * Generate a TodayPlan from the user's LifeContext.
     * Called async by AriaTodayViewModel after the snapshot is shown.
     *
     * Returns a TodayPlan with an error field set if generation fails —
     * the UI should degrade gracefully, not crash.
     */
    suspend fun generateTodayPlan(
        context: com.arkai.aria.data.context.LifeContext,
        promptBuilder: PromptBuilder,
        recommendationDao: com.arkai.aria.data.recommendations.RecommendationDao,
    ): TodayPlan {
        return try {
            val prompt = promptBuilder.buildDailyPlanPrompt(context)
            val response = geminiClient.chat(
                contents = listOf(Content(role = "user", parts = listOf(Part(text = prompt)))),
                systemInstruction = null,
                tools = null,
                model = GeminiClient.MODEL_FLASH,
            )
            val json = geminiClient.extractText(response) ?: return errorPlan("Empty response from Gemini")

            parseTodayPlan(json, context, recommendationDao)
        } catch (e: Exception) {
            errorPlan(e.message ?: "Unknown error")
        }
    }

    /**
     * Explain why a specific recommendation was made, citing the user's own event history.
     * Called when user taps "Why?" — must be fast and specific.
     */
    suspend fun explainRecommendation(
        recommendation: com.arkai.aria.data.recommendations.Recommendation,
        evidenceEvents: List<com.arkai.aria.data.events.LifeEvent>,
        context: com.arkai.aria.data.context.LifeContext,
        promptBuilder: PromptBuilder,
    ): String {
        return try {
            val prompt = promptBuilder.buildWhyExplanationPrompt(recommendation, evidenceEvents, context)
            val response = geminiClient.chat(
                contents = listOf(Content(role = "user", parts = listOf(Part(text = prompt)))),
                systemInstruction = null,
                tools = null,
                model = GeminiClient.MODEL_FLASH,
            )
            geminiClient.extractText(response)
                ?: "This recommendation is based on your recent activity patterns."
        } catch (e: Exception) {
            recommendation.rationale
        }
    }

    /**
     * Generate a weekly reflection from the past 7 days.
     * Called by WeeklyReflectionWorker every Sunday at 7 PM.
     */
    suspend fun generateWeeklyReflection(
        context: com.arkai.aria.data.context.LifeContext,
        week: com.arkai.aria.data.context.WeekSummary,
        promptBuilder: PromptBuilder,
    ): WeeklyReflection {
        return try {
            val prompt = promptBuilder.buildWeeklyReflectionPrompt(context, week)
            val response = geminiClient.chat(
                contents = listOf(Content(role = "user", parts = listOf(Part(text = prompt)))),
                systemInstruction = null,
                tools = null,
                model = GeminiClient.MODEL_FLASH,
            )
            val json = geminiClient.extractText(response) ?: return errorReflection(week)
            parseWeeklyReflection(json, week)
        } catch (e: Exception) {
            errorReflection(week)
        }
    }

    /**
     * Generate cross-domain insights from the user's observations.
     * Called weekly by DailyAggregatorWorker.
     */
    suspend fun generateInsights(
        context: com.arkai.aria.data.context.LifeContext,
        promptBuilder: PromptBuilder,
    ): List<com.arkai.aria.data.insights.Insight> {
        return try {
            val prompt = promptBuilder.buildInsightGenerationPrompt(context)
            val response = geminiClient.chat(
                contents = listOf(Content(role = "user", parts = listOf(Part(text = prompt)))),
                systemInstruction = null,
                tools = null,
                model = GeminiClient.MODEL_FLASH,
            )
            val json = geminiClient.extractText(response) ?: return emptyList()
            parseInsights(json)
        } catch (_: Exception) {
            emptyList()
        }
    }

    // ── Brain 2 JSON parsers ───────────────────────────────────────

    private suspend fun parseTodayPlan(
        json: String,
        context: com.arkai.aria.data.context.LifeContext,
        recommendationDao: com.arkai.aria.data.recommendations.RecommendationDao,
    ): TodayPlan {
        return try {
            val cleanJson = json.trim().removePrefix("```json").removeSuffix("```").trim()
            val obj = org.json.JSONObject(cleanJson)
            val greeting = obj.optString("greeting", "Good morning, ${context.snapshot.userName}!")

            val prioritiesArr = obj.optJSONArray("priorities") ?: org.json.JSONArray()
            val recommendations = (0 until prioritiesArr.length()).mapNotNull { i ->
                try {
                    val p = prioritiesArr.getJSONObject(i)
                    val typeStr = p.optString("type", "GOAL_ACTION")
                    val recType = try {
                        com.arkai.aria.data.recommendations.RecommendationType.valueOf(typeStr)
                    } catch (_: Exception) {
                        com.arkai.aria.data.recommendations.RecommendationType.GOAL_ACTION
                    }
                    val estimatedMins = if (p.isNull("estimatedMinutes")) null else p.optInt("estimatedMinutes")
                    val conf = p.optDouble("confidence", 1.0).toFloat()
                    com.arkai.aria.data.recommendations.Recommendation(
                        type = recType,
                        text = p.optString("text", ""),
                        rationale = p.optString("rationale", ""),
                        priority = p.optInt("priority", i + 1),
                        estimatedMinutes = estimatedMins,
                        confidence = conf,
                    )
                } catch (_: Exception) { null }
            }
            recommendations.forEach { recommendationDao.insertRecommendation(it) }

            val scheduleArr = obj.optJSONArray("schedule") ?: org.json.JSONArray()
            val blocks = (0 until scheduleArr.length()).mapNotNull { i ->
                try {
                    val s = scheduleArr.getJSONObject(i)
                    ScheduleBlock(
                        startTime = s.optString("startTime", ""),
                        endTime = s.optString("endTime", ""),
                        activity = s.optString("activity", ""),
                    )
                } catch (_: Exception) { null }
            }

            TodayPlan(greeting = greeting, priorities = recommendations, scheduleBlocks = blocks)
        } catch (e: Exception) {
            errorPlan("Failed to parse plan: ${e.message}")
        }
    }

    private fun parseWeeklyReflection(json: String, week: com.arkai.aria.data.context.WeekSummary): WeeklyReflection {
        return try {
            val cleanJson = json.trim().removePrefix("```json").removeSuffix("```").trim()
            val obj = org.json.JSONObject(cleanJson)
            fun arr(key: String) = obj.optJSONArray(key)?.let { a ->
                (0 until a.length()).map { a.optString(it, "") }
            } ?: emptyList()

            WeeklyReflection(
                weekStartDate = week.weekStartDate,
                weekEndDate = week.weekEndDate,
                summary = obj.optString("summary", ""),
                highlights = arr("highlights"),
                misses = arr("misses"),
                nextWeekSuggestions = arr("nextWeekSuggestions"),
                encouragement = obj.optString("encouragement", ""),
            )
        } catch (_: Exception) { errorReflection(week) }
    }

    private fun parseInsights(json: String): List<com.arkai.aria.data.insights.Insight> {
        return try {
            val cleanJson = json.trim().removePrefix("```json").removeSuffix("```").trim()
            val arr = org.json.JSONArray(cleanJson)
            (0 until arr.length()).mapNotNull { i ->
                try {
                    val obj = arr.getJSONObject(i)
                    val typeStr = obj.optString("type", "")
                    val insightType = try {
                        com.arkai.aria.data.insights.InsightType.valueOf(typeStr)
                    } catch (_: Exception) { return@mapNotNull null }
                    com.arkai.aria.data.insights.Insight(
                        type = insightType,
                        description = obj.optString("description", ""),
                        evidenceSummary = "{}",
                        confidence = obj.optDouble("confidence", 0.7).toFloat(),
                    )
                } catch (_: Exception) { null }
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun errorPlan(reason: String) = TodayPlan(
        greeting = "Good morning!",
        priorities = emptyList(),
        scheduleBlocks = emptyList(),
        error = reason,
    )

    private fun errorReflection(week: com.arkai.aria.data.context.WeekSummary) = WeeklyReflection(
        weekStartDate = week.weekStartDate,
        weekEndDate = week.weekEndDate,
        summary = "This week's reflection couldn't be generated. Check back later.",
        highlights = emptyList(),
        misses = emptyList(),
        nextWeekSuggestions = emptyList(),
        encouragement = "Keep going — every small step counts.",
    )
}
