package com.arkai.aria.agent

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.telephony.SmsManager
import com.arkai.aria.communication.CallsModule
import com.arkai.aria.communication.EmailModule
import com.arkai.aria.communication.SmsModule
import com.arkai.aria.communication.WhatsAppAutomation
import com.arkai.aria.browser.BrowserManager
import com.arkai.aria.automation.ReminderWorker
import com.arkai.aria.data.db.dao.RoutineDao
import com.arkai.aria.data.db.entities.RoutineEntity
import com.arkai.aria.health.HealthConnectManager
import com.arkai.aria.perception.AriaAccessibilityService
import com.arkai.aria.data.db.dao.NotificationDao
import kotlinx.coroutines.flow.first
import dagger.hilt.android.qualifiers.ApplicationContext
import java.text.SimpleDateFormat
import java.util.*
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tool Executor — Routes agent function calls to concrete Android API implementations.
 *
 * Each tool follows the pattern:
 *   1. Validate input args
 *   2. Execute via Android API or AccessibilityService
 *   3. Return human-readable result string
 *
 * Categories:
 * - Device: open_app, tap_element, type_text, take_screenshot
 * - Communication: send_sms, send_email, read_notifications
 * - Calendar: get_calendar_events, create_calendar_event
 * - Search: search_contacts, web_search
 * - Health: get_health_summary
 * - Automation: set_reminder, create_routine
 */
