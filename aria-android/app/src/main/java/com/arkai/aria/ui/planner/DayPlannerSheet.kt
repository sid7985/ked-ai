package com.arkai.aria.ui.planner

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.arkai.aria.ui.components.AriaTopAppBar
import com.arkai.aria.ui.theme.*
import androidx.hilt.navigation.compose.hiltViewModel
import java.text.SimpleDateFormat
import java.util.*

/**
 * Screen 7: Day Planner — real calendar integration.
 *
 * Shows a date selector, timeline of events from the device calendar,
 * and an "Ask KEDai to plan" action button.
 */
@Composable
fun DayPlannerSheet(
    onDismiss: () -> Unit,
    onAskKedaiToPlan: ((String) -> Unit)? = null,
    viewModel: DayPlannerViewModel = hiltViewModel(),
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val events by viewModel.events.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    val dateFormat = remember { SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    val dayNames = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val dayNumbers = remember { SimpleDateFormat("d", Locale.getDefault()) }

    // Generate 7-day strip centered on today
    val dateStrip = remember {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -3)
        (0..6).map {
            val millis = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            millis
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        AriaTopAppBar(
            title = "Day Planner",
            showBackButton = true,
            onBack = onDismiss,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // ── Date Header ──
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { viewModel.goToPreviousDay() }) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack, "Previous day",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            dateFormat.format(Date(selectedDate)),
                            style = AriaTypography.displayLG,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        val isToday = remember(selectedDate) {
                            val todayCal = Calendar.getInstance()
                            val selCal = Calendar.getInstance().apply { timeInMillis = selectedDate }
                            todayCal.get(Calendar.DAY_OF_YEAR) == selCal.get(Calendar.DAY_OF_YEAR) &&
                                    todayCal.get(Calendar.YEAR) == selCal.get(Calendar.YEAR)
                        }
                        if (isToday) {
                            Text(
                                "Today",
                                style = AriaTypography.labelSM,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.goToNextDay() }) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowForward, "Next day",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // ── Date Strip ──
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(dateStrip) { dateMillis ->
                        val isSelected = remember(selectedDate, dateMillis) {
                            val selCal = Calendar.getInstance().apply { timeInMillis = selectedDate }
                            val stripCal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                            selCal.get(Calendar.DAY_OF_YEAR) == stripCal.get(Calendar.DAY_OF_YEAR) &&
                                    selCal.get(Calendar.YEAR) == stripCal.get(Calendar.YEAR)
                        }

                        val bgColor by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh,
                            label = "dateBg",
                        )
                        val textColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(AriaShapes.chipShape)
                                .background(bgColor)
                                .clickable { viewModel.selectDate(dateMillis) }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Text(
                                dayNames.format(Date(dateMillis)),
                                style = AriaTypography.labelSM,
                                color = textColor,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                dayNumbers.format(Date(dateMillis)),
                                style = AriaTypography.displayLG,
                                color = textColor,
                            )
                        }
                    }
                }
            }

            // ── Events Timeline ──
            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            } else if (events.isEmpty()) {
                // Empty state
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AriaShapes.cardShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "No events scheduled",
                            style = AriaTypography.bodyLG,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            "Your calendar is clear for this day",
                            style = AriaTypography.labelSM,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                item {
                    Text(
                        "${events.size} event${if (events.size > 1) "s" else ""}",
                        style = AriaTypography.labelSM,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(events) { event ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AriaShapes.cardShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(16.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        // Time indicator
                        Column(
                            modifier = Modifier.width(60.dp),
                            horizontalAlignment = Alignment.End,
                        ) {
                            Text(
                                timeFormat.format(Date(event.startTimeMillis)),
                                style = AriaTypography.labelSM,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (!event.isAllDay) {
                                Text(
                                    timeFormat.format(Date(event.endTimeMillis)),
                                    style = AriaTypography.labelSM,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        // Color bar
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(40.dp)
                                .clip(AriaShapes.pillShape)
                                .background(
                                    event.calendarColor?.let { Color(it) }
                                        ?: MaterialTheme.colorScheme.primary
                                ),
                        )

                        Spacer(Modifier.width(12.dp))

                        // Event details
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                event.title,
                                style = AriaTypography.bodyLG,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!event.location.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Outlined.LocationOn, null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        event.location,
                                        style = AriaTypography.labelSM,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── Ask KEDai Button ──
            item {
                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = {
                        onAskKedaiToPlan?.invoke(
                            "Plan my day intelligently based on my calendar events and energy level"
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    shape = AriaShapes.buttonShape,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ask KEDai to plan my day", style = AriaTypography.bodyLG)
                }
            }
        }
    }
}
