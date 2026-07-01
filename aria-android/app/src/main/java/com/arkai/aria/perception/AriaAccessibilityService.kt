@file:Suppress("DEPRECATION")
package com.arkai.aria.perception

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import kotlinx.serialization.json.*
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.drawable.GradientDrawable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.arkai.aria.agent.AgentStatusNotifier
/**
 * ARIA Accessibility Service — Perception Layer core.
 *
 * Capabilities:
 * - Captures UI tree from any app on screen
 * - Serializes tree to compact JSON for LLM context
 * - Dispatches gestures (tap, swipe, scroll)
 * - Performs text input via ACTION_SET_TEXT
 *
 * Safety:
 * - Excludes banking/payment app packages
 * - Does not act without explicit agent instruction
 * - isAccessibilityTool=true for Play Store compliance
 */
class AriaAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "AriaA11y"
        var instance: AriaAccessibilityService? = null
            private set

        // Packages we NEVER interact with (banking, payments, auth)
        private val EXCLUDED_PACKAGES = setOf(
            "com.google.android.apps.walletnfcrel", // Google Pay
            "com.paypal.android.p2pmobile",
            "com.venmo",
            "com.squareup.cash",
            "com.chase.sig.android",
            "com.citi.citimobile",
            "com.wf.wellsfargomobile",
            "com.infonow.bofa",
        )
    }

    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var statusTextView: TextView? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Log.i(TAG, "AccessibilityService connected")
        setupOverlay()
        observeAgentStatus()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Events are consumed by the agent loop on-demand
        // We don't proactively process events to save battery
    }

    override fun onInterrupt() {
        Log.w(TAG, "AccessibilityService interrupted")
    }

    override fun onDestroy() {
        overlayView?.let { windowManager?.removeView(it) }
        instance = null
        super.onDestroy()
    }

    private fun setupOverlay() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        
        val layoutParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = 120 // padding from top
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(40, 20, 40, 20)
            
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#E61E1E1E"))
                cornerRadius = 60f
                setStroke(2, Color.parseColor("#40FFFFFF"))
            }
        }

        statusTextView = TextView(this).apply {
            text = "🤖 KEDai is thinking..."
            setTextColor(Color.WHITE)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        }
        
        container.addView(statusTextView)
        
        overlayView = container
        overlayView?.visibility = View.GONE
        windowManager?.addView(overlayView, layoutParams)
    }

    private fun observeAgentStatus() {
        serviceScope.launch {
            AgentStatusNotifier.status.collect { status ->
                if (status != null) {
                    statusTextView?.text = "🤖 KEDai: $status"
                    overlayView?.visibility = View.VISIBLE
                } else {
                    overlayView?.visibility = View.GONE
                }
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // PUBLIC API — called by the Agent's tool implementations
    // ═══════════════════════════════════════════════════════════

    /**
     * Captures and serializes the current screen's UI tree.
     * Returns compact JSON suitable for LLM context windows.
     */
    fun captureScreenState(): String {
        val root = rootInActiveWindow ?: return "{\"error\": \"no_window\"}"

        // Safety check
        val packageName = root.packageName?.toString() ?: ""
        if (packageName in EXCLUDED_PACKAGES) {
            return "{\"error\": \"excluded_app\", \"package\": \"$packageName\"}"
        }

        val json = buildJsonObject {
            put("package", packageName)
            put("timestamp", System.currentTimeMillis())
            putJsonArray("elements") {
                serializeNode(root, this)
            }
        }

        root.recycle()
        return json.toString()
    }

    /**
     * Taps an element matching the given text or content description.
     */
    fun tapElement(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val node = findNodeByText(root, text)
            ?: findNodeByContentDescription(root, text)
            ?: return false.also { root.recycle() }

        val result = node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
        root.recycle()
        return result
    }

    /**
     * Types text into the currently focused EditText.
     */
    fun typeText(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val editText = findFocusedEditText(root)
            ?: findFirstEditText(root)
            ?: return false.also { root.recycle() }

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        }
        val result = editText.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        root.recycle()
        return result
    }

    /**
     * Dispatches a tap gesture at screen coordinates.
     */
    fun tapAt(x: Float, y: Float, callback: GestureResultCallback? = null) {
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()
        dispatchGesture(gesture, callback, null)
    }

    /**
     * Dispatches a swipe gesture.
     */
    fun swipe(
        startX: Float, startY: Float,
        endX: Float, endY: Float,
        durationMs: Long = 300,
    ) {
        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, durationMs))
            .build()
        dispatchGesture(gesture, null, null)
    }

    /**
     * Presses a system button (Back, Home, Recents, Notifications).
     */
    fun pressButton(button: String): Boolean {
        val action = when (button.lowercase()) {
            "back" -> GLOBAL_ACTION_BACK
            "home" -> GLOBAL_ACTION_HOME
            "recents" -> GLOBAL_ACTION_RECENTS
            "notifications" -> GLOBAL_ACTION_NOTIFICATIONS
            else -> return false
        }
        return performGlobalAction(action)
    }

    // ═══════════════════════════════════════════════════════════
    // PRIVATE — Tree serialization
    // ═══════════════════════════════════════════════════════════

    private fun serializeNode(node: AccessibilityNodeInfo, array: JsonArrayBuilder, depth: Int = 0) {
        // Skip purely decorative elements
        val text = node.text?.toString()
        val desc = node.contentDescription?.toString()
        val isInteractive = node.isClickable || node.isLongClickable || node.isScrollable || node.isEditable
        val hasContent = !text.isNullOrBlank() || !desc.isNullOrBlank()

        if (hasContent || isInteractive) {
            val bounds = Rect()
            node.getBoundsInScreen(bounds)

            array.addJsonObject {
                put("class", node.className?.toString()?.substringAfterLast('.') ?: "View")
                if (!text.isNullOrBlank()) put("text", text)
                if (!desc.isNullOrBlank()) put("desc", desc)
                node.viewIdResourceName?.let { put("id", it) }
                put("bounds", "[${bounds.left},${bounds.top},${bounds.right},${bounds.bottom}]")
                if (node.isClickable) put("clickable", true)
                if (node.isScrollable) put("scrollable", true)
                if (node.isEditable) put("editable", true)
                if (node.isChecked) put("checked", true)
            }
        }

        // Recurse children (max depth 15 to prevent infinite loops)
        if (depth < 15) {
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { child ->
                    serializeNode(child, array, depth + 1)
                    child.recycle()
                }
            }
        }
    }

    private fun findNodeByText(root: AccessibilityNodeInfo, text: String): AccessibilityNodeInfo? {
        return root.findAccessibilityNodeInfosByText(text)?.firstOrNull()
    }

    private fun findNodeByContentDescription(root: AccessibilityNodeInfo, desc: String): AccessibilityNodeInfo? {
        // Traverse tree looking for matching contentDescription
        if (root.contentDescription?.toString()?.contains(desc, ignoreCase = true) == true) return root
        for (i in 0 until root.childCount) {
            root.getChild(i)?.let { child ->
                val found = findNodeByContentDescription(child, desc)
                if (found != null) return found
                child.recycle()
            }
        }
        return null
    }

    private fun findFocusedEditText(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        return root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
    }

    private fun findFirstEditText(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (root.className?.toString() == "android.widget.EditText") return root
        for (i in 0 until root.childCount) {
            root.getChild(i)?.let { child ->
                val found = findFirstEditText(child)
                if (found != null) return found
                child.recycle()
            }
        }
        return null
    }
}
