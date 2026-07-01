package com.arkai.aria.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.arkai.aria.data.db.dao.*
import com.arkai.aria.data.db.entities.*
import com.arkai.aria.data.events.LifeEvent
import com.arkai.aria.data.events.LifeEventDao
import com.arkai.aria.data.observations.Observation
import com.arkai.aria.data.observations.ObservationDao
import com.arkai.aria.data.insights.Insight
import com.arkai.aria.data.insights.InsightDao
import com.arkai.aria.data.goals.Goal
import com.arkai.aria.data.goals.GoalDao
import com.arkai.aria.data.recommendations.Recommendation
import com.arkai.aria.data.recommendations.RecommendationDao
import com.arkai.aria.data.intents.UserIntent
import com.arkai.aria.data.intents.UserIntentDao

/**
 * ARIA Room Database — Encrypted with SQLCipher.
 *
 * Version 5 adds the Daily Habit Sprint layer:
 *   - UserIntent (persistent user intentions that shape recommendations)
 *
 * Version 4 added the Aria Today life intelligence layer:
 *   - LifeEvent, Observation, Insight, Goal, Recommendation
 *
 * All data stored locally on-device, never synced to cloud
 * without explicit user opt-in.
 */
@Database(
    entities = [
        // Existing entities
        UserProfileEntity::class,
        ConversationEntity::class,
        ChatMessageEntity::class,
        ActionLogEntity::class,
        RoutineEntity::class,
        RoutineExecutionEntity::class,
        HealthCacheEntity::class,
        HealthGoalEntity::class,
        ContentIndexEntity::class,
        AuditLogEntity::class,
        TaskEntity::class,
        HabitEntity::class,
        HabitCompletionEntity::class,
        NotificationEntity::class,
        // Aria Today — Life Intelligence Layer (v4)
        LifeEvent::class,
        Observation::class,
        Insight::class,
        Goal::class,
        Recommendation::class,
        // Daily Habit Sprint (v5)
        UserIntent::class,
    ],
    version = 5,
    exportSchema = true,
)
abstract class AriaDatabase : RoomDatabase() {
    // Existing DAOs
    abstract fun conversationDao(): ConversationDao
    abstract fun actionLogDao(): ActionLogDao
    abstract fun routineDao(): RoutineDao
    abstract fun healthDao(): HealthDao
    abstract fun contentIndexDao(): ContentIndexDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao
    abstract fun notificationDao(): NotificationDao

    // Aria Today — Life Intelligence Layer (v4)
    abstract fun lifeEventDao(): LifeEventDao
    abstract fun observationDao(): ObservationDao
    abstract fun insightDao(): InsightDao
    abstract fun goalDao(): GoalDao
    abstract fun recommendationDao(): RecommendationDao

    // Daily Habit Sprint (v5)
    abstract fun userIntentDao(): UserIntentDao
}
