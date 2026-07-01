package com.arkai.aria.ui.today

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.arkai.aria.agent.AgentLoop
import com.arkai.aria.agent.PromptBuilder
import com.arkai.aria.agent.TodayPlan
import com.arkai.aria.automation.DailyAggregatorWorker
import com.arkai.aria.data.context.LifeContextRepository
import com.arkai.aria.data.context.TodaySnapshot
import com.arkai.aria.data.events.LifeEventPublisher
import com.arkai.aria.data.events.LifeEventRepository
import com.arkai.aria.data.events.LifeEventType
import com.arkai.aria.data.recommendations.Recommendation
import com.arkai.aria.data.recommendations.RecommendationDao
import com.arkai.aria.data.recommendations.RecommendationResponse
import com.arkai.aria.data.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import javax.inject.Inject

import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import android.util.Log
import com.arkai.aria.agent.FocusAction

/**
 * AriaTodayViewModel — Powers the Aria Today screen.
 *
 * Two-speed loading:
 *   1. Snapshot (Brain 1, instant) — loads from pre-aggregated Room data, no LLM wait.
 *      If data is stale, triggers an immediate one-shot aggregation.
 *   2. TodayPlan (Brain 2, async) — skeleton shown while AgentLoop generates the plan.
 *
 * User responses (Accept / Modify / Ignore / Complete) are fed back into the
 * Life Event Store to drive Aria's self-improvement loop.
 */
