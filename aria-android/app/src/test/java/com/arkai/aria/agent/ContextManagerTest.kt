package com.arkai.aria.agent

import com.arkai.aria.data.db.dao.ConversationDao
import com.arkai.aria.data.db.dao.HabitDao
import com.arkai.aria.data.db.dao.TaskDao
import com.arkai.aria.data.db.entities.ChatMessageEntity
import com.arkai.aria.data.db.entities.ConversationEntity
import com.arkai.aria.data.db.entities.HabitEntity
import com.arkai.aria.data.db.entities.TaskEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for ContextManager — verifies conversation management,
 * message persistence, and live context injection (tasks + habits).
 */
class ContextManagerTest {

    private lateinit var conversationDao: ConversationDao
    private lateinit var taskDao: TaskDao
    private lateinit var habitDao: HabitDao
    private lateinit var contextManager: ContextManager

    @Before
    fun setup() {
        conversationDao = mockk(relaxed = true)
        taskDao = mockk(relaxed = true)
        habitDao = mockk(relaxed = true)
        contextManager = ContextManager(conversationDao, taskDao, habitDao)
    }

    // ── Conversation Management ──

    @Test
    fun `getOrCreateConversation creates new conversation on first call`() = runTest {
        coEvery { conversationDao.insertConversation(any()) } returns 42L

        val id = contextManager.getOrCreateConversation()

        assertEquals(42, id)
        coVerify(exactly = 1) { conversationDao.insertConversation(any()) }
    }

    @Test
    fun `getOrCreateConversation returns same ID on subsequent calls`() = runTest {
        coEvery { conversationDao.insertConversation(any()) } returns 42L

        val id1 = contextManager.getOrCreateConversation()
        val id2 = contextManager.getOrCreateConversation()

        assertEquals(id1, id2)
        // Should only insert once
        coVerify(exactly = 1) { conversationDao.insertConversation(any()) }
    }

    @Test
    fun `resetConversation clears active conversation`() = runTest {
        coEvery { conversationDao.insertConversation(any()) } returnsMany listOf(1L, 2L)

        val id1 = contextManager.getOrCreateConversation()
        contextManager.resetConversation()
        val id2 = contextManager.getOrCreateConversation()

        assertNotEquals(id1, id2)
        coVerify(exactly = 2) { conversationDao.insertConversation(any()) }
    }

    // ── Message Persistence ──

    @Test
    fun `saveMessage inserts message with correct conversation ID`() = runTest {
        coEvery { conversationDao.insertConversation(any()) } returns 10L
        val messageSlot = slot<ChatMessageEntity>()
        coEvery { conversationDao.insertMessage(capture(messageSlot)) } returns 1L

        contextManager.saveMessage(role = "user", content = "Hello KEDai")

        val saved = messageSlot.captured
        assertEquals(10, saved.conversationId)
        assertEquals("user", saved.role)
        assertEquals("Hello KEDai", saved.content)
    }

    @Test
    fun `saveMessage preserves tool call and result JSON`() = runTest {
        coEvery { conversationDao.insertConversation(any()) } returns 1L
        val messageSlot = slot<ChatMessageEntity>()
        coEvery { conversationDao.insertMessage(capture(messageSlot)) } returns 1L

        contextManager.saveMessage(
            role = "assistant",
            content = "Opening Calendar...",
            toolCallsJson = """{"name":"openApp","args":{"package":"calendar"}}""",
            toolResultsJson = """{"success":true}""",
        )

        val saved = messageSlot.captured
        assertNotNull(saved.toolCallsJson)
        assertNotNull(saved.toolResultsJson)
        assertTrue(saved.toolCallsJson!!.contains("openApp"))
    }

    // ── Context Building ──

    @Test
    fun `buildContext includes system prompt`() = runTest {
        coEvery { conversationDao.insertConversation(any()) } returns 1L
        coEvery { conversationDao.getRecentMessages(any(), any()) } returns emptyList()
        coEvery { taskDao.getActiveTasksList() } returns emptyList()
        coEvery { habitDao.getAllHabitsList() } returns emptyList()

        val (systemInstruction, _) = contextManager.buildContext()

        val systemText = systemInstruction.parts.first().text!!
        assertTrue(systemText.contains("Assistant Mode"))
        assertTrue(systemText.contains("Agent Mode"))
    }

