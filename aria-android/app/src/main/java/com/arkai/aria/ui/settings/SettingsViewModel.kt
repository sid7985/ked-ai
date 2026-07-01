package com.arkai.aria.ui.settings

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arkai.aria.data.UserPreferences
import com.arkai.aria.data.export.ExportManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * SettingsViewModel — two-way DataStore binding for all user preferences.
 *
 * Each setting is exposed as a StateFlow (read) with a corresponding
 * update function (write). Changes persist immediately to DataStore.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: UserPreferences,
    private val exportManager: ExportManager,
) : ViewModel() {

    val userName = prefs.userName.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "User",
    )

    val communicationTone = prefs.communicationTone.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "professional",
    )

    val responseVerbosity = prefs.responseVerbosity.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "concise",
    )

    val cloudProcessingEnabled = prefs.cloudProcessingEnabled.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), true,
    )

    val requireConfirmation = prefs.requireConfirmation.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), true,
    )

    val visionModeEnabled = prefs.visionModeEnabled.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), true,
    )

    val selectedInterests = prefs.selectedInterests.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet(),
    )

    val geminiApiKey = prefs.geminiApiKey.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "",
    )

    // ── Update functions ──

    fun updateUserName(name: String) {
        viewModelScope.launch { prefs.setUserName(name) }
    }

    fun updateCommunicationTone(tone: String) {
        viewModelScope.launch { prefs.setCommunicationTone(tone) }
    }

    fun updateResponseVerbosity(verbosity: String) {
        viewModelScope.launch { prefs.setResponseVerbosity(verbosity) }
    }

    fun toggleCloudProcessing() {
        viewModelScope.launch {
            val current = cloudProcessingEnabled.value
            prefs.setCloudProcessing(!current)
        }
    }

    fun toggleRequireConfirmation() {
        viewModelScope.launch {
            val current = requireConfirmation.value
            prefs.setRequireConfirmation(!current)
        }
    }

    fun toggleVisionMode() {
        viewModelScope.launch {
            val current = visionModeEnabled.value
            prefs.setVisionMode(!current)
        }
    }

    fun updateInterests(interests: Set<String>) {
        viewModelScope.launch { prefs.setInterests(interests) }
    }

    fun setGeminiApiKey(key: String) {
        viewModelScope.launch { prefs.setGeminiApiKey(key) }
    }

    // ── Theme ──
    val themeMode = prefs.themeMode.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), "dark",
    )

    fun setThemeMode(mode: String) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    // ── Export ──
    fun exportDataToJson(uri: Uri, onComplete: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = exportManager.exportToJson(uri)
            onComplete(result)
        }
    }

    fun exportTasksToCsv(uri: Uri, onComplete: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = exportManager.exportTasksToCsv(uri)
            onComplete(result)
        }
    }
}
