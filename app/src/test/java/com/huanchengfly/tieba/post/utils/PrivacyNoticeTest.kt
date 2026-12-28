package com.huanchengfly.tieba.post.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyNoticeTest {
    @Test
    fun requiresTheCurrentNoticeWithoutResettingAnAcknowledgedVersionOnDowngrade() {
        assertFalse(PrivacyNotice.acknowledges(null))
        assertFalse(PrivacyNotice.acknowledges(0))
        assertTrue(PrivacyNotice.acknowledges(1))
        assertTrue(PrivacyNotice.acknowledges(2))
    }
}
