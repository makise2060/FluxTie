package com.huanchengfly.tieba.post.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignCountsTest {
    @Test
    fun includesAlreadySignedAndKeepsUnattemptedForumsSeparateFromFailures() {
        val counts = SignCounts.normalized(total = 44, signed = 31, failed = 2)
        assertEquals(SignCounts(31, 11, 2), counts)
        assertEquals(44, counts.signed + counts.pending + counts.failed)
    }

    @Test
    fun clampsMalformedServerCountsWithoutNegativeRemainders() {
        assertEquals(SignCounts(0, 0, 0), SignCounts.normalized(-1, 2, 3))
        assertEquals(SignCounts(4, 0, 0), SignCounts.normalized(4, 10, 2))
        assertEquals(SignCounts(1, 0, 3), SignCounts.normalized(4, 1, 10))
        assertEquals(SignCounts(0, 4, 0), SignCounts.normalized(4, -3, -2))
    }

    @Test
    fun anUnknownTotalDoesNotFinishAQueuedOrRunningJob() {
        assertTrue(AutoSignSnapshot(phase = AutoSignPhase.WAITING).isRunning)
        assertTrue(AutoSignSnapshot(phase = AutoSignPhase.RUNNING).isRunning)
        assertFalse(AutoSignSnapshot(phase = AutoSignPhase.RUNNING).completed)
    }

    @Test
    fun pendingFailuresAndTaskErrorsPreventASuccessfulDailyCompletion() {
        assertTrue(AutoSignSnapshot(signed = 44, phase = AutoSignPhase.FINISHED).completed)
        assertFalse(AutoSignSnapshot(pending = 1, phase = AutoSignPhase.FINISHED).completed)
        assertFalse(AutoSignSnapshot(failed = 1, phase = AutoSignPhase.FINISHED).completed)
        assertFalse(AutoSignSnapshot(phase = AutoSignPhase.FINISHED, message = "获取贴吧列表失败").completed)
        assertFalse(AutoSignSnapshot(phase = AutoSignPhase.INTERRUPTED).completed)
    }
}
