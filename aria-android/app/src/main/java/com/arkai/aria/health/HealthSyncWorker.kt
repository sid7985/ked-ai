package com.arkai.aria.health

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.arkai.aria.data.db.dao.HealthDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Health Sync Worker — Periodic background sync of health data.
 *
 * Runs every 6 hours to pull latest data from Health Connect
 * into the Room cache. This ensures the agent always has
 * recent health context even when the Health screen isn't open.
 *
 * Constraints:
 * - Requires device not in low battery
 * - Does NOT require network (all on-device)
 */
@HiltWorker
class HealthSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val healthConnectManager: HealthConnectManager,
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "HealthSyncWorker"
        const val WORK_NAME = "aria_health_sync"

        /**
         * Enqueue the periodic health sync.
         * Call once from Application.onCreate or after onboarding.
         */
        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<HealthSyncWorker>(
                6, TimeUnit.HOURS,
                30, TimeUnit.MINUTES, // flex interval
            )
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS,
                )
                .addTag("health_sync")
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )

            Log.i(TAG, "Health sync scheduled (every 6 hours)")
        }

        /** Cancel the periodic sync. */
        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }

    override suspend fun doWork(): Result {
        Log.i(TAG, "Starting health data sync...")

        if (!healthConnectManager.isAvailable()) {
            Log.w(TAG, "Health Connect not available, skipping sync")
            return Result.success()
        }

        return try {
            val today = LocalDate.now()
            val weekAgo = today.minusDays(7)

            // Sync last 7 days of data
            healthConnectManager.getSteps(weekAgo, today)
            healthConnectManager.getSleep(weekAgo, today)
            healthConnectManager.getHeartRate(weekAgo, today)

            Log.i(TAG, "Health sync complete")
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Health sync failed", e)
            Result.retry()
        }
    }
}
