package com.arkai.aria.ui.routines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.arkai.aria.data.db.dao.ActionLogDao
import com.arkai.aria.data.db.dao.RoutineDao
import com.arkai.aria.data.db.entities.ActionLogEntity
import com.arkai.aria.data.db.entities.RoutineEntity
import com.arkai.aria.routines.RoutineEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * RoutinesViewModel — manages routine CRUD and toggle state.
 */
@HiltViewModel
class RoutinesViewModel @Inject constructor(
    private val routineDao: RoutineDao,
    private val routineEngine: RoutineEngine,
    private val actionLogDao: ActionLogDao,
) : ViewModel() {

    val activeRoutines = routineDao.getActive().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )

    val allRoutines = routineDao.getAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )

    /** Execution logs for the Logs tab */
    val recentLogs = actionLogDao.getRecent(50).stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList(),
    )

    fun toggleRoutine(routine: RoutineEntity) {
        viewModelScope.launch {
            val updated = routine.copy(isActive = !routine.isActive)
            routineDao.update(updated)
            if (updated.isActive) {
                routineEngine.scheduleRoutine(updated)
            } else {
                routineEngine.cancelRoutine(updated.id)
            }
        }
    }

    fun deleteRoutine(routine: RoutineEntity) {
        viewModelScope.launch {
            routineDao.delete(routine)
        }
    }
}
