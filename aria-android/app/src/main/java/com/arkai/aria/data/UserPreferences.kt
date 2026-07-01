package com.arkai.aria.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** DataStore instance attached to the Application context. */
val Context.ariaDataStore: DataStore<Preferences> by preferencesDataStore(name = "aria_preferences")

/**
 * ARIA User Preferences — manages settings that don't belong in Room.
 *
 * Stores:
 * - Onboarding completion state
 * - Selected interests (personalization)
 * - Communication tone preference
 * - Verbosity setting
 * - Cloud processing opt-in
 * - Confirmation requirement setting
 */
@Singleton
class UserPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dataStore = context.ariaDataStore

    // ── Keys ──
    private object Keys {
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val SELECTED_INTERESTS = stringSetPreferencesKey("selected_interests")
        val COMMUNICATION_TONE = stringPreferencesKey("communication_tone")
        val RESPONSE_VERBOSITY = stringPreferencesKey("response_verbosity")
        val CLOUD_PROCESSING = booleanPreferencesKey("cloud_processing_enabled")
        val REQUIRE_CONFIRMATION = booleanPreferencesKey("require_action_confirmation")
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode") // dark, light, system
        val ACCESSIBILITY_GRANTED = booleanPreferencesKey("accessibility_granted")
        val NOTIFICATION_GRANTED = booleanPreferencesKey("notification_listener_granted")
        val LAUNCH_COUNT = intPreferencesKey("launch_count")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val VISION_MODE = booleanPreferencesKey("vision_mode_enabled")
        // New
        val CHAT_MODE = stringPreferencesKey("chat_mode") // "assistant" | "agent"
        val MCP_SERVERS_JSON = stringPreferencesKey("mcp_servers_json") // JSON array of McpServer
        val PERSONALIZATION_DONE = booleanPreferencesKey("personalization_done")
    }

    // ── Onboarding ──
    val isOnboardingComplete: Flow<Boolean> = dataStore.data.map {
        true // FORCE TRUE FOR TESTING
    }

    suspend fun completeOnboarding() {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETE] = true }
    }

    // ── Interests ──
    val selectedInterests: Flow<Set<String>> = dataStore.data.map {
        it[Keys.SELECTED_INTERESTS] ?: emptySet()
    }

    suspend fun setInterests(interests: Set<String>) {
        dataStore.edit { it[Keys.SELECTED_INTERESTS] = interests }
    }

    // ── Communication Tone ──
    val communicationTone: Flow<String> = dataStore.data.map {
        it[Keys.COMMUNICATION_TONE] ?: "professional"
    }

    suspend fun setCommunicationTone(tone: String) {
        dataStore.edit { it[Keys.COMMUNICATION_TONE] = tone }
    }

    // ── Verbosity ──
    val responseVerbosity: Flow<String> = dataStore.data.map {
        it[Keys.RESPONSE_VERBOSITY] ?: "concise"
    }

    suspend fun setResponseVerbosity(verbosity: String) {
        dataStore.edit { it[Keys.RESPONSE_VERBOSITY] = verbosity }
    }

    // ── Cloud Processing ──
    val cloudProcessingEnabled: Flow<Boolean> = dataStore.data.map {
        it[Keys.CLOUD_PROCESSING] ?: true
    }

    suspend fun setCloudProcessing(enabled: Boolean) {
        dataStore.edit { it[Keys.CLOUD_PROCESSING] = enabled }
    }

    // ── Confirmation ──
    val requireConfirmation: Flow<Boolean> = dataStore.data.map {
        it[Keys.REQUIRE_CONFIRMATION] ?: true
    }

    suspend fun setRequireConfirmation(required: Boolean) {
        dataStore.edit { it[Keys.REQUIRE_CONFIRMATION] = required }
    }

    // ── User Name ──
    val userName: Flow<String> = dataStore.data.map {
        it[Keys.USER_NAME] ?: "User"
    }

    suspend fun setUserName(name: String) {
        dataStore.edit { it[Keys.USER_NAME] = name }
    }

    // ── Permissions tracking ──
    suspend fun setAccessibilityGranted(granted: Boolean) {
        dataStore.edit { it[Keys.ACCESSIBILITY_GRANTED] = granted }
    }

    val accessibilityGranted: Flow<Boolean> = dataStore.data.map {
        it[Keys.ACCESSIBILITY_GRANTED] ?: false
    }

    // ── Launch count ──
    suspend fun incrementLaunchCount() {
        dataStore.edit {
            val current = it[Keys.LAUNCH_COUNT] ?: 0
            it[Keys.LAUNCH_COUNT] = current + 1
        }
    }

    val launchCount: Flow<Int> = dataStore.data.map {
        it[Keys.LAUNCH_COUNT] ?: 0
    }

    // ── Theme Mode ──
    val themeMode: Flow<String> = dataStore.data.map {
        it[Keys.THEME_MODE] ?: "dark"
    }

    suspend fun setThemeMode(mode: String) {
        dataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    // ── Gemini API Key ──
    val geminiApiKey: Flow<String> = dataStore.data.map {
        it[Keys.GEMINI_API_KEY] ?: ""
    }

    suspend fun setGeminiApiKey(key: String) {
        dataStore.edit { it[Keys.GEMINI_API_KEY] = key }
    }

    // ── Vision Mode ──
    val visionModeEnabled: Flow<Boolean> = dataStore.data.map {
        it[Keys.VISION_MODE] ?: true // Default to true
    }

    suspend fun setVisionMode(enabled: Boolean) {
        dataStore.edit { it[Keys.VISION_MODE] = enabled }
    }

    // ── Chat Mode ──
    /** "assistant" = plain chat, no tools; "agent" = full ReAct loop */
    val chatMode: Flow<String> = dataStore.data.map {
        it[Keys.CHAT_MODE] ?: "assistant"
    }

    suspend fun setChatMode(mode: String) {
        dataStore.edit { it[Keys.CHAT_MODE] = mode }
    }

    // ── MCP Servers ──
    /** JSON-serialized list of MCP server configs */
    val mcpServersJson: Flow<String> = dataStore.data.map {
        it[Keys.MCP_SERVERS_JSON] ?: "[]"
    }

    suspend fun setMcpServersJson(json: String) {
        dataStore.edit { it[Keys.MCP_SERVERS_JSON] = json }
    }

    // ── Personalization ──
    val personalizationDone: Flow<Boolean> = dataStore.data.map {
        it[Keys.PERSONALIZATION_DONE] ?: false
    }

    suspend fun setPersonalizationDone(done: Boolean) {
        dataStore.edit { it[Keys.PERSONALIZATION_DONE] = done }
    }
}
