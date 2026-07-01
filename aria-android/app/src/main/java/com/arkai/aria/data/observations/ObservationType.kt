package com.arkai.aria.data.observations

/**
 * ObservationType — Aggregated measurements derived from raw LifeEvents.
 *
 * Observations sit above raw events but below insights.
 * They answer "what happened?" not "why does it matter?"
 */
enum class ObservationType {
    // Health measurements
    AVG_SLEEP_HOURS,
    TOTAL_STEPS,
    WORKOUT_COUNT,
    WATER_GOAL_RATE,       // fraction 0.0–1.0
    HEART_RATE_RESTING,

    // Task measurements
    TASK_COMPLETION_RATE,  // fraction 0.0–1.0
    TASKS_COMPLETED_COUNT,
    TASKS_TOTAL_COUNT,

    // Habit measurements
    HABIT_COMPLETION_RATE, // fraction 0.0–1.0
    HABIT_STREAK_MAX,

    // Study / Productivity
    STUDY_HOURS,
    PRODUCTIVE_BLOCKS,     // count of deep work sessions

    // Aria Today feedback
    SCHEDULE_ACCEPTANCE_RATE,  // fraction of plans accepted
    RECOMMENDATION_ACCEPTANCE_RATE,
}
