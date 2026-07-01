package com.arkai.aria.browser

import android.webkit.WebView
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BrowserManager @Inject constructor() {
    private var currentWebView: WebView? = null
    
    private val _currentDom = MutableStateFlow("[]")
    val currentDom: StateFlow<String> = _currentDom.asStateFlow()

    fun setWebView(webView: WebView?) {
        this.currentWebView = webView
    }

    fun updateDom(dom: String) {
        _currentDom.value = dom
    }

    suspend fun extractDom(): String {
        return currentWebView?.let { com.arkai.aria.browser.extractDom(it) } ?: "[]"
    }

    suspend fun click(kedaiId: Int) {
        currentWebView?.let { domClick(it, kedaiId) }
    }

    suspend fun type(kedaiId: Int, text: String) {
        currentWebView?.let { domType(it, kedaiId, text) }
    }

    suspend fun scroll(direction: String) {
        currentWebView?.let { domScroll(it, direction) }
    }
}
