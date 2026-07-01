package com.arkai.aria.data.context

import android.util.Log
import com.arkai.aria.data.db.dao.HabitDao
import com.arkai.aria.data.db.dao.TaskDao
import com.arkai.aria.data.events.LifeEvent
import com.arkai.aria.data.events.LifeEventRepository
import com.arkai.aria.data.events.LifeEventType
import com.arkai.aria.data.goals.GoalRepository
import com.arkai.aria.data.insights.InsightDao
import com.arkai.aria.data.intents.UserIntentRepository
import com.arkai.aria.data.observations.ObservationDao
import com.arkai.aria.data.observations.ObservationType
import com.arkai.aria.data.recommendations.RecommendationDao
import com.arkai.aria.data.UserPreferences
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * LifeContextRepository — The single source of truth for the user's current life state.
 *
 * Brain 1 component. Never calls the LLM.
 * Returns typed data objects only — PromptBuilder handles all string formatting.
 *
 * Two loading speeds:
 *   Fast: getTodaySnapshot()  — reads from pre-aggregated Observations (< 50ms)
 *   Full: getContext()        — loads all layers for Brain 2 (async, after snapshot shown)
 *
 * Stale detection: if no Observation exists for today, isStale = true.
 * The DailyAggregatorWorker will fire shortly (boot/date-change receiver),
 * but the UI shows yesterday's data immediately rather than a blank screen.
 */
