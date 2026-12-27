package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.models.SignDataBean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignForumFilterTest {
    @Test
    fun parse_acceptsCommonSeparatorsAndDeduplicatesCaseInsensitively() {
        assertEquals(
            setOf("贴吧a", "贴吧b"),
            SignForumFilter.parse("贴吧A, 贴吧b\n贴吧a；")
        )
    }

    @Test
    fun encode_canonicalizesNamesForStorage() {
        assertEquals("贴吧a,贴吧b", SignForumFilter.encode(listOf(" 贴吧B ", "贴吧a", "贴吧B")))
    }

    @Test
    fun filter_skipsOnlyBlockedForums() {
        val forums = listOf(
            SignDataBean("贴吧A", "1", "user", "tbs"),
            SignDataBean("贴吧B", "2", "user", "tbs")
        )
        val filtered = SignForumFilter.filter(forums, SignForumFilter.parse("贴吧a"))

        assertEquals(listOf("贴吧B"), filtered.map { it.forumName })
        assertTrue(SignForumFilter.normalize("贴吧A") in SignForumFilter.parse("贴吧a"))
        assertFalse(SignForumFilter.normalize("贴吧B") in SignForumFilter.parse("贴吧a"))
    }
}
