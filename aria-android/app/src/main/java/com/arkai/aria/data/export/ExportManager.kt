package com.arkai.aria.data.export

import android.content.Context
import android.net.Uri
import com.arkai.aria.data.db.dao.ConversationDao
import com.arkai.aria.data.db.dao.HabitDao
import com.arkai.aria.data.db.dao.TaskDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExportManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val taskDao: TaskDao,
    private val habitDao: HabitDao,
    private val conversationDao: ConversationDao,
) {
    /**
     * Export all data (Tasks, Habits, and Conversations) to a single JSON file.
     */
    suspend fun exportToJson(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val rootObj = JSONObject()

            // 1. Export Tasks
            val tasks = taskDao.getAllTasks().first()
            val tasksArray = JSONArray()
            tasks.forEach { task ->
                val obj = JSONObject().apply {
                    put("id", task.id)
                    put("title", task.title)
                    put("description", task.description ?: "")
                    put("priority", task.priority)
                    put("is_completed", task.isCompleted)
                    put("created_at", task.createdAt)
                    put("completed_at", task.completedAt ?: 0)
                }
                tasksArray.put(obj)
            }
            rootObj.put("tasks", tasksArray)

            // 2. Export Habits
            val habits = habitDao.getAllHabits().first()
            val habitsArray = JSONArray()
            habits.forEach { habit ->
                val obj = JSONObject().apply {
                    put("id", habit.id)
                    put("name", habit.name)
                    put("emoji", habit.emoji)
                    put("frequency", habit.frequency)
                    put("current_streak", habit.currentStreak)
                    put("longest_streak", habit.longestStreak)
                }
                habitsArray.put(obj)
            }
            rootObj.put("habits", habitsArray)

            // 3. Export Active Conversations
            val conversations = conversationDao.getActiveConversations().first()
            val convArray = JSONArray()
            conversations.forEach { conv ->
                val obj = JSONObject().apply {
                    put("id", conv.id)
                    put("title", conv.title ?: "")
                    put("status", conv.status)
                    put("created_at", conv.createdAt)
                }
                // Fetch messages for each conversation
                val messages = conversationDao.getMessages(conv.id).first()
                val msgArray = JSONArray()
                messages.forEach { msg ->
                    val msgObj = JSONObject().apply {
                        put("id", msg.id)
                        put("role", msg.role)
                        put("content", msg.content)
                        put("created_at", msg.createdAt)
                    }
                    msgArray.put(msgObj)
                }
                obj.put("messages", msgArray)
                convArray.put(obj)
            }
            rootObj.put("conversations", convArray)

            // Write to Uri
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                OutputStreamWriter(outputStream).use { writer ->
                    writer.write(rootObj.toString(2))
                }
            } ?: throw IllegalStateException("Could not open OutputStream for Uri")

            Result.success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }

    /**
     * Export Tasks to CSV format.
     */
    suspend fun exportTasksToCsv(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val tasks = taskDao.getAllTasks().first()
            
            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                OutputStreamWriter(outputStream).use { writer ->
                    // Write header
                    writer.write("ID,Title,Description,Priority,IsCompleted,CreatedAt,CompletedAt\n")
                    // Write rows
                    tasks.forEach { task ->
                        val escapedTitle = task.title.replace("\"", "\"\"")
                        val escapedDesc = (task.description ?: "").replace("\"", "\"\"")
                        val line = "${task.id},\"$escapedTitle\",\"$escapedDesc\",${task.priority},${task.isCompleted},${task.createdAt},${task.completedAt ?: 0}\n"
                        writer.write(line)
                    }
                }
            } ?: throw IllegalStateException("Could not open OutputStream for Uri")

            Result.success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            Result.failure(e)
        }
    }
}
