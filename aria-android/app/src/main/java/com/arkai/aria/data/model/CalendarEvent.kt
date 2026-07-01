package com.arkai.aria.data.model

/**
 * Represents a calendar event read from the device's calendar provider.
 */
data class CalendarEvent(
    val id: Long,
    val title: String,
    val description: String?,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val location: String?,
    val calendarColor: Int?,
    val isAllDay: Boolean = false,
)
