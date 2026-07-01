package com.arkai.aria.ui.notifications

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arkai.aria.data.db.dao.NotificationDao
import com.arkai.aria.data.db.entities.NotificationEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * NotificationsViewModel — Groups and manages captured notifications.
 *
 * Reads from the NotificationDao and groups by app for the Notifications screen.
 */
@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val notificationDao: NotificationDao
) : ViewModel() {

    data class NotificationGroup(
        val appName: String,
        val packageName: String,
        val notifications: List<NotificationEntity>,
        val unreadCount: Int,
    )

    val groups: StateFlow<List<NotificationGroup>> = notificationDao.getRecent(100).map { allNotifications ->
        allNotifications
            .groupBy { it.packageName }
            .map { (packageName, notifs) ->
                NotificationGroup(
                    appName = notifs.first().appName.takeIf { it.isNotBlank() } ?: packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() },
                    packageName = packageName,
                    notifications = notifs,
                    unreadCount = notifs.size,
                )
            }
            .sortedByDescending { it.notifications.firstOrNull()?.postTime ?: 0 }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun deleteNotification(id: Int) {
        viewModelScope.launch {
            notificationDao.delete(id)
        }
    }
}
