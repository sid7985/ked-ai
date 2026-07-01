package com.arkai.aria.agent

import com.arkai.aria.ml.*

/**
 * ARIA Tool Registry — 16 FunctionDeclarations exposed to the LLM.
 *
 * Each tool maps to a concrete implementation in agent/tools/.
 * The LLM sees these as callable functions and emits FunctionCall
 * objects that the AgentLoop executes locally on the device.
 */
object ToolRegistry {

    /**
     * All available tools as a Gemini Tool object.
     * Passed to every generateContent call so the LLM knows
     * what actions it can take.
     */
    val geminiTools: List<Tool> = listOf(
        Tool(
            functionDeclarations = listOf(
                // ── Device Control ──
                FunctionDeclaration(
                    name = "open_app",
                    description = "Opens an installed app by name. Use this to launch any app the user mentions.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "app_name" to PropertySchema("STRING", "Name of the app to open (e.g., 'WhatsApp', 'Chrome', 'Spotify')"),
                        ),
                        required = listOf("app_name"),
                    ),
                ),
                FunctionDeclaration(
                    name = "tap_element",
                    description = "Taps a UI element on the current screen by its text, content description, or resource ID.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "target" to PropertySchema("STRING", "Text, content description, or resource ID of the element to tap"),
                            "match_type" to PropertySchema("STRING", "How to match: 'text', 'description', 'id'", enum = listOf("text", "description", "id")),
                        ),
                        required = listOf("target"),
                    ),
                ),
                FunctionDeclaration(
                    name = "type_text",
                    description = "Types text into the currently focused text input field on screen.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "text" to PropertySchema("STRING", "The text to type"),
                        ),
                        required = listOf("text"),
                    ),
                ),
                FunctionDeclaration(
                    name = "take_screenshot",
                    description = "Captures the current screen state as a JSON tree of UI elements. Use this to observe what's currently on screen.",
                    parameters = ParameterSchema(),
                ),
                FunctionDeclaration(
                    name = "swipe",
                    description = "Swipes on the screen from start coordinates to end coordinates. Coordinates are relative to screen size (e.g. 100 to 800).",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "start_x" to PropertySchema("STRING", "Start X coordinate"),
                            "start_y" to PropertySchema("STRING", "Start Y coordinate"),
                            "end_x" to PropertySchema("STRING", "End X coordinate"),
                            "end_y" to PropertySchema("STRING", "End Y coordinate"),
                        ),
                        required = listOf("start_x", "start_y", "end_x", "end_y"),
                    ),
                ),
                FunctionDeclaration(
                    name = "press_button",
                    description = "Presses a global system button to navigate the device.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "button" to PropertySchema("STRING", "Button to press: 'back', 'home', 'recents', 'notifications'", enum = listOf("back", "home", "recents", "notifications")),
                        ),
                        required = listOf("button"),
                    ),
                ),

                // ── Communication ──
                FunctionDeclaration(
                    name = "send_sms",
                    description = "Sends an SMS text message. ALWAYS requires user confirmation before sending.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "recipient" to PropertySchema("STRING", "Phone number or contact name"),
                            "message" to PropertySchema("STRING", "The message text to send"),
                        ),
                        required = listOf("recipient", "message"),
                    ),
                ),
                FunctionDeclaration(
                    name = "send_email",
                    description = "Sends an email via Gmail. Requires user confirmation.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "to" to PropertySchema("STRING", "Recipient email address"),
                            "subject" to PropertySchema("STRING", "Email subject line"),
                            "body" to PropertySchema("STRING", "Email body text"),
                        ),
                        required = listOf("to", "subject", "body"),
                    ),
                ),
                FunctionDeclaration(
                    name = "read_notifications",
                    description = "Reads recent notifications from the device. Can filter by app.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "app_name" to PropertySchema("STRING", "Optional: filter by app name (e.g., 'WhatsApp')"),
                            "limit" to PropertySchema("INTEGER", "Max number of notifications to return (default 10)"),
                        ),
                    ),
                ),
                FunctionDeclaration(
                    name = "send_whatsapp",
                    description = "Sends a WhatsApp message to a contact. PRIORITIZE this over open_app+tap_element for WhatsApp messaging. Requires user confirmation.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "contact" to PropertySchema("STRING", "Contact name as it appears in WhatsApp"),
                            "message" to PropertySchema("STRING", "The message text to send"),
                        ),
                        required = listOf("contact", "message"),
                    ),
                ),
                FunctionDeclaration(
                    name = "make_call",
                    description = "Initiates a phone call to a contact. Opens the dialer (user must press call button).",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "recipient" to PropertySchema("STRING", "Phone number or contact name to call"),
                        ),
                        required = listOf("recipient"),
                    ),
                ),

                // ── Calendar ──
                FunctionDeclaration(
                    name = "get_calendar_events",
                    description = "Retrieves calendar events for a time range.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "start_date" to PropertySchema("STRING", "Start date in YYYY-MM-DD format"),
                            "end_date" to PropertySchema("STRING", "End date in YYYY-MM-DD format"),
                        ),
                        required = listOf("start_date"),
                    ),
                ),
                FunctionDeclaration(
                    name = "create_calendar_event",
                    description = "Creates a new calendar event.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "title" to PropertySchema("STRING", "Event title"),
                            "start_time" to PropertySchema("STRING", "Start time in ISO-8601 format"),
                            "end_time" to PropertySchema("STRING", "End time in ISO-8601 format"),
                            "description" to PropertySchema("STRING", "Optional event description"),
                            "location" to PropertySchema("STRING", "Optional event location"),
                        ),
                        required = listOf("title", "start_time", "end_time"),
                    ),
                ),

                // ── Search ──
                FunctionDeclaration(
                    name = "search_contacts",
                    description = "Searches the user's contacts by name, phone number, or email.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "query" to PropertySchema("STRING", "Search query (name, number, or email)"),
                        ),
                        required = listOf("query"),
                    ),
                ),
                FunctionDeclaration(
                    name = "web_search",
                    description = "Searches the web for information. Use when the user asks about external facts, news, or anything not on their device.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "query" to PropertySchema("STRING", "The search query"),
                        ),
                        required = listOf("query"),
                    ),
                ),

                // ── Live Data APIs (RAG) ──
                FunctionDeclaration(
                    name = "get_weather_data",
                    description = "Fetches live weather data for a specific location using the Open-Meteo API.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "latitude" to PropertySchema("STRING", "Latitude of the location"),
                            "longitude" to PropertySchema("STRING", "Longitude of the location"),
                        ),
                        required = listOf("latitude", "longitude"),
                    ),
                ),
                FunctionDeclaration(
                    name = "get_crypto_price",
                    description = "Fetches the current live price for a cryptocurrency using the CoinGecko API.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "coin_id" to PropertySchema("STRING", "The CoinGecko ID of the coin (e.g., 'bitcoin', 'ethereum', 'dogecoin')"),
                        ),
                        required = listOf("coin_id"),
                    ),
                ),
                FunctionDeclaration(
                    name = "get_random_joke",
                    description = "Fetches a random programming or general joke from the Official Joke API.",
                    parameters = ParameterSchema()
                ),

                // ── Health ──
                FunctionDeclaration(
                    name = "get_health_summary",
                    description = "Gets the user's health data summary including steps, sleep, heart rate.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "period" to PropertySchema("STRING", "Time period: 'today', 'week', 'month'", enum = listOf("today", "week", "month")),
                        ),
                    ),
                ),

                // ── Automation ──
                FunctionDeclaration(
                    name = "set_reminder",
                    description = "Sets a reminder for the user at a specific time.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "title" to PropertySchema("STRING", "What to remind about"),
                            "time" to PropertySchema("STRING", "When to remind in ISO-8601 format or natural language"),
                        ),
                        required = listOf("title", "time"),
                    ),
                ),
                FunctionDeclaration(
                    name = "create_routine",
                    description = "Creates a new automation routine with a trigger and action sequence.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "name" to PropertySchema("STRING", "Name for the routine"),
                            "trigger" to PropertySchema("STRING", "When to run: time, location, or event trigger"),
                            "actions" to PropertySchema("STRING", "Comma-separated list of actions to execute"),
                        ),
                        required = listOf("name", "trigger", "actions"),
                    ),
                ),
                FunctionDeclaration(
                    name = "save_note",
                    description = "Saves a quick note or thought to the user's personal knowledge base.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "content" to PropertySchema("STRING", "The note content to save"),
                        ),
                        required = listOf("content"),
                    ),
                ),
                FunctionDeclaration(
                    name = "read_emails",
                    description = "Reads recent unread emails from the user's inbox to triage them.",
                    parameters = ParameterSchema()
                ),
                FunctionDeclaration(
                    name = "start_focus_block",
                    description = "Starts a focus block by enabling Do Not Disturb mode for a specific duration.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "duration_minutes" to PropertySchema("INTEGER", "Number of minutes for the focus block"),
                        ),
                        required = listOf("duration_minutes"),
                    ),
                ),
                // ── Agentic Browser (BrowserOS style) ──
                FunctionDeclaration(
                    name = "dom_click",
                    description = "Instantly click a web element by its ID. Use this in the Browser mode for fast and precise clicking.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "id" to PropertySchema("INTEGER", "The unique kedai-id of the element to click")
                        ),
                        required = listOf("id")
                    )
                ),
                FunctionDeclaration(
                    name = "dom_type",
                    description = "Instantly type text into a web input element by its ID. Use this in the Browser mode for fast and precise typing.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "id" to PropertySchema("INTEGER", "The unique kedai-id of the element"),
                            "text" to PropertySchema("STRING", "The text to type")
                        ),
                        required = listOf("id", "text")
                    )
                ),
                FunctionDeclaration(
                    name = "dom_scroll",
                    description = "Scroll the web page in the built-in browser.",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "direction" to PropertySchema("STRING", "Direction to scroll: 'up' or 'down'", enum = listOf("up", "down"))
                        ),
                        required = listOf("direction")
                    )
                ),
                FunctionDeclaration(
                    name = "dom_extract",
                    description = "Get the current simplified DOM tree of the web page. Useful to see what is currently on the screen in the built-in browser.",
                    parameters = ParameterSchema()
                ),
                FunctionDeclaration(
                    name = "detect_user_intent",
                    description = "Signals that the user has explicitly stated or heavily implied a long-term goal or intention (e.g., preparing for GATE, losing 8 kg, interviewing at Google). This tool ALWAYS requires confirmation and presents a conversational prompt: 'I noticed you're preparing for GATE. Should I remember that as one of your current goals?'",
                    parameters = ParameterSchema(
                        properties = mapOf(
                            "title" to PropertySchema("STRING", "The goal or intention title (e.g., 'Preparing for GATE')"),
                            "category" to PropertySchema("STRING", "Intent category: 'EXAM', 'CAREER', 'HEALTH', 'RELATIONSHIP', 'FINANCE', 'PROJECT', 'PERSONAL'", enum = listOf("EXAM", "CAREER", "HEALTH", "RELATIONSHIP", "FINANCE", "PROJECT", "PERSONAL")),
                            "target_date" to PropertySchema("STRING", "Optional target deadline in YYYY-MM-DD format (null if open-ended)"),
                            "notes" to PropertySchema("STRING", "Optional supporting notes or context about this goal")
                        ),
                        required = listOf("title", "category")
                    )
                )
            )
        )
    )

    /** Lookup a function declaration by name. */
    fun findDeclaration(name: String): FunctionDeclaration? {
        return geminiTools
            .flatMap { it.functionDeclarations }
            .find { it.name == name }
    }

    /** Get all tool names. */
    val toolNames: List<String>
        get() = geminiTools.flatMap { it.functionDeclarations }.map { it.name }
}
