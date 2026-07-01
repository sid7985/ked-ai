package com.arkai.aria.data.wins

import com.arkai.aria.data.context.TodaySnapshot
import com.arkai.aria.data.events.LifeEvent
import com.arkai.aria.data.events.LifeEventType
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * WinDetector — Pure function that detects genuine wins from snapshot + events.
 *
 * Design rules:
 *   1. Pure — no DB access, no side effects, fully unit-testable
 *   2. Honest — only returns wins that are genuinely earned from data
 *   3. One win — returns the single highest-priority win for today
 *      (max one per day, quality over quantity)
 *   4. No fabrication — returns null if no real win is found
 *
 * Called by AriaTodayViewModel after snapshot loads. Runs on Brain 1 data only.
 */
object WinDetector {

    private val DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE

    /**
     * Detects the highest-priority win for today.
     * Returns null if no genuine win is found — Aria shows nothing rather
     * than a fabricated celebration.
     */
    fun detectTopWin(
        snapshot: TodaySnapshot,
        recentEvents: List<LifeEvent>,
        sleepGoalHours: Float = 7f,
        taskCompletionGoalRate: Float = 0.8f,
    ): Win? {
        val candidates = buildList {
            detectSleepStreak(recentEvents, sleepGoalHours)?.let { add(it) }
            detectFullTaskDay(recentEvents, snapshot)?.let { add(it) }
            detectHabitMilestone(recentEvents)?.let { add(it) }
            detectWeeklyImprovement(recentEvents, snapshot)?.let { add(it) }
            detectFirstWorkoutBack(recentEvents)?.let { add(it) }
        }

        return candidates.minByOrNull { it.priority }
    }

    // ── Individual detectors ──────────────────────────────────────

    private fun detectSleepStreak(
        events: List<LifeEvent>,
        goalHours: Float,
    ): Win.SleepStreak? {
        val sleepEvents = events
            .filter { it.type == LifeEventType.SLEEP_RECORDED && it.numericValue != null }
            .sortedByDescending { it.date }

        if (sleepEvents.size < 3) return null

        // Count consecutive days above goal from yesterday backward
        var streak = 0
        var totalHours = 0f
        val today = LocalDate.now()

        for (i in 0 until sleepEvents.size) {
            val event = sleepEvents[i]
            val expectedDate = today.minusDays((i + 1).toLong()).format(DATE_FMT)
            if (event.date != expectedDate) break
            if (event.numericValue!! < goalHours) break
            streak++
            totalHours += event.numericValue
        }

        return if (streak >= 3) {
            Win.SleepStreak(
                streakDays = streak,
                avgHours = totalHours / streak,
            )
        } else null
    }

    private fun detectFullTaskDay(
        events: List<LifeEvent>,
        snapshot: TodaySnapshot,
    ): Win.FullTaskDay? {
        val yesterday = LocalDate.now().minusDays(1).format(DATE_FMT)

        val completedYesterday = events.count {
            it.type == LifeEventType.TASK_COMPLETED && it.date == yesterday
        }
        val skippedYesterday = events.count {
            it.type == LifeEventType.TASK_SKIPPED && it.date == yesterday
        }

        // Only celebrate if ≥ 3 tasks completed AND nothing skipped
        return if (completedYesterday >= 3 && skippedYesterday == 0) {
            Win.FullTaskDay(taskCount = completedYesterday, date = yesterday)
        } else null
    }

    private fun detectHabitMilestone(events: List<LifeEvent>): Win.HabitMilestone? {
        // Look for a streak milestone event within the last 24 hours
        val yesterday = LocalDate.now().minusDays(1).format(DATE_FMT)
        val today = LocalDate.now().format(DATE_FMT)

        val milestone = events.firstOrNull {
            it.type == LifeEventType.HABIT_STREAK_MILESTONE &&
            (it.date == today || it.date == yesterday) &&
            it.numericValue != null &&
            it.label != null
        }

        return milestone?.let {
            Win.HabitMilestone(
                habitName = it.label!!,
                streakDays = it.numericValue!!.toInt(),
            )
        }
    }

    private fun detectWeeklyImprovement(
        events: List<LifeEvent>,
        snapshot: TodaySnapshot,
    ): Win.WeeklyImprovement? {
        val today = LocalDate.now()

        // Split events into this week vs last week (Mon–Sun)
        val thisWeekStart = today.minusDays(6).format(DATE_FMT)
        val lastWeekStart = today.minusDays(13).format(DATE_FMT)
        val lastWeekEnd = today.minusDays(7).format(DATE_FMT)

        fun inThisWeek(date: String) = date >= thisWeekStart
        fun inLastWeek(date: String) = date in lastWeekStart..lastWeekEnd

        // Task completion improvement
        val thisWeekCompleted = events.count { it.type == LifeEventType.TASK_COMPLETED && inThisWeek(it.date) }
        val lastWeekCompleted = events.count { it.type == LifeEventType.TASK_COMPLETED && inLastWeek(it.date) }

        if (lastWeekCompleted > 0 && thisWeekCompleted > lastWeekCompleted) {
            val pct = ((thisWeekCompleted - lastWeekCompleted).toFloat() / lastWeekCompleted * 100).toInt()
            if (pct >= 20) { // Only celebrate meaningful improvement (≥ 20%)
                return Win.WeeklyImprovement(Win.WeeklyImprovement.ImprovementMetric.TASK_COMPLETION, pct)
            }
        }

        // Step improvement
        val thisWeekSteps = events
            .filter { it.type == LifeEventType.STEPS_RECORDED && inThisWeek(it.date) }
            .mapNotNull { it.numericValue }.sum()
        val lastWeekSteps = events
            .filter { it.type == LifeEventType.STEPS_RECORDED && inLastWeek(it.date) }
            .mapNotNull { it.numericValue }.sum()

        if (lastWeekSteps > 0 && thisWeekSteps > lastWeekSteps) {
            val pct = ((thisWeekSteps - lastWeekSteps) / lastWeekSteps * 100).toInt()
            if (pct >= 15) {
                return Win.WeeklyImprovement(Win.WeeklyImprovement.ImprovementMetric.STEPS, pct)
            }
        }

        return null
    }

    private fun detectFirstWorkoutBack(events: List<LifeEvent>): Win.FirstWorkoutBack? {
        val today = LocalDate.now().format(DATE_FMT)
        val workoutToday = events.any {
            it.type == LifeEventType.WORKOUT_COMPLETED && it.date == today
        }
        if (!workoutToday) return null

        // Find the previous workout
        val previousWorkout = events
            .filter { it.type == LifeEventType.WORKOUT_COMPLETED && it.date < today }
            .maxByOrNull { it.date }

        val gapDays = if (previousWorkout != null) {
            try {
                val prev = LocalDate.parse(previousWorkout.date, DATE_FMT)
                val now = LocalDate.parse(today, DATE_FMT)
                prev.until(now).days
            } catch (_: Exception) { 0 }
        } else 0

        return if (gapDays >= 4) Win.FirstWorkoutBack(gapDays) else null
    }
}
