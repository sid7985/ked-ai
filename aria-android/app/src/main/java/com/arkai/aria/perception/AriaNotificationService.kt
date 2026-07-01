package com.arkai.aria.perception

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.arkai.aria.data.db.dao.NotificationDao
import com.arkai.aria.data.db.entities.NotificationEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Service that listens to incoming notifications.
 * Captures relevant notifications and stores them in the database for KEDai's context.
 */
@AndroidEntryPoint
class AriaNotificationService : NotificationListenerService() {

    @Inject
    lateinit var notificationDao: NotificationDao

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + job)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        sbn ?: return

        val notification = sbn.notification
        val extras = notification.extras

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val packageName = sbn.packageName

        // Filter out KEDai's own notifications and empty ones
        if (packageName == applicationContext.packageName) return
        if (title.isBlank() && text.isBlank()) return
        
        // Filter out foreground services, ongoing events, system UI
        if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return
        if ((notification.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0) return
        if (packageName == "android" || packageName == "com.android.systemui") return

        val appName = try {
            val pm = applicationContext.packageManager
            val ai = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(ai).toString()
        } catch (e: Exception) {
            packageName
        }

        val entity = NotificationEntity(
            packageName = packageName,
            appName = appName,
            title = title,
            text = text,
            postTime = sbn.postTime,
        )

        scope.launch {
            try {
                notificationDao.insert(entity)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        // Optionally handle removal if we want to sync state
    }

    override fun onDestroy() {
        super.onDestroy()
        job.cancel()
    }
}