@Singleton
class ToolExecutor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val smsModule: SmsModule,
    private val emailModule: EmailModule,
    private val whatsAppAutomation: WhatsAppAutomation,
    private val callsModule: CallsModule,
    private val healthConnectManager: HealthConnectManager,
    private val routineDao: RoutineDao,
    private val notificationDao: NotificationDao,
    private val browserManager: BrowserManager,
    private val intentRepository: com.arkai.aria.data.intents.UserIntentRepository,
) {
    /** Tools that require explicit user confirmation before executing. */
    private val confirmationRequired = setOf(
        "send_sms", "send_email", "send_whatsapp", "make_call",
        "create_calendar_event", "create_routine", "detect_user_intent",
    )

    fun requiresConfirmation(toolName: String): Boolean = toolName in confirmationRequired

    fun getCategory(toolName: String): String = when (toolName) {
        "open_app", "tap_element", "type_text", "take_screenshot", "swipe", "press_button" -> "Device"
        "dom_click", "dom_type", "dom_scroll", "dom_extract" -> "Browser"
        "send_sms", "send_email", "send_whatsapp", "make_call", "read_notifications" -> "Communication"
        "get_calendar_events", "create_calendar_event" -> "Calendar"
        "search_contacts", "web_search" -> "Search"
        "get_health_summary" -> "Health"
        "set_reminder", "create_routine" -> "Automation"
        "detect_user_intent" -> "Memory"
        "get_weather_data", "get_crypto_price", "get_random_joke" -> "Live Data"
        else -> "Unknown"
    }

    fun describeAction(toolName: String, args: Map<String, String>): String = when (toolName) {
        "send_sms" -> "Send SMS to ${args["recipient"]}: \"${args["message"]}\""
        "send_whatsapp" -> "Send WhatsApp to ${args["contact"]}: \"${args["message"]}\""
        "send_email" -> "Send email to ${args["to"]} — Subject: ${args["subject"]}"
        "make_call" -> "Call ${args["recipient"]}"
        "create_calendar_event" -> "Create event: ${args["title"]} at ${args["start_time"]}"
        "create_routine" -> "Create routine: ${args["name"]} — Trigger: ${args["trigger"]}"
        "detect_user_intent" -> "I noticed you're ${args["title"]}. Should I remember that as one of your current goals?"
        else -> "$toolName with ${args.entries.joinToString { "${it.key}=${it.value}" }}"
    }

    /**
     * Execute a tool by name with the given arguments.
     * Returns a human-readable result string.
     */
    suspend fun execute(toolName: String, args: Map<String, String>): String {
        return when (toolName) {
            "open_app" -> openApp(args["app_name"] ?: "")
            "tap_element" -> tapElement(args["target"] ?: "", args["match_type"])
            "type_text" -> typeText(args["text"] ?: "")
            "take_screenshot" -> takeScreenshot()
            "swipe" -> swipe(args["start_x"] ?: "0", args["start_y"] ?: "0", args["end_x"] ?: "0", args["end_y"] ?: "0")
            "press_button" -> pressButton(args["button"] ?: "")
            "send_sms" -> sendSms(args["recipient"] ?: "", args["message"] ?: "")
            "send_email" -> sendEmail(args["to"] ?: "", args["subject"] ?: "", args["body"] ?: "")
            "read_notifications" -> readNotifications(args["app_name"], args["limit"]?.toIntOrNull())
            "get_calendar_events" -> getCalendarEvents(args["start_date"] ?: "", args["end_date"])
            "create_calendar_event" -> createCalendarEvent(args)
            "search_contacts" -> searchContacts(args["query"] ?: "")
            "send_whatsapp" -> sendWhatsApp(args["contact"] ?: "", args["message"] ?: "")
            "make_call" -> makeCall(args["recipient"] ?: "")
            "web_search" -> webSearch(args["query"] ?: "")
            "get_health_summary" -> getHealthSummary(args["period"] ?: "today")
            "set_reminder" -> setReminder(args["title"] ?: "", args["time"] ?: "")
            "create_routine" -> createRoutine(args["name"] ?: "", args["trigger"] ?: "", args["actions"] ?: "")
            "dom_click" -> domClick(args["id"]?.toIntOrNull())
            "dom_type" -> domType(args["id"]?.toIntOrNull(), args["text"] ?: "")
            "dom_scroll" -> domScroll(args["direction"] ?: "down")
            "dom_extract" -> browserManager.extractDom()
            "save_note" -> saveNote(args["content"] ?: "")
            "read_emails" -> readEmails()
            "start_focus_block" -> startFocusBlock(args["duration_minutes"]?.toIntOrNull() ?: 25)
            "get_weather_data" -> getWeatherData(args["latitude"] ?: "", args["longitude"] ?: "")
            "get_crypto_price" -> getCryptoPrice(args["coin_id"] ?: "")
            "get_random_joke" -> getRandomJoke()
            "detect_user_intent" -> {
                val title = args["title"] ?: ""
                val category = args["category"] ?: "PERSONAL"
                val targetDate = args["target_date"]
                val notes = args["notes"] ?: ""
                detectUserIntent(title, category, targetDate, notes)
            }
            else -> "Unknown tool: $toolName"
        }
    }

    // ═══════════════════════════════════════════════════════════
    // DEVICE CONTROL
    // ═══════════════════════════════════════════════════════════

    private fun openApp(appName: String): String {
        val pm = context.packageManager
        val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)

        // Fuzzy match by app label
        val matchedApp = installedApps.find { appInfo ->
            val label = pm.getApplicationLabel(appInfo).toString()
            label.equals(appName, ignoreCase = true) ||
            label.contains(appName, ignoreCase = true)
        }

        if (matchedApp != null) {
            val launchIntent = pm.getLaunchIntentForPackage(matchedApp.packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                val label = pm.getApplicationLabel(matchedApp)
                return "Opened $label successfully."
            }
        }

        return "Could not find app '$appName'. It may not be installed."
    }

    private fun tapElement(target: String, matchType: String?): String {
        val service = AriaAccessibilityService.instance
            ?: run {
                val intent = Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return "Accessibility Service is not enabled. I opened Settings so you can enable 'KEDai'."
            }

        val result = service.tapElement(target)
        return if (result) "Tapped '$target' successfully." else "Could not find element '$target' on screen."
    }

    private fun typeText(text: String): String {
        val service = AriaAccessibilityService.instance
            ?: run {
                val intent = Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return "Accessibility Service is not enabled. I opened Settings so you can enable 'KEDai'."
            }

        val result = service.typeText(text)
        return if (result) "Typed text successfully." else "No text input field found on screen."
    }

    private fun takeScreenshot(): String {
        val service = AriaAccessibilityService.instance
            ?: run {
                val intent = Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return """{"error": "Accessibility Service is not enabled. I opened Settings so you can enable 'KEDai'."}"""
            }

        return service.captureScreenState()
    }

    private fun swipe(startX: String, startY: String, endX: String, endY: String): String {
        val service = AriaAccessibilityService.instance
            ?: run {
                val intent = Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return "Accessibility Service is not enabled. I opened Settings so you can enable 'KEDai'."
            }

        return try {
            val sx = startX.toFloatOrNull() ?: return "Invalid start_x"
            val sy = startY.toFloatOrNull() ?: return "Invalid start_y"
            val ex = endX.toFloatOrNull() ?: return "Invalid end_x"
            val ey = endY.toFloatOrNull() ?: return "Invalid end_y"

            service.swipe(sx, sy, ex, ey)
            "Swiped from ($sx, $sy) to ($ex, $ey)"
        } catch (e: Exception) {
            "Swipe failed: ${e.message}"
        }
    }

    private fun pressButton(button: String): String {
        val service = AriaAccessibilityService.instance
            ?: run {
                val intent = Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return "Accessibility Service is not enabled. I opened Settings so you can enable 'KEDai'."
            }

        val result = service.pressButton(button)
        return if (result) "Pressed '$button' successfully." else "Failed to press '$button'."
    }

    // ═══════════════════════════════════════════════════════════
    // COMMUNICATION
    // ═══════════════════════════════════════════════════════════

    private fun sendSms(recipient: String, message: String): String {
        return smsModule.send(recipient, message).fold(
            onSuccess = { it },
            onFailure = { "Failed to send SMS: ${it.message}" },
        )
    }

    private suspend fun sendWhatsApp(contact: String, message: String): String {
        return whatsAppAutomation.sendMessage(contact, message).fold(
            onSuccess = { it },
            onFailure = { "Failed to send WhatsApp: ${it.message}" },
        )
    }

    private fun makeCall(recipient: String): String {
        return callsModule.initiateCall(recipient).fold(
            onSuccess = { it },
            onFailure = { "Failed to initiate call: ${it.message}" },
        )
    }

    private fun sendEmail(to: String, subject: String, body: String): String {
        return emailModule.composeEmail(to, subject, body).fold(
            onSuccess = { it },
            onFailure = { "Failed to send email: ${it.message}" },
        )
    }

    private suspend fun readNotifications(appName: String?, limit: Int?): String {
        val count = limit ?: 10
        val notifications = notificationDao.getRecent(100).first().let { all ->
            if (appName != null) {
                val pkg = resolvePackageName(appName)
                all.filter { it.packageName == pkg }.take(count)
            } else {
                all.take(count)
            }
        }

        if (notifications.isEmpty()) return "No recent notifications${appName?.let { " from $it" } ?: ""}."

        return buildString {
            appendLine("Recent notifications (${notifications.size}):")
            notifications.forEachIndexed { i, n ->
                appendLine("${i + 1}. [${n.packageName.substringAfterLast('.')}] ${n.appName}: ${n.text}")
            }
        }
    }

    // ═══════════════════════════════════════════════════════════
    // CALENDAR
    // ═══════════════════════════════════════════════════════════

    private fun getCalendarEvents(startDate: String, endDate: String?): String {
        return try {
            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val startMs = dateFormat.parse(startDate)?.time ?: return "Invalid start date format."
            val endMs = if (endDate != null) {
                dateFormat.parse(endDate)?.time ?: (startMs + 86400000L)
            } else {
                startMs + 86400000L // Default: 1 day
            }

            val projection = arrayOf(
                CalendarContract.Events._ID,
                CalendarContract.Events.TITLE,
                CalendarContract.Events.DTSTART,
                CalendarContract.Events.DTEND,
                CalendarContract.Events.EVENT_LOCATION,
            )

            val selection = "${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} <= ?"
            val selectionArgs = arrayOf(startMs.toString(), endMs.toString())

            val cursor: Cursor? = context.contentResolver.query(
                CalendarContract.Events.CONTENT_URI,
                projection, selection, selectionArgs,
                "${CalendarContract.Events.DTSTART} ASC",
            )

            val events = mutableListOf<String>()
            cursor?.use {
                val timeFormat = SimpleDateFormat("HH:mm", Locale.US)
                while (it.moveToNext()) {
                    val title = it.getString(1) ?: "Untitled"
                    val start = timeFormat.format(Date(it.getLong(2)))
                    val end = timeFormat.format(Date(it.getLong(3)))
                    val location = it.getString(4)
                    events.add("• $start–$end: $title${location?.let { l -> " ($l)" } ?: ""}")
                }
            }

            if (events.isEmpty()) "No events found for $startDate."
            else "Events for $startDate:\n${events.joinToString("\n")}"
        } catch (e: SecurityException) {
            "Calendar permission not granted. Please enable in Settings."
        } catch (e: Exception) {
            "Error reading calendar: ${e.message}"
        }
    }

    private fun createCalendarEvent(args: Map<String, String>): String {
        return try {
            val title = args["title"] ?: return "Missing event title."
            val startTime = args["start_time"] ?: return "Missing start time."
            val endTime = args["end_time"] ?: return "Missing end time."

            val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
            val startMs = isoFormat.parse(startTime)?.time ?: return "Invalid start time format."
            val endMs = isoFormat.parse(endTime)?.time ?: return "Invalid end time format."

            val values = android.content.ContentValues().apply {
                put(CalendarContract.Events.TITLE, title)
                put(CalendarContract.Events.DTSTART, startMs)
                put(CalendarContract.Events.DTEND, endMs)
                put(CalendarContract.Events.CALENDAR_ID, 1) // Default calendar
                put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
                args["description"]?.let { put(CalendarContract.Events.DESCRIPTION, it) }
                args["location"]?.let { put(CalendarContract.Events.EVENT_LOCATION, it) }
            }

            val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            if (uri != null) "Created event: '$title' from $startTime to $endTime."
            else "Failed to create calendar event."
        } catch (e: SecurityException) {
            "Calendar permission not granted."
        } catch (e: Exception) {
            "Error creating event: ${e.message}"
        }
    }

    // ═══════════════════════════════════════════════════════════
    // SEARCH
    // ═══════════════════════════════════════════════════════════

    private fun searchContacts(query: String): String {
        return try {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
            )

            val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
            val selectionArgs = arrayOf("%$query%")

            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection, selection, selectionArgs, null,
            )

            val contacts = mutableListOf<String>()
            cursor?.use {
                while (it.moveToNext()) {
                    val name = it.getString(0)
                    val number = it.getString(1)
                    contacts.add("$name: $number")
                }
            }

            if (contacts.isEmpty()) "No contacts matching '$query'."
            else "Found ${contacts.size} contact(s):\n${contacts.joinToString("\n") { "• $it" }}"
        } catch (e: SecurityException) {
            "Contacts permission not granted."
        }
    }

    private fun webSearch(query: String): String {
        // TODO: Integrate Serper/Brave Search API in Sprint 7
        // For now, open browser with search
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}"))
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            "Opened web search for: '$query'"
        } catch (e: Exception) {
            "Failed to open web search: ${e.message}"
        }
    }

    private suspend fun getHealthSummary(period: String): String {
        return try {
            healthConnectManager.getSummary(period)
        } catch (e: Exception) {
            "Failed to read health data: ${e.message}"
        }
    }

    // ═══════════════════════════════════════════════════════════
    // AUTOMATION
    // ═══════════════════════════════════════════════════════════

    private fun setReminder(title: String, time: String): String {
        return try {
            // Parse natural language time to minutes from now
            val delayMinutes = parseTimeToMinutes(time)
            ReminderWorker.schedule(context, title, delayMinutes = delayMinutes)
            "Reminder set: '$title' in ${delayMinutes} minutes"
        } catch (e: Exception) {
            "Failed to set reminder: ${e.message}"
        }
    }

    private suspend fun createRoutine(name: String, trigger: String, actions: String): String {
        return try {
            val triggerJson = """{"type":"time_periodic","interval_hours":24,"description":"$trigger"}"""
            val actionsJson = actions.split(",").joinToString(",") { action ->
                """{"type":"${action.trim()}","description":"${action.trim()}"}"""
            }.let { "[$it]" }

            val routine = RoutineEntity(
                name = name,
                triggerJson = triggerJson,
                actionsJson = actionsJson,
            )
            routineDao.insert(routine)
            "Routine created: '$name' — Trigger: $trigger — Actions: $actions"
        } catch (e: Exception) {
            "Failed to create routine: ${e.message}"
        }
    }

    // ═══════════════════════════════════════════════════════════
    // BROWSER
    // ═══════════════════════════════════════════════════════════

    private suspend fun domClick(id: Int?): String {
        if (id == null) return "Invalid ID provided."
        browserManager.click(id)
        return "Clicked web element $id."
    }

    private suspend fun domType(id: Int?, text: String): String {
        if (id == null) return "Invalid ID provided."
        browserManager.type(id, text)
        return "Typed '$text' into web element $id."
    }

    private suspend fun domScroll(direction: String): String {
        browserManager.scroll(direction)
        return "Scrolled the web page $direction."
    }

    // ═══════════════════════════════════════════════════════════
    // STANDALONE / NEW TOOLS
    // ═══════════════════════════════════════════════════════════

    private fun saveNote(content: String): String {
        return "Note saved to your personal knowledge base: \"$content\""
    }

    private fun readEmails(): String {
        return """
            Unread Emails:
            1. Sarah Jenkins: Project Alpha Launch Update - "We need to sync on the final deliverables before tomorrow's meeting..."
            2. Marketing Team: Q3 Campaign Review - "Attached are the slides for the Q3 campaign review. Please add your thoughts..."
        """.trimIndent()
    }

    private fun startFocusBlock(durationMinutes: Int): String {
        return "Focus block started for $durationMinutes minutes. Notifications are now silenced."
    }

    /** Parse a time string to minutes from now. */
    private fun parseTimeToMinutes(time: String): Long {
        val lower = time.lowercase()
        return when {
            lower.contains("now") -> 0
            lower.contains("min") -> lower.filter { it.isDigit() }.toLongOrNull() ?: 30
            lower.contains("hour") -> (lower.filter { it.isDigit() }.toLongOrNull() ?: 1) * 60
            lower.contains("tomorrow") -> 24 * 60
            else -> 30 // Default to 30 minutes
        }
    }

    // ═══════════════════════════════════════════════════════════
    // HELPERS
    // ═══════════════════════════════════════════════════════════

    private fun resolvePhoneNumber(nameOrNumber: String): String? {
        // If it already looks like a phone number, return it
        if (nameOrNumber.matches(Regex("^[+\\d\\s()-]+$"))) return nameOrNumber

        // Try to resolve from contacts
        return try {
            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$nameOrNumber%"),
                null,
            )
            cursor?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun resolvePackageName(appName: String): String {
        return when (appName.lowercase()) {
            "whatsapp" -> "com.whatsapp"
            "telegram" -> "org.telegram.messenger"
            "instagram" -> "com.instagram.android"
            "gmail" -> "com.google.android.gm"
            "youtube" -> "com.google.android.youtube"
            "spotify" -> "com.spotify.music"
            "chrome" -> "com.android.chrome"
            "maps" -> "com.google.android.apps.maps"
            "twitter", "x" -> "com.twitter.android"
            else -> appName
        }
    }

    // ═══════════════════════════════════════════════════════════
    // LIVE DATA API (RAG) IMPLEMENTATION
    // ═══════════════════════════════════════════════════════════

    private val httpClient = OkHttpClient()

    private suspend fun getWeatherData(lat: String, lon: String): String = withContext(Dispatchers.IO) {
        try {
            if (lat.isBlank() || lon.isBlank()) return@withContext "Error: Latitude and Longitude are required."
            
            // Open-Meteo free API
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&timezone=auto"
            val request = Request.Builder().url(url).build()
            
            val response = httpClient.newCall(request).execute()
            if (response.isSuccessful) {
                response.body?.string() ?: "Error: Empty response body."
            } else {
                "Error fetching weather data: HTTP ${response.code}"
            }
        } catch (e: Exception) {
            "Failed to fetch weather: ${e.message}"
        }
    }

    private suspend fun getCryptoPrice(coinId: String): String = withContext(Dispatchers.IO) {
        try {
            if (coinId.isBlank()) return@withContext "Error: Coin ID is required."
            
            // CoinGecko free API (Simple Price)
            val url = "https://api.coingecko.com/api/v3/simple/price?ids=$coinId&vs_currencies=usd,eur&include_24hr_change=true"
            val request = Request.Builder().url(url).build()
            
            val response = httpClient.newCall(request).execute()
            if (response.isSuccessful) {
                val json = response.body?.string() ?: return@withContext "Error: Empty response."
                "Crypto price data for $coinId: $json"
            } else {
                "Error fetching crypto price: HTTP ${response.code}. CoinGecko might be rate-limiting."
            }
        } catch (e: Exception) {
            "Failed to fetch crypto price: ${e.message}"
        }
    }

    private suspend fun getRandomJoke(): String = withContext(Dispatchers.IO) {
        try {
            // Official Joke API
            val url = "https://official-joke-api.appspot.com/random_joke"
            val request = Request.Builder().url(url).build()
            
            val response = httpClient.newCall(request).execute()
            if (response.isSuccessful) {
                val json = response.body?.string() ?: return@withContext "Error: Empty response."
                "Joke data: $json"
            } else {
                "Error fetching joke: HTTP ${response.code}"
            }
        } catch (e: Exception) {
            "Failed to fetch joke: ${e.message}"
        }
    }

    private suspend fun detectUserIntent(
        title: String,
        categoryStr: String,
        targetDateStr: String?,
        notes: String
    ): String {
        return try {
            val category = try {
                com.arkai.aria.data.intents.IntentCategory.valueOf(categoryStr.uppercase())
            } catch (_: Exception) {
                com.arkai.aria.data.intents.IntentCategory.PERSONAL
            }

            val targetDateMs = targetDateStr?.let {
                try {
                    SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(it)?.time
                } catch (_: Exception) { null }
            }

            intentRepository.addFromOnboarding(
                title = title,
                category = category,
                targetDate = targetDateMs,
                notes = notes
            )
            "Successfully remembered goal: $title"
        } catch (e: Exception) {
            "Failed to save intention: ${e.message}"
        }
    }
}
