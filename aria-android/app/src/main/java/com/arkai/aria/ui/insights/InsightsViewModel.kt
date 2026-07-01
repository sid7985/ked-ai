package com.arkai.aria.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arkai.aria.data.db.dao.ActionLogDao
import com.arkai.aria.data.db.dao.HealthDao
import com.arkai.aria.data.db.entities.ActionLogEntity
import com.arkai.aria.health.HealthConnectManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * InsightsViewModel — Usage analytics and behavioral insights.
 *
 * Computes:
 * - Total actions executed today/week/month
 * - Actions by category breakdown
 * - Success rate percentage
 * - Most used tools
 * - Time saved estimate (based on action count × avg manual time)
 * - Streak tracking
 */
@HiltViewModel
class InsightsViewModel @Inject constructor(
    private val actionLogDao: ActionLogDao,
    private val healthDao: HealthDao,
    private val healthConnectManager: HealthConnectManager,
) : ViewModel() {

    data class InsightsData(
        val totalActionsToday: Int = 0,
        val totalActionsWeek: Int = 0,
        val successRate: Float = 0f,
        val topTools: List<ToolUsage> = emptyList(),
        val categoryBreakdown: Map<String, Int> = emptyMap(),
        val timeSavedMinutes: Int = 0,
        val currentStreak: Int = 0,
        val isLoading: Boolean = true,
    )

    data class ToolUsage(
        val name: String,
        val count: Int,
        val category: String,
    )

    private val _insights = MutableStateFlow(InsightsData())
    val insights: StateFlow<InsightsData> = _insights.asStateFlow()

    /** Health summary for the Health tab — null while loading */
    private val _healthSummary = MutableStateFlow<com.arkai.aria.health.HealthConnectManager.HealthSnapshot?>(null)
    val healthSummary: StateFlow<com.arkai.aria.health.HealthConnectManager.HealthSnapshot?> = _healthSummary.asStateFlow()

    val recentActions: StateFlow<List<ActionLogEntity>> = actionLogDao.getRecent(20)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        computeInsights()
        loadHealthSummary()
    }

    fun refresh() {
        computeInsights()
        loadHealthSummary()
    }

    private fun loadHealthSummary() {
        viewModelScope.launch {
            try {
                val snapshot = healthConnectManager.getTodaySnapshot()
                _healthSummary.value = snapshot
            } catch (e: Exception) {
                // Health Connect not available or no permissions
                _healthSummary.value = com.arkai.aria.health.HealthConnectManager.HealthSnapshot(
                    steps = 0, sleepHours = 0f, heartRateAvg = 0, isLoading = false
                )
            }
        }
    }

    private fun computeInsights() {
        viewModelScope.launch {
            _insights.value = _insights.value.copy(isLoading = true)

            try {
                val todayStart = System.currentTimeMillis() - (24 * 60 * 60 * 1000L)
                val weekStart = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000L)

                // Get all actions for analysis
                val allActions = actionLogDao.getRecent(500).first()
                val todayActions = allActions.filter { it.createdAt >= todayStart }
                val weekActions = allActions.filter { it.createdAt >= weekStart }

                // Success rate
                val successCount = weekActions.count { it.status == "success" }
                val successRate = if (weekActions.isNotEmpty()) {
                    successCount.toFloat() / weekActions.size
                } else 0f

                // Top tools
                val toolCounts = weekActions.groupBy { it.actionType }
                    .mapValues { it.value.size }
                    .entries
                    .sortedByDescending { it.value }
                    .take(5)
                    .map { (tool, count) ->
                        ToolUsage(
                            name = tool.replace("_", " ").replaceFirstChar { it.uppercase() },
                            count = count,
                            category = weekActions.first { it.actionType == tool }.actionCategory,
                        )
                    }

                // Category breakdown
                val categories = weekActions.groupBy { it.actionCategory }
                    .mapValues { it.value.size }

                // Time saved estimate (avg 2 min per automated action)
                val timeSaved = weekActions.size * 2

                // Streak (consecutive days with at least 1 action)
                val dayMillis = 24 * 60 * 60 * 1000L
                var streak = 0
                var checkDay = System.currentTimeMillis()
                while (true) {
                    val dayStart = checkDay - dayMillis
                    val hasAction = allActions.any { it.createdAt in dayStart..checkDay }
                    if (hasAction) {
                        streak++
                        checkDay = dayStart
                    } else break
                }

                _insights.value = InsightsData(
                    totalActionsToday = todayActions.size,
                    totalActionsWeek = weekActions.size,
                    successRate = successRate,
                    topTools = toolCounts,
                    categoryBreakdown = categories,
                    timeSavedMinutes = timeSaved,
                    currentStreak = streak,
                    isLoading = false,
                )
            } catch (e: Exception) {
                _insights.value = _insights.value.copy(isLoading = false)
            }
        }
    }
}
