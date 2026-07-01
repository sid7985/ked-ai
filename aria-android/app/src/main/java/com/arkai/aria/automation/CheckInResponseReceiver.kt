package com.arkai.aria.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.arkai.aria.data.events.LifeEventPublisher
import com.arkai.aria.data.events.LifeEventType
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * CheckInResponseReceiver — Handles quick-reply mood taps from the check-in notification.
 *
 * When user taps "Great / Good / Difficult / Bad" directly on the notification,
 * this receiver stores the DAILY_CHECKIN event without requiring the app to open.
 *
 * numericValue encoding: 4 = Great, 3 = Good, 2 = Difficult, 1 = Bad
 * (higher = better, matches 1–4 scale)
 */
@AndroidEntryPoint
class CheckInResponseReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_MOOD_QUICK = "aria.action.CHECKIN_MOOD_QUICK"
        const val EXTRA_MOOD_VALUE = "aria.extra.MOOD_VALUE"

        val MOOD_LABELS = mapOf(
            4 to "Great",
            3 to "Good",
            2 to "Difficult",
            1 to "Bad",
        )
    }

    @Inject lateinit var publisher: LifeEventPublisher

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_MOOD_QUICK) return

        val moodValue = intent.getIntExtra(EXTRA_MOOD_VALUE, -1)
        if (moodValue !in 1..4) return

        val moodLabel = MOOD_LABELS[moodValue] ?: return

        // Store mood — goAsync ensures this completes before receiver is killed
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                publisher.publish(
                    type = LifeEventType.DAILY_CHECKIN,
                    source = "notification_quick_reply",
                    numericValue = moodValue.toFloat(),
                    label = moodLabel,
                    confidence = 1.0f,
                    metadata = """{"from":"notification","mood":$moodValue}""",
                )
            } finally {
                pendingResult.finish()
            }
        }
    }
}
