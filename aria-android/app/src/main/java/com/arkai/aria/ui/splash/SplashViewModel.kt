package com.arkai.aria.ui.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arkai.aria.data.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val userPreferences: UserPreferences,
) : ViewModel() {

    val isOnboardingComplete = userPreferences.isOnboardingComplete.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        null, // null = loading
    )

    init {
        viewModelScope.launch {
            userPreferences.incrementLaunchCount()
        }
    }
}
