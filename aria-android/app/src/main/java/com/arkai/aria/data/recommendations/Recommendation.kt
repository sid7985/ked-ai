package com.arkai.aria.data.recommendations

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import java.util.UUID

/**
 * Recommendation — An AI-generated, goal-linked action suggestion with a stable ID
 * for tracking user acceptance and building Aria's self-improvement loop.
 *
 * The ID is stable: if the same recommendation is re-shown (e.g. ignored yesterday),
 * a new Recommendation with a new ID is created so the full history is preserved.
 *
 * Acceptance rates by type are queried from RecommendationDao and fed back into
 * the next planning prompt so Brain 2 learns what users actually act on.
 */
@Entity(
    tableName = "recommendations",
    indices = [
        Index(value = ["type"]),
        Index(value = ["response"]),
        Index(value = ["goal_id"]),
        Index(value = ["generated_at"]),
    ]
)
@TypeConverters(RecommendationConverters::class)
data class Recommendation(
    /** Stable UUID — used in "Why?" lookups and feedback events. */
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),

    /** Category for acceptance rate tracking (Aria learns by type). */
    @ColumnInfo(name = "type")
    val type: RecommendationType,

    /**
     * The goal this recommendation serves. Nullable — some recs are
     * pattern-driven even if not directly tied to a named goal.
     */
    @ColumnInfo(name = "goal_id")
    val goalId: Long? = null,

    /** The actionable text shown to the user. */
    @ColumnInfo(name = "text")
    val text: String,

    /**
     * One-sentence reason, shown when user taps "Why?".
     * Pre-computed by Brain 2 at generation time — no LLM call needed at tap time.
     */
    @ColumnInfo(name = "rationale")
    val rationale: String,

    /**
     * JSON array of LifeEvent IDs that support this recommendation.
     * Used to populate the full "Why?" bottom sheet with user's own history.
     */
    @ColumnInfo(name = "evidence_event_ids")
    val evidenceEventIds: String = "[]",

    /** Display priority: 1 = highest. Used to order on Aria Today. */
    @ColumnInfo(name = "priority")
    val priority: Int = 3,

    /** Optional estimated duration in minutes for the recommendation. */
    @ColumnInfo(name = "estimated_minutes")
    val estimatedMinutes: Int? = null,

    /** AI confidence score (0.0 - 1.0) for this suggestion. */
    @ColumnInfo(name = "confidence")
    val confidence: Float = 1.0f,

    @ColumnInfo(name = "generated_at")
    val generatedAt: Long = System.currentTimeMillis(),

    /** Null until the recommendation is shown to the user. */
    @ColumnInfo(name = "shown_at")
    val shownAt: Long? = null,

    /** Null until the user responds. */
    @ColumnInfo(name = "response")
    val response: RecommendationResponse? = null,

    @ColumnInfo(name = "responded_at")
    val respondedAt: Long? = null,
)

class RecommendationConverters {
    @TypeConverter
    fun fromRecommendationType(type: RecommendationType): String = type.name

    @TypeConverter
    fun toRecommendationType(value: String): RecommendationType =
        RecommendationType.valueOf(value)

    @TypeConverter
    fun fromResponse(response: RecommendationResponse?): String? = response?.name

    @TypeConverter
    fun toResponse(value: String?): RecommendationResponse? =
        value?.let { RecommendationResponse.valueOf(it) }
}
