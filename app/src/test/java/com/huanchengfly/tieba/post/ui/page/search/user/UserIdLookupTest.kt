package com.huanchengfly.tieba.post.ui.page.search.user

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UserIdLookupTest {
    @Test
    fun acceptsAnIdShareMarkerOrTiebaProfileLink() {
        assertEquals(1234L, findTiebaUserId(" 1234 "))
        assertEquals(1234L, findTiebaUserId("用户分享 #1234#"))
        assertEquals(1234L, findTiebaUserId("https://tieba.baidu.com/home/main?uid=1234&source=share"))
    }

    @Test
    fun rejectsAmbiguityOverflowAndNonTiebaLinks() {
        assertNull(findTiebaUserId("#1# 与 #2#"))
        assertNull(findTiebaUserId("9223372036854775808"))
        assertNull(findTiebaUserId("0"))
        assertNull(findTiebaUserId("https://example.test/home/main?uid=1234"))
        assertNull(findTiebaUserId("https://tieba.baidu.com/home/main?uid=1&uid=2"))
    }
}
