package com.arkai.aria.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

/**
 * AggregatorTriggerReceiver — Fires the DailyAggregatorWorker on system events
 * that indicate the date may have changed without the normal 6 AM schedule firing.
 *
 * Registered for:
 *   - BOOT_COMPLETED: phone restarted, re-schedule the periodic work + run once
 *   - DATE_CHANGED: OS-level date change (midnight crossing, timezone change)
 *   - TIMEZONE_CHANGED: user travelled across timezone boundary
 *   - TIME_SET: system time manually adjusted
 *
 * This guarantees that the aggregation always runs within one morning of any
 * day boundary crossing, even if the device was off or in flight mode.
 */
class AggregatorTriggerReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        Log.d(TAG, "Received: $action")

        when (action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                // Re-schedule the periodic worker after reboot
                DailyAggregatorWorker.schedule(context)
                // Also run once immediately — we may have missed a day
                enqueueImmediateRun(context, reason = "BOOT")
            }
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED -> {
                // Date boundary crossed — trigger aggregation now
                enqueueImmediateRun(context, reason = action)
            }
        }
    }

    private fun enqueueImmediateRun(context: Context, reason: String) {
        Log.d(TAG, "Triggering immediate aggregation — reason: $reason")
        val request = OneTimeWorkRequestBuilder<DailyAggregatorWorker>()
            .addTag("aggregator_trigger_$reason")
            .build()
        WorkManager.getInstance(context).enqueue(request)
    }

    companion object {
        private const val TAG = "AggregatorTriggerReceiver"
    }
}
