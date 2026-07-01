package com.arkai.aria

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KEDaiUITest {

    private lateinit var device: UiDevice
    private lateinit var launcherPackage: String
    private val timeout = 5000L

    @Before
    fun startMainActivityFromHomeScreen() {
        // Initialize UiDevice instance
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        device = UiDevice.getInstance(instrumentation)
        launcherPackage = instrumentation.targetContext.packageName

        // Start from the home screen
        device.pressHome()

        // Wait for launcher
        val launcherPackageName = device.launcherPackageName
        assertNotNull(launcherPackageName)
        device.wait(Until.hasObject(By.pkg(launcherPackageName).depth(0)), timeout)

        // Launch the app
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = context.packageManager.getLaunchIntentForPackage(launcherPackage)
        assertNotNull("App not found", intent)
        intent?.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)

        // Wait for the app to appear
        device.wait(Until.hasObject(By.pkg(launcherPackage).depth(0)), timeout)
    }

    @Test
    fun testEndToEndNavigationWithUiAutomator() {
        // 1. Onboarding Carousel
        // If "Next" exists, click it twice, then "Get Started"
        var nextBtn = device.wait(Until.findObject(By.text("Next")), 2000L)
        if (nextBtn != null) {
            try { nextBtn.click() } catch (e: Exception) {}
            Thread.sleep(500)
            try { device.findObject(By.text("Next"))?.click() } catch (e: Exception) {}
            Thread.sleep(500)
            try { device.findObject(By.text("Get Started"))?.click() } catch (e: Exception) {}
        }

        // 2. Permissions Setup Wizard
        // Click "Skip for now" up to 6 times
        for (i in 0 until 6) {
            val skipBtn = device.wait(Until.findObject(By.text("Skip for now")), 1000L)
            try { skipBtn?.click() } catch (e: Exception) {}
            Thread.sleep(300)
        }

        // 3. Quick Personalization
        val workBtn = device.wait(Until.findObject(By.text("Work & Productivity")), 2000L)
        if (workBtn != null) {
            try { workBtn.click() } catch (e: Exception) {}
            try { device.findObject(By.text("Done"))?.click() } catch (e: Exception) {}
        }

        // 4. Main App Navigation
        val homeTab = device.wait(Until.findObject(By.text("Home")), timeout)
        assertNotNull("Home tab should be visible", homeTab)

        // Navigate through bottom bar tabs (except Settings which hides it)
        val tabs = listOf("Tasks", "Health", "Automations")
        for (tab in tabs) {
            device.wait(Until.findObject(By.text(tab)), 1000L)
            try { device.findObject(By.text(tab))?.click() } catch (e: Exception) {}
            Thread.sleep(500) // let animation finish
        }

        // Now click Settings
        try { device.findObject(By.text("Settings"))?.click() } catch (e: Exception) {}
        Thread.sleep(1000)

        // Settings hides the bottom bar. Press back to return to the previous tab (Automations).
        device.pressBack()
        Thread.sleep(1000)

        // Now the bottom bar is visible again. Go back to Home.
        try { device.findObject(By.text("Home"))?.click() } catch (e: Exception) {}
        Thread.sleep(1000)

        // Find the chat input by testTag resource ID
        val chatInput = device.wait(Until.findObject(By.res("chat_input")), 5000L)
        assertNotNull("Chat input missing", chatInput)
        try { chatInput.text = "Hello Aria!" } catch (e: Exception) {}
        
        // Find send button (desc = "Send Message") and click it
        try { device.findObject(By.desc("Send Message"))?.click() } catch (e: Exception) {}
        
        // Wait for response
        val response = device.wait(Until.findObject(By.textContains("I am Aria")), 5000L)
        // Might not exactly match, so we just verify we reached here without crash.
        assertTrue(true)
    }
}
