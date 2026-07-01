package com.arkai.aria.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** User profile — singleton row storing all learned patterns and preferences as JSON columns. */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "profile_json") val profileJson: String = "{}",
    @ColumnInfo(name = "demographics_json") val demographicsJson: String? = null,
    @ColumnInfo(name = "schedule_json") val scheduleJson: String? = null,
    @ColumnInfo(name = "communication_json") val communicationJson: String? = null,
    @ColumnInfo(name = "health_json") val healthJson: String? = null,
    @ColumnInfo(name = "productivity_json") val productivityJson: String? = null,
    @ColumnInfo(name = "preferences_json") val preferencesJson: String? = null,
    @ColumnInfo(name = "automation_json") val automationJson: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "version", defaultValue = "1") val version: Int = 1,
)

/** Conversation metadata — each chat session. */
@Entity(tableName = "conversation")
data class ConversationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "title") val title: String? = null,
    @ColumnInfo(name = "context_json") val contextJson: String? = null,
    @ColumnInfo(name = "status", defaultValue = "active") val status: String = "active",
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "message_count", defaultValue = "0") val messageCount: Int = 0,
)

/** Individual chat message — user, assistant, system, or tool role. */
@Entity(
    tableName = "chat_message",
    foreignKeys = [
        androidx.room.ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversation_id"],
            onDelete = androidx.room.ForeignKey.CASCADE,
        )
    ],
    indices = [
        androidx.room.Index("conversation_id"),
        androidx.room.Index("created_at"),
        androidx.room.Index("role"),
    ],
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "conversation_id") val conversationId: Int,
    @ColumnInfo(name = "role") val role: String,  // user, assistant, system, tool
    @ColumnInfo(name = "content") val content: String,
    @ColumnInfo(name = "content_embedding") val contentEmbedding: ByteArray? = null,
    @ColumnInfo(name = "tool_calls_json") val toolCallsJson: String? = null,
    @ColumnInfo(name = "tool_results_json") val toolResultsJson: String? = null,
    @ColumnInfo(name = "metadata_json") val metadataJson: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

/** Action log — every action the assistant takes, for transparency and learning. */
@Entity(
    tableName = "action_log",
    indices = [
        androidx.room.Index("action_type"),
        androidx.room.Index("action_category"),
        androidx.room.Index("status"),
        androidx.room.Index("created_at"),
        androidx.room.Index(value = ["action_category", "created_at"]),
    ],
)
data class ActionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "conversation_id") val conversationId: Int? = null,
    @ColumnInfo(name = "action_type") val actionType: String,
    @ColumnInfo(name = "action_category") val actionCategory: String, // Device, Communication, Calendar, Health, Social, Search
    @ColumnInfo(name = "status") val status: String, // pending, success, failed, cancelled
    @ColumnInfo(name = "input_json") val inputJson: String? = null,
    @ColumnInfo(name = "output_json") val outputJson: String? = null,
    @ColumnInfo(name = "reasoning_chain_json") val reasoningChainJson: String? = null,
    @ColumnInfo(name = "error_message") val errorMessage: String? = null,
    @ColumnInfo(name = "user_confirmed", defaultValue = "0") val userConfirmed: Boolean = false,
    @ColumnInfo(name = "execution_time_ms") val executionTimeMs: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

/** Routine — user-defined IF-THEN automation workflow. */
@Entity(tableName = "routine")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "description") val description: String? = null,
    @ColumnInfo(name = "trigger_json") val triggerJson: String,
    @ColumnInfo(name = "actions_json") val actionsJson: String,
    @ColumnInfo(name = "is_active", defaultValue = "1") val isActive: Boolean = true,
    @ColumnInfo(name = "requires_confirmation", defaultValue = "1") val requiresConfirmation: Boolean = true,
    @ColumnInfo(name = "run_count", defaultValue = "0") val runCount: Int = 0,
    @ColumnInfo(name = "success_count", defaultValue = "0") val successCount: Int = 0,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "last_run_at") val lastRunAt: Long? = null,
)

/** Routine execution record. */
@Entity(
    tableName = "routine_execution",
    foreignKeys = [
        androidx.room.ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routine_id"],
            onDelete = androidx.room.ForeignKey.CASCADE,
        )
    ],
    indices = [androidx.room.Index("routine_id")],
)
data class RoutineExecutionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "routine_id") val routineId: Int,
    @ColumnInfo(name = "status") val status: String, // success, failed, partial, cancelled
    @ColumnInfo(name = "trigger_info_json") val triggerInfoJson: String? = null,
    @ColumnInfo(name = "results_json") val resultsJson: String? = null,
    @ColumnInfo(name = "started_at") val startedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "completed_at") val completedAt: Long? = null,
)

