package com.arkai.aria.data.context

import com.arkai.aria.data.events.LifeEvent
import com.arkai.aria.data.goals.Goal
import com.arkai.aria.data.goals.GoalProgress
import com.arkai.aria.data.insights.Insight
import com.arkai.aria.data.intents.UserIntent
import com.arkai.aria.data.observations.Observation
import com.arkai.aria.data.recommendations.Recommendation

// ════════════════════════════════════════════════════════════════
// Sub-snapshots
//
// Each domain publishes its own typed sub-snapshot.
// TodaySnapshot composes them — adding a new domain doesn't change
// existing callers.
// ════════════════════════════════════════════════════════════════

/**
 * HealthSnapshot — Physical signals for today.
 * Source: LifeEvents (SLEEP_RECORDED, STEPS_RECORDED, WORKOUT_COMPLETED)
 * and Health Connect (future).
 */
data class HealthSnapshot(
    val sleepHours: Float?,      // null = not recorded yet
    val steps: Int?,             // null = not recorded yet
    val waterPercent: Float?,    // 0.0–1.0, null = not tracked
    val workoutDone: Boolean,
    val heartRateAvg: Int?,      // null until Health Connect integrated
)

/**
 * TaskSnapshot — Productivity signals for today.
 * Source: Room via TaskDao and live LifeEvents.
 */
data class TaskSnapshot(
    val completed: Int,
    val total: Int,
    val habitsCompleted: Int,
    val habitsTotal: Int,
    /** Tasks with due dates within the next 48 hours. */
    val upcomingDue: List<String>,
    /** Completion rate today as 0.0–1.0, null if no tasks exist. */
    val completionRate: Float?,
)

/**
 * CommunicationSnapshot — Messaging and email signals.
 * Deferred until integration exists — never contains fake counts.
 * When null, the UI shows CapabilityStatus.COMING_SOON.
 */
data class CommunicationSnapshot(
    val unreadEmailCount: Int?,    // null = not integrated yet
    val unreadSmsCount: Int?,      // null = permission not granted
    val missedCallCount: Int?,     // null = permission not granted
)

// ════════════════════════════════════════════════════════════════
// TodaySnapshot — Composed from sub-snapshots
// ════════════════════════════════════════════════════════════════

/**
 * TodaySnapshot — The aggregated state of the user's day.
 *
 * Loaded from Brain 1 (no LLM) and displayed instantly on Aria Today.
 * Structured as composed sub-snapshots so each domain can evolve
 * independently without breaking callers.
 *
 * Stale detection: if lastAggregatedDate != today, the snapshot was built
 * from yesterday's data — the UI should show a "refreshing" indicator.
 */
data class TodaySnapshot(
    val date: String,
    val userName: String,

    /** Physical signals — sleep, steps, workouts. */
    val health: HealthSnapshot,

    /** Productivity signals — tasks, habits, upcoming deadlines. */
    val tasks: TaskSnapshot,

    /**
     * Communication signals. Null fields = not yet integrated.
     * Always present so UI can render Capability State cards.
     */
    val communication: CommunicationSnapshot = CommunicationSnapshot(null, null, null),

    /**
     * True if aggregation ran today. False means we're showing yesterday's
     * data — DailyAggregatorWorker hasn't fired yet this morning.
     */
    val isStale: Boolean = false,
) {
    // Convenience accessors for code that doesn't need the full sub-structure
    val sleepHours get() = health.sleepHours
    val steps get() = health.steps
    val waterPercent get() = health.waterPercent
    val workoutDone get() = health.workoutDone
    val tasksCompleted get() = tasks.completed
    val tasksTotal get() = tasks.total
    val habitsCompleted get() = tasks.habitsCompleted
    val habitsTotal get() = tasks.habitsTotal
    val upcomingDueTasks get() = tasks.upcomingDue
}

// ════════════════════════════════════════════════════════════════
// WeekSummary
// ════════════════════════════════════════════════════════════════

/**
 * WeekSummary — Aggregated view of the past 7 days.
 * Used by WeeklyReflectionWorker and PromptBuilder.
 */
data class WeekSummary(
    val weekStartDate: String,
    val weekEndDate: String,

    val avgSleepHours: Float?,
    val totalSteps: Int?,
    val workoutCount: Int,
    val avgTaskCompletionRate: Float?,    // 0.0–1.0
    val avgHabitCompletionRate: Float?,   // 0.0–1.0
    val totalWaterGoalDays: Int,          // days water goal was met

    val topAccomplishments: List<String>,
    val missedGoals: List<String>,
)

// ════════════════════════════════════════════════════════════════
// LifeContext — Full context package for Brain 2
// ════════════════════════════════════════════════════════════════

/**
 * LifeContext — The complete context package Brain 2 receives.
 * Contains only structured data — no formatted strings, no prompt logic.
 * PromptBuilder converts this into LLM-ready text.
 *
 * Also carries [evidenceByType] for the Why? system — pre-fetched events
 * grouped by LifeEventType so explainRecommendation() can cite specific
 * evidence without an extra DB round-trip.
 */
data class LifeContext(
    val snapshot: TodaySnapshot,
    val recentObservations: List<Observation>,
    val activeInsights: List<Insight>,
    val activeGoals: List<Goal>,
    val goalProgress: List<GoalProgress>,
    /** Last 7 days, high-confidence events only (≥ 0.9). */
    val recentEvents: List<LifeEvent>,
    /** Acceptance rates per recommendation type — drives learning. */
    val recommendationHistory: List<Recommendation>,
    /**
     * Confirmed user intentions — shapes every recommendation.
     * Only confirmed intents are included (never unconfirmed assumptions).
     * Example: "Preparing for GATE in 4 months" changes study recommendations.
     */
    val activeIntents: List<UserIntent> = emptyList(),
    /**
     * Pre-fetched 14-day events grouped by type, for the Why? system.
     * Avoids extra DB calls when generating explanations.
     */
    val evidenceByType: Map<String, List<LifeEvent>> = emptyMap(),
)
