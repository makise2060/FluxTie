package com.huanchengfly.tieba.post.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryUtilTest {
    @Test
    fun threadIds_keepsValidIdsAndIgnoresMalformedData() {
        assertEquals(
            setOf(12L, 34L),
            HistoryUtil.threadIds(listOf("12", "bad", "34", "12", ""))
        )
    }
}
