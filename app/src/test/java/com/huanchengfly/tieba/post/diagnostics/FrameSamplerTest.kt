package com.huanchengfly.tieba.post.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FrameSamplerTest {
    @Test
    fun thresholdUsesInjectedRefreshRate() {
        assertEquals(34L, FrameSampler({ 60f }, { 0L }, { 0L }).longFrameThresholdMs())
        assertEquals(17L, FrameSampler({ 120f }, { 0L }, { 0L }).longFrameThresholdMs())
        assertEquals(23L, FrameSampler({ 90f }, { 0L }, { 0L }).longFrameThresholdMs())
        assertEquals(34L, FrameSampler({ 0f }, { 0L }, { 0L }).longFrameThresholdMs())
        assertEquals(34L, FrameSampler({ Float.NaN }, { 0L }, { 0L }).longFrameThresholdMs())
        assertEquals(
            34L,
            FrameSampler({ Float.POSITIVE_INFINITY }, { 0L }, { 0L }).longFrameThresholdMs(),
        )
    }

    @Test
    fun emitsAtMostOneAggregatePerBucket() {
        var nano = 1_000_000_000L
        var elapsed = 0L
        val sampler = FrameSampler(
            refreshRateHz = { 60f },
            nanoClock = { nano },
            elapsedClock = { elapsed },
            bucketDurationMs = 1_000L,
        )
        assertNull(sampler.onFrame())
        elapsed = 500L
        nano += 16_000_000L
        assertNull(sampler.onFrame())
        elapsed = 999L
        nano += 16_000_000L
        assertNull(sampler.onFrame())
        elapsed = 1_000L
        nano += 16_000_000L

        val first = sampler.onFrame()
        assertNotNull(first)
        assertEquals(1_000L, first!!.emittedAtUptimeMs)
        assertEquals(3, first.frames)
        assertEquals(0, first.slowFrames)
        assertEquals(16L, first.maxFrameMs)

        elapsed = 1_500L
        nano += 50_000_000L
        assertNull(sampler.onFrame())
        elapsed = 2_000L
        nano += 20_000_000L

        val second = sampler.onFrame()
        assertNotNull(second)
        assertEquals(2_000L, second!!.emittedAtUptimeMs)
        assertEquals(2, second.frames)
        assertEquals(1, second.slowFrames)
        assertEquals(50L, second.maxFrameMs)
    }

    @Test
    fun slowFramesRequireStrictlyOverThreshold() {
        var nano = 0L
        var elapsed = 0L
        val sampler = FrameSampler(
            refreshRateHz = { 60f },
            nanoClock = { nano },
            elapsedClock = { elapsed },
        )
        assertNull(sampler.onFrame())
        elapsed = 10L
        nano = 34_000_000L
        assertNull(sampler.onFrame())
        elapsed = 20L
        nano += 35_000_000L
        assertNull(sampler.onFrame())
        elapsed = 30L

        val sample = sampler.flush()
        assertNotNull(sample)
        assertEquals(30L, sample!!.emittedAtUptimeMs)
        assertEquals(3, sample.frames)
        assertEquals(1, sample.slowFrames)
        assertEquals(35L, sample.maxFrameMs)
    }

    @Test
    fun flushReturnsAggregateAndResetsState() {
        var nano = 0L
        var elapsed = 0L
        val sampler = FrameSampler(
            refreshRateHz = { 60f },
            nanoClock = { nano },
            elapsedClock = { elapsed },
        )
        assertNull(sampler.onFrame())
        elapsed = 100L
        nano = 10_000_000L
        assertNull(sampler.onFrame())
        elapsed = 200L

        val flushed = sampler.flush()
        assertNotNull(flushed)
        assertEquals(200L, flushed!!.emittedAtUptimeMs)
        assertEquals(2, flushed.frames)
        assertEquals(0, flushed.slowFrames)
        assertEquals(10L, flushed.maxFrameMs)
        assertNull(sampler.flush())

        elapsed = 300L
        nano = 20_000_000L
        assertNull(sampler.onFrame())
        elapsed = 400L
        nano = 30_000_000L
        assertNull(sampler.onFrame())
        elapsed = 500L
        val next = sampler.flush()
        assertNotNull(next)
        assertEquals(500L, next!!.emittedAtUptimeMs)
        assertEquals(2, next.frames)
        assertEquals(10L, next.maxFrameMs)
    }

    @Test
    fun resetDiscardsPendingBucket() {
        var nano = 0L
        var elapsed = 0L
        val sampler = FrameSampler(
            refreshRateHz = { 60f },
            nanoClock = { nano },
            elapsedClock = { elapsed },
        )
        assertNull(sampler.onFrame())
        elapsed = 10L
        nano = 16_000_000L
        assertNull(sampler.onFrame())
        sampler.reset()
        assertNull(sampler.flush())

        elapsed = 20L
        nano = 32_000_000L
        assertNull(sampler.onFrame())
        elapsed = 30L
        val sample = sampler.flush()
        assertNotNull(sample)
        assertEquals(1, sample!!.frames)
        assertEquals(0L, sample.maxFrameMs)
    }
}
