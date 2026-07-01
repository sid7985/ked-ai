package com.arkai.aria.data.insights

/**
 * InsightType — Categories of cross-domain patterns Aria can detect.
 *
 * Insights sit above Observations and below Recommendations.
 * They answer "why does this matter?" using evidence from Observations.
 */
enum class InsightType {
    // Correlations
    SLEEP_PRODUCTIVITY_CORRELATION,
    SLEEP_EXERCISE_CORRELATION,
    EXERCISE_MOOD_CORRELATION,
    WATER_ENERGY_CORRELATION,

    // Patterns
    BEST_PRODUCTIVE_TIME,      // "You're most productive 9–11 AM"
    WORST_PRODUCTIVE_TIME,
    WORKOUT_FREQUENCY_TREND,   // increasing / decreasing
    SLEEP_QUALITY_TREND,
    TASK_COMPLETION_TREND,

    // Goal-specific insights
    GOAL_ON_TRACK,
    GOAL_AT_RISK,
    GOAL_MILESTONE_REACHED,

    // Behavioral
    HABIT_SKIP_TRIGGER,        // "You skip gym when you sleep < 6h"
    BEST_HABIT_STREAK,
    STUDY_CONSISTENCY,
}
