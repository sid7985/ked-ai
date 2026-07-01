package com.arkai.aria.data.events

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * LifeEventDao — Read/write access to the append-only life event log.
 *
 * No UPDATE or DELETE operations are provided by design.
 * Events are permanent facts about what happened.
 */
@Dao
interface LifeEventDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEvent(event: LifeEvent): Long

    /** All events for a specific date (YYYY-MM-DD). Observed as Flow for reactive UI. */
    @Query("SELECT * FROM life_events WHERE date = :date ORDER BY timestamp ASC")
    fun getEventsByDate(date: String): Flow<List<LifeEvent>>

    /** All events in a date range, ordered chronologically. Used by Brain 1 aggregator. */
    @Query("""
        SELECT * FROM life_events 
        WHERE timestamp >= :fromTimestamp AND timestamp <= :toTimestamp 
        ORDER BY timestamp ASC
    """)
    suspend fun getEventsByDateRange(fromTimestamp: Long, toTimestamp: Long): List<LifeEvent>

    /** Events of a specific type in a date range. Used for pattern analysis. */
    @Query("""
        SELECT * FROM life_events 
        WHERE type = :type AND timestamp >= :fromTimestamp AND timestamp <= :toTimestamp
        ORDER BY timestamp ASC
    """)
    suspend fun getEventsByType(
        type: String,
        fromTimestamp: Long,
        toTimestamp: Long,
    ): List<LifeEvent>

    /**
     * High-confidence events only. Used by Brain 2 to avoid citing inferences as facts.
     * minConfidence = 0.9 returns only sensor/user-confirmed events.
     */
    @Query("""
        SELECT * FROM life_events 
        WHERE confidence >= :minConfidence 
        AND timestamp >= :fromTimestamp AND timestamp <= :toTimestamp
        ORDER BY timestamp ASC
    """)
    suspend fun getHighConfidenceEvents(
        minConfidence: Float,
        fromTimestamp: Long,
        toTimestamp: Long,
    ): List<LifeEvent>

    /** Most recent N events — used to build the LLM context narrative. */
    @Query("SELECT * FROM life_events ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentEvents(limit: Int = 100): List<LifeEvent>

    /** Events by source module in a date range. */
    @Query("""
        SELECT * FROM life_events 
        WHERE source = :source AND timestamp >= :fromTimestamp AND timestamp <= :toTimestamp
        ORDER BY timestamp ASC
    """)
    suspend fun getEventsBySource(
        source: String,
        fromTimestamp: Long,
        toTimestamp: Long,
    ): List<LifeEvent>

    /** Count of events of a specific type on a given date. */
    @Query("SELECT COUNT(*) FROM life_events WHERE type = :type AND date = :date")
    suspend fun countEventsByTypeOnDate(type: String, date: String): Int

    /** All events for the past N days. Used by Weekly Reflection worker. */
    @Query("""
        SELECT * FROM life_events 
        WHERE timestamp >= :fromTimestamp
        ORDER BY timestamp ASC
    """)
    suspend fun getEventsSince(fromTimestamp: Long): List<LifeEvent>
}
