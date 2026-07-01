package com.arkai.aria.ui.settings

import com.arkai.aria.data.UserPreferences
import com.arkai.aria.data.export.ExportManager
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
class SettingsViewModelTest {

    private lateinit var userPreferences: UserPreferences
    private lateinit var exportManager: ExportManager
    private lateinit var viewModel: SettingsViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        userPreferences = mockk(relaxed = true)
        exportManager = mockk(relaxed = true)

        coEvery { userPreferences.userName } returns flowOf("Test User")
        coEvery { userPreferences.communicationTone } returns flowOf("professional")
        coEvery { userPreferences.responseVerbosity } returns flowOf("concise")
        coEvery { userPreferences.cloudProcessingEnabled } returns flowOf(true)
        coEvery { userPreferences.requireConfirmation } returns flowOf(false)
        coEvery { userPreferences.visionModeEnabled } returns flowOf(true)
        coEvery { userPreferences.selectedInterests } returns flowOf(setOf("Tech"))
        coEvery { userPreferences.geminiApiKey } returns flowOf("api_key_123")
        coEvery { userPreferences.themeMode } returns flowOf("dark")

        viewModel = SettingsViewModel(userPreferences, exportManager)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initializes flows from UserPreferences`() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            launch { viewModel.userName.collect {} }
            launch { viewModel.communicationTone.collect {} }
            launch { viewModel.responseVerbosity.collect {} }
            launch { viewModel.cloudProcessingEnabled.collect {} }
            launch { viewModel.requireConfirmation.collect {} }
            launch { viewModel.selectedInterests.collect {} }
            launch { viewModel.geminiApiKey.collect {} }
            launch { viewModel.themeMode.collect {} }
        }
        
        advanceUntilIdle()
        assertEquals("Test User", viewModel.userName.value)
        assertEquals("professional", viewModel.communicationTone.value)
        assertEquals("concise", viewModel.responseVerbosity.value)
        assertEquals(true, viewModel.cloudProcessingEnabled.value)
        assertEquals(false, viewModel.requireConfirmation.value)
        assertEquals(setOf("Tech"), viewModel.selectedInterests.value)
        assertEquals("api_key_123", viewModel.geminiApiKey.value)
        assertEquals("dark", viewModel.themeMode.value)
        
        collectJob.cancel()
    }

    @Test
    fun `updateUserName calls UserPreferences`() = runTest {
        viewModel.updateUserName("New Name")
        advanceUntilIdle()
        coVerify { userPreferences.setUserName("New Name") }
    }

    @Test
    fun `setGeminiApiKey calls UserPreferences`() = runTest {
        viewModel.setGeminiApiKey("new_key")
        advanceUntilIdle()
        coVerify { userPreferences.setGeminiApiKey("new_key") }
    }

    @Test
    fun `toggleCloudProcessing calls UserPreferences`() = runTest {
        viewModel.toggleCloudProcessing()
        advanceUntilIdle()
        coVerify { userPreferences.setCloudProcessing(false) }
    }
}
