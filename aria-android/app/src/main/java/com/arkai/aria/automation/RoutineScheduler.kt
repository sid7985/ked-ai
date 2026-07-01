package com.arkai.aria.automation

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.arkai.aria.agent.AgentLoop
import com.arkai.aria.data.db.dao.RoutineDao
import com.arkai.aria.data.db.entities.RoutineEntity
import com.arkai.aria.data.db.entities.RoutineExecutionEntity
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.*
import java.util.concurrent.TimeUnit

/**
 * Routine Scheduler — Manages automated routine execution via WorkManager.
 *
 * Trigger types:
 * - TIME: Periodic or one-shot at specific times
 * - MANUAL: User-triggered only
 * - EVENT: Triggered by system events (battery, location, etc.)
 *
 * Each routine maps to a WorkManager PeriodicWorkRequest or OneTimeWorkRequest.
 * When fired, the RoutineWorker reads the routine's action list from Room
 * and feeds them to the AgentLoop as sequential commands.
 */
class RoutineScheduler(
    private val context: Context,
    private val routineDao: RoutineDao,
) {
    companion object {
        private const val TAG = "RoutineScheduler"
        private const val KEY_ROUTINE_ID = "routine_id"
    }

    /**
     * Schedule a routine based on its trigger configuration.
     */
    suspend fun schedule(routine: RoutineEntity) {
        val triggerJson = Json.parseToJsonElement(routine.triggerJson).jsonObject
        val triggerType = triggerJson["type"]?.jsonPrimitive?.content ?: "manual"

        when (triggerType) {
            "time_periodic" -> schedulePeriodic(routine, triggerJson)
            "time_once" -> scheduleOneShot(routine, triggerJson)
            "manual" -> Log.d(TAG, "Routine '${routine.name}' is manual-only, no scheduling needed")
            else -> Log.w(TAG, "Unknown trigger type: $triggerType")
        }
    }

    /**
     * Schedule a periodic routine (e.g., "Every weekday at 7:00 AM").
     */
    private fun schedulePeriodic(routine: RoutineEntity, trigger: JsonObject) {
        val intervalHours = trigger["interval_hours"]?.jsonPrimitive?.long ?: 24
        val requiresCharging = trigger["requires_charging"]?.jsonPrimitive?.boolean ?: false
        val requiresNetwork = trigger["requires_network"]?.jsonPrimitive?.boolean ?: false

        val constraints = Constraints.Builder()
            .setRequiresCharging(requiresCharging)
            .apply {
                if (requiresNetwork) setRequiredNetworkType(NetworkType.CONNECTED)
            }
            .build()

        val inputData = Data.Builder()
            .putInt(KEY_ROUTINE_ID, routine.id)
            .build()

        val request = PeriodicWorkRequestBuilder<RoutineWorker>(
            intervalHours, TimeUnit.HOURS,
        )
            .setConstraints(constraints)
            .setInputData(inputData)
            .addTag("routine_${routine.id}")
            .addTag("aria_routine")
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "routine_${routine.id}",
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )

        Log.i(TAG, "Scheduled periodic routine: '${routine.name}' every ${intervalHours}h")
    }

    /**
     * Schedule a one-shot routine (e.g., "Tomorrow at 9:00 AM").
     */
    private fun scheduleOneShot(routine: RoutineEntity, trigger: JsonObject) {
        val delayMinutes = trigger["delay_minutes"]?.jsonPrimitive?.long ?: 0

        val inputData = Data.Builder()
            .putInt(KEY_ROUTINE_ID, routine.id)
            .build()

        val request = OneTimeWorkRequestBuilder<RoutineWorker>()
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .setInputData(inputData)
            .addTag("routine_${routine.id}")
            .addTag("aria_routine")
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "routine_once_${routine.id}",
            ExistingWorkPolicy.REPLACE,
            request,
        )

        Log.i(TAG, "Scheduled one-shot routine: '${routine.name}' in ${delayMinutes}m")
    }

    /**
     * Cancel a specific routine's scheduled work.
     */
    fun cancel(routineId: Int) {
        WorkManager.getInstance(context).cancelAllWorkByTag("routine_$routineId")
        Log.i(TAG, "Cancelled routine $routineId")
    }

    /**
     * Cancel all scheduled routines.
     */
    fun cancelAll() {
        WorkManager.getInstance(context).cancelAllWorkByTag("aria_routine")
        Log.i(TAG, "Cancelled all routines")
    }

    /**
     * Re-schedule all active routines (call after app restart).
     */
    suspend fun rescheduleAll() {
        val activeRoutines = routineDao.getActive().first()
        activeRoutines.forEach { routine ->
            schedule(routine)
        }
        Log.i(TAG, "Rescheduled ${activeRoutines.size} active routines")
    }
}
