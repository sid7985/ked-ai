package com.arkai.aria.data.goals

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGoal(goal: Goal): Long

    @Update
    suspend fun updateGoal(goal: Goal)

    @Query("SELECT * FROM goals WHERE is_active = 1 ORDER BY category ASC, created_at ASC")
    fun getActiveGoals(): Flow<List<Goal>>

    @Query("SELECT * FROM goals WHERE is_active = 1 ORDER BY category ASC")
    suspend fun getActiveGoalsOnce(): List<Goal>

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun getGoalById(id: Long): Goal?

    @Query("UPDATE goals SET is_active = 0, completed_at = :timestamp WHERE id = :id")
    suspend fun archiveGoal(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM goals WHERE is_active = 1")
    suspend fun getActiveGoalCount(): Int
}
