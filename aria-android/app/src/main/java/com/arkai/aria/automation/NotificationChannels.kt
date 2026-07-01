package com.arkai.aria.automation

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

/**
 * Notification Channel Registry — creates all ARIA notification channels.
 *
 * Channels:
 * - aria_agent: Real-time agent status updates
 * - aria_routines: Routine execution results
 * - aria_reminders: User-set reminders (high priority)
 * - aria_insights: Proactive insights and suggestions
 * - aria_health: Health alerts and goal achievements
 *
 * Call `createAll()` from AriaApplication.onCreate().
 */
object NotificationChannels {

    fun createAll(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channels = listOf(
            NotificationChannel(
                "aria_agent", "Agent Updates",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Real-time status updates from KEDai agent"
            },

            NotificationChannel(
                "aria_routines", "Routine Notifications",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Automation routine execution results"
            },

            NotificationChannel(
                "aria_reminders", "Reminders",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "User-set reminders from KEDai"
                enableVibration(true)
                enableLights(true)
            },

            NotificationChannel(
                "aria_insights", "Proactive Insights",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Proactive suggestions and pattern discoveries"
            },

            NotificationChannel(
                "aria_health", "Health Alerts",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Health goal achievements and alerts"
            },
        )

        nm.createNotificationChannels(channels)
    }
}
