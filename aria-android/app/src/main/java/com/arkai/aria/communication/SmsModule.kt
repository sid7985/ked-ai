package com.arkai.aria.communication

import android.content.ContentResolver
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.telephony.SmsManager
import android.provider.ContactsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * SMS Module — Structured API-based messaging.
 *
 * Per architectural principle: "APIs First" — use SmsManager
 * before accessibility automation.
 *
 * All sends require user confirmation (enforced by AgentLoop).
 */
@Singleton
class SmsModule @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /**
     * Send an SMS to a phone number or contact name.
     * Contact name resolution happens automatically.
     */
    fun send(recipient: String, message: String): Result<String> {
        return try {
            val phoneNumber = resolveToPhoneNumber(recipient)
                ?: return Result.failure(Exception("Could not resolve '$recipient' to a phone number"))

            val smsManager = context.getSystemService(SmsManager::class.java)

            // Handle long messages by splitting into parts
            if (message.length > 160) {
                val parts = smsManager.divideMessage(message)
                smsManager.sendMultipartTextMessage(phoneNumber, null, parts, null, null)
            } else {
                smsManager.sendTextMessage(phoneNumber, null, message, null, null)
            }

            Result.success("SMS sent to $recipient ($phoneNumber): \"$message\"")
        } catch (e: SecurityException) {
            Result.failure(Exception("SMS permission not granted. Enable in Settings."))
        } catch (e: Exception) {
            Result.failure(Exception("Failed to send SMS: ${e.message}"))
        }
    }

    /**
     * Read SMS thread with a contact.
     */
    fun readThread(contactNameOrNumber: String, limit: Int = 10): Result<List<SmsMessage>> {
        return try {
            val phoneNumber = resolveToPhoneNumber(contactNameOrNumber) ?: contactNameOrNumber

            val cursor: Cursor? = context.contentResolver.query(
                Uri.parse("content://sms/"),
                arrayOf("_id", "address", "body", "date", "type"),
                "address LIKE ?",
                arrayOf("%${phoneNumber.takeLast(10)}%"),
                "date DESC LIMIT $limit",
            )

            val messages = mutableListOf<SmsMessage>()
            cursor?.use {
                while (it.moveToNext()) {
                    messages.add(
                        SmsMessage(
                            address = it.getString(1),
                            body = it.getString(2),
                            timestamp = it.getLong(3),
                            isIncoming = it.getInt(4) == 1, // type 1 = inbox
                        )
                    )
                }
            }

            Result.success(messages)
        } catch (e: SecurityException) {
            Result.failure(Exception("SMS read permission not granted."))
        } catch (e: Exception) {
            Result.failure(Exception("Failed to read SMS: ${e.message}"))
        }
    }

    /**
     * Get unread SMS count.
     */
    fun getUnreadCount(): Int {
        return try {
            val cursor = context.contentResolver.query(
                Uri.parse("content://sms/inbox"),
                arrayOf("_id"),
                "read = 0",
                null, null,
            )
            val count = cursor?.count ?: 0
            cursor?.close()
            count
        } catch (e: Exception) {
            0
        }
    }

    private fun resolveToPhoneNumber(nameOrNumber: String): String? {
        // If already a phone number
        if (nameOrNumber.matches(Regex("^[+\\d\\s()-]+$"))) return nameOrNumber

        // Resolve from contacts
        return try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$nameOrNumber%"),
                null,
            )
            cursor?.use { if (it.moveToFirst()) it.getString(0) else null }
        } catch (e: Exception) {
            null
        }
    }

    data class SmsMessage(
        val address: String,
        val body: String,
        val timestamp: Long,
        val isIncoming: Boolean,
    )
}
