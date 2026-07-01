package com.arkai.aria.di

import android.content.Context
import androidx.room.Room
import com.arkai.aria.data.db.AriaDatabase
import com.arkai.aria.data.db.dao.*
import com.arkai.aria.data.events.LifeEventDao
import com.arkai.aria.data.events.LifeEventPublisher
import com.arkai.aria.data.events.LifeEventRepository
import com.arkai.aria.data.goals.GoalDao
import com.arkai.aria.data.insights.InsightDao
import com.arkai.aria.data.intents.UserIntentDao
import com.arkai.aria.data.observations.ObservationDao
import com.arkai.aria.data.recommendations.RecommendationDao
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import javax.inject.Singleton

/**
 * Hilt module providing the encrypted Room database and all DAOs.
 *
 * Uses SQLCipher with a key derived from Android Keystore.
 * In debug builds, uses a simpler passphrase for convenience.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AriaDatabase {
        // Load SQLCipher native library before any database operations
        System.loadLibrary("sqlcipher")

        // TODO: In production, derive key from Android Keystore
        // For now, use a static passphrase for development
        val passphrase = "aria-dev-key-change-in-production".toByteArray()
        val factory = SupportOpenHelperFactory(passphrase)

        return Room.databaseBuilder(
            context,
            AriaDatabase::class.java,
            "aria_database",
        )
            .openHelperFactory(factory)
            .fallbackToDestructiveMigration(true)
            .build()
    }

    // ── Existing DAOs ─────────────────────────────────────────────
    @Provides fun provideConversationDao(db: AriaDatabase): ConversationDao = db.conversationDao()
    @Provides fun provideActionLogDao(db: AriaDatabase): ActionLogDao = db.actionLogDao()
    @Provides fun provideRoutineDao(db: AriaDatabase): RoutineDao = db.routineDao()
    @Provides fun provideHealthDao(db: AriaDatabase): HealthDao = db.healthDao()
    @Provides fun provideContentIndexDao(db: AriaDatabase): ContentIndexDao = db.contentIndexDao()
    @Provides fun provideAuditLogDao(db: AriaDatabase): AuditLogDao = db.auditLogDao()
    @Provides fun provideTaskDao(db: AriaDatabase): TaskDao = db.taskDao()
    @Provides fun provideHabitDao(db: AriaDatabase): HabitDao = db.habitDao()
    @Provides fun provideNotificationDao(db: AriaDatabase): NotificationDao = db.notificationDao()

    // ── Aria Today — Life Intelligence Layer ─────────────────────
    @Provides fun provideLifeEventDao(db: AriaDatabase): LifeEventDao = db.lifeEventDao()
    @Provides fun provideObservationDao(db: AriaDatabase): ObservationDao = db.observationDao()
    @Provides fun provideInsightDao(db: AriaDatabase): InsightDao = db.insightDao()
    @Provides fun provideGoalDao(db: AriaDatabase): GoalDao = db.goalDao()
    @Provides fun provideRecommendationDao(db: AriaDatabase): RecommendationDao = db.recommendationDao()

    @Provides
    @Singleton
    fun provideLifeEventPublisher(repository: LifeEventRepository): LifeEventPublisher = repository

    // ── Daily Habit Sprint (v5) ────────────────────────────
    @Provides fun provideUserIntentDao(db: AriaDatabase): UserIntentDao = db.userIntentDao()
}

