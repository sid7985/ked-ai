package com.arkai.aria.routines

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.arkai.aria.data.db.dao.RoutineDao
import com.arkai.aria.data.db.entities.RoutineEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton
import dagger.hilt.android.qualifiers.ApplicationContext

@Singleton
class RoutineEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val routineDao: RoutineDao,
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /** Schedule an alarm for a specific routine if it has a time trigger. */
    fun scheduleRoutine(routine: RoutineEntity) {
        if (!routine.isActive) return

        try {
            val trigger = JSONObject(routine.triggerJson)
            if (trigger.optString("type") == "time") {
                val timeStr = trigger.optString("time", "08:00")
                val parts = timeStr.split(":")
                if (parts.size == 2) {
                    val hour = parts[0].toIntOrNull() ?: return
                    val minute = parts[1].toIntOrNull() ?: return

                    val calendar = Calendar.getInstance().apply {
                        set(Calendar.HOUR_OF_DAY, hour)
                        set(Calendar.MINUTE, minute)
                        set(Calendar.SECOND, 0)
                        if (before(Calendar.getInstance())) {
                            add(Calendar.DATE, 1)
                        }
                    }

                    val intent = Intent(context, RoutineTriggerReceiver::class.java).apply {
                        putExtra("ROUTINE_ID", routine.id)
                    }
                    val pendingIntent = PendingIntent.getBroadcast(
                        context,
                        routine.id,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )

                    // Schedule repeating alarm
                    alarmManager.setRepeating(
                        AlarmManager.RTC_WAKEUP,
                        calendar.timeInMillis,
                        AlarmManager.INTERVAL_DAY,
                        pendingIntent
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun cancelRoutine(routineId: Int) {
        val intent = Intent(context, RoutineTriggerReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            routineId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}

@AndroidEntryPoint
class RoutineTriggerReceiver : BroadcastReceiver() {
    
    @Inject
    lateinit var routineDao: RoutineDao

    override fun onReceive(context: Context, intent: Intent) {
        val routineId = intent.getIntExtra("ROUTINE_ID", -1)
        if (routineId == -1) return

        CoroutineScope(Dispatchers.IO).launch {
            val routine = routineDao.getById(routineId) ?: return@launch
            if (!routine.isActive) return@launch

            // Trigger the notification
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            val channelId = "aria_routines"
            
            val builder = androidx.core.app.NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(routine.name)
                .setContentText("Routine triggered!")
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)

            // Open KEDai app when tapped
            val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            if (launchIntent != null) {
                val pendingIntent = PendingIntent.getActivity(
                    context, 0, launchIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.setContentIntent(pendingIntent)
            }

            notificationManager.notify(routineId, builder.build())
            
            // Increment run count
            routineDao.update(routine.copy(
                runCount = routine.runCount + 1,
                lastRunAt = System.currentTimeMillis()
            ))
        }
    }
}
