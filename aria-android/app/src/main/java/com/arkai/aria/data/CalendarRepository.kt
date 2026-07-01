package com.arkai.aria.data

import android.content.ContentResolver
import android.content.Context
import android.provider.CalendarContract
import com.arkai.aria.data.model.CalendarEvent
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton

/**
 * CalendarRepository — reads device calendar events via ContentResolver.
 *
 * Uses CalendarContract.Events to query for events within a date range.
 * Requires READ_CALENDAR permission.
 */
@Singleton
class CalendarRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val contentResolver: ContentResolver = context.contentResolver

    /**
     * Get events between [startMillis] and [endMillis].
     * Returns empty list if no READ_CALENDAR permission.
     */
    fun getEvents(startMillis: Long, endMillis: Long): Flow<List<CalendarEvent>> = flow {
        val events = mutableListOf<CalendarEvent>()

        try {
            val projection = arrayOf(
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DESCRIPTION,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.DTEND,
                CalendarContract.Events.EVENT_LOCATION,
                CalendarContract.Events.CALENDAR_COLOR,
                CalendarContract.Events.ALL_DAY,
            )

            val selection = "(${CalendarContract.Events.DTSTART} >= ?) AND (${CalendarContract.Events.DTSTART} <= ?)"
            val selectionArgs = arrayOf(startMillis.toString(), endMillis.toString())
            val sortOrder = "${CalendarContract.Events.DTSTART} ASC"

            contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder,
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(CalendarContract.Events._ID)
                val titleIdx = cursor.getColumnIndex(CalendarContract.Events.TITLE)
                val descIdx = cursor.getColumnIndex(CalendarContract.Events.DESCRIPTION)
                val startIdx = cursor.getColumnIndex(CalendarContract.Events.DTSTART)
                val endIdx = cursor.getColumnIndex(CalendarContract.Events.DTEND)
                val locIdx = cursor.getColumnIndex(CalendarContract.Events.EVENT_LOCATION)
                val colorIdx = cursor.getColumnIndex(CalendarContract.Events.CALENDAR_COLOR)
                val allDayIdx = cursor.getColumnIndex(CalendarContract.Events.ALL_DAY)

                while (cursor.moveToNext()) {
                    events.add(
                        CalendarEvent(
                            id = cursor.getLong(idIdx),
                            title = cursor.getString(titleIdx) ?: "Untitled",
                            description = cursor.getString(descIdx),
                            startTimeMillis = cursor.getLong(startIdx),
                            endTimeMillis = cursor.getLong(endIdx),
                            location = cursor.getString(locIdx),
                            calendarColor = if (colorIdx >= 0) cursor.getInt(colorIdx) else null,
                            isAllDay = cursor.getInt(allDayIdx) == 1,
                        )
                    )
                }
            }
        } catch (e: SecurityException) {
            // No permission — return empty list
        }

        emit(events)
    }.flowOn(Dispatchers.IO)
}
