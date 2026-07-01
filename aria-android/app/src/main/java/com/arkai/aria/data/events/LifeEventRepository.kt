package com.arkai.aria.data.events

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * LifeEventRepository — The single implementation of LifeEventPublisher.
 *
 * Bound to LifeEventPublisher interface via Hilt in DatabaseModule.
 * Features inject LifeEventPublisher (not this concrete class) to keep
 * the dependency direction clean.
 */
@Singleton
class LifeEventRepository @Inject constructor(
    private val dao: LifeEventDao,
) : LifeEventPublisher {

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    override suspend fun publish(
        type: LifeEventType,
        source: String,
        numericValue: Float?,
        label: String?,
        confidence: Float,
        metadata: String?,
    ) {
        val now = System.currentTimeMillis()
        val date = LocalDate.now().format(dateFormatter)

        val event = LifeEvent(
            timestamp = now,
            date = date,
            type = type,
            source = source,
            numericValue = numericValue,
            label = label,
            confidence = confidence.coerceIn(0f, 1f),
            metadata = metadata,
        )

        dao.insertEvent(event)
    }

    /** Direct read access for the aggregator worker and context repository (Brain 1 only). */
    suspend fun getEventsByDateRange(from: Long, to: Long): List<LifeEvent> =
        dao.getEventsByDateRange(from, to)

    suspend fun getEventsByType(type: LifeEventType, from: Long, to: Long): List<LifeEvent> =
        dao.getEventsByType(type.name, from, to)

    suspend fun getHighConfidenceEvents(minConfidence: Float, from: Long, to: Long): List<LifeEvent> =
        dao.getHighConfidenceEvents(minConfidence, from, to)

    suspend fun getRecentEvents(limit: Int = 100): List<LifeEvent> =
        dao.getRecentEvents(limit)

    suspend fun getEventsSince(fromTimestamp: Long): List<LifeEvent> =
        dao.getEventsSince(fromTimestamp)

    suspend fun countEventsByTypeOnDate(type: LifeEventType, date: String): Int =
        dao.countEventsByTypeOnDate(type.name, date)

    fun getEventsByDateFlow(date: String) = dao.getEventsByDate(date)

    /**
     * Returns milestone-class events for NarrativeMemoryRepository.
     * These are the events that tell Aria the user's life story:
     * habit streaks, goal completions, major achievements.
     */
    suspend fun getMilestoneEvents(from: Long, to: Long): List<LifeEvent> {
        val milestoneTypes = listOf(
            LifeEventType.HABIT_STREAK_MILESTONE,
            LifeEventType.GOAL_COMPLETED,
            LifeEventType.GOAL_CREATED,
        )
        return milestoneTypes.flatMap { type ->
            dao.getEventsByType(type.name, from, to)
        }.sortedByDescending { it.timestamp }
    }
}
