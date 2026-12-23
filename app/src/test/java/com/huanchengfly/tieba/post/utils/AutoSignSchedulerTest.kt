package com.huanchengfly.tieba.post.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class AutoSignSchedulerTest {

    private fun cal(year: Int, month: Int, day: Int, hour: Int, minute: Int, second: Int = 30): Calendar =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, second)
            set(Calendar.MILLISECOND, 500)
        }

    @Test
    fun todayDateKey_and_crossMonthNoCollision() {
        val nov23 = cal(2026, 11, 23, 10, 0)
        val dec23 = cal(2026, 12, 23, 10, 0)
        assertEquals(20261123, AutoSignScheduler.todayDateKey(nov23))
        assertEquals(20261223, AutoSignScheduler.todayDateKey(dec23))
        // 上个月 23 号已签，不会误判本月 23 号已签
        assertFalse(AutoSignScheduler.hasSignedToday(20261123, dec23))
        // 旧版仅存 DAY_OF_MONTH=23 也不会误判已签
        assertFalse(AutoSignScheduler.hasSignedToday(23, dec23))
        // 当日正确命中
        assertTrue(AutoSignScheduler.hasSignedToday(20261223, dec23))
    }

    @Test
    fun parseHourMinute_handlesValidAndMalformedInputs() {
        assertEquals(9 to 0, AutoSignScheduler.parseHourMinute("09:00"))
        assertEquals(23 to 59, AutoSignScheduler.parseHourMinute("23:59"))
        assertEquals(0 to 5, AutoSignScheduler.parseHourMinute("0:05"))
        assertEquals(9 to 0, AutoSignScheduler.parseHourMinute(null))
        assertEquals(9 to 0, AutoSignScheduler.parseHourMinute(""))
        assertEquals(9 to 0, AutoSignScheduler.parseHourMinute("25:99"))
        assertEquals("08:05", AutoSignScheduler.formatHourMinute(8, 5))
    }

    @Test
    fun computeDecision_disabledCancels() {
        val now = cal(2026, 12, 23, 8, 0)
        val decision = AutoSignScheduler.computeDecision(
            autoSignEnabled = false,
            timeStr = "09:00",
            now = now,
            lastSignedDay = -1,
        )
        assertTrue(decision.shouldCancel)
        assertFalse(decision.shouldCompensateNow)
    }

    @Test
    fun computeDecision_beforeTargetTime_schedulesTodayWithZeroSeconds() {
        val now = cal(2026, 12, 23, 8, 30, second = 45)
        val decision = AutoSignScheduler.computeDecision(
            autoSignEnabled = true,
            timeStr = "09:00",
            now = now,
            lastSignedDay = -1,
        )
        assertFalse(decision.shouldCancel)
        assertFalse(decision.shouldCompensateNow)
        val target = Calendar.getInstance().apply { timeInMillis = decision.nextTriggerAtMillis }
        assertEquals(2026, target[Calendar.YEAR])
        assertEquals(Calendar.DECEMBER, target[Calendar.MONTH])
        assertEquals(23, target[Calendar.DAY_OF_MONTH])
        assertEquals(9, target[Calendar.HOUR_OF_DAY])
        assertEquals(0, target[Calendar.MINUTE])
        assertEquals(0, target[Calendar.SECOND])
        assertEquals(0, target[Calendar.MILLISECOND])
    }

    @Test
    fun computeDecision_afterTargetTimeAndUnsigned_compensatesNowAndSchedulesTomorrow() {
        val now = cal(2026, 12, 23, 10, 15)
        val decision = AutoSignScheduler.computeDecision(
            autoSignEnabled = true,
            timeStr = "09:00",
            now = now,
            lastSignedDay = 20261222,
        )
        assertFalse(decision.shouldCancel)
        assertTrue(decision.shouldCompensateNow)
        val target = Calendar.getInstance().apply { timeInMillis = decision.nextTriggerAtMillis }
        assertEquals(24, target[Calendar.DAY_OF_MONTH])
        assertEquals(9, target[Calendar.HOUR_OF_DAY])
        assertEquals(0, target[Calendar.MINUTE])
    }

    @Test
    fun computeDecision_afterTargetTimeAndAlreadySignedToday_skipsCompensateAndSchedulesTomorrow() {
        val now = cal(2026, 12, 23, 10, 15)
        val decision = AutoSignScheduler.computeDecision(
            autoSignEnabled = true,
            timeStr = "09:00",
            now = now,
            lastSignedDay = 20261223,
        )
        assertFalse(decision.shouldCancel)
        assertFalse(decision.shouldCompensateNow)
        val target = Calendar.getInstance().apply { timeInMillis = decision.nextTriggerAtMillis }
        assertEquals(24, target[Calendar.DAY_OF_MONTH])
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
