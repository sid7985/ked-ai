package com.arkai.aria.ui.health

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arkai.aria.data.db.dao.HealthDao
import com.arkai.aria.data.db.entities.HealthCacheEntity
import com.arkai.aria.data.db.entities.HealthGoalEntity
import com.arkai.aria.health.HealthConnectManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/**
 * HealthViewModel — provides live health data for the Health Dashboard.
 *
 * Exposes:
 * - Today's snapshot (steps, sleep, heart rate)
 * - Active health goals with progress
 * - Weekly trends
 * - Refresh trigger
 */
@HiltViewModel
class HealthViewModel @Inject constructor(
    private val healthConnectManager: HealthConnectManager,
    private val healthDao: HealthDao,
) : ViewModel() {

    data class HealthSnapshot(
        val steps: Long = 0,
        val sleepHours: Double = 0.0,
        val heartRateAvg: Int = 0,
        val isLoading: Boolean = true,
    )

    private val _snapshot = MutableStateFlow(HealthSnapshot())
    val snapshot: StateFlow<HealthSnapshot> = _snapshot.asStateFlow()

    val activeGoals: StateFlow<List<HealthGoalEntity>> = healthDao.getActiveGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _snapshot.value = _snapshot.value.copy(isLoading = true)

            try {
                val today = LocalDate.now()
                val steps = healthConnectManager.getSteps(today)
                val sleep = healthConnectManager.getSleep(today)
                val hr = healthConnectManager.getHeartRate(today)

                _snapshot.value = HealthSnapshot(
                    steps = steps.sumOf { it.value.toLong() },
                    sleepHours = sleep.firstOrNull()?.value ?: 0.0,
                    heartRateAvg = hr.firstOrNull()?.value?.toInt() ?: 0,
                    isLoading = false,
                )
            } catch (e: Exception) {
                _snapshot.value = _snapshot.value.copy(isLoading = false)
            }
        }
    }
}
