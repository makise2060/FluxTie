package com.huanchengfly.tieba.post.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.Calendar

class AutoSignSchedulerTest {
    private fun date(year: Int, month: Int, day: Int): Calendar = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day, 0, 1)
    }

    @Test
    fun dateKeysDistinguishMonthsYearsAndLegacyDayOnlyValues() {
        val december = date(2026, 12, 23)
        assertEquals(20261223, AutoSignScheduler.todayDateKey(december))
        assertFalse(AutoSignScheduler.hasSignedToday(23, december))
        assertFalse(AutoSignScheduler.hasSignedToday(20261123, december))
        assertTrue(AutoSignScheduler.hasSignedToday(20261223, december))
        assertNotEquals(AutoSignScheduler.todayDateKey(date(2026, 12, 31)), AutoSignScheduler.todayDateKey(date(2027, 1, 1)))
    }

    @Test
    fun firstOpenStartsAtTheBeginningOfTheDayWithoutWaitingForATimeSlot() {
        val today = AutoSignScheduler.todayDateKey(date(2026, 12, 28))
        assertTrue(AutoSignScheduler.shouldStartOnOpen(true, "account-a", today, 20261227, running = false, completed = false))
    }

    @Test
    fun sameDayReopensDoNotRetryAnUnfinishedAutomaticRun() {
        assertFalse(AutoSignScheduler.shouldStartOnOpen(true, "account-a", 20261228, 20261228, running = false, completed = false))
        assertTrue(AutoSignScheduler.shouldStartOnOpen(true, "account-a", 20261229, 20261228, running = false, completed = false))
    }

    @Test
    fun runningCompletedDisabledAndLoggedOutSessionsDoNotStart() {
        assertFalse(AutoSignScheduler.shouldStartOnOpen(true, "account-a", 20261228, 0, running = true, completed = false))
        assertFalse(AutoSignScheduler.shouldStartOnOpen(true, "account-a", 20261228, 0, running = false, completed = true))
        assertFalse(AutoSignScheduler.shouldStartOnOpen(false, "account-a", 20261228, 0, running = false, completed = false))
        assertFalse(AutoSignScheduler.shouldStartOnOpen(true, null, 20261228, 0, running = false, completed = false))
        assertFalse(AutoSignScheduler.shouldStartOnOpen(true, "", 20261228, 0, running = false, completed = false))
    }

    @Test
    fun accountAttemptAndProgressKeysStayIndependent() {
        assertNotEquals(AutoSignScheduler.attemptKey("account-a"), AutoSignScheduler.attemptKey("account-b"))
        assertNotEquals(AutoSignDashboard.storageKey("account-a"), AutoSignDashboard.storageKey("account-b"))
        assertTrue(AutoSignScheduler.shouldStartOnOpen(true, "account-b", 20261228, 0, running = false, completed = false))
    }

    @Test
    fun classifySignError_separatesAlreadySignedPermanentSkipAndRetryable() {
        assertEquals(
            SingleAccountSigner.SignErrorKind.ALREADY_SIGNED,
            SingleAccountSigner.classifySignError(160002)
        )
        assertEquals(
            SingleAccountSigner.SignErrorKind.PERMANENT_SKIP,
            SingleAccountSigner.classifySignError(340006)
        )
        assertEquals(
            SingleAccountSigner.SignErrorKind.PERMANENT_SKIP,
            SingleAccountSigner.classifySignError(340008)
        )
        assertEquals(
            SingleAccountSigner.SignErrorKind.PERMANENT_SKIP,
            SingleAccountSigner.classifySignError(300003)
        )
        assertEquals(
            SingleAccountSigner.SignErrorKind.RETRYABLE_FAILURE,
            SingleAccountSigner.classifySignError(340011)
        )
        assertEquals(
            SingleAccountSigner.SignErrorKind.RETRYABLE_FAILURE,
            SingleAccountSigner.classifySignError(-1)
        )
    }

}
