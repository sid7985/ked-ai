package com.arkai.aria.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arkai.aria.data.UserPreferences
import com.arkai.aria.data.db.dao.ActionLogDao
import com.arkai.aria.data.db.dao.HealthDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * HomeViewModel — provides live data for the home dashboard.
 *
 * Feeds:
 * - User name from DataStore
 * - Recent actions from ActionLogDao
 * - Active health goals
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    userPreferences: UserPreferences,
    actionLogDao: ActionLogDao,
    healthDao: HealthDao,
) : ViewModel() {

    val userName = userPreferences.userName.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        "User",
    )

    val recentActions = actionLogDao.getRecent(5).stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )

    val healthGoals = healthDao.getActiveGoals().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList(),
    )
}
