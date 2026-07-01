package com.arkai.aria.agent

import com.arkai.aria.data.context.LifeContext
import com.arkai.aria.data.context.TodaySnapshot
import com.arkai.aria.data.context.WeekSummary
import com.arkai.aria.data.events.LifeEvent
import com.arkai.aria.data.goals.GoalProgress
import com.arkai.aria.data.insights.Insight
import com.arkai.aria.data.recommendations.Recommendation
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * PromptBuilder — Formats LifeContext into LLM-ready prompts.
 *
 * Architectural rule: LifeContextRepository returns data objects.
 * PromptBuilder converts them into strings. These two concerns are
 * strictly separated so that prompt evolution never requires
 * touching the data layer.
 *
 * Brain 2 component — only AgentLoop calls this class.
 */
@Singleton
class PromptBuilder @Inject constructor() {

    private val dateFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d")

    /**
     * Builds the system prompt for daily plan generation.
     * AgentLoop calls this to generate Aria Today priorities + schedule.
     */
    fun buildDailyPlanPrompt(context: LifeContext): String {
        val snapshot = context.snapshot
        val dateStr = try {
            LocalDate.parse(snapshot.date).format(dateFormatter)
        } catch (_: Exception) { snapshot.date }

        return buildString {
            appendLine("You are Aria, an AI life operating system for ${snapshot.userName}.")
            appendLine("Today is $dateStr.")
            appendLine()
            appendLine("=== TODAY'S STATUS ===")
            appendLine(formatSnapshot(snapshot))
            appendLine()

            if (context.activeGoals.isNotEmpty()) {
                appendLine("=== ACTIVE GOALS ===")
                context.goalProgress.forEach { progress ->
                    appendLine("• ${progress.goal.title}: ${progress.summary} (${if (progress.isOnTrack) "on track" else "behind"})")
                }
                appendLine()
            }

            // Active intents — confirmed by user, MUST shape all recommendations
            if (context.activeIntents.isNotEmpty()) {
                appendLine("=== ACTIVE INTENTIONS (confirmed by user — treat as constraints, not hints) ===")
                appendLine("These intentions MUST influence every priority and schedule block you generate.")
                context.activeIntents.forEach { intent ->
                    val timeRemaining = intent.targetDate?.let { ms ->
                        val days = (ms - System.currentTimeMillis()) / 86_400_000L
                        when {
                            days < 0 -> "(deadline passed)"
                            days < 30 -> "($days days remaining)"
                            days < 365 -> "(${days / 30} months remaining)"
                            else -> "(${days / 365} years remaining)"
                        }
                    } ?: ""
                    val notes = if (intent.notes.isNotBlank()) " — ${intent.notes}" else ""
                    appendLine("• ${intent.title} $timeRemaining$notes")
                }
                appendLine()
            }

            if (context.activeInsights.isNotEmpty()) {
                appendLine("=== PATTERNS ABOUT THIS USER ===")
                context.activeInsights.take(5).forEach { insight ->
                    appendLine("• ${insight.description} (confidence: ${(insight.confidence * 100).toInt()}%)")
                }
                appendLine()
            }

            if (context.recentEvents.isNotEmpty()) {
                appendLine("=== RECENT ACTIVITY (last 7 days, confirmed facts only) ===")
                appendLine(formatRecentEvents(context.recentEvents))
                appendLine()
            }

            if (context.recommendationHistory.isNotEmpty()) {
                val ignored = context.recommendationHistory.count { it.response?.name == "IGNORED" }
                val accepted = context.recommendationHistory.count { it.response?.name == "ACCEPTED" }
                if (ignored > 0 || accepted > 0) {
                    appendLine("=== RECOMMENDATION FEEDBACK ===")
                    appendLine("User has accepted $accepted and ignored $ignored recent recommendations.")
                    appendLine()
                }
            }

            appendLine("=== INSTRUCTIONS ===")
            appendLine("Generate a JSON response with this exact structure:")
            appendLine("""
{
  "greeting": "A warm, personal one-line morning greeting for ${snapshot.userName}",
  "priorities": [
    {
      "text": "Specific, actionable priority",
      "rationale": "One sentence citing the user's own data — no psychological conclusions",
      "type": "STUDY_SESSION|EXERCISE|SLEEP_IMPROVEMENT|TASK_PRIORITY|HABIT_RECOVERY|HYDRATION|GOAL_ACTION",
      "priority": 1,
      "estimatedMinutes": 45,
      "confidence": 0.85
    }
  ],
  "schedule": [
    {
      "startTime": "09:00",
      "endTime": "11:00",
      "activity": "Activity description"
    }
  ]
}
            """.trimIndent())
            appendLine()
            appendLine("Rules:")
            appendLine("- Maximum 4 priorities, ordered by importance.")
            appendLine("- Every priority must cite observable facts from the user's history, not generic advice.")
            appendLine("- Do NOT make psychological conclusions (e.g., 'you seem depressed').")
            appendLine("- Cite patterns: 'Last week you exercised 2 times. Your goal is 3x/week.'")
            appendLine("- Compute 'confidence' as a decimal between 0.0 and 1.0 representing how strongly user's recent history, goal gaps, and active intentions warrant this priority.")
            appendLine("- Compute 'estimatedMinutes' as the time in minutes needed for the priority (integer, or null if not applicable).")
            appendLine("- Schedule should reflect realistic time blocks based on the user's context.")
            appendLine("- Respond ONLY with the JSON object — no markdown, no explanation.")
        }
    }

