package com.arkai.aria.ml

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.arkai.aria.data.UserPreferences
import com.arkai.aria.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * VisionManager — Handles multimodal (image + text) requests to Gemini Vision.
 *
 * Supports:
 * - Identify: What is this object/scene?
 * - Extract Text (OCR): Read text from the image
 * - Translate: Detect and translate visible text
 * - Analyze: Detailed breakdown of the image contents
 * - Custom prompt: Ask anything about the image
 */
@Singleton
class VisionManager @Inject constructor(
    private val apiService: GeminiApiService,
    private val userPreferences: UserPreferences,
) {
    companion object {
        private const val TAG = "VisionManager"
        const val MODE_IDENTIFY = "identify"
        const val MODE_OCR = "extract_text"
        const val MODE_TRANSLATE = "translate"
        const val MODE_ANALYZE = "analyze"
    }

    /**
     * Send an image to Gemini Vision with an optional mode or custom prompt.
     */
    suspend fun analyzeImage(
        bitmap: Bitmap,
        mode: String = MODE_IDENTIFY,
        customPrompt: String? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        return@withContext try {
            val base64 = bitmapToBase64(bitmap)

            val promptText = customPrompt ?: when (mode) {
                MODE_IDENTIFY -> "What is in this image? Identify all objects, people, scenes, and notable elements. Be concise but thorough."
                MODE_OCR -> "Extract all text visible in this image. Format it clearly, preserving layout where possible."
                MODE_TRANSLATE -> "Detect the language of any text in this image and translate it to English. Show both original and translated text."
                MODE_ANALYZE -> "Provide a detailed analysis of this image. Include: objects and their positions, colors and lighting, context/setting, any text, and any notable observations."
                else -> "What do you see in this image?"
            }

            val contents = listOf(
                Content(
                    role = "user",
                    parts = listOf(
                        Part(text = promptText),
                        Part(inlineData = InlineData(mimeType = "image/jpeg", data = base64)),
                    ),
                )
            )

            val apiKey = userPreferences.geminiApiKey.first()
                .takeIf { it.isNotBlank() } ?: BuildConfig.GEMINI_API_KEY

            val response = apiService.generateContent(
                model = "gemini-1.5-flash",
                apiKey = apiKey,
                request = GeminiRequest(contents = contents),
            )

            val text = response.candidates?.firstOrNull()?.content?.parts
                ?.firstOrNull { it.text != null }?.text

            if (text != null) {
                Result.success(text)
            } else {
                Result.failure(Exception("No response from Gemini Vision"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Vision analysis failed", e)
            Result.failure(e)
        }
    }

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val outputStream = ByteArrayOutputStream()
        // Compress to JPEG at 80% quality (balance size vs quality)
        val scaledBitmap = if (bitmap.width > 1024 || bitmap.height > 1024) {
            val scale = 1024f / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt(),
                (bitmap.height * scale).toInt(),
                true,
            )
        } else bitmap
        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
        return Base64.encodeToString(outputStream.toByteArray(), Base64.NO_WRAP)
    }
}
