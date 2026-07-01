package com.arkai.aria.data.memory

import com.arkai.aria.data.events.LifeEvent
import com.arkai.aria.data.events.LifeEventRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * NarrativeMemoryRepository — Brain 1 component for milestone memory.
 *
 * Architectural principle:
 *   Life Events → Summarizer → Life Memories → Agent
 *
 * Unlike individual LifeEvents (1800 discrete records), narrative memory
 * stores the story of the user's life in compressed, memorable form:
 *
 *   "Last semester you struggled with Algorithms."
 *   "Your internship started in June."
 *   "You prepared for GATE in March."
 *   "You switched to morning workouts in April."
 *
 * These become long-term context injected into AgentLoop's system prompt.
 *
 * V1 implementation: Detects milestone events from LifeEventRepository
 * and returns human-readable memory strings. Brain 2 (weekly reflection)
 * compresses event history into stored LifeMemory entities (v2, deferred).
 */
@Singleton
class NarrativeMemoryRepository @Inject constructor(
    private val eventRepository: LifeEventRepository,
) {
    companion object {
        private val DATE_FMT = DateTimeFormatter.ofPattern("MMMM d")
        private val MONTH_FMT = DateTimeFormatter.ofPattern("MMMM yyyy")
    }

    /**
     * Returns a list of narrative memory strings for injection into agent context.
     * These are milestone events — habit streaks, goal completions, app starts.
     *
     * V1: reads from LifeEvents directly.
     * V2: reads from LifeMemory Room entity, populated by WeeklyReflectionWorker.
     */
    suspend fun getRecentMemories(maxItems: Int = 10): List<String> {
        val ninetyDaysAgo = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(90)
        val now = System.currentTimeMillis()

        val milestones = eventRepository.getMilestoneEvents(ninetyDaysAgo, now)

        return milestones
            .sortedByDescending { it.timestamp }
            .take(maxItems)
            .mapNotNull { event -> formatAsMemory(event) }
    }

    /**
     * Formats a milestone LifeEvent as a natural-language memory.
     * Returns null for events that don't produce meaningful memories.
     */
    private fun formatAsMemory(event: LifeEvent): String? {
        val date = try {
            LocalDate.parse(event.date).format(DATE_FMT)
        } catch (_: Exception) { event.date }

        return when (event.type) {
            com.arkai.aria.data.events.LifeEventType.HABIT_STREAK_MILESTONE -> {
                val streakDays = event.numericValue?.toInt() ?: return null
                "On $date: ${event.label ?: "a habit"} reached a $streakDays-day streak."
            }
            com.arkai.aria.data.events.LifeEventType.GOAL_COMPLETED -> {
                "On $date: completed goal — \"${event.label}\"."
            }
            com.arkai.aria.data.events.LifeEventType.GOAL_CREATED -> {
                "On $date: started a new goal — \"${event.label}\"."
            }
            else -> null
        }
    }
}
