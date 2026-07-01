package com.arkai.aria.data.intents

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters

/**
 * UserIntent — A persistent user intention that shapes all recommendations.
 *
 * Architectural rule: Only CONFIRMED intents (confirmedByUser = true)
 * are injected into the agent prompt. Detected-but-unconfirmed intents
 * are stored but not acted upon — Aria never silently stores assumptions.
 *
 * Lifecycle:
 *   1. Detected (Chat or onboarding) → confirmedByUser = false
 *   2. Aria asks for confirmation ("Should I remember this?")
 *   3. User confirms → confirmedByUser = true → influences recommendations
 *   4. User declines → deleted, not retried
 *
 * How this changes the prompt:
 *   Without intent: "Study 2 hours today."
 *   With intent:    "Since you're preparing for GATE in 4 months,
 *                    prioritize Algorithms over Web Dev this week."
 */
@Entity(
    tableName = "user_intents",
    indices = [
        Index(value = ["is_active"]),
        Index(value = ["confirmed_by_user"]),
        Index(value = ["category"]),
    ]
)
@TypeConverters(IntentConverters::class)
data class UserIntent(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** Human-readable intent title, as the user expressed it. */
    @ColumnInfo(name = "title")
    val title: String,

    @ColumnInfo(name = "category")
    val category: IntentCategory,

    /**
     * Target date epoch millis — exam date, interview, project deadline.
     * Null for open-ended intentions.
     * When present, PromptBuilder includes "N months remaining."
     */
    @ColumnInfo(name = "target_date")
    val targetDate: Long? = null,

    /**
     * Whether the user explicitly confirmed Aria should track this.
     * ONLY confirmed intents are included in the agent prompt.
     */
    @ColumnInfo(name = "confirmed_by_user")
    val confirmedByUser: Boolean = false,

    /**
     * Where this intent was first detected.
     * "chat" | "onboarding" | "manual"
     * Used for analytics and to avoid asking again in the same session.
     */
    @ColumnInfo(name = "detected_from")
    val detectedFrom: String = "chat",

    /** Structured context Aria extracted — e.g. "weak in Algorithms, exam in Feb". */
    @ColumnInfo(name = "notes")
    val notes: String = "",

    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    /** When the user last modified or confirmed this intent. */
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
)

class IntentConverters {
    @TypeConverter
    fun fromCategory(category: IntentCategory): String = category.name

    @TypeConverter
    fun toCategory(value: String): IntentCategory = IntentCategory.valueOf(value)
}
