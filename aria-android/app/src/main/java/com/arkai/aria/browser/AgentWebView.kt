package com.arkai.aria.browser

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.*
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AgentWebView(
    url: String,
    browserManager: BrowserManager,
    onDomExtracted: (String) -> Unit
) {
    var webView by remember { mutableStateOf<WebView?>(null) }

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webChromeClient = WebChromeClient()
                
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        // Trigger extraction when page finishes loading
                        view?.evaluateJavascript(DOM_EXTRACTION_SCRIPT) { result ->
                            // result is a JSON string of the DOM, but it's wrapped in quotes by evaluateJavascript
                            val unescaped = result?.removeSurrounding("\"")?.replace("\\\"", "\"")
                            if (unescaped != null) {
                                onDomExtracted(unescaped)
                            }
                        }
                    }
                }
                loadUrl(url)
                webView = this
                browserManager.setWebView(this)
            }
        },
        update = {
            if (it.url != url) {
                it.loadUrl(url)
            }
            browserManager.setWebView(it)
        }
    )
}

suspend fun extractDom(webView: WebView): String = suspendCancellableCoroutine { continuation ->
    webView.evaluateJavascript(DOM_EXTRACTION_SCRIPT) { result ->
        val unescaped = result?.removeSurrounding("\"")?.replace("\\\"", "\"")
        continuation.resume(unescaped ?: "[]")
    }
}

suspend fun domClick(webView: WebView, kedaiId: Int) = withContext(Dispatchers.Main) {
    val script = "document.querySelector('[data-kedai-id=\"${'$'}kedaiId\"]').click();"
    webView.evaluateJavascript(script, null)
}

suspend fun domType(webView: WebView, kedaiId: Int, text: String) = withContext(Dispatchers.Main) {
    val script = """
        var el = document.querySelector('[data-kedai-id="${'$'}kedaiId"]');
        if(el) {
            el.value = "$text";
            el.dispatchEvent(new Event('input', { bubbles: true }));
            el.dispatchEvent(new Event('change', { bubbles: true }));
        }
    """.trimIndent()
    webView.evaluateJavascript(script, null)
}

suspend fun domScroll(webView: WebView, direction: String) = withContext(Dispatchers.Main) {
    val distance = if (direction.lowercase() == "down") "window.innerHeight * 0.8" else "-window.innerHeight * 0.8"
    val script = "window.scrollBy({ top: $distance, behavior: 'smooth' });"
    webView.evaluateJavascript(script, null)
}

const val DOM_EXTRACTION_SCRIPT = """
    (function() {
        const elements = document.querySelectorAll('a, button, input, textarea, select');
        const simplifiedDOM = [];
        let idCounter = 1;
        elements.forEach(el => {
            const rect = el.getBoundingClientRect();
            if (rect.width > 0 && rect.height > 0) {
                let tag = el.tagName.toLowerCase();
                let text = el.innerText || el.value || el.placeholder || el.getAttribute('aria-label') || '';
                text = text.replace(/\n/g, ' ').trim();
                if (text.length > 50) text = text.substring(0, 50) + '...';
                
                if (text || tag === 'input' || tag === 'textarea') {
                    el.setAttribute('data-kedai-id', idCounter);
                    simplifiedDOM.push({
                        id: idCounter,
                        tag: tag,
                        text: text
                    });
                    idCounter++;
                }
            }
        });
        return JSON.stringify(simplifiedDOM);
    })();
"""
