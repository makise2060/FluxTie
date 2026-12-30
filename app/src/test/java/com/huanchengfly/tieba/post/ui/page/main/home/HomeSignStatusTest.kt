package com.huanchengfly.tieba.post.ui.page.main.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSignStatusTest {
    @Test
    fun narrowRemainingTrackWithFailuresDoesNotThrowCoerceInError() {
        // 复现 GH#74 Dedicatus546 崩溃：width=132px(44dp@3x), strokePx=6.6px, gapPx=4.5px
        // signed=46, failed=1, pending=5 => remaining ≈ 10.17px < strokePx * 2 (13.2px)
        val layout = computeRunningSignTrackLayout(
            width = 132f,
            signed = 46,
            pending = 5,
            failed = 1,
            compact = true,
            strokePx = 6.6f,
            gapPx = 4.5f,
        )
        val remaining = 132f - layout.trackStart
        assertTrue(remaining > 6.6f && remaining < 13.2f)
        assertEquals(remaining, layout.failWidth, 0.001f)
        assertEquals(0f, layout.pendingWidth, 0.001f)
    }

    @Test
    fun allCompletionRatiosStayWithinBoundsWithoutThrowing() {
        val total = 60
        for (compact in listOf(true, false)) {
            val width = if (compact) 132f else 900f
            val strokePx = if (compact) 6.6f else 9f
            val gapPx = if (compact) 4.5f else 7.5f
            for (signed in 0..total) {
                for (failed in 0..(total - signed)) {
                    val pending = total - signed - failed
                    val layout = computeRunningSignTrackLayout(
                        width = width,
                        signed = signed,
                        pending = pending,
                        failed = failed,
                        compact = compact,
                        strokePx = strokePx,
                        gapPx = gapPx,
                    )
                    assertTrue(layout.waveWidth in 0f..width)
                    assertTrue(layout.trackStart in 0f..width)
                    assertTrue(layout.failWidth >= 0f)
                    assertTrue(layout.pendingWidth >= 0f)
                    assertTrue(layout.trackStart + layout.pendingWidth + layout.failWidth <= width + 0.01f)
                }
            }
        }
    }

    @Test
    fun zeroOrNegativeWidthReturnsEmptyLayout() {
        val layout = computeRunningSignTrackLayout(
            width = 0f,
            signed = 10,
            pending = 2,
            failed = 1,
            compact = true,
            strokePx = 6.6f,
            gapPx = 4.5f,
        )
        assertEquals(RunningSignTrackLayout(0f, 0f, 0f, 0f), layout)
    }
}