    /**
     * Builds the Why? explanation prompt.
     *
     * Unlike a generic explanation, this pre-computes the actual statistics
     * and injects them directly into the prompt.
     *
     * Approach:
     *   1. Pre-compute: count days below sleep goal, missed workouts, rate drops
     *   2. Feed the pre-computed evidence as a structured block
     *   3. LLM's job: narrate the evidence, not invent it
     *
     * Example output:
     *   "During the last 14 days:
     *    • 6 nights under 6 hours of sleep
     *    • 3 missed workouts followed those under-sleep nights
     *    • Task completion dropped from 87% to 64% on low-sleep days"
     */
    fun buildWhyExplanationPrompt(
        recommendation: Recommendation,
        evidenceEvents: List<LifeEvent>,
        context: LifeContext,
    ): String = buildString {
        appendLine("You are Aria. The user tapped 'Why?' on this recommendation:")
        appendLine()
        appendLine("RECOMMENDATION: ${recommendation.text}")
        appendLine()

        // Pre-compute quantitative statistics from evidence
        val stats = computeEvidenceStats(recommendation, evidenceEvents, context)
        if (stats.isNotEmpty()) {
            appendLine("PRE-COMPUTED STATISTICS (these are facts, not estimates):")
            stats.forEach { appendLine("• $it") }
        } else {
            appendLine("EVIDENCE FROM USER'S HISTORY:")
            evidenceEvents.take(20).forEach { event ->
                appendLine("• ${event.date}: ${event.type.name.replace('_', ' ').lowercase()}" +
                    (event.label?.let { " — $it" } ?: "") +
                    (event.numericValue?.let { " (${formatNumericValue(event.type.name, it)})" } ?: ""))
            }
        }

        // Relevant goal progress
        val linkedGoal = context.activeGoals.find { it.id == recommendation.goalId }
        if (linkedGoal != null) {
            appendLine()
            appendLine("LINKED GOAL: ${linkedGoal.title}")
            context.goalProgress.find { it.goal.id == linkedGoal.id }?.let {
                appendLine("Progress: ${it.summary} — ${if (it.isOnTrack) "on track" else "behind schedule"}")
            }
        }

        appendLine()
        appendLine("Write 2-3 sentences explaining WHY Aria made this recommendation.")
        appendLine("RULES:")
        appendLine("- Open with the most impactful statistic from the evidence block above.")
        appendLine("- Every claim must come from the pre-computed statistics — never invent numbers.")
        appendLine("- Be specific: say '6 nights' not 'several nights', '87%' not 'high rate'.")
        appendLine("- No psychological conclusions ('you seem stressed', 'you look tired').")
        appendLine("- Tone: data-driven collaborator, not a doctor. Observe, don't diagnose.")
        appendLine("- Write in second person ('your sleep' not 'the user's sleep').")
        appendLine("- Do not mention Aria by name — be direct.")
    }

