package com.arkai.aria.ui.routines

import com.arkai.aria.data.db.dao.RoutineDao
import com.arkai.aria.data.db.dao.ActionLogDao
import com.arkai.aria.data.db.entities.RoutineEntity
import com.arkai.aria.routines.RoutineEngine
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoutinesViewModelTest {

    private lateinit var routineDao: RoutineDao
    private lateinit var routineEngine: RoutineEngine
    private lateinit var actionLogDao: ActionLogDao
    private lateinit var viewModel: RoutinesViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        routineDao = mockk(relaxed = true)
        routineEngine = mockk(relaxed = true)
        actionLogDao = mockk(relaxed = true)

        coEvery { routineDao.getActive() } returns flowOf(emptyList())
        coEvery { routineDao.getAll() } returns flowOf(emptyList())

        viewModel = RoutinesViewModel(routineDao, routineEngine, actionLogDao)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `toggleRoutine to active schedules routine and updates DB`() = runTest {
        val routine = RoutineEntity(
            id = 1,
            name = "Morning",
            triggerJson = "{}",
            actionsJson = "[]",
            isActive = false // initially inactive
        )

        viewModel.toggleRoutine(routine)
        advanceUntilIdle()

        coVerify { routineDao.update(match { it.isActive }) }
        verify { routineEngine.scheduleRoutine(match { it.isActive }) }
    }

    @Test
    fun `toggleRoutine to inactive cancels routine and updates DB`() = runTest {
        val routine = RoutineEntity(
            id = 2,
            name = "Evening",
            triggerJson = "{}",
            actionsJson = "[]",
            isActive = true // initially active
        )

        viewModel.toggleRoutine(routine)
        advanceUntilIdle()

        coVerify { routineDao.update(match { !it.isActive }) }
        verify { routineEngine.cancelRoutine(2) }
    }

    @Test
    fun `deleteRoutine removes routine from DB`() = runTest {
        val routine = RoutineEntity(
            id = 3,
            name = "Work",
            triggerJson = "{}",
            actionsJson = "[]",
        )

        viewModel.deleteRoutine(routine)
        advanceUntilIdle()

        coVerify { routineDao.delete(routine) }
    }
}
