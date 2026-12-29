package com.huanchengfly.tieba.post.ui.page.main.notifications

import com.huanchengfly.tieba.post.ui.page.thread.ThreadChromeScroll
import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationsTabTest {
    @Test
    fun legacyNumericDeepLinksKeepPrivateMessagesOnChat() {
        assertEquals("reply", notificationTabId("0"))
        assertEquals("at", notificationTabId("1"))
        assertEquals("chat", notificationTabId("2"))
        assertEquals("likes", notificationTabId("likes"))
        assertEquals("reply", notificationTabId("chat", hideChatEntry = true))
        assertEquals("reply", notificationTabId("2", hideChatEntry = true))
    }

    @Test
    fun threadChromeHidesAfterUpwardTravelThreshold() {
        val chrome = ThreadChromeScroll(hideAfter = 20f, showAfter = 12f)

        chrome.onDrag(-10f, atStart = false)
        assertFalse(chrome.hidden)
        chrome.onDrag(-10f, atStart = false)

        assertTrue(chrome.hidden)
    }

    @Test
    fun threadChromeShowsAfterDownwardTravelThreshold() {
        val chrome = ThreadChromeScroll(hideAfter = 20f, showAfter = 12f)
        chrome.onDrag(-20f, atStart = false)

        chrome.onDrag(11f, atStart = false)
        assertTrue(chrome.hidden)
        chrome.onDrag(1f, atStart = false)

        assertFalse(chrome.hidden)
    }

    @Test
    fun threadChromeAlwaysShowsAtListStart() {
        val chrome = ThreadChromeScroll(hideAfter = 20f, showAfter = 12f)
        chrome.onDrag(-20f, atStart = false)
        chrome.onDrag(1f, atStart = true)

        assertFalse(chrome.hidden)
    }

    @Test
    fun threadChromeCanHideAtListStartAfterUpwardTravel() {
        val chrome = ThreadChromeScroll(hideAfter = 20f, showAfter = 12f)

        chrome.onDrag(-10f, atStart = true)
        assertFalse(chrome.hidden)
        chrome.onDrag(-10f, atStart = true)

        assertTrue(chrome.hidden)
    }
}