/** Cached health metric from Health Connect. */
@Entity(
    tableName = "health_cache",
    indices = [
        androidx.room.Index("date"),
        androidx.room.Index("metric_type"),
        androidx.room.Index(value = ["date", "metric_type"]),
    ],
)
data class HealthCacheEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "date") val date: String, // YYYY-MM-DD
    @ColumnInfo(name = "metric_type") val metricType: String, // steps, sleep, heart_rate, calories, exercise, hydration
    @ColumnInfo(name = "value") val value: Double,
    @ColumnInfo(name = "unit") val unit: String, // count, hours, bpm, kcal, minutes, ml
    @ColumnInfo(name = "source_app") val sourceApp: String? = null,
    @ColumnInfo(name = "details_json") val detailsJson: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "synced_at") val syncedAt: Long? = null,
)

/** Health goal target. */
@Entity(tableName = "health_goals")
data class HealthGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "goal_type") val goalType: String,
    @ColumnInfo(name = "target_value") val targetValue: Double,
    @ColumnInfo(name = "current_value") val currentValue: Double? = null,
    @ColumnInfo(name = "unit") val unit: String,
    @ColumnInfo(name = "frequency") val frequency: String, // daily, weekly, monthly
    @ColumnInfo(name = "is_active", defaultValue = "1") val isActive: Boolean = true,
    @ColumnInfo(name = "start_date") val startDate: String,
    @ColumnInfo(name = "end_date") val endDate: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

/** Indexed device content for semantic search. */
@Entity(
    tableName = "content_index",
    indices = [
        androidx.room.Index("content_type"),
        androidx.room.Index("last_modified"),
        androidx.room.Index("keywords"),
    ],
)
data class ContentIndexEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "content_type") val contentType: String, // contact, contact_email, app, message, file
    @ColumnInfo(name = "source_id") val sourceId: String = "",
    @ColumnInfo(name = "source_uri") val sourceUri: String = "",
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "snippet") val snippet: String? = null,
    @ColumnInfo(name = "body_text") val bodyText: String? = null,
    @ColumnInfo(name = "keywords") val keywords: String? = null,
    @ColumnInfo(name = "source_app") val sourceApp: String? = null,
    @ColumnInfo(name = "embedding") val embedding: ByteArray? = null,
    @ColumnInfo(name = "metadata_json") val metadataJson: String? = null,
    @ColumnInfo(name = "last_modified") val lastModified: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "indexed_at") val indexedAt: Long = System.currentTimeMillis(),
)

/** Immutable audit trail entry. */
@Entity(
    tableName = "audit_log",
    indices = [
        androidx.room.Index("event_type"),
        androidx.room.Index(value = ["event_type", "created_at"]),
    ],
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "event_type") val eventType: String, // permission_change, data_access, action_executed, settings_change
    @ColumnInfo(name = "event_category") val eventCategory: String, // security, privacy, automation, system
    @ColumnInfo(name = "description") val description: String,
    @ColumnInfo(name = "details_json") val detailsJson: String? = null,
    @ColumnInfo(name = "user_initiated", defaultValue = "1") val userInitiated: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

// ═══════════════════════════════════════════════════════════════
// Tasks & Habits (Phase 3)
// ═══════════════════════════════════════════════════════════════

/** User task — a to-do item with priority, due date, and completion state. */
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "description") val description: String? = null,
    @ColumnInfo(name = "priority") val priority: String = "medium", // low, medium, high
    @ColumnInfo(name = "due_date") val dueDate: Long? = null,
    @ColumnInfo(name = "is_completed") val isCompleted: Boolean = false,
    @ColumnInfo(name = "completed_at") val completedAt: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

/** Habit definition — a recurring behavior to track with streak counting. */
@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "emoji") val emoji: String = "✅",
    @ColumnInfo(name = "frequency") val frequency: String = "daily", // daily, weekly
    @ColumnInfo(name = "current_streak") val currentStreak: Int = 0,
    @ColumnInfo(name = "longest_streak") val longestStreak: Int = 0,
    @ColumnInfo(name = "last_completed_date") val lastCompletedDate: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

/** Habit completion record — one entry per habit per day completed. */
@Entity(tableName = "habit_completions")
data class HabitCompletionEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "habit_id") val habitId: Int,
    @ColumnInfo(name = "completed_date") val completedDate: Long, // epoch millis, normalized to start-of-day
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)

// ═══════════════════════════════════════════════════════════════
// Notifications (Phase 7)
// ═══════════════════════════════════════════════════════════════

/** Captured notification from NotificationListenerService. */
@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "package_name") val packageName: String,
    @ColumnInfo(name = "app_name") val appName: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "text") val text: String,
    @ColumnInfo(name = "post_time") val postTime: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
)
