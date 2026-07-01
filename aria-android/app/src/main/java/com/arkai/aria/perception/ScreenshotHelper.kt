package com.arkai.aria.perception

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.hardware.HardwareBuffer
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import kotlin.coroutines.resume

object ScreenshotHelper {
    private const val TAG = "ScreenshotHelper"

    /**
     * Captures a screenshot using the AccessibilityService API (Requires API 30+).
     * Returns a Base64 encoded JPEG string, or null if it fails.
     */
    suspend fun captureScreenshotBase64(service: AccessibilityService): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            Log.w(TAG, "Screenshot requires Android 11+ (API 30)")
            return null
        }
        
        return withContext(Dispatchers.Main) {
            withTimeoutOrNull(3000L) {
                suspendCancellableCoroutine { continuation ->
                    service.takeScreenshot(
                    android.view.Display.DEFAULT_DISPLAY,
                    service.mainExecutor,
                    object : AccessibilityService.TakeScreenshotCallback {
                        @RequiresApi(Build.VERSION_CODES.R)
                        override fun onSuccess(result: AccessibilityService.ScreenshotResult) {
                            try {
                                val buffer = result.hardwareBuffer
                                val colorSpace = result.colorSpace
                                val hardwareBitmap = Bitmap.wrapHardwareBuffer(buffer, colorSpace)
                                
                                if (hardwareBitmap != null) {
                                    // Hardware bitmaps cannot be drawn/scaled directly using Canvas, so copy to software
                                    val bitmap = hardwareBitmap.copy(Bitmap.Config.ARGB_8888, false)
                                    if (bitmap != null) {
                                        val out = ByteArrayOutputStream()
                                        // Scale down bitmap to save bandwidth and tokens (max width/height e.g. 1024)
                                        val scale = kotlin.math.min(1024f / bitmap.width, 1024f / bitmap.height)
                                        val finalBitmap = if (scale < 1f) {
                                            Bitmap.createScaledBitmap(
                                                bitmap, 
                                                (bitmap.width * scale).toInt(), 
                                                (bitmap.height * scale).toInt(), 
                                                true
                                            )
                                        } else {
                                            bitmap
                                        }
                                        
                                        finalBitmap.compress(Bitmap.CompressFormat.JPEG, 70, out)
                                        val base64 = android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
                                        buffer.close()
                                        
                                        if (continuation.isActive) continuation.resume(base64)
                                    } else {
                                        buffer.close()
                                        if (continuation.isActive) continuation.resume(null)
                                    }
                                } else {
                                    buffer.close()
                                    if (continuation.isActive) continuation.resume(null)
                                }
                            } catch (e: Exception) {
                                Log.e(TAG, "Error processing screenshot", e)
                                if (continuation.isActive) continuation.resume(null)
                            }
                        }

                        override fun onFailure(errorCode: Int) {
                            Log.e(TAG, "Failed to take screenshot, error code: $errorCode")
                            if (continuation.isActive) continuation.resume(null)
                        }
                    }
                )
                }
            }
        }
    }
}
