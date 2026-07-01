package com.arkai.aria.ui.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arkai.aria.data.CalendarRepository
import com.arkai.aria.data.model.CalendarEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

/**
 * DayPlannerViewModel — manages selected date and calendar events.
 *
 * Reads device calendar events for the selected day.
 * Provides date navigation (prev/next day).
 */
@HiltViewModel
class DayPlannerViewModel @Inject constructor(
    private val calendarRepository: CalendarRepository,
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(System.currentTimeMillis())
    val selectedDate: StateFlow<Long> = _selectedDate.asStateFlow()

    private val _events = MutableStateFlow<List<CalendarEvent>>(emptyList())
    val events: StateFlow<List<CalendarEvent>> = _events.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadEventsForDate(_selectedDate.value)
    }

    fun selectDate(dateMillis: Long) {
        _selectedDate.value = dateMillis
        loadEventsForDate(dateMillis)
    }

    fun goToPreviousDay() {
        val cal = Calendar.getInstance().apply { timeInMillis = _selectedDate.value }
        cal.add(Calendar.DAY_OF_YEAR, -1)
        selectDate(cal.timeInMillis)
    }

    fun goToNextDay() {
        val cal = Calendar.getInstance().apply { timeInMillis = _selectedDate.value }
        cal.add(Calendar.DAY_OF_YEAR, 1)
        selectDate(cal.timeInMillis)
    }

    fun goToToday() {
        selectDate(System.currentTimeMillis())
    }

    private fun loadEventsForDate(dateMillis: Long) {
        viewModelScope.launch {
            _isLoading.value = true
            val cal = Calendar.getInstance().apply {
                timeInMillis = dateMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startOfDay = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val endOfDay = cal.timeInMillis

            calendarRepository.getEvents(startOfDay, endOfDay).collect { eventList ->
                _events.value = eventList
                _isLoading.value = false
            }
        }
    }
}
