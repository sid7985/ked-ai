package com.arkai.aria.ui.onboarding

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.arkai.aria.ui.theme.*
import com.arkai.aria.ui.components.GlassCard
import com.arkai.aria.permissions.PermissionManager

/**
 * Screen 3: Permission Setup Wizard
 *
 * Now FUNCTIONAL — each step actually requests the Android runtime permissions.
 * - Accessibility → opens system accessibility settings
 * - Notifications → POST_NOTIFICATIONS (API 33+)
 * - SMS & Calls → SEND_SMS, READ_SMS, READ_CONTACTS, CALL_PHONE
 * - Calendar → READ_CALENDAR, WRITE_CALENDAR
 * - Health → launches Health Connect permission flow
 * - Location → ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION
 */
@Composable
fun PermissionSetupScreen(
    onComplete: () -> Unit,
) {
    val context = LocalContext.current
    var currentStep by remember { mutableIntStateOf(0) }
    var showDetails by remember { mutableStateOf(false) }
    val grantedSteps = remember { mutableStateMapOf<Int, Boolean>() }

    val steps = listOf(
        PermissionStep("Accessibility Service", Icons.Outlined.Accessibility,
            "Allow KEDai to read screen content and perform actions on your behalf.",
            willDo = listOf("Read app screens to understand context", "Tap buttons and fill forms you request", "Navigate between apps for you"),
            willNever = listOf("Act without showing you first", "Access banking or payment apps", "Send messages without your confirmation"),
            permissionType = PermissionType.ACCESSIBILITY,
            permissions = emptyList(),
        ),
        PermissionStep("Notifications", Icons.Outlined.Notifications,
            "Let KEDai read and respond to your notifications intelligently.",
            willDo = listOf("Read incoming message previews", "Suggest quick replies", "Summarize notification batches"),
            willNever = listOf("Dismiss notifications without asking", "Read content from sensitive apps"),
            permissionType = PermissionType.RUNTIME,
            permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                listOf(Manifest.permission.POST_NOTIFICATIONS)
            } else emptyList(),
        ),
        @Suppress("DEPRECATION")
        PermissionStep("SMS & Calls", Icons.Outlined.Chat,
            "Enable KEDai to send messages and make calls on your behalf.",
            willDo = listOf("Draft and send SMS with your approval", "Initiate phone calls you request", "Read message history for context"),
            willNever = listOf("Send without explicit confirmation", "Read financial OTP messages", "Share message content externally"),
            permissionType = PermissionType.RUNTIME,
            permissions = listOf(
                Manifest.permission.SEND_SMS,
                Manifest.permission.READ_SMS,
                Manifest.permission.READ_CONTACTS,
                Manifest.permission.CALL_PHONE,
            ),
        ),
        PermissionStep("Calendar", Icons.Outlined.CalendarMonth,
            "Let KEDai manage your schedule and plan your day.",
            willDo = listOf("Read your calendar events", "Create and reschedule events", "Detect scheduling conflicts"),
            willNever = listOf("Delete events without asking", "Share your schedule data"),
            permissionType = PermissionType.RUNTIME,
            permissions = listOf(
                Manifest.permission.READ_CALENDAR,
                Manifest.permission.WRITE_CALENDAR,
            ),
        ),
        PermissionStep("Health Data", Icons.Outlined.MonitorHeart,
            "Connect health data for personalized wellness insights.",
            willDo = listOf("Read steps, sleep, and heart rate", "Generate daily health summaries", "Suggest schedule adjustments"),
            willNever = listOf("Share health data with third parties", "Make medical recommendations"),
            permissionType = PermissionType.HEALTH_CONNECT,
            permissions = listOf(
                "android.permission.health.READ_STEPS",
                "android.permission.health.READ_SLEEP",
                "android.permission.health.READ_HEART_RATE",
                "android.permission.health.READ_EXERCISE",
                "android.permission.health.READ_DISTANCE"
            ),
        ),
        PermissionStep("Location", Icons.Outlined.LocationOn,
            "Enable location-aware routines and reminders.",
            willDo = listOf("Trigger routines when you arrive/leave places", "Suggest nearby recommendations"),
            willNever = listOf("Track your location continuously", "Share location with anyone"),
            permissionType = PermissionType.RUNTIME,
            permissions = listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
        ),
    )

    // Permission launcher for runtime permissions
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        val allGranted = results.values.all { it }
        grantedSteps[currentStep] = allGranted
    }

    val step = steps[currentStep]
    val isGranted = grantedSteps[currentStep] == true

    // Health Connect Permission Launcher
    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { grantedPermissions ->
        if (grantedPermissions.containsAll(step.permissions)) {
            grantedSteps[currentStep] = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(60.dp))

        // Step counter
        Text(
            text = "Step ${currentStep + 1} of ${steps.size}",
            style = AriaTypography.labelSM,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(AriaShapes.pillShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = (currentStep + 1).toFloat() / steps.size)
                    .height(4.dp)
                    .clip(AriaShapes.pillShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }

        Spacer(modifier = Modifier.height(48.dp))

        // Permission icon with status indicator
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(
                    if (isGranted) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isGranted) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = "Granted",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
            } else {
                Icon(
                    imageVector = step.icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = step.title,
            style = AriaTypography.displayLG,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        // Status badge
        if (isGranted) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .clip(AriaShapes.chipShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Outlined.Check,
                        contentDescription = "Granted",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "Granted",
                        style = AriaTypography.labelSM,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = step.description,
            style = AriaTypography.bodyLG,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(32.dp))

        // Expandable "What I'll do / never do" card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDetails = !showDetails },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "What KEDai will do & never do",
                        style = AriaTypography.bodyMD,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Icon(
                        imageVector = if (showDetails) Icons.Outlined.ExpandLess
                        else Icons.Outlined.ExpandMore,
                        contentDescription = "Toggle details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                AnimatedVisibility(
                    visible = showDetails,
                    enter = expandVertically(),
                    exit = shrinkVertically(),
                ) {
                    Column(modifier = Modifier.padding(top = 16.dp)) {
                        // Will Do
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = "Will Do",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Will Do", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.secondary)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        step.willDo.forEach { item ->
                            Text(
                                text = "• $item",
                                style = AriaTypography.bodyMD,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Will Never
                        Text("\uD83D\uDEAB  Will Never", style = AriaTypography.labelSM, color = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.height(8.dp))
                        step.willNever.forEach { item ->
                            Text(
                                text = "• $item",
                                style = AriaTypography.bodyMD,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Grant Permission button — now functional!
        Button(
            onClick = {
                when (step.permissionType) {
                    PermissionType.ACCESSIBILITY -> {
                        // Open system accessibility settings
                        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        grantedSteps[currentStep] = true // Optimistic — user will enable manually
                    }
                    PermissionType.RUNTIME -> {
                        if (step.permissions.isNotEmpty()) {
                            permissionLauncher.launch(step.permissions.toTypedArray())
                        } else {
                            // No permissions needed (e.g. notifications on old Android)
                            grantedSteps[currentStep] = true
                        }
                    }
                    PermissionType.HEALTH_CONNECT -> {
                        try {
                            if (HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE) {
                                healthPermissionLauncher.launch(step.permissions.toSet())
                            } else {
                                // Health Connect not installed — open Play Store
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    data = android.net.Uri.parse(
                                        "market://details?id=com.google.android.apps.healthdata"
                                    )
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(intent)
                            }
                        } catch (e: Exception) {
                            // Fallback
                        }
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isGranted) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.primary,
                contentColor = if (isGranted) MaterialTheme.colorScheme.onSecondary
                else MaterialTheme.colorScheme.onPrimary,
            ),
            shape = AriaShapes.buttonShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
        ) {
            Text(
                text = if (isGranted) "✓ Granted — Continue" else "Grant Permission",
                style = AriaTypography.bodyLG,
            )
        }

        // Continue / Next button (visible after granting)
        if (isGranted) {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    if (currentStep < steps.size - 1) {
                        currentStep++
                        showDetails = false
                    } else {
                        onComplete()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                shape = AriaShapes.buttonShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Text(
                    text = if (currentStep < steps.size - 1) "Next Step →" else "Finish Setup ✓",
                    style = AriaTypography.bodyMD,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Skip button
        TextButton(
            onClick = {
                if (currentStep < steps.size - 1) {
                    currentStep++
                    showDetails = false
                } else {
                    onComplete()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                "Skip for now",
                style = AriaTypography.bodyMD,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(48.dp))
    }
}

private enum class PermissionType {
    RUNTIME,
    ACCESSIBILITY,
    HEALTH_CONNECT,
}

private data class PermissionStep(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val description: String,
    val willDo: List<String>,
    val willNever: List<String>,
    val permissionType: PermissionType,
    val permissions: List<String>,
)
