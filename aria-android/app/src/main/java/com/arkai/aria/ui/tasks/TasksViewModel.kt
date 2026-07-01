package com.arkai.aria.ui.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arkai.aria.data.db.dao.HabitDao
import com.arkai.aria.data.db.dao.TaskDao
import com.arkai.aria.data.db.entities.HabitCompletionEntity
import com.arkai.aria.data.db.entities.HabitEntity
import com.arkai.aria.data.db.entities.TaskEntity
import com.arkai.aria.data.events.LifeEventPublisher
import com.arkai.aria.data.events.LifeEventType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

/**
 * TasksViewModel — manages tasks and habits with full CRUD.
 *
 * Publishes LifeEvents for every significant action so Aria Today
 * has accurate data for daily planning and recommendations.
 */
@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskDao: TaskDao,
    private val habitDao: HabitDao,
    private val eventPublisher: LifeEventPublisher,
) : ViewModel() {

    val activeTasks = taskDao.getActiveTasks().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )

    val completedTasks = taskDao.getCompletedTasks().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )

    val habits = habitDao.getAllHabits().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )

    // ── Task Operations ──

    fun createTask(title: String, description: String? = null, priority: String = "medium", dueDate: Long? = null) {
        viewModelScope.launch {
            taskDao.insert(TaskEntity(title = title, description = description, priority = priority, dueDate = dueDate))
            eventPublisher.publish(
                type = LifeEventType.TASK_CREATED,
                source = "Tasks",
                label = title,
                confidence = 1.0f,
            )
        }
    }

    fun toggleTaskComplete(task: TaskEntity) {
        viewModelScope.launch {
            if (task.isCompleted) {
                taskDao.setCompleted(task.id, false, null)
                eventPublisher.publish(
                    type = LifeEventType.TASK_REOPENED,
                    source = "Tasks",
                    label = task.title,
                    confidence = 1.0f,
                )
            } else {
                taskDao.setCompleted(task.id, true, System.currentTimeMillis())
                eventPublisher.publish(
                    type = LifeEventType.TASK_COMPLETED,
                    source = "Tasks",
                    label = task.title,
                    confidence = 1.0f,
                )
            }
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            if (!task.isCompleted) {
                eventPublisher.publish(
                    type = LifeEventType.TASK_SKIPPED,
                    source = "Tasks",
                    label = task.title,
                    confidence = 1.0f,
                )
            }
            taskDao.delete(task)
        }
    }

    // ── Habit Operations ──

    fun createHabit(name: String, emoji: String = "✅", frequency: String = "daily") {
        viewModelScope.launch {
            habitDao.insert(HabitEntity(name = name, emoji = emoji, frequency = frequency))
        }
    }

    fun completeHabit(habit: HabitEntity) {
        viewModelScope.launch {
            val todayStart = getTodayStartMillis()
            val existing = habitDao.getCompletion(habit.id, todayStart)
            if (existing == null) {
                habitDao.insertCompletion(
                    HabitCompletionEntity(habitId = habit.id, completedDate = todayStart)
                )
                val newStreak = habit.currentStreak + 1
                val newLongest = maxOf(newStreak, habit.longestStreak)
                habitDao.update(
                    habit.copy(
                        currentStreak = newStreak,
                        longestStreak = newLongest,
                        lastCompletedDate = todayStart,
                    )
                )
                eventPublisher.publish(
                    type = LifeEventType.HABIT_COMPLETED,
                    source = "Habits",
                    label = habit.name,
                    numericValue = newStreak.toFloat(),
                    confidence = 1.0f,
                )
                if (newStreak in listOf(7, 14, 21, 30, 60, 90, 100)) {
                    eventPublisher.publish(
                        type = LifeEventType.HABIT_STREAK_MILESTONE,
                        source = "Habits",
                        label = "${habit.name} — ${newStreak}-day streak",
                        numericValue = newStreak.toFloat(),
                        confidence = 1.0f,
                    )
                }
            }
        }
    }

    fun deleteHabit(habit: HabitEntity) {
        viewModelScope.launch { habitDao.delete(habit) }
    }

    private fun getTodayStartMillis(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
