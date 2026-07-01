package com.arkai.aria.data.intents

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserIntentDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(intent: UserIntent): Long

    @Update
    suspend fun update(intent: UserIntent)

    @Query("DELETE FROM user_intents WHERE id = :id")
    suspend fun delete(id: Long)

    /** All confirmed + active intents — these influence recommendations. */
    @Query("""
        SELECT * FROM user_intents
        WHERE is_active = 1 AND confirmed_by_user = 1
        ORDER BY target_date ASC, created_at DESC
    """)
    fun getConfirmedActiveIntents(): Flow<List<UserIntent>>

    /** Suspend version for LifeContextRepository fast reads. */
    @Query("""
        SELECT * FROM user_intents
        WHERE is_active = 1 AND confirmed_by_user = 1
        ORDER BY target_date ASC, created_at DESC
    """)
    suspend fun getConfirmedActiveIntentsList(): List<UserIntent>

    /** Pending intents awaiting confirmation — for Chat to surface to the user. */
    @Query("""
        SELECT * FROM user_intents
        WHERE confirmed_by_user = 0 AND is_active = 1
        ORDER BY created_at DESC
        LIMIT 1
    """)
    suspend fun getPendingConfirmation(): UserIntent?

    @Query("SELECT * FROM user_intents WHERE id = :id")
    suspend fun getById(id: Long): UserIntent?

    /** Mark an intent as confirmed — now it influences the agent. */
    @Query("""
        UPDATE user_intents
        SET confirmed_by_user = 1, updated_at = :now
        WHERE id = :id
    """)
    suspend fun confirm(id: Long, now: Long = System.currentTimeMillis())

    /** Deactivate rather than hard-delete — preserves history. */
    @Query("""
        UPDATE user_intents
        SET is_active = 0, updated_at = :now
        WHERE id = :id
    """)
    suspend fun deactivate(id: Long, now: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM user_intents WHERE is_active = 1 AND confirmed_by_user = 1")
    suspend fun countConfirmedActive(): Int
}
