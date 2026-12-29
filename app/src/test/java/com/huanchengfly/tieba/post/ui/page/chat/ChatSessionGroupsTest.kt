package com.huanchengfly.tieba.post.ui.page.chat

import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.models.database.ImSession
import com.huanchengfly.tieba.post.utils.BlockRules
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatSessionGroupsTest {
    @Test
    fun filtersCurrentAccountAndKeepsUnreadCountsInCollapsedGroups() {
        val sessions = listOf(session(1), session(2), session(3), session(4, account = "other"))
        val rules = BlockRules(listOf(Block(category = Block.CATEGORY_BLACK_LIST, type = Block.TYPE_USER, uid = "3")))
        val groups = groupChatSessions(sessions, "self", rules, setOf(1), collapseStrangers = true)
        assertEquals(listOf(1L), groups.visible.map { it.peerUid })
        assertEquals(listOf(2L), groups.strangers.map { it.peerUid })
        assertEquals(listOf(3L), groups.blocked.map { it.peerUid })
        assertEquals(2, groups.blocked.single().unreadCount)
    }

    @Test
    fun matchesIncomingPreviewOnlyAndDoesNotGuessStrangersBeforeHistoryLoads() {
        val words = Json.encodeToString(listOf("广告"))
        val rules = BlockRules(listOf(Block(category = Block.CATEGORY_BLACK_LIST, type = Block.TYPE_KEYWORD, keywords = words)))
        val sessions = listOf(session(1).copy(lastMsgPreview = "广告"), session(2).copy(lastMsgFromMe = true, lastMsgPreview = "广告"), session(3))
        val result = groupChatSessions(sessions, "self", rules, null, collapseStrangers = true)
        assertEquals(listOf(2L, 3L), result.visible.map { it.peerUid })
        assertEquals(listOf(1L), result.blocked.map { it.peerUid })
        assertTrue(result.strangers.isEmpty())
    }

    @Test
    fun privateKeywordsApplyOnlyToIncomingMessagesAndPreserveUnread() {
        val words = requireNotNull(parseChatKeywords("  SPAM\r\nspam\n推广\n"))
        assertEquals(listOf("SPAM", "推广"), words)
        val sessions = listOf(session(1).copy(lastMsgPreview = "例行推广"), session(2).copy(lastMsgPreview = "spam", lastMsgFromMe = true), session(3, "other"))
        val result = groupChatSessions(sessions, "self", null, null, collapseStrangers = false, chatKeywords = words)
        assertEquals(listOf(2L), result.visible.map { it.peerUid })
        assertEquals(listOf(1L), result.blocked.map { it.peerUid })
        assertEquals(2, result.blocked.single().unreadCount)
        assertTrue(isFilteredChatText("incoming spam", fromMe = false, null, words))
    }

    @Test
    fun rejectsOverlongOrExcessiveKeywordsRatherThanSavingPartialRules() {
        assertNull(parseChatKeywords("字".repeat(CHAT_KEYWORD_MAX_LENGTH + 1)))
        assertNull(parseChatKeywords((0..CHAT_KEYWORD_MAX_COUNT).joinToString("\n")))
    }

    @Test
    fun mergesBuiltinSpamKeywordsWithoutDuplicatesAndRespectsLimit() {
        val first = mergeBuiltinChatKeywords("自定义\n加V\n")
        assertEquals(BUILTIN_CHAT_SPAM_KEYWORDS.size - 1, first.addedCount)
        val parsed = requireNotNull(parseChatKeywords(first.mergedText))
        assertEquals("自定义", parsed.first())
        assertTrue(parsed.contains("加V"))
        assertEquals(BUILTIN_CHAT_SPAM_KEYWORDS.size + 1, parsed.size)

        val second = mergeBuiltinChatKeywords(first.mergedText)
        assertEquals(0, second.addedCount)
        assertEquals(first.mergedText, second.mergedText)
    }

    private fun session(peer: Long, account: String = "self") = ImSession(uid = account, peerUid = peer, unreadCount = 2)
}
