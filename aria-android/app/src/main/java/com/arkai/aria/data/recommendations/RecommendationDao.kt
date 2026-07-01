package com.arkai.aria.data.recommendations

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface RecommendationDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecommendation(recommendation: Recommendation)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(recommendations: List<Recommendation>)

    @Query("UPDATE recommendations SET shown_at = :timestamp WHERE id = :id")
    suspend fun markShown(id: String, timestamp: Long = System.currentTimeMillis())

    @Query("""
        UPDATE recommendations 
        SET response = :response, responded_at = :timestamp 
        WHERE id = :id
    """)
    suspend fun recordResponse(
        id: String,
        response: String,
        timestamp: Long = System.currentTimeMillis(),
    )

    /** Today's recommendations ordered by priority. */
    @Query("""
        SELECT * FROM recommendations 
        WHERE generated_at >= :todayStart
        ORDER BY priority ASC
    """)
    suspend fun getTodayRecommendations(todayStart: Long): List<Recommendation>

    /** Single recommendation for "Why?" lookup. */
    @Query("SELECT * FROM recommendations WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): Recommendation?

    /**
     * Acceptance rate for a given type.
     * Returns 0.0 if no data — Brain 2 treats unknown types neutrally.
     */
    @Query("""
        SELECT CAST(SUM(CASE WHEN response = 'ACCEPTED' THEN 1 ELSE 0 END) AS FLOAT)
             / CAST(COUNT(*) AS FLOAT)
        FROM recommendations
        WHERE type = :type AND response IS NOT NULL
    """)
    suspend fun getAcceptanceRate(type: String): Float?

    /** All acceptance rates for PromptBuilder context injection. */
    @Query("""
        SELECT type, 
               CAST(SUM(CASE WHEN response = 'ACCEPTED' THEN 1 ELSE 0 END) AS FLOAT)
                   / CAST(COUNT(*) AS FLOAT) AS rate
        FROM recommendations
        WHERE response IS NOT NULL
        GROUP BY type
    """)
    suspend fun getAllAcceptanceRates(): List<TypeAcceptanceRate>

    /** Recent recommendations for LLM context (last N days). */
    @Query("""
        SELECT * FROM recommendations
        WHERE generated_at >= :fromTimestamp
        ORDER BY generated_at DESC
    """)
    suspend fun getRecentRecommendations(fromTimestamp: Long): List<Recommendation>
}

/** Projection for acceptance rate queries. */
data class TypeAcceptanceRate(
    val type: String,
    val rate: Float,
)