@HiltViewModel
class AriaTodayViewModel @Inject constructor(
    private val contextRepository: LifeContextRepository,
    private val agentLoop: AgentLoop,
    private val promptBuilder: PromptBuilder,
    private val recommendationDao: RecommendationDao,
    private val eventRepository: LifeEventRepository,
    private val publisher: LifeEventPublisher,
    private val userPreferences: UserPreferences,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    // ── Instant Load State ────────────────────────────────────────

    val userName: StateFlow<String> = userPreferences.userName
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    // ── Snapshot State (Brain 1, loads first) ─────────────────────

    private val _snapshot = MutableStateFlow<TodaySnapshot?>(null)
    val snapshot: StateFlow<TodaySnapshot?> = _snapshot.asStateFlow()

    private val _snapshotLoading = MutableStateFlow(true)
    val snapshotLoading: StateFlow<Boolean> = _snapshotLoading.asStateFlow()

    // ── Plan State (Brain 2, loads async) ─────────────────────────

    private val _plan = MutableStateFlow<TodayPlan?>(null)
    val plan: StateFlow<TodayPlan?> = _plan.asStateFlow()

    private val _planLoading = MutableStateFlow(false)
    val planLoading: StateFlow<Boolean> = _planLoading.asStateFlow()

    // ── Combined Primary Focus Action (Three-level fallback) ──────

    val primaryAction: StateFlow<FocusAction> = combine(plan, snapshot) { plan, snapshot ->
        if (plan != null && plan.priorities.isNotEmpty()) {
            val firstRec = plan.priorities.first()
            FocusAction(
                text = firstRec.text,
                evidenceLine = firstRec.rationale,
                estimatedMinutes = firstRec.estimatedMinutes,
                confidence = firstRec.confidence,
                source = FocusAction.Source.AI_PLAN,
                recommendationId = firstRec.id
            )
        } else if (snapshot != null && snapshot.tasks.upcomingDue.isNotEmpty()) {
            FocusAction(
                text = snapshot.tasks.upcomingDue.first(),
                evidenceLine = "This is your next upcoming task deadline.",
                estimatedMinutes = null,
                confidence = 0.7f,
                source = FocusAction.Source.SNAPSHOT_TASK
            )
        } else {
            FocusAction.DEFAULT
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FocusAction.DEFAULT)

    // ── Progress Celebration (Single win of the day) ──────────────

    private val _topWin = MutableStateFlow<com.arkai.aria.data.wins.Win?>(null)
    val topWin: StateFlow<com.arkai.aria.data.wins.Win?> = _topWin.asStateFlow()

    // ── Stale indicator ───────────────────────────────────────────

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    // ── Why? Explanation State ─────────────────────────────────────

    private val _whyExplanation = MutableStateFlow<WhyState>(WhyState.Hidden)
    val whyExplanation: StateFlow<WhyState> = _whyExplanation.asStateFlow()

    sealed class WhyState {
        data object Hidden : WhyState()
        data object Loading : WhyState()
        data class Shown(val recommendation: Recommendation, val explanation: String) : WhyState()
    }

    init {
        loadSnapshot()
    }

    /**
     * Step 1: Load snapshot instantly from Brain 1 (no LLM).
     * If data is stale (aggregator hasn't run today), trigger a one-shot
     * aggregation and refresh after it completes.
     */
    private fun loadSnapshot() {
        viewModelScope.launch {
            try {
                _snapshotLoading.value = true

                // Check if today's aggregation has run yet (app-open midnight check)
                if (contextRepository.isTodayStale()) {
                    _isRefreshing.value = true
                    triggerImmediateAggregation()
                }

                val snapshot = contextRepository.getTodaySnapshot()
                _snapshot.value = snapshot
                _snapshotLoading.value = false
                _isRefreshing.value = false

                publisher.publish(
                    type = LifeEventType.APP_OPENED,
                    source = "AriaTodayScreen",
                    confidence = 1.0f,
                )

                loadTopWin(snapshot)

                // Step 2: Start Brain 2 async plan generation
                generatePlan()
            } catch (e: Exception) {
                _snapshotLoading.value = false
                _isRefreshing.value = false
            }
        }
    }

    private fun loadTopWin(snapshot: TodaySnapshot) {
        viewModelScope.launch {
            try {
                val fourteenDaysAgo = System.currentTimeMillis() - java.util.concurrent.TimeUnit.DAYS.toMillis(14)
                val events = eventRepository.getHighConfidenceEvents(
                    minConfidence = 0.7f,
                    from = fourteenDaysAgo,
                    to = System.currentTimeMillis()
                )
                val win = com.arkai.aria.data.wins.WinDetector.detectTopWin(snapshot, events)
                _topWin.value = win
            } catch (e: Exception) {
                Log.e("AriaTodayViewModel", "Failed to detect win", e)
            }
        }
    }

    /**
     * Dismiss the top win card for the day.
     */
    fun dismissWin() {
        _topWin.value = null
    }

    /** Trigger an immediate one-shot DailyAggregatorWorker run. */
    private fun triggerImmediateAggregation() {
        val request = OneTimeWorkRequestBuilder<DailyAggregatorWorker>()
            .addTag("aggregator_app_open")
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }

    /**
     * Step 2: Generate TodayPlan via Brain 2 (async, after snapshot shown).
     */
    private fun generatePlan() {
        viewModelScope.launch {
            try {
                _planLoading.value = true
                val fullContext = contextRepository.getContext()
                val plan = agentLoop.generateTodayPlan(fullContext, promptBuilder, recommendationDao)
                _plan.value = plan

                plan.priorities.forEach { rec ->
                    recommendationDao.markShown(rec.id)
                    publisher.publish(
                        type = LifeEventType.RECOMMENDATION_SHOWN,
                        source = "AriaTodayScreen",
                        label = rec.id,
                        confidence = 1.0f,
                    )
                }
            } catch (_: Exception) {
                // Plan generation failed — UI shows fallback, snapshot still visible
            } finally {
                _planLoading.value = false
            }
        }
    }

    /** Pull-to-refresh — reloads both snapshot and plan. */
    fun refresh() {
        _plan.value = null
        loadSnapshot()
    }

    // ── Schedule Response Actions ─────────────────────────────────

    fun acceptSchedule() {
        viewModelScope.launch {
            publisher.publish(LifeEventType.SCHEDULE_ACCEPTED, "AriaTodayFeedback", confidence = 1.0f)
            _plan.value?.priorities?.forEach { rec ->
                recommendationDao.recordResponse(rec.id, RecommendationResponse.ACCEPTED.name)
                publisher.publish(LifeEventType.RECOMMENDATION_ACCEPTED, "AriaTodayFeedback",
                    label = rec.id, confidence = 1.0f)
            }
        }
    }

    fun completeRecommendation(rec: Recommendation) {
        viewModelScope.launch {
            recommendationDao.recordResponse(rec.id, RecommendationResponse.COMPLETED.name)
            publisher.publish(LifeEventType.RECOMMENDATION_COMPLETED, "AriaTodayFeedback",
                label = rec.id, confidence = 1.0f)
        }
    }

    fun ignoreSchedule() {
        viewModelScope.launch {
            publisher.publish(LifeEventType.SCHEDULE_IGNORED, "AriaTodayFeedback", confidence = 1.0f)
            _plan.value?.priorities?.forEach { rec ->
                recommendationDao.recordResponse(rec.id, RecommendationResponse.IGNORED.name)
                publisher.publish(LifeEventType.RECOMMENDATION_IGNORED, "AriaTodayFeedback",
                    label = rec.id, confidence = 1.0f)
            }
        }
    }

    fun modifySchedule() {
        viewModelScope.launch {
            publisher.publish(LifeEventType.SCHEDULE_MODIFIED, "AriaTodayFeedback", confidence = 1.0f)
            _plan.value?.priorities?.forEach { rec ->
                recommendationDao.recordResponse(rec.id, RecommendationResponse.MODIFIED.name)
            }
        }
    }

    fun dismissSchedule() {
        viewModelScope.launch {
            _plan.value?.priorities?.forEach { rec ->
                recommendationDao.recordResponse(rec.id, RecommendationResponse.DISMISSED.name)
            }
        }
    }

    // ── Focus Card Response Actions ────────────────────────────────

    fun completeFocusAction(action: FocusAction) {
        viewModelScope.launch {
            action.recommendationId?.let { recId ->
                recommendationDao.recordResponse(recId, RecommendationResponse.COMPLETED.name)
                publisher.publish(
                    type = LifeEventType.RECOMMENDATION_COMPLETED,
                    source = "AriaTodayFocusCard",
                    label = action.text,
                    confidence = 1.0f
                )
            }
            
            // Publish PRIMARY_ACTION_COMPLETED north-star metric event
            publisher.publish(
                type = LifeEventType.PRIMARY_ACTION_COMPLETED,
                source = "AriaTodayFocusCard",
                label = action.text,
                confidence = 1.0f,
                metadata = """{"source":"${action.source.name}"}"""
            )
        }
    }

    fun skipFocusAction(action: FocusAction) {
        viewModelScope.launch {
            action.recommendationId?.let { recId ->
                recommendationDao.recordResponse(recId, RecommendationResponse.DISMISSED.name)
                publisher.publish(
                    type = LifeEventType.RECOMMENDATION_DISMISSED,
                    source = "AriaTodayFocusCard",
                    label = action.text,
                    confidence = 1.0f
                )
            }
            
            publisher.publish(
                type = LifeEventType.RECOMMENDATION_IGNORED,
                source = "AriaTodayFocusCard",
                label = action.text,
                confidence = 1.0f
            )
        }
    }

    fun showWhyExplanationForFocusAction(action: FocusAction) {
        val recId = action.recommendationId ?: return
        viewModelScope.launch {
            try {
                val rec = recommendationDao.getById(recId)
                if (rec != null) {
                    showWhyExplanation(rec)
                }
            } catch (e: Exception) {
                Log.e("AriaTodayViewModel", "Failed to load recommendation for Why?", e)
            }
        }
    }

    fun logCheckIn(moodValue: Int, moodLabel: String, obstacles: List<String>) {
        viewModelScope.launch {
            try {
                // Publish DAILY_CHECKIN event
                publisher.publish(
                    type = LifeEventType.DAILY_CHECKIN,
                    source = "checkin_sheet",
                    numericValue = moodValue.toFloat(),
                    label = moodLabel,
                    confidence = 1.0f,
                    metadata = """{"mood":$moodValue,"obstacles":${obstacles.joinToString(",", prefix = "[", postfix = "]") { "\"$it\"" }}}"""
                )

                // Publish CHECKIN_OBSTACLE_SELECTED events
                obstacles.forEach { obstacle ->
                    publisher.publish(
                        type = LifeEventType.CHECKIN_OBSTACLE_SELECTED,
                        source = "checkin_sheet",
                        label = obstacle,
                        confidence = 1.0f
                    )
                }
            } catch (e: Exception) {
                Log.e("AriaTodayViewModel", "Failed to log checkin", e)
            }
        }
    }

    // ── Why? Explanation ─────────────────────────────────────────

    /**
     * Generates a quantitative Why? explanation.
     * Uses pre-fetched evidenceByType from LifeContext for zero extra DB calls.
     */
    fun showWhyExplanation(recommendation: Recommendation) {
        viewModelScope.launch {
            _whyExplanation.value = WhyState.Loading
            try {
                val fullContext = contextRepository.getContext()

                // Use pre-fetched evidence grouped by type — no extra DB call
                val evidenceEvents = fullContext.evidenceByType.values
                    .flatten()
                    .take(30)

                val explanation = agentLoop.explainRecommendation(
                    recommendation, evidenceEvents, fullContext, promptBuilder
                )
                _whyExplanation.value = WhyState.Shown(recommendation, explanation)
            } catch (_: Exception) {
                _whyExplanation.value = WhyState.Shown(recommendation, recommendation.rationale)
            }
        }
    }

    fun dismissWhyExplanation() {
        _whyExplanation.value = WhyState.Hidden
    }
}
