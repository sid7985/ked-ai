package com.arkai.aria.ui.notifications

import com.arkai.aria.data.db.dao.NotificationDao
import com.arkai.aria.data.db.entities.NotificationEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModelTest {

    private lateinit var notificationDao: NotificationDao
    private lateinit var viewModel: NotificationsViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        notificationDao = mockk(relaxed = true)

        val fakeNotifs = listOf(
            NotificationEntity(id = 1, packageName = "com.whatsapp", appName = "WhatsApp", title = "Msg", text = "Hi", postTime = 2000L),
            NotificationEntity(id = 2, packageName = "com.whatsapp", appName = "WhatsApp", title = "Msg2", text = "Hello", postTime = 1000L),
            NotificationEntity(id = 3, packageName = "com.google.android.gm", appName = "Gmail", title = "Mail", text = "Meeting", postTime = 3000L)
        )
        coEvery { notificationDao.getRecent(any()) } returns flowOf(fakeNotifs)

        viewModel = NotificationsViewModel(notificationDao)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `groups groups notifications by package name and sorts by time`() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.groups.collect {}
        }
        
        advanceUntilIdle()

        val groups = viewModel.groups.value
        assertEquals(2, groups.size)

        // Gmail should be first because its postTime is 3000L
        assertEquals("com.google.android.gm", groups[0].packageName)
        assertEquals("Gmail", groups[0].appName)
        assertEquals(1, groups[0].unreadCount)
        assertEquals(1, groups[0].notifications.size)

        // WhatsApp should be second
        assertEquals("com.whatsapp", groups[1].packageName)
        assertEquals("WhatsApp", groups[1].appName)
        assertEquals(2, groups[1].unreadCount)
        assertEquals(2, groups[1].notifications.size)
        
        collectJob.cancel()
    }

    @Test
    fun `deleteNotification calls DAO delete`() = runTest {
        viewModel.deleteNotification(5)
        advanceUntilIdle()

        coVerify { notificationDao.delete(5) }
    }
}
