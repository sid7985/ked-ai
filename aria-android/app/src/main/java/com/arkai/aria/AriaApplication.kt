package com.arkai.aria

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.arkai.aria.automation.NotificationChannels
import com.arkai.aria.health.HealthSyncWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * ARIA Application entry point.
 *
 * Initializes:
 * - Hilt dependency injection
 * - Notification channels (5 channels)
 * - WorkManager with Hilt worker factory
 * - Periodic health data sync (every 6 hours)
 */
@HiltAndroidApp
class AriaApplication : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .setMinimumLoggingLevel(if (BuildConfig.DEBUG) Log.DEBUG else Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()

        // Create all notification channels
        NotificationChannels.createAll(this)

        // Schedule periodic health data sync
        HealthSyncWorker.enqueue(this)

        Log.i("AriaApp", "ARIA initialized — channels created, health sync scheduled")
    }
}
