package com.huanchengfly.tieba.post.diagnostics

import kotlin.math.ceil

class FrameSampler(
    private val refreshRateHz: () -> Float,
    private val nanoClock: () -> Long,
    private val elapsedClock: () -> Long,
    private val bucketDurationMs: Long = 1_000L,
) {
    init {
        require(bucketDurationMs > 0L) { "bucketDurationMs must be positive" }
    }

    private var lastFrameNanos = -1L
    private var bucketStartMs = -1L
    private var frames = 0
    private var slowFrames = 0
    private var maxFrameMs = 0L

    fun longFrameThresholdMs(): Long {
        val hz = refreshRateHz().takeIf { it.isFinite() && it > 0f } ?: 60f
        return ceil(2_000.0 / hz).toLong().coerceAtLeast(1L)
    }

    fun onFrame(): FrameSample? {
        val frameNanos = nanoClock()
        val nowMs = elapsedClock()
        if (bucketStartMs < 0L) {
            bucketStartMs = nowMs
            lastFrameNanos = frameNanos
            frames = 1
            slowFrames = 0
            maxFrameMs = 0L
            return null
        }
        val previousNanos = lastFrameNanos
        lastFrameNanos = frameNanos
        val elapsedNanos = (frameNanos - previousNanos).coerceAtLeast(0L)
        if (nowMs - bucketStartMs >= bucketDurationMs) {
            val emitted = buildSample(nowMs)
            bucketStartMs = nowMs
            frames = 1
            slowFrames = 0
            maxFrameMs = 0L
            return emitted
        }
        frames += 1
        if (elapsedNanos > longFrameThresholdMs() * 1_000_000L) {
            slowFrames += 1
        }
        val durationMs = elapsedNanos / 1_000_000L
        if (durationMs > maxFrameMs) {
            maxFrameMs = durationMs
        }
        return null
    }

    fun flush(): FrameSample? {
        val emitted = buildSample(elapsedClock())
        reset()
        return emitted
    }

    fun reset() {
        lastFrameNanos = -1L
        bucketStartMs = -1L
        frames = 0
        slowFrames = 0
        maxFrameMs = 0L
    }

    private fun buildSample(nowMs: Long): FrameSample? {
        if (frames <= 0) return null
        return FrameSample(
            emittedAtUptimeMs = nowMs,
            frames = frames,
            slowFrames = slowFrames,
            maxFrameMs = maxFrameMs,
        )
    }
}
