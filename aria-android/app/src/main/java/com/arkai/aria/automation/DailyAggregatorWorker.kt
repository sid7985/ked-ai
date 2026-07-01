package com.arkai.aria.automation

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.arkai.aria.agent.AgentLoop
import com.arkai.aria.agent.PromptBuilder
import com.arkai.aria.data.context.LifeContextRepository
import com.arkai.aria.data.events.LifeEventPublisher
import com.arkai.aria.data.events.LifeEventType
import com.arkai.aria.data.insights.InsightDao
import com.arkai.aria.data.observations.Observation
import com.arkai.aria.data.observations.ObservationDao
import com.arkai.aria.data.observations.ObservationType
import com.arkai.aria.data.events.LifeEventRepository
import com.arkai.aria.data.goals.GoalRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

/**
 * DailyAggregatorWorker — Brain 1, runs every morning at 6 AM.
 *
 * Architectural rule: This worker NEVER calls the LLM.
 * It only reads LifeEvents and writes Observations.
 *
 * Pipeline:
 *   1. Read yesterday's LifeEvents
 *   2. Compute Observations (aggregated measurements)
 *   3. Upsert Observations to Room (pre-caches for instant UI reads)
 *   4. Compute 7-day and 30-day rolling averages
 *   5. Seed default goals on first run
 *
 * Weekly (every 7th run): also calls Brain 2 to refresh Insights.
 */
