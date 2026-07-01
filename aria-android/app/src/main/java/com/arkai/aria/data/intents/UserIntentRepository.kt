package com.arkai.aria.data.intents

import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * UserIntentRepository — Manages the lifecycle of user intentions.
 *
 * Key invariant: Only confirmed intents shape recommendations.
 * The confirmation flow:
 *   1. detectIntent() — stores with confirmedByUser = false
 *   2. AgentLoop/ChatViewModel calls getPendingConfirmation()
 *   3. Aria surfaces: "Should I remember this?"
 *   4. confirm() or decline() called based on user response
 */
@Singleton
class UserIntentRepository @Inject constructor(
    private val dao: UserIntentDao,
) {

    // ── Read ──────────────────────────────────────────────────────

    /** Live stream of confirmed active intents (for UI observation). */
    fun getConfirmedIntents(): Flow<List<UserIntent>> =
        dao.getConfirmedActiveIntents()

    /** Snapshot for LifeContextRepository fast path (< 5ms). */
    suspend fun getConfirmedIntentsList(): List<UserIntent> =
        dao.getConfirmedActiveIntentsList()

    /**
     * Returns an intent awaiting user confirmation, if any.
     * ChatViewModel polls this after each AgentLoop response.
     */
    suspend fun getPendingConfirmation(): UserIntent? =
        dao.getPendingConfirmation()

    // ── Write ─────────────────────────────────────────────────────

    /**
     * Detect a new intent from Chat or onboarding.
     * Stored as unconfirmed — does NOT yet affect recommendations.
     * Returns the new intent ID so the caller can surface confirmation.
     */
    suspend fun detectIntent(
        title: String,
        category: IntentCategory,
        targetDate: Long? = null,
        notes: String = "",
        detectedFrom: String = "chat",
    ): Long {
        val intent = UserIntent(
            title = title,
            category = category,
            targetDate = targetDate,
            notes = notes,
            detectedFrom = detectedFrom,
            confirmedByUser = false,
            isActive = true,
        )
        return dao.insert(intent)
    }

    /**
     * User confirmed: "Yes, remember this."
     * From this point, the intent influences every plan prompt.
     */
    suspend fun confirm(id: Long) {
        dao.confirm(id)
    }

    /**
     * User declined: "No, don't remember this."
     * Deactivates the intent — not retried in this session.
     */
    suspend fun decline(id: Long) {
        dao.deactivate(id)
    }

    /**
     * Onboarding path — user explicitly states their intention.
     * Stored as already confirmed (no confirmation step needed).
     */
    suspend fun addFromOnboarding(
        title: String,
        category: IntentCategory,
        targetDate: Long? = null,
        notes: String = "",
    ): Long {
        val intent = UserIntent(
            title = title,
            category = category,
            targetDate = targetDate,
            notes = notes,
            detectedFrom = "onboarding",
            confirmedByUser = true,
            isActive = true,
        )
        return dao.insert(intent)
    }

    /** User wants to remove an intent. Deactivates, preserves history. */
    suspend fun remove(id: Long) {
        dao.deactivate(id)
    }

    // ── Helpers ───────────────────────────────────────────────────

    /**
     * Formats active intents for injection into the agent prompt.
     * Returns empty string if no confirmed intents exist.
     *
     * Example output:
     *   ACTIVE INTENTIONS:
     *   • Preparing for GATE (exam in 4 months, focus: Algorithms)
     *   • Building Aria (portfolio project — no deadline)
     */
    suspend fun buildIntentPromptBlock(): String {
        val intents = dao.getConfirmedActiveIntentsList()
        if (intents.isEmpty()) return ""

        return buildString {
            appendLine("ACTIVE INTENTIONS (confirmed by user — must influence all recommendations):")
            intents.forEach { intent ->
                val timeRemaining = intent.targetDate?.let { targetMs ->
                    val daysLeft = Instant.now()
                        .until(Instant.ofEpochMilli(targetMs), ChronoUnit.DAYS)
                    when {
                        daysLeft < 0 -> null // past deadline
                        daysLeft < 30 -> "$daysLeft days remaining"
                        daysLeft < 365 -> "${daysLeft / 30} months remaining"
                        else -> "${daysLeft / 365} years remaining"
                    }
                }

                val detail = buildString {
                    append(intent.category.name.lowercase().replaceFirstChar { it.uppercase() })
                    if (timeRemaining != null) append(" — $timeRemaining")
                    if (intent.notes.isNotBlank()) append(". ${intent.notes}")
                }

                appendLine("• ${intent.title} ($detail)")
            }
        }
    }
}
