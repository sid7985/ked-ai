package com.arkai.aria.data.observations

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters

/**
 * Observation — An aggregated measurement derived from raw LifeEvents.
 *
 * Observations are stored (not recomputed on every read) to keep the
 * Brain 1 read path fast. They are recomputed by DailyAggregatorWorker
 * each morning and by WeeklyReflectionWorker each Sunday.
 *
 * periodDays values:
 *   1  = daily observation
 *   7  = 7-day rolling average
 *   30 = 30-day rolling average
 */
@Entity(
    tableName = "observations",
    indices = [
        Index(value = ["date", "type", "period_days"], unique = true),
        Index(value = ["type"]),
    ]
)
@TypeConverters(ObservationConverters::class)
data class Observation(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** The date this observation was computed for (YYYY-MM-DD). */
    @ColumnInfo(name = "date")
    val date: String,

    /** What was measured. */
    @ColumnInfo(name = "type")
    val type: ObservationType,

    /** The measured value. */
    @ColumnInfo(name = "value")
    val value: Float,

    /** Unit label for display purposes ("hours", "steps", "%", "count"). */
    @ColumnInfo(name = "unit")
    val unit: String,

    /** Period in days this observation covers (1, 7, or 30). */
    @ColumnInfo(name = "period_days")
    val periodDays: Int = 1,

    /** When this observation was last computed. */
    @ColumnInfo(name = "computed_at")
    val computedAt: Long = System.currentTimeMillis(),
)

class ObservationConverters {
    @TypeConverter
    fun fromObservationType(type: ObservationType): String = type.name

    @TypeConverter
    fun toObservationType(value: String): ObservationType =
        ObservationType.valueOf(value)
}
