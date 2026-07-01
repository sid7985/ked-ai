package com.arkai.aria.data.recommendations

enum class RecommendationType {
    SLEEP_IMPROVEMENT,
    EXERCISE,
    HYDRATION,
    STUDY_SESSION,
    TASK_PRIORITY,
    HABIT_RECOVERY,
    SCHEDULE_BLOCK,
    GOAL_ACTION,
    EMAIL_ACTION,
    REST,
}

/**
 * RecommendationResponse — What the user did with a recommendation.
 *
 * These are distinct signals for Aria's self-improvement loop:
 *
 *   ACCEPTED  → User tapped "Accept" on the schedule. Intention expressed.
 *   COMPLETED → User actually performed the action (e.g. task marked done,
 *               workout logged). This requires a linked LifeEvent to verify.
 *               High ACCEPTED + low COMPLETED = recommendations aren't translating
 *               to behaviour — Aria should adjust difficulty or framing.
 *   MODIFIED  → User accepted but changed the time/details. Keep the type,
 *               learn the preferred parameters.
 *   DISMISSED → User explicitly closed without a response. Neutral signal —
 *               may have already planned differently, not necessarily rejection.
 *   IGNORED   → Recommendation was shown but user took no action (tracked by
 *               the absence of any other response after 24h).
 */
enum class RecommendationResponse {
    ACCEPTED,
    COMPLETED,
    MODIFIED,
    DISMISSED,
    IGNORED,
}
