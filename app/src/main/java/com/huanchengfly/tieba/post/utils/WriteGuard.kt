package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.App
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

data class WriteGuardState(
    val day: String = "",
    val dailyCount: Int = 0,
    val lastContent: String = "",
    val lastContentAt: Long = 0L,
    val lastWriteAt: Long = 0L,
    val riskCooldownUntil: Long = 0L,
    val riskFailureCount: Int = 0,
)

data class WriteGuardConfig(
    val intervalSeconds: Int = 0,
    val dailyLimit: Int = 50,
    val duplicateWindowMs: Long = 10 * 60 * 1000L,
)

enum class WriteGuardBlockReason {
    DAILY_LIMIT,
    DUPLICATE,
    INTERVAL,
    RISK_COOLDOWN,
}

sealed interface WriteGuardDecision {
    data object Allowed : WriteGuardDecision

    data class Blocked(
        val reason: WriteGuardBlockReason,
        val remainingSeconds: Int = 0,
    ) : WriteGuardDecision
}

data class WriteGuardEvaluation(
    val decision: WriteGuardDecision,
    val state: WriteGuardState,
)

object WriteGuardPolicy {
    fun evaluate(
        state: WriteGuardState,
        content: String,
        now: Long,
        day: String,
        config: WriteGuardConfig = WriteGuardConfig(),
    ): WriteGuardEvaluation {
        val currentState = if (state.day == day) {
            state
        } else {
            state.copy(
                day = day,
                dailyCount = 0,
                lastContent = "",
                lastContentAt = 0L,
            )
        }
        val normalizedContent = normalizeContent(content)
        val normalizedLastContent = normalizeContent(currentState.lastContent)
        if (normalizedContent.isEmpty()) {
            return WriteGuardEvaluation(WriteGuardDecision.Allowed, currentState)
        }
        val riskRemaining = remainingSeconds(
            now = now,
            startedAt = now,
            durationMs = currentState.riskCooldownUntil - now,
            matches = currentState.riskCooldownUntil > now,
        )
        if (riskRemaining > 0) {
            return WriteGuardEvaluation(
                WriteGuardDecision.Blocked(WriteGuardBlockReason.RISK_COOLDOWN, riskRemaining),
                currentState,
            )
        }
        if (currentState.dailyCount >= config.dailyLimit) {
            return WriteGuardEvaluation(
                WriteGuardDecision.Blocked(WriteGuardBlockReason.DAILY_LIMIT),
                currentState,
            )
        }
        val duplicateRemaining = remainingSeconds(
            now = now,
            startedAt = currentState.lastContentAt,
            durationMs = config.duplicateWindowMs,
            matches = normalizedLastContent == normalizedContent,
        )
        if (duplicateRemaining > 0) {
            return WriteGuardEvaluation(
                WriteGuardDecision.Blocked(
                    WriteGuardBlockReason.DUPLICATE,
                    duplicateRemaining,
                ),
                currentState,
            )
        }
        val intervalRemaining = remainingSeconds(
            now = now,
            startedAt = currentState.lastWriteAt,
            durationMs = config.intervalSeconds.coerceAtLeast(0) * 1000L,
            matches = config.intervalSeconds > 0,
        )
        if (intervalRemaining > 0) {
            return WriteGuardEvaluation(
                WriteGuardDecision.Blocked(
                    WriteGuardBlockReason.INTERVAL,
                    intervalRemaining,
                ),
                currentState,
            )
        }
        return WriteGuardEvaluation(
            WriteGuardDecision.Allowed,
            currentState.copy(
                dailyCount = currentState.dailyCount + 1,
                lastContent = normalizedContent,
                lastContentAt = now,
                lastWriteAt = now,
            ),
        )
    }

    fun normalizeContent(content: String): String =
        content.trim().replace(Regex("\\s+"), " ")

    private fun remainingSeconds(
        now: Long,
        startedAt: Long,
        durationMs: Long,
        matches: Boolean,
    ): Int {
        if (!matches || startedAt <= 0L || durationMs <= 0L) return 0
        val remainingMs = durationMs - (now - startedAt)
        return if (remainingMs > 0L) ceil(remainingMs / 1000.0).toInt() else 0
    }
}

object WriteGuard {
    private val mutex = Mutex()
    private val riskKeywords = Regex("验证码|风控|拦截|频繁|禁言|敏感|审核|不适当|广告")

    suspend fun checkAndRecord(
        content: String,
        intervalSeconds: Int,
        now: Long = System.currentTimeMillis(),
        day: String = dayOf(now),
    ): WriteGuardDecision = mutex.withLock {
        val preferences = App.INSTANCE.appPreferences
        val evaluation = WriteGuardPolicy.evaluate(
            state = WriteGuardState(
                day = preferences.writeGuardDay.orEmpty(),
                dailyCount = preferences.writeGuardDailyCount,
                lastContent = preferences.writeGuardLastContent.orEmpty(),
                lastContentAt = preferences.writeGuardLastContentAt,
                lastWriteAt = preferences.writeGuardLastWriteAt,
                riskCooldownUntil = preferences.writeGuardRiskCooldownUntil,
                riskFailureCount = preferences.writeGuardRiskFailureCount,
            ),
            content = content,
            now = now,
            day = day,
            config = WriteGuardConfig(intervalSeconds = intervalSeconds),
        )
        if (evaluation.decision is WriteGuardDecision.Allowed) {
            val state = evaluation.state
            preferences.writeGuardDay = state.day
            preferences.writeGuardDailyCount = state.dailyCount
            preferences.writeGuardLastContent = state.lastContent
            preferences.writeGuardLastContentAt = state.lastContentAt
            preferences.writeGuardLastWriteAt = state.lastWriteAt
        }
        evaluation.decision
    }

    suspend fun recordRiskFailure(message: String, now: Long = System.currentTimeMillis()) =
        mutex.withLock {
            if (!riskKeywords.containsMatchIn(message)) return@withLock
            val preferences = App.INSTANCE.appPreferences
            val failureCount = preferences.writeGuardRiskFailureCount + 1
            val cooldownMinutes = when (failureCount.coerceAtMost(3)) {
                1 -> 5
                2 -> 15
                else -> 60
            }
            preferences.writeGuardRiskFailureCount = failureCount
            preferences.writeGuardRiskCooldownUntil = now + cooldownMinutes * 60 * 1000L
        }

    suspend fun recordSuccess() = mutex.withLock {
        val preferences = App.INSTANCE.appPreferences
        preferences.writeGuardRiskFailureCount = 0
        preferences.writeGuardRiskCooldownUntil = 0L
    }

    private fun dayOf(now: Long): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date(now))
}
