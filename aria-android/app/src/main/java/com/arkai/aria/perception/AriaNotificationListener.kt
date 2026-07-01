package com.arkai.aria.perception

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.arkai.aria.data.db.dao.NotificationDao
import com.arkai.aria.data.db.entities.NotificationEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentLinkedDeque
import javax.inject.Inject

/**
 * ARIA Notification Listener — Captures incoming notifications
 * from all apps for the agent to consume.
 */
@AndroidEntryPoint
class AriaNotificationListener : NotificationListenerService() {

    @Inject
    lateinit var notificationDao: NotificationDao

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + job)

    companion object {
        private const val TAG = "AriaNotifListener"
        var instance: AriaNotificationListener? = null
            private set
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        Log.i(TAG, "NotificationListener connected")
    }

    override fun onListenerDisconnected() {
        instance = null
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val extras = sbn.notification?.extras ?: return

        val packageName = sbn.packageName
        val title = extras.getCharSequence("android.title")?.toString() ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""
        
        if (packageName == applicationContext.packageName) return
        if (title.isBlank() && text.isBlank()) return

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
        
        Log.d(TAG, "Captured: $packageName — $title")
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {}

    override fun onDestroy() {
        super.onDestroy()
        job.cancel()
    }
}
