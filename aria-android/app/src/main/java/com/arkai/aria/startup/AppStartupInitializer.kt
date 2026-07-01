package com.arkai.aria.startup

import android.content.Context
import android.util.Log
import com.arkai.aria.automation.DailyCheckInWorker
import com.arkai.aria.data.goals.GoalRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * AppStartupInitializer — runs all one-time setup tasks at app start.
 *
 * MainActivity only calls init(). It never touches Room directly.
 * New startup tasks are added here, not in the activity.
 *
 * Execution order:
 *   1. Seed default goals (idempotent)
 *   2. Schedule 9 PM daily check-in notification (idempotent — KEEP policy)
 *   3. [future] Run DB migrations
 *   4. [future] Validate API key
 *   5. [future] Sync remote config
 */
@Singleton
class AppStartupInitializer @Inject constructor(
    private val goalRepository: GoalRepository,
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun init() {
        // Schedule workers synchronously (they're idempotent — safe to call every launch)
        scheduleDailyCheckIn()

        scope.launch {
            try {
                goalRepository.seedDefaultGoals()
                Log.d(TAG, "Default goals seeded")
            } catch (e: Exception) {
                Log.e(TAG, "Goal seeding failed", e)
                // Non-fatal — app can still run without default goals
            }
        }
    }

    /**
     * Schedules the 9 PM daily check-in notification.
     * Uses KEEP policy — safe to call on every launch.
     */
    private fun scheduleDailyCheckIn() {
        try {
            DailyCheckInWorker.schedule(context)
            Log.d(TAG, "Daily check-in scheduled")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to schedule daily check-in", e)
        }
    }

    companion object {
        private const val TAG = "AppStartupInitializer"
    }
}
