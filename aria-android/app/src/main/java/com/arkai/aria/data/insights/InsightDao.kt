package com.arkai.aria.data.insights

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface InsightDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInsight(insight: Insight)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(insights: List<Insight>)

    /** All insights that haven't expired yet. */
    @Query("SELECT * FROM insights WHERE valid_until > :now ORDER BY confidence DESC")
    suspend fun getActiveInsights(now: Long = System.currentTimeMillis()): List<Insight>

    /** Insights of a specific type (active only). */
    @Query("""
        SELECT * FROM insights 
        WHERE type = :type AND valid_until > :now 
        ORDER BY generated_at DESC LIMIT 1
    """)
    suspend fun getLatestInsight(type: String, now: Long = System.currentTimeMillis()): Insight?

    /** All insights above a confidence threshold. */
    @Query("""
        SELECT * FROM insights 
        WHERE confidence >= :minConfidence AND valid_until > :now
        ORDER BY confidence DESC
    """)
    suspend fun getHighConfidenceInsights(
        minConfidence: Float = 0.7f,
        now: Long = System.currentTimeMillis(),
    ): List<Insight>

    /** Delete expired insights (called during DB maintenance). */
    @Query("DELETE FROM insights WHERE valid_until <= :now")
    suspend fun deleteExpiredInsights(now: Long = System.currentTimeMillis())
}
