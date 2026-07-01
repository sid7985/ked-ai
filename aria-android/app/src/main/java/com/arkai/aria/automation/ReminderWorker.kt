package com.arkai.aria.automation

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.*
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Reminder Worker — Fires a single reminder notification at a scheduled time.
 *
 * Created by the set_reminder tool. Uses OneTimeWorkRequest with initial delay.
 */
@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "ReminderWorker"
        private const val CHANNEL_ID = "aria_reminders"
        private const val CHANNEL_NAME = "Reminders"
        private const val KEY_TITLE = "reminder_title"
        private const val KEY_BODY = "reminder_body"

        /**
         * Schedule a reminder notification.
         */
        fun schedule(
            context: Context,
            title: String,
            body: String = "",
            delayMinutes: Long,
        ) {
            val inputData = Data.Builder()
                .putString(KEY_TITLE, title)
                .putString(KEY_BODY, body)
                .build()

            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
                .setInputData(inputData)
                .addTag("aria_reminder")
                .build()

            WorkManager.getInstance(context).enqueue(request)
            Log.i(TAG, "Reminder scheduled: '$title' in ${delayMinutes}m")
        }
    }

    override suspend fun doWork(): Result {
        val title = inputData.getString(KEY_TITLE) ?: "Reminder"
        val body = inputData.getString(KEY_BODY) ?: ""

        createChannel()

        val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("⏰ $title")
            .setContentText(body.ifEmpty { "Time for your reminder!" })
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .build()

        nm.notify(System.currentTimeMillis().toInt(), notification)
        Log.i(TAG, "Reminder fired: '$title'")
        return Result.success()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH)
            channel.description = "Reminder notifications from KEDai"
            val nm = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }
}
