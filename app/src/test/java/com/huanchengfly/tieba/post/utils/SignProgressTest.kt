package com.huanchengfly.tieba.post.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignProgressTest {
    @Test
    fun clampsCountsAndPreservesUnknownTotal() {
        assertEquals(0, SignProgress.normalized(5, -1).total)
        assertEquals(0, SignProgress.normalized(5, -1).completed)
        assertEquals(0, SignProgress.normalized(-1, 3).completed)
        assertEquals(3, SignProgress.normalized(5, 3).completed)
    }

    @Test
    fun throttlesIntermediateUpdatesAndLeavesCompletionToFinalNotification() {
        val updates = SignProgressUpdates()
        assertTrue(updates.shouldPublish(0L, SignProgress.normalized(0, 0)))
        assertFalse(updates.shouldPublish(499L, SignProgress.normalized(1, 3)))
        assertTrue(updates.shouldPublish(500L, SignProgress.normalized(1, 3)))
        assertFalse(updates.shouldPublish(1_000L, SignProgress.normalized(3, 3)))
        assertTrue(updates.shouldPublish(1_000L, SignProgress.normalized(2, 3)))
    }
}
