package com.arkai.aria.data.goals

/**
 * GoalProgress — The computed progress toward a goal over a given period.
 * Not a Room entity — computed on demand by GoalRepository.
 */
data class GoalProgress(
    val goal: Goal,

    /** Current measured value (e.g. avg sleep hours, workout count this week). */
    val currentValue: Float,

    /** Fraction of target achieved (0.0–1.0+). May exceed 1.0 if target surpassed. */
    val progressFraction: Float,

    /** Human-readable summary: "6.2h / 8h avg" or "2 / 3 workouts this week". */
    val summary: String,

    /** Whether the user is on track based on recent trend. */
    val isOnTrack: Boolean,

    /** The number of days of data used for this computation. */
    val periodDays: Int,
)
