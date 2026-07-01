package com.arkai.aria.agent

import com.arkai.aria.data.recommendations.Recommendation

// ── Confidence ────────────────────────────────────────────────────────────────

/**
 * ConfidenceLevel — Human-readable confidence for the FocusCard.
 *
 * Computed from:
 *   - Due date urgency (hours until deadline)
 *   - Past acceptance rate for this recommendation type
 *   - Goal alignment score
 *   - Data completeness (more events = higher confidence)
 */
enum class ConfidenceLevel(val label: String, val score: Float) {
    HIGH("High confidence", 0.8f),
    MEDIUM("Medium confidence", 0.55f),
    LOW("Low confidence", 0.3f);

    companion object {
        fun from(score: Float): ConfidenceLevel = when {
            score >= HIGH.score -> HIGH
            score >= MEDIUM.score -> MEDIUM
            else -> LOW
        }
    }
}

// ── FocusAction ───────────────────────────────────────────────────────────────

/**
 * FocusAction — The single primary action surfaced in the FocusCard.
 *
 * Three-level fallback, never null:
 *   Level 1: AI-generated (Brain 2 recommendation)
 *   Level 2: Most urgent due task from snapshot (Brain 1, instant)
 *   Level 3: Healthy default ("Go for a 20-minute walk")
 *
 * Source is tracked so the VM knows whether to replace Level 2 with
 * Level 1 when the AI plan arrives.
 */
data class FocusAction(
    val text: String,
    val evidenceLine: String,       // "Due tomorrow — finish before 2 PM."
    val estimatedMinutes: Int?,     // Null = no estimate available
    val confidence: Float,          // 0.0–1.0
    val confidenceLevel: ConfidenceLevel = ConfidenceLevel.from(confidence),
    val source: Source,
    /** Links to the Recommendation for feedback tracking (null for defaults). */
    val recommendationId: String? = null,
) {
    enum class Source {
        AI_PLAN,       // Brain 2 generated
        SNAPSHOT_TASK, // Most urgent due task from Brain 1
        DEFAULT,       // Healthy fallback (no task, no AI)
    }

    companion object {
        /** Level 3 fallback — always available, no data needed. */
        val DEFAULT = FocusAction(
            text = "Go for a 20-minute walk.",
            evidenceLine = "Even a short walk improves focus and mood.",
            estimatedMinutes = 20,
            confidence = 0.5f,
            source = Source.DEFAULT,
        )
    }
}

// ── TodayPlan ─────────────────────────────────────────────────────────────────

/**
 * TodayPlan — The output of Brain 2's daily plan generation.
 *
 * Not a Room entity — generated fresh each morning, displayed on Aria Today,
 * and replaced when the user opens the app the next day.
 */
data class TodayPlan(
    val generatedAt: Long = System.currentTimeMillis(),
    val greeting: String,
    val priorities: List<Recommendation>,
    val scheduleBlocks: List<ScheduleBlock>,
    /** Null if generation failed — UI shows a snapshot-based fallback. */
    val error: String? = null,
)

data class ScheduleBlock(
    val startTime: String,    // "09:00"
    val endTime: String,      // "11:00"
    val activity: String,
    /** Links back to a Recommendation for feedback tracking. */
    val recommendationId: String? = null,
)

// ── WeeklyReflection ──────────────────────────────────────────────────────────

/**
 * WeeklyReflection — The output of Brain 2's Sunday evening reflection.
 * Stored in Room via WeeklyReflectionDao for later viewing.
 */
data class WeeklyReflection(
    val weekStartDate: String,
    val weekEndDate: String,
    val summary: String,
    val highlights: List<String>,
    val misses: List<String>,
    val nextWeekSuggestions: List<String>,
    val encouragement: String,
    val generatedAt: Long = System.currentTimeMillis(),
)