    /**
     * Pre-computes quantitative statistics relevant to a recommendation.
     * Returns a list of human-readable fact strings the LLM must cite.
     */
    private fun computeEvidenceStats(
        recommendation: Recommendation,
        events: List<LifeEvent>,
        context: LifeContext,
    ): List<String> {
        val stats = mutableListOf<String>()
        val periodDays = 14

        when (recommendation.type) {
            com.arkai.aria.data.recommendations.RecommendationType.SLEEP_IMPROVEMENT -> {
                val sleepEvents = events.filter {
                    it.type == com.arkai.aria.data.events.LifeEventType.SLEEP_RECORDED &&
                    it.numericValue != null
                }
                if (sleepEvents.isNotEmpty()) {
                    val below6 = sleepEvents.count { it.numericValue!! < 6f }
                    val avg = sleepEvents.map { it.numericValue!! }.average()
                    stats += "In the last $periodDays days: ${sleepEvents.size} sleep records found"
                    if (below6 > 0) stats += "$below6 nights under 6 hours of sleep"
                    stats += "Average sleep: ${"%.1f".format(avg)} hours (goal: 7–8 hours)"

                    // Correlation: did missed workouts follow bad sleep nights?
                    val lowSleepDates = sleepEvents
                        .filter { it.numericValue!! < 6f }
                        .map { it.date }.toSet()
                    val workoutEvents = events.filter {
                        it.type == com.arkai.aria.data.events.LifeEventType.WORKOUT_COMPLETED
                    }
                    val missedAfterLowSleep = lowSleepDates.count { date ->
                        workoutEvents.none { it.date == date || it.date == incrementDate(date) }
                    }
                    if (missedAfterLowSleep > 0) {
                        stats += "$missedAfterLowSleep times a workout was missed following a low-sleep night"
                    }
                }
            }

            com.arkai.aria.data.recommendations.RecommendationType.EXERCISE -> {
                val workouts = events.filter {
                    it.type == com.arkai.aria.data.events.LifeEventType.WORKOUT_COMPLETED
                }
                stats += "Workouts in the last $periodDays days: ${workouts.size}"
                val weeklyRate = workouts.size / (periodDays / 7.0)
                stats += "Average: ${"%.1f".format(weeklyRate)} workouts/week"
                // Find exercise goal by checking relatedEventTypes JSON string
                context.activeGoals.find {
                    it.relatedEventTypes.contains("WORKOUT")
                }?.let { goal ->
                    val targetStr = goal.targetValue?.let { "${"%.0f".format(it)}${goal.targetUnit?.let { u -> " $u" } ?: ""}" } ?: "your target"
                    stats += "Your goal: $targetStr"
                }
            }

            com.arkai.aria.data.recommendations.RecommendationType.TASK_PRIORITY,
            com.arkai.aria.data.recommendations.RecommendationType.STUDY_SESSION -> {
                val completed = events.count {
                    it.type == com.arkai.aria.data.events.LifeEventType.TASK_COMPLETED
                }
                val skipped = events.count {
                    it.type == com.arkai.aria.data.events.LifeEventType.TASK_SKIPPED
                }
                val total = completed + skipped
                if (total > 0) {
                    val rate = (completed.toFloat() / total * 100).toInt()
                    stats += "Task completion in the last $periodDays days: $rate% ($completed of $total)"
                }
                // Show upcoming due items
                context.snapshot.tasks.upcomingDue.take(3).forEach { task ->
                    stats += "Upcoming due: \"$task\""
                }
            }

            com.arkai.aria.data.recommendations.RecommendationType.HABIT_RECOVERY -> {
                val habitCompleted = events.filter {
                    it.type == com.arkai.aria.data.events.LifeEventType.HABIT_COMPLETED
                }
                if (habitCompleted.isNotEmpty()) {
                    val uniqueHabits = habitCompleted.mapNotNull { it.label }.distinct()
                    stats += "Habits tracked in the last $periodDays days: ${uniqueHabits.joinToString(", ")}"
                    val streaks = habitCompleted
                        .groupBy { it.label }
                        .mapValues { it.value.size }
                    streaks.forEach { (habit, count) ->
                        if (habit != null) stats += "\"$habit\" completed $count times"
                    }
                }
            }

            com.arkai.aria.data.recommendations.RecommendationType.HYDRATION -> {
                val waterEvents = events.filter {
                    it.type == com.arkai.aria.data.events.LifeEventType.WATER_LOGGED
                }
                if (waterEvents.isNotEmpty()) {
                    val metGoalDays = waterEvents.count { it.numericValue != null && it.numericValue >= 1.0f }
                    stats += "Water goal met: $metGoalDays of ${waterEvents.size} tracked days"
                } else {
                    stats += "Water intake not tracked in the last $periodDays days"
                }
            }

            else -> {
                // Generic: surface the 5 most recent relevant events
                events.take(5).forEach { event ->
                    stats += "${event.date}: ${event.type.name.replace('_', ' ').lowercase()}" +
                        (event.numericValue?.let { " — ${formatNumericValue(event.type.name, it)}" } ?: "")
                }
            }
        }

        return stats
    }

