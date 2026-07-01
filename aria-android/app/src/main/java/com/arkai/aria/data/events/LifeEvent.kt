package com.arkai.aria.data.events

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters

/**
 * LifeEvent — The append-only record of everything that happens in the user's life.
 *
 * Architectural rules:
 *  - NEVER update or delete a LifeEvent after insertion.
 *  - If a state changes (task reopened after completion), insert a new event.
 *  - Confidence < 1.0 means the event was inferred, not user-confirmed.
 *    The Reasoning Brain must weight inferences appropriately.
 */
@Entity(
    tableName = "life_events",
    indices = [
        Index(value = ["date"]),
        Index(value = ["type"]),
        Index(value = ["source"]),
        Index(value = ["timestamp"]),
    ]
)
@TypeConverters(LifeEventConverters::class)
data class LifeEvent(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** When this event occurred, in epoch milliseconds. */
    @ColumnInfo(name = "timestamp")
    val timestamp: Long = System.currentTimeMillis(),

    /** YYYY-MM-DD — used for fast daily range queries without full timestamp parsing. */
    @ColumnInfo(name = "date")
    val date: String,

    /** The canonical type of this event. */
    @ColumnInfo(name = "type")
    val type: LifeEventType,

    /**
     * Which feature module published this event.
     * e.g. "Tasks", "Habits", "Health", "AriaTodayFeedback", "System"
     */
    @ColumnInfo(name = "source")
    val source: String,

    /**
     * Numeric measurement associated with this event.
     * e.g. 6.5 for SLEEP_RECORDED (hours), 8200 for STEPS_RECORDED, 0.75 for WATER_LOGGED (fraction)
     */
    @ColumnInfo(name = "numeric_value")
    val numericValue: Float? = null,

    /**
     * Human-readable label for this event.
     * e.g. task title for TASK_COMPLETED, habit name for HABIT_COMPLETED
     */
    @ColumnInfo(name = "label")
    val label: String? = null,

    /**
     * Confidence that this event accurately represents reality.
     *   1.0  = user tapped a UI element (certain)
     *   0.95 = recorded by Health Connect sensor
     *   0.63 = inferred from indirect signals (step spike → workout)
     *   0.41 = AI pattern inference
     *
     * The Reasoning Brain must not treat low-confidence events as facts.
     */
    @ColumnInfo(name = "confidence")
    val confidence: Float = 1.0f,

    /** Optional JSON blob for any extra structured data. */
    @ColumnInfo(name = "metadata")
    val metadata: String? = null,
)

/** Room TypeConverter for LifeEventType enum. */
class LifeEventConverters {
    @TypeConverter
    fun fromLifeEventType(type: LifeEventType): String = type.name

    @TypeConverter
    fun toLifeEventType(value: String): LifeEventType =
        LifeEventType.valueOf(value)
}
