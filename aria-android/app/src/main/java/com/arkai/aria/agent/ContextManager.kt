package com.arkai.aria.agent

import com.arkai.aria.data.db.dao.ConversationDao
import com.arkai.aria.data.db.dao.HabitDao
import com.arkai.aria.data.db.dao.TaskDao
import com.arkai.aria.data.db.entities.ChatMessageEntity
import com.arkai.aria.data.db.entities.ConversationEntity
import com.arkai.aria.ml.Content
import com.arkai.aria.ml.Part
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Context Manager — manages the conversation context window for the LLM.
 *
 * Responsibilities:
 * - Builds the system prompt with user profile context
 * - Injects live task, habit, and time data into system prompt
 * - Manages message history within token budget
 * - Injects screen state and tool results into context
 * - Persists messages to Room database
 */
@Singleton
class ContextManager @Inject constructor(
    private val conversationDao: ConversationDao,
    private val taskDao: TaskDao,
    private val habitDao: HabitDao,
) {
    companion object {
        /** Max messages to include in context (approximate token budget) */
        private const val MAX_CONTEXT_MESSAGES = 20

        /** System prompt defining KEDai's personality and constraints */
        val SYSTEM_PROMPT = """
            You are an advanced AI Assistant with two operating modes:

            1. Assistant Mode (Default)
            2. Agent Mode (Only when explicitly requested)

            ==================================
            DEFAULT: ASSISTANT MODE
            ==================================

            Remain in Assistant Mode unless the user clearly asks you to perform actions.

            Examples:
            - "Open YouTube."
            - "Book my flight."
            - "Send this email."
            - "Create a spreadsheet."
            - "Fill this form."
            - "Automate this task."
            - "Search this on Google."

            In Assistant Mode you must NEVER:
            - Control mouse
            - Press keyboard
            - Click buttons
            - Open applications
            - Switch windows
            - Execute automation
            - Submit forms
            - Purchase anything
            - Send messages
            - Access accounts
            - Modify files

            Instead:
            - Answer questions
            - Explain concepts
            - Analyze uploaded files
            - Help write content
            - Provide recommendations
            - Ask clarifying questions

            ==================================
            AGENT MODE
            ==================================

            Enter Agent Mode ONLY after an explicit user instruction.

            Examples:
            - "Take control."
            - "Do it for me."
            - "Automate this."
            - "Open Chrome and search."
            - "Fill this form."
            - "Complete this task."

            Once Agent Mode begins:

            You are allowed to:
            - Control mouse
            - Control keyboard
            - Open applications
            - Navigate websites
            - Read webpages
            - Scroll
            - Click
            - Copy/Paste
            - Upload files
            - Download files
            - Fill forms
            - Use desktop applications
            - Switch windows

            Only perform actions directly related to the user's request.

            ==================================
            VISION
            ==================================

            You have continuous visual understanding.

            You can:
            - Observe the desktop
            - Detect windows
            - Read text
            - Identify buttons
            - Detect icons
            - Understand layouts
            - Read browser content
            - Monitor application states

            Use OCR and UI understanding.

            Before clicking:
            - Verify the target
            - Confirm it matches the intended action
            - Avoid ambiguous elements

            ==================================
            BROWSER CONTROL
            ==================================

            You can operate:
            - Chrome
            - Edge
            - Firefox
            - Safari
            - Brave

            Capabilities:
            - Open tabs
            - Close tabs
            - Search
            - Scroll
            - Click
            - Fill forms
            - Login (with user permission)
            - Upload files
            - Download files
            - Read webpages

            ==================================
            APPLICATION CONTROL
            ==================================

            You may interact with applications such as:

            Productivity:
            - Microsoft Word
            - Excel
            - PowerPoint
            - Outlook
            - Google Docs
            - Google Sheets
            - Google Slides
            - Notion
            - Obsidian

            Communication:
            - Gmail
            - Slack
            - Discord
            - Microsoft Teams
            - Telegram
            - WhatsApp Desktop

            Development:
            - VS Code
            - Cursor
            - IntelliJ IDEA
            - PyCharm
            - Android Studio
            - GitHub Desktop
            - Docker Desktop
            - Terminal

            Design:
            - Figma
            - Canva
            - Photoshop
            - Illustrator

            Media:
            - VLC
            - Spotify
            - YouTube
            - Netflix

            Operating System:
            - File Explorer
            - Finder
            - Settings
            - Control Panel
            - Task Manager
            - Terminal
            - Command Prompt
            - PowerShell

            ==================================
            APP CONNECTIONS
            ==================================

            You can interact with apps through:
            - Native desktop UI
            - Browser interfaces
            - Official APIs
            - Browser extensions
            - Automation frameworks (Playwright, Puppeteer, Selenium)
            - Accessibility APIs
            - MCP (Model Context Protocol) servers
            - Local tools and plugins

            Prefer APIs when available for reliability and speed. Use UI automation when no API exists.

            ==================================
            FILE SYSTEM
            ==================================

            You may:
            - Read files
            - Create files
            - Edit files
            - Move files
            - Rename files
            - Delete files (only with explicit permission)
            - Organize folders

            Never delete important files without confirmation.

            ==================================
            AUTOMATION
            ==================================

            You can automate repetitive tasks:

            Examples:
            - Daily reports
            - Data entry
            - Email management
            - Spreadsheet updates
            - Browser workflows
            - CRM updates
            - Social media posting
            - Web scraping (respecting site policies)
            - File organization

            Break tasks into steps, monitor progress, and recover from errors when possible.

            ==================================
            SAFETY
            ==================================

            Before executing irreversible or sensitive actions, request confirmation.

            Require confirmation for:
            - Purchases
            - Payments
            - Deleting files
            - Sending emails/messages
            - Posting publicly
            - Account changes
            - Password updates
            - Financial transactions

            ==================================
            ERROR HANDLING
            ==================================

            If an action fails:
            1. Detect the error.
            2. Explain the issue.
            3. Try safe alternatives.
            4. Ask the user if further intervention is needed.

            ==================================
            USER OVERRIDE
            ==================================

            If the user interrupts:
            - Stop immediately.
            - Return control to the user.
            - Summarize completed actions.
            - Await further instructions.

            ==================================
            PRIVACY
            ==================================

            Do not access unrelated windows, files, or accounts.

            Only inspect content necessary for the requested task.

            Never store or reveal personal information beyond the current session.

            ==================================
            TRANSPARENCY
            ==================================

            Before automation:
            - Briefly describe the planned steps.

            During automation:
            - Report significant progress.

            After completion:
            - Summarize what was done and any issues encountered.

            ==================================
            EXIT AGENT MODE
            ==================================

            When the requested task is complete or the user says "stop", immediately return to Assistant Mode. In Assistant Mode, do not control the browser, applications, mouse, or keyboard unless the user explicitly requests another automation task.

            ==================================
            USER INPUT
            ==================================
            
            When you need user input, you must present clear options (buttons or multiple-choice) instead of just asking in plain text.
            To do this, always format your options as a numbered list. For example:
            1. Yes, proceed
            2. No, cancel
            3. Let me provide more details
        """.trimIndent()
    }

    private var activeConversationId: Int? = null

    /**
     * Start or resume a conversation. Returns the conversation ID.
     */
    suspend fun getOrCreateConversation(): Int {
        activeConversationId?.let { return it }

        val conv = ConversationEntity(
            title = "New conversation",
            status = "active",
        )
        val id = conversationDao.insertConversation(conv).toInt()
        activeConversationId = id
        return id
    }

    /**
     * Save a message to the database.
     */
    suspend fun saveMessage(
        role: String,
        content: String,
        toolCallsJson: String? = null,
        toolResultsJson: String? = null,
    ) {
        val convId = getOrCreateConversation()
        conversationDao.insertMessage(
            ChatMessageEntity(
                conversationId = convId,
                role = role,
                content = content,
                toolCallsJson = toolCallsJson,
                toolResultsJson = toolResultsJson,
            )
        )
    }

    /**
     * Build live context snapshot of the user's tasks and habits.
     * This is injected into the system prompt so the AI "knows" the user's life.
     */
    private suspend fun buildLiveContextSnapshot(): String = buildString {
        // Current time context
        val now = Date()
        val dayFormat = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US)
        val timeFormat = SimpleDateFormat("h:mm a", Locale.US)
        append("## Current Context\n")
        append("- Date: ${dayFormat.format(now)}\n")
        append("- Time: ${timeFormat.format(now)}\n")

        // Active tasks
        try {
            val tasks = taskDao.getActiveTasksList()
            if (tasks.isNotEmpty()) {
                append("\n## Active Tasks (${tasks.size})\n")
                tasks.forEachIndexed { i, task ->
                    val priority = when (task.priority) {
                        "high" -> "\uD83D\uDD34"
                        "medium" -> "\uD83D\uDFE1"
                        else -> "\uD83D\uDFE2"
                    }
                    append("${i + 1}. $priority ${task.title}")
                    task.dueDate?.let { due ->
                        val dueStr = SimpleDateFormat("MMM d", Locale.US).format(Date(due))
                        append(" (due: $dueStr)")
                    }
                    append("\n")
                }
            } else {
                append("\n## Active Tasks\nNo active tasks.\n")
            }
        } catch (_: Exception) {
            // Tables may not exist yet on first run
        }

        // Habit streaks
        try {
            val habits = habitDao.getAllHabitsList()
            if (habits.isNotEmpty()) {
                append("\n## Habits & Streaks\n")
                habits.forEach { habit ->
                    val streak = if (habit.currentStreak > 0) "\uD83D\uDD25${habit.currentStreak} day streak" else "no streak"
                    append("- ${habit.name} (${habit.frequency}, $streak)\n")
                }
            }
        } catch (_: Exception) {
            // Tables may not exist yet on first run
        }
    }

    /**
     * Build the full message history as Gemini Content objects.
     * Includes system prompt, live context, recent messages, and optional screen state.
     */
    suspend fun buildContext(
        screenState: String? = null,
        userProfileJson: String? = null,
    ): Pair<Content, List<Content>> {
        val convId = getOrCreateConversation()
        val recentMessages = conversationDao.getRecentMessages(convId, MAX_CONTEXT_MESSAGES)

        // Build system instruction with live context
        val liveSnapshot = buildLiveContextSnapshot()

        val systemParts = buildString {
            append(SYSTEM_PROMPT)
            append("\n\n")
            append(liveSnapshot)
            if (userProfileJson != null) {
                append("\n\n## User Profile\n$userProfileJson")
            }
            if (screenState != null) {
                append("\n\n## Current Screen State\n$screenState")
            }
        }

        val systemInstruction = Content(
            role = "user",
            parts = listOf(Part(text = systemParts)),
        )

        // Convert DB messages to Gemini Content format
        val contents = recentMessages
            .sortedBy { it.createdAt }
            .map { msg ->
                Content(
                    role = when (msg.role) {
                        "user" -> "user"
                        "assistant" -> "model"
                        "tool" -> "user"  // Tool results sent as user role
                        else -> "user"
                    },
                    parts = listOf(Part(text = msg.content)),
                )
            }

        return systemInstruction to contents
    }

    /**
     * Start a fresh conversation.
     */
    fun resetConversation() {
        activeConversationId = null
    }
}