    private fun incrementDate(dateStr: String): String {
        return try {
            java.time.LocalDate.parse(dateStr).plusDays(1)
                .format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE)
        } catch (_: Exception) { dateStr }
    }

    /**
     * Builds the weekly reflection prompt.
     * Called by WeeklyReflectionWorker every Sunday at 7 PM.
     */
    fun buildWeeklyReflectionPrompt(context: LifeContext, week: WeekSummary): String = buildString {
        appendLine("You are Aria. Generate a weekly reflection for ${context.snapshot.userName}.")
        appendLine("Week: ${week.weekStartDate} to ${week.weekEndDate}")
        appendLine()
        appendLine("=== WEEK SUMMARY ===")
        week.avgSleepHours?.let { appendLine("• Average sleep: ${"%.1f".format(it)} hours") }
        week.totalSteps?.let { appendLine("• Total steps: $it") }
        appendLine("• Workouts: ${week.workoutCount}")
        week.avgTaskCompletionRate?.let {
            appendLine("• Task completion rate: ${(it * 100).toInt()}%")
        }
        week.avgHabitCompletionRate?.let {
            appendLine("• Habit completion rate: ${(it * 100).toInt()}%")
        }

        if (week.topAccomplishments.isNotEmpty()) {
            appendLine()
            appendLine("Completed this week: ${week.topAccomplishments.joinToString(", ")}")
        }

        if (context.goalProgress.isNotEmpty()) {
            appendLine()
            appendLine("=== GOAL PROGRESS ===")
            context.goalProgress.forEach { progress ->
                appendLine("• ${progress.goal.title}: ${progress.summary}")
            }
        }

        appendLine()
        appendLine("Generate a JSON response:")
        appendLine("""
{
  "summary": "2-3 sentence personal summary of the week",
  "highlights": ["highlight 1", "highlight 2", "highlight 3"],
  "misses": ["thing that was missed or fell short"],
  "nextWeekSuggestions": ["specific suggestion for next week based on patterns"],
  "encouragement": "One warm, specific sentence of encouragement based on actual data"
}
        """.trimIndent())
        appendLine("Respond ONLY with the JSON object.")
    }

    /**
     * Builds the prompt for cross-domain insight generation.
     * Called weekly to refresh stored Insights.
     */
    fun buildInsightGenerationPrompt(context: LifeContext): String = buildString {
        appendLine("Analyze the following life data for ${context.snapshot.userName} and identify meaningful cross-domain patterns.")
        appendLine()

        if (context.recentObservations.isNotEmpty()) {
            appendLine("=== OBSERVATIONS (past 30 days) ===")
            context.recentObservations.forEach { obs ->
                appendLine("• ${obs.type.name}: ${"%.1f".format(obs.value)} ${obs.unit} (${obs.periodDays}-day)")
            }
        }

        appendLine()
        appendLine("Generate up to 3 meaningful insights as a JSON array:")
        appendLine("""
[
  {
    "type": "SLEEP_PRODUCTIVITY_CORRELATION|SLEEP_EXERCISE_CORRELATION|HABIT_SKIP_TRIGGER|BEST_PRODUCTIVE_TIME|GOAL_AT_RISK|GOAL_ON_TRACK",
    "description": "Specific, evidence-based statement about a pattern",
    "confidence": 0.0-1.0
  }
]
        """.trimIndent())
        appendLine("Rules: Only cite observable patterns. No psychological conclusions. Be specific with numbers.")
    }

    // ── Private formatting helpers ─────────────────────────────────

    private fun formatSnapshot(snapshot: TodaySnapshot): String = buildString {
        snapshot.sleepHours?.let { appendLine("• Sleep last night: ${"%.1f".format(it)} hours") }
            ?: appendLine("• Sleep: not recorded yet")
        snapshot.steps?.let { appendLine("• Steps today: $it") }
            ?: appendLine("• Steps: not recorded yet")
        snapshot.waterPercent?.let { appendLine("• Water goal: ${(it * 100).toInt()}% complete") }
        appendLine("• Workout today: ${if (snapshot.workoutDone) "✓ done" else "not yet"}")
        appendLine("• Tasks: ${snapshot.tasksCompleted} completed of ${snapshot.tasksTotal} total")
        appendLine("• Habits: ${snapshot.habitsCompleted} of ${snapshot.habitsTotal} done")
        if (snapshot.upcomingDueTasks.isNotEmpty()) {
            appendLine("• Due soon: ${snapshot.upcomingDueTasks.joinToString(", ")}")
        }
    }

    private fun formatRecentEvents(events: List<LifeEvent>): String = buildString {
        // Group events by date for narrative readability
        val byDate = events.groupBy { it.date }.entries.sortedByDescending { it.key }
        byDate.take(7).forEach { (date, dayEvents) ->
            appendLine("$date:")
            dayEvents.take(8).forEach { event ->
                val typeStr = event.type.name.replace('_', ' ').lowercase()
                val detail = buildString {
                    event.label?.let { append(" — $it") }
                    event.numericValue?.let { append(" (${formatNumericValue(event.type.name, it)})") }
                }
                appendLine("  ${if (event.confidence >= 0.9f) "✓" else "~"} $typeStr$detail")
            }
        }
    }

    private fun formatNumericValue(eventTypeName: String, value: Float): String = when {
        eventTypeName.contains("SLEEP") -> "${"%.1f".format(value)}h"
        eventTypeName.contains("STEPS") -> "${value.toInt()} steps"
        eventTypeName.contains("WATER") -> "${(value * 100).toInt()}%"
        else -> "${"%.1f".format(value)}"
    }
}
