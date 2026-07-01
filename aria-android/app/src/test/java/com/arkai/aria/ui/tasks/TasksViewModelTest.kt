package com.arkai.aria.ui.tasks

import com.arkai.aria.data.db.dao.HabitDao
import com.arkai.aria.data.db.dao.TaskDao
import com.arkai.aria.data.db.entities.HabitCompletionEntity
import com.arkai.aria.data.db.entities.HabitEntity
import com.arkai.aria.data.db.entities.TaskEntity
import com.arkai.aria.data.events.LifeEventPublisher
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for TasksViewModel — verifies task CRUD,
 * habit completion with streak tracking, and state flows.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TasksViewModelTest {

    private lateinit var taskDao: TaskDao
    private lateinit var habitDao: HabitDao
    private lateinit var eventPublisher: LifeEventPublisher
    private lateinit var viewModel: TasksViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        taskDao = mockk(relaxed = true)
        habitDao = mockk(relaxed = true)
        eventPublisher = mockk(relaxed = true)

        // Default empty flows
        coEvery { taskDao.getActiveTasks() } returns flowOf(emptyList())
        coEvery { taskDao.getCompletedTasks() } returns flowOf(emptyList())
        coEvery { habitDao.getAllHabits() } returns flowOf(emptyList())

        viewModel = TasksViewModel(taskDao, habitDao, eventPublisher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ── Task Creation ──

    @Test
    fun `createTask inserts task with correct fields`() = runTest {
        val taskSlot = slot<TaskEntity>()
        coEvery { taskDao.insert(capture(taskSlot)) } returns 1L

        viewModel.createTask(
            title = "Buy groceries",
            description = "Milk, eggs, bread",
            priority = "high",
            dueDate = 1719619200000L,
        )
        advanceUntilIdle()

        val created = taskSlot.captured
        assertEquals("Buy groceries", created.title)
        assertEquals("Milk, eggs, bread", created.description)
        assertEquals("high", created.priority)
        assertEquals(1719619200000L, created.dueDate)
        assertFalse(created.isCompleted)
    }

    @Test
    fun `createTask uses medium priority by default`() = runTest {
        val taskSlot = slot<TaskEntity>()
        coEvery { taskDao.insert(capture(taskSlot)) } returns 1L

        viewModel.createTask(title = "Simple task")
        advanceUntilIdle()

        assertEquals("medium", taskSlot.captured.priority)
    }

    // ── Task Completion ──

    @Test
    fun `toggleTaskComplete marks incomplete task as completed`() = runTest {
        val task = TaskEntity(id = 5, title = "Test", isCompleted = false)

        viewModel.toggleTaskComplete(task)
        advanceUntilIdle()

        coVerify { taskDao.setCompleted(5, true, any()) }
    }

    @Test
    fun `toggleTaskComplete marks completed task as incomplete`() = runTest {
        val task = TaskEntity(id = 5, title = "Test", isCompleted = true)

        viewModel.toggleTaskComplete(task)
        advanceUntilIdle()

        coVerify { taskDao.setCompleted(5, false, null) }
    }

    // ── Task Deletion ──

    @Test
    fun `deleteTask calls DAO delete`() = runTest {
        val task = TaskEntity(id = 3, title = "Delete me")

        viewModel.deleteTask(task)
        advanceUntilIdle()

        coVerify { taskDao.delete(task) }
    }

    // ── Habit Creation ──

    @Test
    fun `createHabit inserts habit with correct fields`() = runTest {
        val habitSlot = slot<HabitEntity>()
        coEvery { habitDao.insert(capture(habitSlot)) } returns 1L

        viewModel.createHabit(name = "Meditation", emoji = "🧘", frequency = "daily")
        advanceUntilIdle()

        val created = habitSlot.captured
        assertEquals("Meditation", created.name)
        assertEquals("🧘", created.emoji)
        assertEquals("daily", created.frequency)
        assertEquals(0, created.currentStreak)
        assertEquals(0, created.longestStreak)
    }

    @Test
    fun `createHabit uses default emoji and frequency`() = runTest {
        val habitSlot = slot<HabitEntity>()
        coEvery { habitDao.insert(capture(habitSlot)) } returns 1L

        viewModel.createHabit(name = "Read")
        advanceUntilIdle()

        assertEquals("✅", habitSlot.captured.emoji)
        assertEquals("daily", habitSlot.captured.frequency)
    }

    // ── Habit Completion ──

    @Test
    fun `completeHabit inserts completion and increments streak`() = runTest {
        val habit = HabitEntity(id = 1, name = "Exercise", currentStreak = 3, longestStreak = 5)
        coEvery { habitDao.getCompletion(1, any()) } returns null
        coEvery { habitDao.insertCompletion(any()) } returns 1L

        val habitSlot = slot<HabitEntity>()
        coEvery { habitDao.update(capture(habitSlot)) } returns Unit

        viewModel.completeHabit(habit)
        advanceUntilIdle()

        // Should insert completion
        coVerify { habitDao.insertCompletion(any()) }

        // Should update streak
        val updated = habitSlot.captured
        assertEquals(4, updated.currentStreak)
        assertEquals(5, updated.longestStreak) // Not exceeded
    }

    @Test
    fun `completeHabit updates longest streak when exceeded`() = runTest {
        val habit = HabitEntity(id = 1, name = "Read", currentStreak = 5, longestStreak = 5)
        coEvery { habitDao.getCompletion(1, any()) } returns null
        coEvery { habitDao.insertCompletion(any()) } returns 1L

        val habitSlot = slot<HabitEntity>()
        coEvery { habitDao.update(capture(habitSlot)) } returns Unit

        viewModel.completeHabit(habit)
        advanceUntilIdle()

        val updated = habitSlot.captured
        assertEquals(6, updated.currentStreak)
        assertEquals(6, updated.longestStreak) // Now exceeded!
    }

    @Test
    fun `completeHabit skips if already completed today`() = runTest {
        val habit = HabitEntity(id = 1, name = "Water")
        coEvery { habitDao.getCompletion(1, any()) } returns HabitCompletionEntity(
            habitId = 1, completedDate = System.currentTimeMillis(),
        )

        viewModel.completeHabit(habit)
        advanceUntilIdle()

        // Should NOT insert a new completion
        coVerify(exactly = 0) { habitDao.insertCompletion(any()) }
        coVerify(exactly = 0) { habitDao.update(any()) }
    }

    // ── Habit Deletion ──

    @Test
    fun `deleteHabit calls DAO delete`() = runTest {
        val habit = HabitEntity(id = 2, name = "Delete me")

        viewModel.deleteHabit(habit)
        advanceUntilIdle()

        coVerify { habitDao.delete(habit) }
    }
}