@Singleton
class LifeContextRepository @Inject constructor(
    private val eventRepository: LifeEventRepository,
    private val observationDao: ObservationDao,
    private val insightDao: InsightDao,
    private val goalRepository: GoalRepository,
    private val recommendationDao: RecommendationDao,
    private val taskDao: TaskDao,
    private val habitDao: HabitDao,
    private val userPreferences: UserPreferences,
    private val intentRepository: UserIntentRepository,
) {
    companion object {
        private const val TAG = "LifeContextRepo"
        private val DATE_FMT = DateTimeFormatter.ISO_LOCAL_DATE
    }

    // ── Fast path (< 50ms, no LLM) ───────────────────────────────

    /**
     * Build a TodaySnapshot for instant UI rendering.
     *
     * Staleness: if the aggregator hasn't run today, we fall back to
     * yesterday's observations and set isStale = true. The UI renders
     * immediately; a refresh happens when the aggregator fires.
     */
    suspend fun getTodaySnapshot(): TodaySnapshot {
        val today = LocalDate.now()
        val todayStr = today.format(DATE_FMT)
        val userName = userPreferences.userName.first().ifBlank { "" }

        // Try today's pre-aggregated observations first
        var observations = observationDao.getDailySnapshot(todayStr)
        val isStale: Boolean

        if (observations.isEmpty()) {
            // No data yet today — fall back to yesterday (aggregator hasn't run)
            val yesterdayStr = today.minusDays(1).format(DATE_FMT)
            observations = observationDao.getDailySnapshot(yesterdayStr)
            isStale = true
            Log.d(TAG, "Snapshot is stale — showing yesterday's data")
        } else {
            isStale = false
        }

        fun obs(type: ObservationType) = observations.firstOrNull { it.type == type }

        // ── Health sub-snapshot ───────────────────────────────────
        val todayStartMs = today.atStartOfDay()
            .toInstant(java.time.ZoneOffset.UTC).toEpochMilli()

        val workoutEvents = eventRepository.getEventsByType(
            LifeEventType.WORKOUT_COMPLETED, todayStartMs, System.currentTimeMillis()
        )

        val health = HealthSnapshot(
            sleepHours = obs(ObservationType.AVG_SLEEP_HOURS)?.value,
            steps = obs(ObservationType.TOTAL_STEPS)?.value?.toInt(),
            waterPercent = obs(ObservationType.WATER_GOAL_RATE)?.value,
            workoutDone = workoutEvents.isNotEmpty(),
            heartRateAvg = null, // Health Connect deferred
        )

        // ── Task sub-snapshot ─────────────────────────────────────
        val allActiveTasks = taskDao.getActiveTasksList()
        val completedToday = taskDao.getCompletedCountSince(todayStartMs)
        val allHabits = habitDao.getAllHabitsList()
        val habitsCompletedToday = habitDao.getCompletionsCountForDate(todayStartMs)

        val in48h = System.currentTimeMillis() + TimeUnit.HOURS.toMillis(48)
        val upcomingDue = (allActiveTasks)
            .filter { it.dueDate != null && it.dueDate <= in48h && !it.isCompleted }
            .sortedBy { it.dueDate }
            .take(5)
            .map { it.title }

        val totalTasks = allActiveTasks.size + completedToday
        val tasks = TaskSnapshot(
            completed = completedToday,
            total = totalTasks,
            habitsCompleted = habitsCompletedToday,
            habitsTotal = allHabits.size,
            upcomingDue = upcomingDue,
            completionRate = if (totalTasks > 0) completedToday.toFloat() / totalTasks else null,
        )

        // ── Communication sub-snapshot (all null until integrated) ─
        val communication = CommunicationSnapshot(
            unreadEmailCount = null,
            unreadSmsCount = null,
            missedCallCount = null,
        )

        return TodaySnapshot(
            date = todayStr,
            userName = userName,
            health = health,
            tasks = tasks,
            communication = communication,
            isStale = isStale,
        )
    }

    // ── Full context (async, called after snapshot shown) ─────────

    /**
     * Full context package for Brain 2.
     * Pre-fetches evidence grouped by event type for the Why? system —
     * so explainRecommendation() can cite specific facts without extra DB calls.
     */
    suspend fun getContext(): LifeContext {
        val snapshot = getTodaySnapshot()

        val sevenDaysMs = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)
        val fourteenDaysMs = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(14)
        val now = System.currentTimeMillis()

        val recentObservations = observationDao.getObservationsForDate(snapshot.date, 7)
        val activeInsights = insightDao.getHighConfidenceInsights(minConfidence = 0.6f)
        val activeGoals = goalRepository.getActiveGoalsOnce()
        val goalProgress = goalRepository.getAllGoalProgress(periodDays = 7)

        // High-confidence events for prompt context (7 days)
        val recentEvents = eventRepository.getHighConfidenceEvents(
            minConfidence = 0.9f,
            from = sevenDaysMs,
            to = now,
        )

        val recommendationHistory = recommendationDao.getRecentRecommendations(sevenDaysMs)

        // Pre-fetch 14-day evidence for Why? explanations, grouped by type
        val allEvidence = eventRepository.getHighConfidenceEvents(
            minConfidence = 0.7f,
            from = fourteenDaysMs,
            to = now,
        )
        val evidenceByType = allEvidence.groupBy { it.type.name }

        // Confirmed user intents — only these shape recommendations
        val activeIntents = intentRepository.getConfirmedIntentsList()

        return LifeContext(
            snapshot = snapshot,
            recentObservations = recentObservations,
            activeInsights = activeInsights,
            activeGoals = activeGoals,
            goalProgress = goalProgress,
            recentEvents = recentEvents,
            recommendationHistory = recommendationHistory,
            activeIntents = activeIntents,
            evidenceByType = evidenceByType,
        )
    }

    // ── Weekly summary ────────────────────────────────────────────

    /**
     * Weekly summary for WeeklyReflectionWorker.
     */
    suspend fun getWeekSummary(): WeekSummary {
        val today = LocalDate.now()
        val weekStart = today.minusDays(6)
        val weekStartStr = weekStart.format(DATE_FMT)
        val todayStr = today.format(DATE_FMT)
        val sevenDaysMs = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(7)

        val sleepObs = observationDao.getObservation(todayStr, ObservationType.AVG_SLEEP_HOURS.name, 7)
        val stepsObs = observationDao.getObservation(todayStr, ObservationType.TOTAL_STEPS.name, 7)
        val taskRateObs = observationDao.getObservation(todayStr, ObservationType.TASK_COMPLETION_RATE.name, 7)
        val habitRateObs = observationDao.getObservation(todayStr, ObservationType.HABIT_COMPLETION_RATE.name, 7)

        val workoutEvents = eventRepository.getEventsByType(
            LifeEventType.WORKOUT_COMPLETED, sevenDaysMs, System.currentTimeMillis()
        )
        val completedTasks = eventRepository.getEventsByType(
            LifeEventType.TASK_COMPLETED, sevenDaysMs, System.currentTimeMillis()
        )

        return WeekSummary(
            weekStartDate = weekStartStr,
            weekEndDate = todayStr,
            avgSleepHours = sleepObs?.value,
            totalSteps = stepsObs?.value?.toInt(),
            workoutCount = workoutEvents.size,
            avgTaskCompletionRate = taskRateObs?.value,
            avgHabitCompletionRate = habitRateObs?.value,
            totalWaterGoalDays = 0,
            topAccomplishments = completedTasks.take(5).mapNotNull { it.label },
            missedGoals = emptyList(),
        )
    }

    // ── Staleness check for app-open trigger ──────────────────────

    /**
     * Returns true if today's aggregation hasn't run yet.
     * Called by AriaTodayViewModel on app open to decide whether to
     * trigger an immediate one-shot aggregation.
     */
    suspend fun isTodayStale(): Boolean {
        val todayStr = LocalDate.now().format(DATE_FMT)
        return observationDao.getDailySnapshot(todayStr).isEmpty()
    }
}
