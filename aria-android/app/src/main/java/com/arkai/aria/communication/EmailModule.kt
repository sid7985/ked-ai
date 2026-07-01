package com.arkai.aria.communication

import android.content.Context
import android.content.Intent
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Email Module — Gmail API integration.
 *
 * Sprint 4: Intent-based compose (works immediately).
 * Sprint 6+: Full Gmail REST API with OAuth2 for read/search/label.
 *
 * OAuth2 scopes needed for full integration:
 * - https://www.googleapis.com/auth/gmail.readonly
 * - https://www.googleapis.com/auth/gmail.send
 * - https://www.googleapis.com/auth/gmail.modify
 */
@Singleton
class EmailModule @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /**
     * Compose and send an email via intent.
     * Opens the default email client (Gmail) with pre-filled fields.
     */
    fun composeEmail(
        to: String,
        subject: String,
        body: String,
        cc: String? = null,
        bcc: String? = null,
    ): Result<String> {
        return try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:")
                putExtra(Intent.EXTRA_EMAIL, arrayOf(to))
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, body)
                cc?.let { putExtra(Intent.EXTRA_CC, arrayOf(it)) }
                bcc?.let { putExtra(Intent.EXTRA_BCC, arrayOf(it)) }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("Email compose opened — To: $to, Subject: \"$subject\"")
        } catch (e: Exception) {
            Result.failure(Exception("Failed to open email: ${e.message}"))
        }
    }

    /**
     * Quick email via accessibility automation.
     * Opens Gmail → Compose → fills To/Subject/Body → taps Send.
     *
     * TODO: Implement in Sprint 6 with full Gmail REST API.
     */
    suspend fun sendDirectly(
        to: String,
        subject: String,
        body: String,
    ): Result<String> {
        // For now, delegate to intent-based compose
        return composeEmail(to, subject, body)
    }

    // ═══════════════════════════════════════════════════════════
    // Gmail REST API methods (Sprint 6+)
    // ═══════════════════════════════════════════════════════════

    /**
     * Read emails matching a query.
     * TODO: Implement with Gmail API REST + OAuth2 token.
     */
    suspend fun searchEmails(query: String, maxResults: Int = 10): Result<List<EmailSummary>> {
        return Result.failure(Exception("Gmail API integration coming in Sprint 6"))
    }

    /**
     * Get unread email count.
     * TODO: Implement with Gmail API REST.
     */
    suspend fun getUnreadCount(): Result<Int> {
        return Result.failure(Exception("Gmail API integration coming in Sprint 6"))
    }

    data class EmailSummary(
        val id: String,
        val from: String,
        val subject: String,
        val snippet: String,
        val timestamp: Long,
        val isRead: Boolean,
    )
}
