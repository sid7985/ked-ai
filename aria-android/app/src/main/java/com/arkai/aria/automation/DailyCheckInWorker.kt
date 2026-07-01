package com.arkai.aria.automation

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.arkai.aria.MainActivity
import com.arkai.aria.R
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * DailyCheckInWorker — Sends a conversational check-in notification at 9 PM.
 *
 * Framing: Not "How was your day?" — but "Before today ends… how did it go?"
 * The notification includes quick-reply mood actions so users can respond
 * without opening the app.
 *
 * North-star metric this worker enables:
 *   High task completion + "Bad day" → tasks were the wrong tasks
 *   (qualitative signal pairs with quantitative event data)
 *
 * Schedule: 9 PM daily. Fixed for v1 — adaptive timing is Track B.
 */
@HiltWorker
class DailyCheckInWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
) : CoroutineWorker(context, params) {

    companion object {
        const val WORK_NAME = "daily_check_in"
        const val CHANNEL_ID = "aria_checkin"
        const val NOTIFICATION_ID = 8001

        /** Schedule the recurring 9 PM worker. Call from AppStartupInitializer. */
        fun schedule(context: Context) {
            val now = Calendar.getInstance()
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 21)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
            }

            val initialDelayMs = target.timeInMillis - now.timeInMillis

            val request = PeriodicWorkRequestBuilder<DailyCheckInWorker>(
                repeatInterval = 1,
                repeatIntervalTimeUnit = TimeUnit.DAYS,
            )
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.NOT_REQUIRED)
                        .build()
                )
                .addTag(WORK_NAME)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP, // don't reset if already scheduled
                request,
            )
        }
    }

    override suspend fun doWork(): Result {
        sendCheckInNotification()
        return Result.success()
    }

    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    private fun sendCheckInNotification() {
        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE)
            as NotificationManager

        ensureChannel(nm)

        // Deep-link to CheckInSheet when notification is tapped
        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            action = "aria.action.OPEN_CHECKIN"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            applicationContext, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // Quick-reply mood actions — respond without opening the app
        val moodActions = listOf(
            "Great" to 4,
            "Good" to 3,
            "Difficult" to 2,
            "Bad" to 1,
        ).map { (label, value) ->
            val intent = Intent(applicationContext, CheckInResponseReceiver::class.java).apply {
                action = CheckInResponseReceiver.ACTION_MOOD_QUICK
                putExtra(CheckInResponseReceiver.EXTRA_MOOD_VALUE, value)
            }
            val pi = PendingIntent.getBroadcast(
                applicationContext, value, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            NotificationCompat.Action.Builder(0, label, pi).build()
        }

        val builder = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_aria_notification)
            .setContentTitle("Before today ends\u2026")
            .setContentText("How did it go?")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("How did today go? Tap to give Aria a quick update.")
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openPendingIntent)
            .setAutoCancel(true)

        moodActions.forEach { action -> builder.addAction(action) }

        nm.notify(NOTIFICATION_ID, builder.build())
    }

    private fun ensureChannel(nm: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Daily Check-in",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Evening check-in to pair with your day's activity"
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }
}
