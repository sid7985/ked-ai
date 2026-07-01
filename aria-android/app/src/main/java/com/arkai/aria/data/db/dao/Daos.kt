package com.arkai.aria.data.db.dao

import androidx.room.*
import com.arkai.aria.data.db.entities.*
import kotlinx.coroutines.flow.Flow

/** Conversation & message queries. */
@Dao
interface ConversationDao {
    @Insert suspend fun insertConversation(conversation: ConversationEntity): Long
    @Update suspend fun updateConversation(conversation: ConversationEntity)
    @Query("SELECT * FROM conversation WHERE status = 'active' ORDER BY updated_at DESC") fun getActiveConversations(): Flow<List<ConversationEntity>>
    @Query("SELECT * FROM conversation WHERE id = :id") suspend fun getById(id: Int): ConversationEntity?
    @Query("UPDATE conversation SET status = 'archived' WHERE id = :id") suspend fun archive(id: Int)

    @Insert suspend fun insertMessage(message: ChatMessageEntity): Long
    @Query("SELECT * FROM chat_message WHERE conversation_id = :convId ORDER BY created_at ASC") fun getMessages(convId: Int): Flow<List<ChatMessageEntity>>
    @Query("SELECT * FROM chat_message WHERE conversation_id = :convId ORDER BY created_at DESC LIMIT :limit") suspend fun getRecentMessages(convId: Int, limit: Int = 100): List<ChatMessageEntity>
    @Query("SELECT COUNT(*) FROM chat_message WHERE conversation_id = :convId") suspend fun getMessageCount(convId: Int): Int
}

/** Action log queries — for audit, learning, and transparency. */
@Dao
interface ActionLogDao {
    @Insert suspend fun insert(log: ActionLogEntity): Long
    @Query("SELECT * FROM action_log ORDER BY created_at DESC LIMIT :limit") fun getRecent(limit: Int = 50): Flow<List<ActionLogEntity>>
    @Query("SELECT * FROM action_log WHERE action_category = :category AND created_at >= :since ORDER BY created_at DESC")
    fun getByCategory(category: String, since: Long): Flow<List<ActionLogEntity>>
    @Query("SELECT action_category, COUNT(*) as count FROM action_log WHERE created_at >= :since GROUP BY action_category")
    suspend fun getCategoryStats(since: Long): List<CategoryStat>
}

data class CategoryStat(
    @ColumnInfo(name = "action_category") val category: String,
    @ColumnInfo(name = "count") val count: Int,
)

/** Routine CRUD + execution history. */
@Dao
interface RoutineDao {
    @Insert suspend fun insert(routine: RoutineEntity): Long
    @Update suspend fun update(routine: RoutineEntity)
    @Delete suspend fun delete(routine: RoutineEntity)
    @Query("SELECT * FROM routine WHERE is_active = 1 ORDER BY updated_at DESC") fun getActive(): Flow<List<RoutineEntity>>
    @Query("SELECT * FROM routine ORDER BY updated_at DESC") fun getAll(): Flow<List<RoutineEntity>>
    @Query("SELECT * FROM routine WHERE id = :id") suspend fun getById(id: Int): RoutineEntity?

    @Insert suspend fun insertExecution(execution: RoutineExecutionEntity): Long
    @Query("SELECT * FROM routine_execution WHERE routine_id = :routineId ORDER BY started_at DESC LIMIT :limit")
    fun getExecutions(routineId: Int, limit: Int = 20): Flow<List<RoutineExecutionEntity>>
}

/** Health data queries — cache and goals. */
@Dao
interface HealthDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertMetric(metric: HealthCacheEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertMetrics(metrics: List<HealthCacheEntity>)
    @Query("SELECT * FROM health_cache WHERE date = :date ORDER BY metric_type") suspend fun getByDate(date: String): List<HealthCacheEntity>
    @Query("SELECT * FROM health_cache WHERE date BETWEEN :from AND :to AND metric_type = :type ORDER BY date")
    suspend fun getRange(from: String, to: String, type: String): List<HealthCacheEntity>
    @Query("SELECT * FROM health_cache WHERE metric_type = :type ORDER BY date DESC LIMIT :limit")
    suspend fun getRecentMetrics(type: String, limit: Int = 7): List<HealthCacheEntity>

    @Insert suspend fun insertGoal(goal: HealthGoalEntity): Long
    @Update suspend fun updateGoal(goal: HealthGoalEntity)
    @Query("SELECT * FROM health_goals WHERE is_active = 1") fun getActiveGoals(): Flow<List<HealthGoalEntity>>
}

/** Content index for semantic search. */
@Dao
interface ContentIndexDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(entry: ContentIndexEntity)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsertAll(entries: List<ContentIndexEntity>)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(entries: List<ContentIndexEntity>)
    @Query("SELECT * FROM content_index WHERE content_type = :type ORDER BY last_modified DESC")
    fun getByType(type: String): Flow<List<ContentIndexEntity>>
    @Query("SELECT * FROM content_index WHERE title LIKE '%' || :query || '%' OR body_text LIKE '%' || :query || '%' ORDER BY last_modified DESC LIMIT :limit")
    suspend fun search(query: String, limit: Int = 50): List<ContentIndexEntity>
    @Query("SELECT * FROM content_index WHERE keywords LIKE :query AND content_type = :type ORDER BY last_modified DESC LIMIT :limit")
    suspend fun searchByType(query: String, type: String, limit: Int = 20): List<ContentIndexEntity>
    @Query("SELECT * FROM content_index ORDER BY last_modified DESC")
    suspend fun getAll(): List<ContentIndexEntity>
}

