package com.huanchengfly.tieba.post.utils

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WriteGuardTest {
    @Test
    fun replySendIntervalUsesTheStringStoredBySettings() {
        val key = stringPreferencesKey(REPLY_SEND_INTERVAL_KEY)

        assertEquals(0, emptyPreferences().replySendIntervalSeconds)
        assertEquals(0, preferencesOf(key to "0").replySendIntervalSeconds)
        assertEquals(8, preferencesOf(key to "8").replySendIntervalSeconds)
        assertEquals(15, preferencesOf(key to "15").replySendIntervalSeconds)
    }

    @Test
    fun firstWriteIsAllowedAndRecorded() {
        val evaluation = WriteGuardPolicy.evaluate(
            state = WriteGuardState(),
            content = "  第一条\n回复  ",
            now = 1_000L,
            day = "2026-12-28",
        )

        assertEquals(WriteGuardDecision.Allowed, evaluation.decision)
        assertEquals(1, evaluation.state.dailyCount)
        assertEquals("第一条 回复", evaluation.state.lastContent)
    }

    @Test
    fun intervalBlocksDifferentContentUntilTheWindowEnds() {
        val state = WriteGuardState(
            day = "2026-12-28",
            dailyCount = 1,
            lastContent = "上一条",
            lastContentAt = 1_000L,
            lastWriteAt = 1_000L,
        )

        val evaluation = WriteGuardPolicy.evaluate(
            state = state,
            content = "下一条",
            now = 5_000L,
            day = "2026-12-28",
            config = WriteGuardConfig(intervalSeconds = 8),
        )

        assertEquals(
            WriteGuardDecision.Blocked(WriteGuardBlockReason.INTERVAL, 4),
            evaluation.decision,
        )
        assertEquals(state, evaluation.state)
    }

    @Test
    fun duplicateContentBlocksForTenMinutes() {
        val evaluation = WriteGuardPolicy.evaluate(
            state = WriteGuardState(
                day = "2026-12-28",
                dailyCount = 1,
                lastContent = "重复 内容",
                lastContentAt = 1_000L,
                lastWriteAt = 1_000L,
            ),
            content = "重复  内容",
            now = 2_000L,
            day = "2026-12-28",
        )

        assertTrue(evaluation.decision is WriteGuardDecision.Blocked)
        assertEquals(WriteGuardBlockReason.DUPLICATE, (evaluation.decision as WriteGuardDecision.Blocked).reason)
    }

    @Test
    fun dailyLimitResetsOnTheNextDay() {
        val evaluation = WriteGuardPolicy.evaluate(
            state = WriteGuardState(day = "2026-12-27", dailyCount = 50),
            content = "新的一天",
            now = 2_000L,
            day = "2026-12-28",
        )

        assertEquals(WriteGuardDecision.Allowed, evaluation.decision)
        assertEquals(1, evaluation.state.dailyCount)
        assertEquals("2026-12-28", evaluation.state.day)
    }

    @Test
    fun riskCooldownBlocksWritesWithRemainingSeconds() {
        val evaluation = WriteGuardPolicy.evaluate(
            state = WriteGuardState(
                day = "2026-12-28",
                riskCooldownUntil = 11_000L,
            ),
            content = "新的内容",
            now = 1_000L,
            day = "2026-12-28",
        )

        assertEquals(
            WriteGuardDecision.Blocked(WriteGuardBlockReason.RISK_COOLDOWN, 10),
            evaluation.decision,
        )
    }
}
