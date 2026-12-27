package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.models.database.History
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryUtilTest {
    @Test
    fun threadIds_keepsValidIdsAndIgnoresMalformedData() {
        assertEquals(
            setOf(12L, 34L),
            HistoryUtil.threadIds(listOf("12", "bad", "34", "12", ""))
        )
    }

    @Test
    fun normalizeQuery_trimsAndCollapsesWhitespace() {
        assertEquals("贴吧 帖子", HistoryUtil.normalizeQuery("  贴吧\n\t帖子  "))
    }

    @Test
    fun matchesSearchQuery_matchesHistoryFieldsCaseInsensitively() {
        val history = History(
            title = "Compose 帖子",
            data = "123456",
            username = "Alice",
            extras = "{\"forumName\":\"Android 吧\"}",
        )

        assertTrue(HistoryUtil.matchesSearchQuery(history, "compose"))
        assertTrue(HistoryUtil.matchesSearchQuery(history, "ALICE"))
        assertTrue(HistoryUtil.matchesSearchQuery(history, "android"))
        assertTrue(HistoryUtil.matchesSearchQuery(history, "123456"))
        assertFalse(HistoryUtil.matchesSearchQuery(history, "不存在"))
    }
}
