package com.arkai.aria.communication

import android.content.Context
import android.telecom.TelecomManager
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Calls Module — Phone call initiation via TelecomManager.
 *
 * Always requires user confirmation (enforced by AgentLoop).
 * Resolves contact names to phone numbers before calling.
 */
@Singleton
class CallsModule @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /**
     * Initiate a phone call automatically in the background.
     * Uses ACTION_CALL. Requires CALL_PHONE permission.
     */
    fun initiateCall(recipient: String): Result<String> {
        return try {
            val phoneNumber = resolveToPhoneNumber(recipient)
                ?: return Result.failure(Exception("Could not resolve '$recipient' to a phone number"))

            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
                return Result.failure(Exception("CALL_PHONE permission is not granted. Please ask the user to grant it."))
            }

            val intent = Intent(Intent.ACTION_CALL).apply {
                data = Uri.parse("tel:$phoneNumber")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("Autonomously placed a call to $recipient ($phoneNumber)")
        } catch (e: Exception) {
            Result.failure(Exception("Failed to initiate call: ${e.message}"))
        }
    }

    private fun resolveToPhoneNumber(nameOrNumber: String): String? {
        if (nameOrNumber.matches(Regex("^[+\\d\\s()-]+$"))) return nameOrNumber
        return try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$nameOrNumber%"),
                null,
            )
            cursor?.use { if (it.moveToFirst()) it.getString(0) else null }
        } catch (e: Exception) { null }
    }
}
