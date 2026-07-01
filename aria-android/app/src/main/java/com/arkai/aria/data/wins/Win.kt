package com.arkai.aria.data.wins

/**
 * Win — A sealed hierarchy of genuinely earned progress milestones.
 *
 * Rules enforced by WinDetector:
 *   1. Only ONE win shown per day (highest priority wins)
 *   2. Wins are only genuine — never fabricated for engagement
 *   3. Each Win has an emoji, headline, and brief supporting fact
 *
 * Priority order (highest = most significant, shown first):
 *   SleepStreak > FullTaskDay > HabitMilestone > WeeklyImprovement > FirstWorkoutBack
 */
sealed class Win(
    /** Lower = higher priority. Used to pick the single daily win. */
    val priority: Int,
    val emoji: String,
    val headline: String,
    val supportingFact: String,
) {
    /** ≥ 3 consecutive nights above sleep goal. */
    data class SleepStreak(
        val streakDays: Int,
        val avgHours: Float,
    ) : Win(
        priority = 1,
        emoji = "😴",
        headline = "$streakDays nights of great sleep",
        supportingFact = "You've averaged ${"%.1f".format(avgHours)}h — above your goal.",
    )

    /** Completed every task planned for yesterday. */
    data class FullTaskDay(
        val taskCount: Int,
        val date: String,
    ) : Win(
        priority = 2,
        emoji = "✅",
        headline = "Perfect task day yesterday",
        supportingFact = "You completed all $taskCount planned tasks.",
    )

    /** Habit reached a milestone streak (7, 14, 21, 30, 60, 90 days). */
    data class HabitMilestone(
        val habitName: String,
        val streakDays: Int,
    ) : Win(
        priority = 3,
        emoji = "🔥",
        headline = "$streakDays-day streak: $habitName",
        supportingFact = "Consistency like this makes habits automatic.",
    )

    /** Week-over-week measurable improvement. */
    data class WeeklyImprovement(
        val metric: ImprovementMetric,
        val changePercent: Int,
    ) : Win(
        priority = 4,
        emoji = "📈",
        headline = metric.headline(changePercent),
        supportingFact = metric.supportingFact(changePercent),
    ) {
        enum class ImprovementMetric {
            TASK_COMPLETION, SLEEP_CONSISTENCY, STEPS;

            fun headline(pct: Int): String = when (this) {
                TASK_COMPLETION -> "Task completion up $pct% this week"
                SLEEP_CONSISTENCY -> "More consistent sleep this week"
                STEPS -> "Steps up $pct% vs last week"
            }

            fun supportingFact(pct: Int): String = when (this) {
                TASK_COMPLETION -> "Compared to the same days last week."
                SLEEP_CONSISTENCY -> "More nights above your goal than last week."
                STEPS -> "Keep it up."
            }
        }
    }

    /** First workout after a gap of ≥ 4 days. */
    data class FirstWorkoutBack(
        val gapDays: Int,
    ) : Win(
        priority = 5,
        emoji = "💪",
        headline = "Back at it",
        supportingFact = "First workout in $gapDays days — the hardest part is starting.",
    )
}
