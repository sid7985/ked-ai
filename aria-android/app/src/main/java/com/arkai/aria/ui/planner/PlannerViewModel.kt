package com.arkai.aria.ui.planner

import android.content.ContentResolver
import android.content.Context
import android.provider.CalendarContract
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

/**
 * PlannerViewModel — Day planner with real calendar integration.
 *
 * Reads events from CalendarProvider and provides:
 * - Today's events sorted by time
 * - Free time slots
 * - Energy level timeline (user-set)
 * - Priority task management
 */
@HiltViewModel
class PlannerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    data class CalendarEvent(
        val id: Long,
        val title: String,
        val startTime: Long,
        val endTime: Long,
        val location: String?,
        val isAllDay: Boolean,
    )

    data class TimeSlot(
        val label: String,
        val startHour: Int,
        val endHour: Int,
        val events: List<CalendarEvent>,
        val isFree: Boolean,
    )

    data class PlannerState(
        val events: List<CalendarEvent> = emptyList(),
        val timeSlots: List<TimeSlot> = emptyList(),
        val freeSlotCount: Int = 0,
        val isLoading: Boolean = true,
        val selectedDate: Long = System.currentTimeMillis(),
    )

    private val _state = MutableStateFlow(PlannerState())
    val state: StateFlow<PlannerState> = _state.asStateFlow()

    init {
        loadToday()
    }

    fun loadDate(dateMs: Long) {
        _state.value = _state.value.copy(selectedDate = dateMs, isLoading = true)
        viewModelScope.launch {
            val events = fetchEvents(dateMs)
            val slots = buildTimeSlots(events)
            _state.value = PlannerState(
                events = events,
                timeSlots = slots,
                freeSlotCount = slots.count { it.isFree },
                isLoading = false,
                selectedDate = dateMs,
            )
        }
    }

    fun loadToday() = loadDate(System.currentTimeMillis())

    private fun fetchEvents(dateMs: Long): List<CalendarEvent> {
        return try {
            val cal = Calendar.getInstance().apply { timeInMillis = dateMs }
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            val startMs = cal.timeInMillis

            cal.set(Calendar.HOUR_OF_DAY, 23)
            cal.set(Calendar.MINUTE, 59)
            val endMs = cal.timeInMillis

            val cursor = context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                arrayOf(
                    CalendarContract.Events._ID,
                    CalendarContract.Events.TITLE,
                    CalendarContract.Events.DTSTART,
                    CalendarContract.Events.DTEND,
                    CalendarContract.Events.EVENT_LOCATION,
                    CalendarContract.Events.ALL_DAY,
                ),
                "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ?",
                arrayOf(startMs.toString(), endMs.toString()),
                "${CalendarContract.Events.DTSTART} ASC",
            )

            val events = mutableListOf<CalendarEvent>()
            cursor?.use {
                while (it.moveToNext()) {
                    events.add(
                        CalendarEvent(
                            id = it.getLong(0),
                            title = it.getString(1) ?: "Untitled",
                            startTime = it.getLong(2),
                            endTime = it.getLong(3),
                            location = it.getString(4),
                            isAllDay = it.getInt(5) == 1,
                        )
                    )
                }
            }
            events
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun buildTimeSlots(events: List<CalendarEvent>): List<TimeSlot> {
        val slots = mutableListOf<TimeSlot>()
        val timeFormat = SimpleDateFormat("h a", Locale.US)

        // Build hourly slots from 6 AM to 10 PM
        for (hour in 6..21) {
            val slotEvents = events.filter { event ->
                val eventCal = Calendar.getInstance().apply { timeInMillis = event.startTime }
                eventCal.get(Calendar.HOUR_OF_DAY) == hour
            }

            val label = if (hour < 12) "$hour AM"
            else if (hour == 12) "12 PM"
            else "${hour - 12} PM"

            slots.add(
                TimeSlot(
                    label = label,
                    startHour = hour,
                    endHour = hour + 1,
                    events = slotEvents,
                    isFree = slotEvents.isEmpty(),
                )
            )
        }
        return slots
    }
}
