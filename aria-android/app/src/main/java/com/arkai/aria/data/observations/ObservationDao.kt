package com.arkai.aria.data.observations

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ObservationDao {

    /** Upserts — aggregator recomputes and overwrites existing observations for a date+type+period. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertObservation(observation: Observation)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(observations: List<Observation>)

    /** All observations for a specific date and period (1, 7, or 30 days). */
    @Query("""
        SELECT * FROM observations 
        WHERE date = :date AND period_days = :periodDays
        ORDER BY type ASC
    """)
    suspend fun getObservationsForDate(date: String, periodDays: Int = 1): List<Observation>

    /** Single observation of a specific type on a specific date. */
    @Query("""
        SELECT * FROM observations 
        WHERE date = :date AND type = :type AND period_days = :periodDays
        LIMIT 1
    """)
    suspend fun getObservation(date: String, type: String, periodDays: Int = 1): Observation?

    /** Trend: a sequence of daily observations for graphing or LLM context. */
    @Query("""
        SELECT * FROM observations 
        WHERE type = :type AND period_days = 1 
        AND date >= :fromDate AND date <= :toDate
        ORDER BY date ASC
    """)
    suspend fun getTrend(type: String, fromDate: String, toDate: String): List<Observation>

    /** Latest observation of each type (for TodaySnapshot). */
    @Query("""
        SELECT * FROM observations 
        WHERE date = :date AND period_days = 1
    """)
    suspend fun getDailySnapshot(date: String): List<Observation>
}
