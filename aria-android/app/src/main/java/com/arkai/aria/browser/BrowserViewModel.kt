package com.arkai.aria.browser

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

import com.arkai.aria.agent.AgentLoop

@HiltViewModel
class BrowserViewModel @Inject constructor(
    val browserManager: BrowserManager,
    val agentLoop: AgentLoop
) : ViewModel() {

    private val _url = MutableStateFlow("https://www.google.com")
    val url: StateFlow<String> = _url.asStateFlow()

    private val _history = MutableStateFlow<List<String>>(emptyList())
    val history: StateFlow<List<String>> = _history.asStateFlow()

    fun navigateTo(newUrl: String) {
        var finalUrl = newUrl
        if (!finalUrl.startsWith("http://") && !finalUrl.startsWith("https://")) {
            if (finalUrl.contains(".") && !finalUrl.contains(" ")) {
                finalUrl = "https://$finalUrl"
            } else {
                finalUrl = "https://www.google.com/search?q=${java.net.URLEncoder.encode(finalUrl, "UTF-8")}"
            }
        }
        _url.value = finalUrl
        
        val currentHistory = _history.value.toMutableList()
        if (currentHistory.isEmpty() || currentHistory.last() != finalUrl) {
            currentHistory.add(finalUrl)
            _history.value = currentHistory
        }
    }

    fun stopAgent() {
        agentLoop.stop()
    }

    fun clearHistory() {
        _history.value = emptyList()
    }
}
