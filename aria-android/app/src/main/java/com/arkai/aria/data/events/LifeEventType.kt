package com.arkai.aria.data.events

/**
 * LifeEventType — Every observable event in the user's life.
 *
 * Enum enforces a single canonical name for each event type,
 * preventing analytics bugs from string inconsistencies.
 *
 * Confidence guide (stored on each LifeEvent):
 *   1.0  = user-confirmed fact (tapped a button)
 *   0.95 = sensor-recorded (Health Connect)
 *   0.63 = inferred from indirect signals (steps spike → workout)
 *   0.41 = AI inference (pattern-based prediction)
 */
enum class LifeEventType {
    // ── Tasks ──────────────────────────────────────────────────
    TASK_COMPLETED,
    TASK_SKIPPED,
    TASK_CREATED,
    TASK_REOPENED,

    // ── Habits ─────────────────────────────────────────────────
    HABIT_COMPLETED,
    HABIT_SKIPPED,
    HABIT_STREAK_BROKEN,
    HABIT_STREAK_MILESTONE,

    // ── Health ─────────────────────────────────────────────────
    WORKOUT_COMPLETED,
    WORKOUT_STARTED,
    SLEEP_RECORDED,
    STEPS_RECORDED,
    WATER_LOGGED,
    HEART_RATE_RECORDED,

    // ── Schedule / Aria Today Feedback ─────────────────────────
    SCHEDULE_ACCEPTED,
    SCHEDULE_IGNORED,
    SCHEDULE_MODIFIED,
    RECOMMENDATION_SHOWN,
    RECOMMENDATION_ACCEPTED,
    RECOMMENDATION_COMPLETED,   // User actually performed the recommended action
    RECOMMENDATION_IGNORED,
    RECOMMENDATION_DISMISSED,   // User closed without responding
    /** The primary Focus Card action was completed. North-star metric. */
    PRIMARY_ACTION_COMPLETED,

    // ── Daily Check-in ───────────────────────────────
    /** Mood logged at 9 PM check-in. numericValue = 1 (Bad) – 4 (Great). */
    DAILY_CHECKIN,
    /** An obstacle chip was selected in the check-in sheet. label = chip text. */
    CHECKIN_OBSTACLE_SELECTED,

    // ── Intents ───────────────────────────────────
    /** Aria detected a user intention from Chat or onboarding. label = title. */
    INTENT_DETECTED,
    /** User confirmed an intent — it now influences recommendations. */
    INTENT_CONFIRMED,

    // ── System ─────────────────────────────────────────────────
    DAILY_BRIEFING_GENERATED,
    WEEKLY_REFLECTION_GENERATED,
    GOAL_CREATED,
    GOAL_COMPLETED,
    APP_OPENED,
}
