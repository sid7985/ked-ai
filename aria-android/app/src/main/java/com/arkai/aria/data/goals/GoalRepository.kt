package com.arkai.aria.data.goals

import com.arkai.aria.data.events.LifeEventRepository
import com.arkai.aria.data.events.LifeEventType
import com.arkai.aria.data.observations.ObservationDao
import com.arkai.aria.data.observations.ObservationType
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * GoalRepository — Manages goals and computes GoalProgress from the Life Event Store.
 *
 * Brain 1 component — never calls the LLM.
 * Brain 2 (AgentLoop) reads GoalProgress to generate goal-aware recommendations.
 */
@Singleton
class GoalRepository @Inject constructor(
    private val dao: GoalDao,
    private val eventRepository: LifeEventRepository,
    private val observationDao: ObservationDao,
) {
    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun getActiveGoals(): Flow<List<Goal>> = dao.getActiveGoals()

    suspend fun getActiveGoalsOnce(): List<Goal> = dao.getActiveGoalsOnce()

    suspend fun createGoal(goal: Goal): Long = dao.insertGoal(goal)

    suspend fun archiveGoal(goalId: Long) = dao.archiveGoal(goalId)

    suspend fun updateGoal(goal: Goal) = dao.updateGoal(goal)

    /**
     * Compute progress for a goal over the last [periodDays] days.
     * Joins the goal's relatedEventTypes with the Life Event Store.
     */
    suspend fun getGoalProgress(goalId: Long, periodDays: Int = 7): GoalProgress? {
        val goal = dao.getGoalById(goalId) ?: return null
        return computeProgress(goal, periodDays)
    }

    suspend fun getAllGoalProgress(periodDays: Int = 7): List<GoalProgress> {
        return dao.getActiveGoalsOnce().map { goal -> computeProgress(goal, periodDays) }
    }

    private suspend fun computeProgress(goal: Goal, periodDays: Int): GoalProgress {
        val now = System.currentTimeMillis()
        val fromTimestamp = now - TimeUnit.DAYS.toMillis(periodDays.toLong())

        // Parse the related event types from JSON
        val relatedTypes = parseEventTypes(goal.relatedEventTypes)

        // Count matching events in the period
        val matchingEvents = relatedTypes.flatMap { type ->
            eventRepository.getEventsByType(type, fromTimestamp, now)
        }

        val currentValue: Float
        val summary: String
        val isOnTrack: Boolean

        when {
            // Sleep goal — average the numeric values
            relatedTypes.contains(LifeEventType.SLEEP_RECORDED) -> {
                val sleepEvents = matchingEvents.filter { it.numericValue != null }
                currentValue = if (sleepEvents.isEmpty()) 0f
                else sleepEvents.map { it.numericValue!! }.average().toFloat()
                val target = goal.targetValue ?: 8f
                summary = "%.1fh / %.0fh avg nightly".format(currentValue, target)
                isOnTrack = currentValue >= target * 0.9f
            }

            // Steps goal — average daily steps
            relatedTypes.contains(LifeEventType.STEPS_RECORDED) -> {
                val stepsEvents = matchingEvents.filter { it.numericValue != null }
                currentValue = if (stepsEvents.isEmpty()) 0f
                else stepsEvents.map { it.numericValue!! }.average().toFloat()
                val target = goal.targetValue ?: 8000f
                summary = "%.0f / %.0f steps avg".format(currentValue, target)
                isOnTrack = currentValue >= target * 0.9f
            }

            // Count-based goals (workouts, tasks, habits)
            else -> {
                currentValue = matchingEvents.size.toFloat()
                val target = goal.targetValue ?: 1f
                val unit = goal.targetUnit ?: "times"
                summary = "%.0f / %.0f %s".format(currentValue, target, unit)
                isOnTrack = currentValue >= target * 0.8f
            }
        }

        val targetValue = goal.targetValue ?: 1f
        val progressFraction = if (targetValue > 0) currentValue / targetValue else 0f

        return GoalProgress(
            goal = goal,
            currentValue = currentValue,
            progressFraction = progressFraction.coerceAtLeast(0f),
            summary = summary,
            isOnTrack = isOnTrack,
            periodDays = periodDays,
        )
    }

    /**
     * Seed default goals for a new user.
     * Called once after onboarding completes.
     */
    suspend fun seedDefaultGoals() {
        if (dao.getActiveGoalCount() > 0) return // Already seeded

        val defaults = listOf(
            Goal(
                title = "Sleep 8 hours",
                description = "Get enough rest to perform at your best",
                category = GoalCategory.HEALTH,
                targetValue = 8f,
                targetUnit = "hours/night",
                relatedEventTypes = "[\"SLEEP_RECORDED\"]",
            ),
            Goal(
                title = "Exercise 3 times a week",
                description = "Stay active and build consistency",
                category = GoalCategory.FITNESS,
                targetValue = 3f,
                targetUnit = "workouts/week",
                relatedEventTypes = "[\"WORKOUT_COMPLETED\"]",
            ),
            Goal(
                title = "Complete daily tasks",
                description = "Finish what you plan each day",
                category = GoalCategory.PRODUCTIVITY,
                targetValue = 1f,
                targetUnit = "completion rate",
                relatedEventTypes = "[\"TASK_COMPLETED\"]",
            ),
        )
        defaults.forEach { dao.insertGoal(it) }
    }

    private fun parseEventTypes(json: String): List<LifeEventType> {
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).mapNotNull { i ->
                try { LifeEventType.valueOf(arr.getString(i)) } catch (_: Exception) { null }
            }
        } catch (_: Exception) { emptyList() }
    }
}
