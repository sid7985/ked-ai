package com.arkai.aria.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * PermissionManager — central utility for checking and tracking runtime permissions.
 *
 * Maps each KEDai capability to its required Android permissions.
 * Used by PermissionSetupScreen and SettingsScreen to show accurate grant status.
 */
@Singleton
class PermissionManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    /**
     * Permission groups mapped to KEDai capabilities.
     */
    enum class PermissionGroup(
        val title: String,
        val permissions: List<String>,
    ) {
        ACCESSIBILITY(
            title = "Accessibility Service",
            permissions = emptyList(), // Special system setting, not a runtime permission
        ),
        NOTIFICATIONS(
            title = "Notifications",
            permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                listOf(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                emptyList()
            },
        ),
        SMS_CALLS(
            title = "SMS & Calls",
            permissions = listOf(
                Manifest.permission.SEND_SMS,
                Manifest.permission.READ_SMS,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.CALL_PHONE,
            ),
        ),
        CALENDAR(
            title = "Calendar",
            permissions = listOf(
                Manifest.permission.READ_CALENDAR,
                Manifest.permission.WRITE_CALENDAR,
            ),
        ),
        HEALTH(
            title = "Health Data",
            permissions = emptyList(), // Health Connect uses its own permission flow
        ),
        LOCATION(
            title = "Location",
            permissions = listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
        ),
    }

    /**
     * Check if all permissions in a group are granted.
     * For ACCESSIBILITY and HEALTH, returns false (must be checked separately).
     */
    fun isGroupGranted(group: PermissionGroup): Boolean {
        if (group.permissions.isEmpty()) return false
        return group.permissions.all { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Check if a specific permission is granted.
     */
    fun isPermissionGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Get the list of permissions needed for a group that are NOT yet granted.
     */
    fun getMissingPermissions(group: PermissionGroup): List<String> {
        return group.permissions.filter { permission ->
            ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED
        }
    }

    /**
     * Check if the accessibility service is enabled.
     */
    fun isAccessibilityEnabled(): Boolean {
        return try {
            val enabledServices = android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ) ?: ""
            enabledServices.contains(context.packageName)
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Get overall permission status across all groups.
     */
    fun getOverallStatus(): Map<PermissionGroup, Boolean> {
        return PermissionGroup.entries.associateWith { group ->
            when (group) {
                PermissionGroup.ACCESSIBILITY -> isAccessibilityEnabled()
                PermissionGroup.HEALTH -> false // Checked via HealthConnectManager
                else -> isGroupGranted(group)
            }
        }
    }
}
