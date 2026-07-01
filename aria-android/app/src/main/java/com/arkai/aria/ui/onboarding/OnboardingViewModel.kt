package com.arkai.aria.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arkai.aria.data.UserPreferences
import com.arkai.aria.search.ContentIndexer
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

import com.arkai.aria.data.intents.UserIntentRepository
import com.arkai.aria.data.intents.IntentCategory

/**
 * OnboardingViewModel — Manages the onboarding wizard state.
 *
 * Tracks:
 * - Current step in the onboarding flow
 * - Permission grant status
 * - Selected interests (personalization)
 * - Completion and navigation trigger
 * - User intention input
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
    private val contentIndexer: ContentIndexer,
    private val intentRepository: UserIntentRepository,
) : ViewModel() {

    enum class OnboardingStep {
        CAROUSEL,        // Welcome slides
        PERMISSIONS,     // Permission wizard
        PERSONALIZATION, // Interest selection
    }

    private val _currentStep = MutableStateFlow(OnboardingStep.CAROUSEL)
    val currentStep: StateFlow<OnboardingStep> = _currentStep.asStateFlow()

    private val _selectedInterests = MutableStateFlow<Set<String>>(emptySet())
    val selectedInterests: StateFlow<Set<String>> = _selectedInterests.asStateFlow()

    private val _primaryIntent = MutableStateFlow("")
    val primaryIntent: StateFlow<String> = _primaryIntent.asStateFlow()

    private val _isComplete = MutableStateFlow(false)
    val isComplete: StateFlow<Boolean> = _isComplete.asStateFlow()

    fun advanceStep() {
        _currentStep.value = when (_currentStep.value) {
            OnboardingStep.CAROUSEL -> OnboardingStep.PERMISSIONS
            OnboardingStep.PERMISSIONS -> OnboardingStep.PERSONALIZATION
            OnboardingStep.PERSONALIZATION -> {
                completeOnboarding()
                OnboardingStep.PERSONALIZATION // Stay, navigation happens via isComplete
            }
        }
    }

    fun updatePrimaryIntent(intent: String) {
        _primaryIntent.value = intent
    }

    fun toggleInterest(interest: String) {
        val current = _selectedInterests.value.toMutableSet()
        if (interest in current) current.remove(interest) else current.add(interest)
        _selectedInterests.value = current
    }

    fun updateInterests(interests: Set<String>) {
        _selectedInterests.value = interests
    }

    fun setPermissionGranted(permission: String) {
        viewModelScope.launch {
            when (permission) {
                "accessibility" -> userPreferences.setAccessibilityGranted(true)
            }
        }
    }

    private fun completeOnboarding() {
        viewModelScope.launch {
            // Save interests
            userPreferences.setInterests(_selectedInterests.value)

            // Save primary intent if entered
            val intentText = _primaryIntent.value.trim()
            if (intentText.isNotBlank()) {
                intentRepository.addFromOnboarding(
                    title = intentText,
                    category = IntentCategory.PERSONAL,
                    notes = "Set during onboarding"
                )
            }

            // Mark onboarding as complete
            userPreferences.completeOnboarding()

            // Trigger initial content indexing
            contentIndexer.reindexAll()

            _isComplete.value = true
        }
    }
}
