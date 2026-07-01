package com.arkai.aria.data.goals

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import androidx.room.TypeConverters

/**
 * Goal — A user-defined objective that recommendations must serve.
 *
 * Every recommendation Aria generates should be traceable to at least
 * one active goal. If a recommendation serves no goal, it's generic advice.
 *
 * relatedEventTypes: JSON array of LifeEventType names.
 * The aggregator uses this to compute GoalProgress by counting
 * matching events from the Life Event Store.
 *
 * Default goals (seeded on first launch):
 *   - "Sleep 8 hours" → SLEEP_RECORDED events
 *   - "Exercise 3x per week" → WORKOUT_COMPLETED events
 *   - "Complete daily tasks" → TASK_COMPLETED events
 */
@Entity(
    tableName = "goals",
    indices = [Index(value = ["is_active"]), Index(value = ["category"])]
)
@TypeConverters(GoalConverters::class)
data class Goal(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /** What the user wants to achieve. */
    @ColumnInfo(name = "title")
    val title: String,

    /** Optional description for context. */
    @ColumnInfo(name = "description")
    val description: String = "",

    @ColumnInfo(name = "category")
    val category: GoalCategory,

    /**
     * The numeric target, if measurable.
     * e.g. 8.0 for "sleep 8 hours", 3.0 for "exercise 3x/week", 5.0 for "lose 5 kg"
     */
    @ColumnInfo(name = "target_value")
    val targetValue: Float? = null,

    /** Unit label for display: "hours/night", "times/week", "kg", "books", etc. */
    @ColumnInfo(name = "target_unit")
    val targetUnit: String? = null,

    /** Deadline epoch millis, nullable for open-ended goals. */
    @ColumnInfo(name = "deadline")
    val deadline: Long? = null,

    /**
     * JSON array of LifeEventType names whose occurrences count toward this goal.
     * e.g. ["WORKOUT_COMPLETED"] for an exercise goal
     *      ["SLEEP_RECORDED"] for a sleep goal
     *      ["TASK_COMPLETED"] for a productivity goal
     */
    @ColumnInfo(name = "related_event_types")
    val relatedEventTypes: String = "[]",

    @ColumnInfo(name = "is_active")
    val isActive: Boolean = true,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @ColumnInfo(name = "completed_at")
    val completedAt: Long? = null,
)

class GoalConverters {
    @TypeConverter
    fun fromGoalCategory(category: GoalCategory): String = category.name

    @TypeConverter
    fun toGoalCategory(value: String): GoalCategory = GoalCategory.valueOf(value)
}