    @Test
    fun `buildContext injects active tasks into system prompt`() = runTest {
        coEvery { conversationDao.insertConversation(any()) } returns 1L
        coEvery { conversationDao.getRecentMessages(any(), any()) } returns emptyList()
        coEvery { taskDao.getActiveTasksList() } returns listOf(
            TaskEntity(id = 1, title = "Finish quarterly report", priority = "high"),
            TaskEntity(id = 2, title = "Buy groceries", priority = "low"),
        )
        coEvery { habitDao.getAllHabitsList() } returns emptyList()

        val (systemInstruction, _) = contextManager.buildContext()

        val systemText = systemInstruction.parts.first().text!!
        assertTrue("Should contain task title", systemText.contains("Finish quarterly report"))
        assertTrue("Should contain task title", systemText.contains("Buy groceries"))
        assertTrue("Should contain task count", systemText.contains("Active Tasks (2)"))
    }

    @Test
    fun `buildContext injects habit streaks into system prompt`() = runTest {
        coEvery { conversationDao.insertConversation(any()) } returns 1L
        coEvery { conversationDao.getRecentMessages(any(), any()) } returns emptyList()
        coEvery { taskDao.getActiveTasksList() } returns emptyList()
        coEvery { habitDao.getAllHabitsList() } returns listOf(
            HabitEntity(id = 1, name = "Meditation", frequency = "daily", currentStreak = 12),
            HabitEntity(id = 2, name = "Exercise", frequency = "daily", currentStreak = 0),
        )

        val (systemInstruction, _) = contextManager.buildContext()

        val systemText = systemInstruction.parts.first().text!!
        assertTrue("Should contain habit name", systemText.contains("Meditation"))
        assertTrue("Should contain streak info", systemText.contains("12 day streak"))
        assertTrue("Should contain habit without streak", systemText.contains("no streak"))
    }

    @Test
    fun `buildContext includes current date and time`() = runTest {
        coEvery { conversationDao.insertConversation(any()) } returns 1L
        coEvery { conversationDao.getRecentMessages(any(), any()) } returns emptyList()
        coEvery { taskDao.getActiveTasksList() } returns emptyList()
        coEvery { habitDao.getAllHabitsList() } returns emptyList()

        val (systemInstruction, _) = contextManager.buildContext()

        val systemText = systemInstruction.parts.first().text!!
        assertTrue("Should contain date label", systemText.contains("Date:"))
        assertTrue("Should contain time label", systemText.contains("Time:"))
    }

    @Test
    fun `buildContext appends user profile when provided`() = runTest {
        coEvery { conversationDao.insertConversation(any()) } returns 1L
        coEvery { conversationDao.getRecentMessages(any(), any()) } returns emptyList()
        coEvery { taskDao.getActiveTasksList() } returns emptyList()
        coEvery { habitDao.getAllHabitsList() } returns emptyList()

        val (systemInstruction, _) = contextManager.buildContext(
            userProfileJson = """{"name":"John","age":28}""",
        )

        val systemText = systemInstruction.parts.first().text!!
        assertTrue(systemText.contains("User Profile"))
        assertTrue(systemText.contains("John"))
    }

    @Test
    fun `buildContext converts message roles correctly`() = runTest {
        coEvery { conversationDao.insertConversation(any()) } returns 1L
        coEvery { taskDao.getActiveTasksList() } returns emptyList()
        coEvery { habitDao.getAllHabitsList() } returns emptyList()
        coEvery { conversationDao.getRecentMessages(any(), any()) } returns listOf(
            ChatMessageEntity(id = 1, conversationId = 1, role = "user", content = "Hi", createdAt = 1000),
            ChatMessageEntity(id = 2, conversationId = 1, role = "assistant", content = "Hello!", createdAt = 2000),
            ChatMessageEntity(id = 3, conversationId = 1, role = "tool", content = "result", createdAt = 3000),
        )

        val (_, contents) = contextManager.buildContext()

        assertEquals(3, contents.size)
        assertEquals("user", contents[0].role)
        assertEquals("model", contents[1].role)
        assertEquals("user", contents[2].role)  // tool → user
    }

    @Test
    fun `buildContext gracefully handles database errors for tasks`() = runTest {
        coEvery { conversationDao.insertConversation(any()) } returns 1L
        coEvery { conversationDao.getRecentMessages(any(), any()) } returns emptyList()
        coEvery { taskDao.getActiveTasksList() } throws RuntimeException("Table not found")
        coEvery { habitDao.getAllHabitsList() } returns emptyList()

        // Should not throw
        val (systemInstruction, _) = contextManager.buildContext()
        assertNotNull(systemInstruction)
    }
}