/** Audit log — append-only for security. */
@Dao
interface AuditLogDao {
    @Insert suspend fun insert(entry: AuditLogEntity): Long
    @Query("SELECT * FROM audit_log WHERE event_type = :type ORDER BY created_at DESC LIMIT :limit")
    fun getByType(type: String, limit: Int = 100): Flow<List<AuditLogEntity>>
    @Query("SELECT * FROM audit_log WHERE created_at >= :since ORDER BY created_at DESC")
    fun getSince(since: Long): Flow<List<AuditLogEntity>>
    @Query("SELECT * FROM audit_log ORDER BY created_at DESC LIMIT :limit")
    fun getRecent(limit: Int = 50): Flow<List<AuditLogEntity>>
    @Query("SELECT * FROM audit_log ORDER BY created_at DESC")
    fun getAll(): Flow<List<AuditLogEntity>>
    @Query("SELECT * FROM audit_log WHERE event_category = :category ORDER BY created_at DESC")
    fun getByCategory(category: String): Flow<List<AuditLogEntity>>
    @Query("SELECT * FROM audit_log WHERE description LIKE :query ORDER BY created_at DESC")
    fun search(query: String): Flow<List<AuditLogEntity>>
    @Query("SELECT * FROM audit_log WHERE event_category = :category AND description LIKE :query ORDER BY created_at DESC")
    fun searchInCategory(category: String, query: String): Flow<List<AuditLogEntity>>
}

// ═══════════════════════════════════════════════════════════════
// Tasks & Habits DAOs (Phase 3)
// ═══════════════════════════════════════════════════════════════

/** Task CRUD + queries. */
@Dao
interface TaskDao {
    @Insert suspend fun insert(task: TaskEntity): Long
    @Update suspend fun update(task: TaskEntity)
    @Delete suspend fun delete(task: TaskEntity)

    @Query("SELECT * FROM tasks WHERE is_completed = 0 ORDER BY CASE priority WHEN 'high' THEN 0 WHEN 'medium' THEN 1 ELSE 2 END, created_at DESC")
    fun getActiveTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE is_completed = 1 ORDER BY completed_at DESC")
    fun getCompletedTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY created_at DESC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT COUNT(*) FROM tasks WHERE is_completed = 1 AND completed_at >= :since")
    suspend fun getCompletedCountSince(since: Long): Int

    @Query("UPDATE tasks SET is_completed = :completed, completed_at = :completedAt WHERE id = :taskId")
    suspend fun setCompleted(taskId: Int, completed: Boolean, completedAt: Long?)

    /** One-shot query for ContextManager — returns active tasks without Flow. */
    @Query("SELECT * FROM tasks WHERE is_completed = 0 ORDER BY CASE priority WHEN 'high' THEN 0 WHEN 'medium' THEN 1 ELSE 2 END LIMIT 10")
    suspend fun getActiveTasksList(): List<TaskEntity>
}

/** Habit CRUD + completion tracking. */
@Dao
interface HabitDao {
    @Insert suspend fun insert(habit: HabitEntity): Long
    @Update suspend fun update(habit: HabitEntity)
    @Delete suspend fun delete(habit: HabitEntity)

    @Query("SELECT * FROM habits ORDER BY created_at ASC")
    fun getAllHabits(): Flow<List<HabitEntity>>

    @Insert suspend fun insertCompletion(completion: HabitCompletionEntity): Long

    @Query("SELECT * FROM habit_completions WHERE habit_id = :habitId AND completed_date = :date LIMIT 1")
    suspend fun getCompletion(habitId: Int, date: Long): HabitCompletionEntity?

    @Query("SELECT * FROM habit_completions WHERE habit_id = :habitId ORDER BY completed_date DESC")
    fun getCompletionsForHabit(habitId: Int): Flow<List<HabitCompletionEntity>>

    @Query("SELECT COUNT(*) FROM habit_completions WHERE completed_date = :date")
    suspend fun getCompletionsCountForDate(date: Long): Int

    /** One-shot query for ContextManager — returns all habits without Flow. */
    @Query("SELECT * FROM habits ORDER BY current_streak DESC")
    suspend fun getAllHabitsList(): List<HabitEntity>
}

// ═══════════════════════════════════════════════════════════════
// Notifications (Phase 7)
// ═══════════════════════════════════════════════════════════════

@Dao
interface NotificationDao {
    @Insert suspend fun insert(notification: NotificationEntity): Long
    @Query("SELECT * FROM notifications ORDER BY post_time DESC LIMIT :limit")
    fun getRecent(limit: Int = 100): Flow<List<NotificationEntity>>
    @Query("DELETE FROM notifications WHERE id = :id")
    suspend fun delete(id: Int)
}