@HiltWorker
class DailyAggregatorWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val eventRepository: LifeEventRepository,
    private val observationDao: ObservationDao,
    private val insightDao: InsightDao,
    private val contextRepository: LifeContextRepository,
    private val goalRepository: GoalRepository,
    private val publisher: LifeEventPublisher,
    private val agentLoop: AgentLoop,
    private val promptBuilder: PromptBuilder,
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "DailyAggregatorWorker"
        const val WORK_NAME = "aria_daily_aggregator"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<DailyAggregatorWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(
                    calculateDelayUntil6AM(),
                    TimeUnit.MILLISECONDS
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        private fun calculateDelayUntil6AM(): Long {
            val now = java.time.LocalDateTime.now()
            var next6AM = now.withHour(6).withMinute(0).withSecond(0).withNano(0)
            if (now >= next6AM) next6AM = next6AM.plusDays(1)
            return java.time.Duration.between(now, next6AM).toMillis()
        }
    }

    override suspend fun doWork(): Result {
        Log.d(TAG, "Daily aggregation starting")

        return try {
            val today = LocalDate.now()
            val yesterday = today.minusDays(1)
            val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE
            val todayStr = today.format(dateFormatter)

            // Step 1: Compute daily observations for yesterday
            val yesterdayStart = yesterday.atStartOfDay()
                .toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
            val yesterdayEnd = today.atStartOfDay()
                .toInstant(java.time.ZoneOffset.UTC).toEpochMilli() - 1

            val yesterdayEvents = eventRepository.getEventsByDateRange(yesterdayStart, yesterdayEnd)

            val observations = mutableListOf<Observation>()

            // Sleep
            yesterdayEvents.filter { it.type == LifeEventType.SLEEP_RECORDED && it.numericValue != null }
                .map { it.numericValue!! }
                .average()
                .takeIf { !it.isNaN() }
                ?.let {
                    observations += Observation(
                        date = todayStr,
                        type = ObservationType.AVG_SLEEP_HOURS,
                        value = it.toFloat(),
                        unit = "hours",
                        periodDays = 1,
                    )
                }

            // Steps
            yesterdayEvents.filter { it.type == LifeEventType.STEPS_RECORDED && it.numericValue != null }
                .sumOf { it.numericValue!!.toDouble() }
                .takeIf { it > 0 }
                ?.let {
                    observations += Observation(
                        date = todayStr,
                        type = ObservationType.TOTAL_STEPS,
                        value = it.toFloat(),
                        unit = "steps",
                        periodDays = 1,
                    )
                }

            // Workouts
            val workoutCount = yesterdayEvents.count { it.type == LifeEventType.WORKOUT_COMPLETED }
            observations += Observation(
                date = todayStr,
                type = ObservationType.WORKOUT_COUNT,
                value = workoutCount.toFloat(),
                unit = "count",
                periodDays = 1,
            )

            // Task completion rate
            val tasksCompleted = yesterdayEvents.count { it.type == LifeEventType.TASK_COMPLETED }.toFloat()
            val tasksSkipped = yesterdayEvents.count { it.type == LifeEventType.TASK_SKIPPED }.toFloat()
            val totalTasks = tasksCompleted + tasksSkipped
            if (totalTasks > 0) {
                observations += Observation(
                    date = todayStr,
                    type = ObservationType.TASK_COMPLETION_RATE,
                    value = tasksCompleted / totalTasks,
                    unit = "%",
                    periodDays = 1,
                )
                observations += Observation(
                    date = todayStr,
                    type = ObservationType.TASKS_COMPLETED_COUNT,
                    value = tasksCompleted,
                    unit = "count",
                    periodDays = 1,
                )
            }

            // Habit completion rate
            val habitsCompleted = yesterdayEvents.count { it.type == LifeEventType.HABIT_COMPLETED }.toFloat()
            val habitsSkipped = yesterdayEvents.count { it.type == LifeEventType.HABIT_SKIPPED }.toFloat()
            val totalHabits = habitsCompleted + habitsSkipped
            if (totalHabits > 0) {
                observations += Observation(
                    date = todayStr,
                    type = ObservationType.HABIT_COMPLETION_RATE,
                    value = habitsCompleted / totalHabits,
                    unit = "%",
                    periodDays = 1,
                )
            }

            // Upsert daily observations
            observationDao.upsertAll(observations)

            // Step 2: Compute 7-day rolling averages
            compute7DayAverages(todayStr)

            // Step 3: Seed default goals on first run
            goalRepository.seedDefaultGoals()

            // Step 4: Every 7 days, refresh insights via Brain 2
            val shouldRefreshInsights = (today.dayOfWeek.value == 1) // Monday
            if (shouldRefreshInsights) {
                try {
                    val context = contextRepository.getContext()
                    val newInsights = agentLoop.generateInsights(context, promptBuilder)
                    insightDao.deleteExpiredInsights()
                    newInsights.forEach { insightDao.upsertInsight(it) }
                    Log.d(TAG, "Refreshed ${newInsights.size} insights")
                } catch (e: Exception) {
                    Log.w(TAG, "Insight generation failed (non-fatal): ${e.message}")
                }
            }

            // Step 5: Publish DAILY_BRIEFING_GENERATED event
            publisher.publish(
                type = LifeEventType.DAILY_BRIEFING_GENERATED,
                source = "System",
                confidence = 1.0f,
            )

            Log.d(TAG, "Daily aggregation complete: ${observations.size} observations written")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Daily aggregation failed", e)
            Result.retry()
        }
    }

    private suspend fun compute7DayAverages(todayStr: String) {
        val sevenDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
        val now = System.currentTimeMillis()

        // 7-day average sleep
        val sleepEvents = eventRepository.getEventsByType(
            LifeEventType.SLEEP_RECORDED, sevenDaysAgo, now
        )
        sleepEvents.mapNotNull { it.numericValue }.average()
            .takeIf { !it.isNaN() }?.let { avg ->
                observationDao.upsertObservation(
                    Observation(
                        date = todayStr,
                        type = ObservationType.AVG_SLEEP_HOURS,
                        value = avg.toFloat(),
                        unit = "hours",
                        periodDays = 7,
                    )
                )
            }

        // 7-day task completion rate
        val completedCount = eventRepository.getEventsByType(
            LifeEventType.TASK_COMPLETED, sevenDaysAgo, now
        ).size.toFloat()
        val skippedCount = eventRepository.getEventsByType(
            LifeEventType.TASK_SKIPPED, sevenDaysAgo, now
        ).size.toFloat()
        val total = completedCount + skippedCount
        if (total > 0) {
            observationDao.upsertObservation(
                Observation(
                    date = todayStr,
                    type = ObservationType.TASK_COMPLETION_RATE,
                    value = completedCount / total,
                    unit = "%",
                    periodDays = 7,
                )
            )
        }

        // 7-day workout count
        val workouts7d = eventRepository.getEventsByType(
            LifeEventType.WORKOUT_COMPLETED, sevenDaysAgo, now
        ).size
        observationDao.upsertObservation(
            Observation(
                date = todayStr,
                type = ObservationType.WORKOUT_COUNT,
                value = workouts7d.toFloat(),
                unit = "count",
                periodDays = 7,
            )
        )
    }
}
