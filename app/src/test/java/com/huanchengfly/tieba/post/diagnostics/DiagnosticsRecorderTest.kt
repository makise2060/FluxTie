package com.huanchengfly.tieba.post.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsRecorderTest {
    @Test
    fun settingsDefaultToDisabledAndUnknownLevelFallsBack() {
        val defaults = DiagnosticsSettings()
        assertFalse(defaults.enabled)
        assertEquals(DiagnosticsLevel.STANDARD, defaults.level)
        assertEquals(4_000, DiagnosticsLevel.STANDARD.capacity)
        assertEquals(20_000, DiagnosticsLevel.DETAILED.capacity)

        val decodedDefault = decodeDiagnosticsSettings(enabled = null, levelValue = null)
        assertFalse(decodedDefault.enabled)
        assertEquals(DiagnosticsLevel.STANDARD, decodedDefault.level)
        assertEquals(DiagnosticsLevel.STANDARD, decodeDiagnosticsSettings(null, "bogus").level)
        assertEquals(
            DiagnosticsSettings(enabled = true, level = DiagnosticsLevel.DETAILED),
            decodeDiagnosticsSettings(enabled = true, levelValue = "detailed"),
        )
    }

    @Test
    fun disabledRecorderCollectsNothing() {
        val recorder = DiagnosticsRecorder(clock = { 10L })
        assertFalse(recorder.isEnabled)
        assertFalse(recorder.recordLifecycle(LifecycleAction.APP_STARTED))
        assertFalse(recorder.recordFrameSummary(FrameSample(10L, 60, 1, 42L)))
        assertNull(recorder.recordCrashAndSnapshot(IllegalStateException("token=SECRET")))
        assertTrue(recorder.snapshot().events.isEmpty())
        assertEquals(0, recorder.stats().size)
        assertEquals(0L, recorder.stats().dropped)
    }

    @Test
    fun enabledRecorderRecordsSettingsAndLifecycleInOrder() {
        var now = 100L
        val recorder = DiagnosticsRecorder(
            clock = { now },
            initialSettings = DiagnosticsSettings(enabled = false),
        )
        recorder.updateSettings(DiagnosticsSettings(enabled = true, level = DiagnosticsLevel.STANDARD))
        now = 101L
        assertTrue(recorder.recordLifecycle(LifecycleAction.APP_STARTED))
        now = 102L
        assertTrue(recorder.recordLifecycle(LifecycleAction.ACTIVITY_RESUMED))
        now = 103L
        recorder.updateSettings(DiagnosticsSettings(enabled = true, level = DiagnosticsLevel.DETAILED))
        now = 104L
        recorder.updateSettings(DiagnosticsSettings(enabled = false, level = DiagnosticsLevel.DETAILED))
        assertFalse(recorder.recordLifecycle(LifecycleAction.ACTIVITY_PAUSED))

        val events = recorder.snapshot().events
        assertEquals(5, events.size)
        val enabled = events[0] as DiagnosticEvent.SettingsChanged
        assertEquals(100L, enabled.uptimeMs)
        assertEquals(SettingsAction.ENABLED, enabled.action)
        assertEquals(DiagnosticsLevel.STANDARD, enabled.level)
        assertEquals(LifecycleAction.APP_STARTED, (events[1] as DiagnosticEvent.Lifecycle).action)
        assertEquals(
            LifecycleAction.ACTIVITY_RESUMED,
            (events[2] as DiagnosticEvent.Lifecycle).action,
        )
        val levelChanged = events[3] as DiagnosticEvent.SettingsChanged
        assertEquals(SettingsAction.LEVEL_CHANGED, levelChanged.action)
        assertEquals(DiagnosticsLevel.DETAILED, levelChanged.level)
        assertEquals(103L, levelChanged.uptimeMs)
        val disabled = events[4] as DiagnosticEvent.SettingsChanged
        assertEquals(SettingsAction.DISABLED, disabled.action)
        assertEquals(104L, disabled.uptimeMs)

        val stats = recorder.stats()
        assertEquals(5, stats.size)
        assertEquals(20_000, stats.capacity)
        assertFalse(stats.enabled)
        assertEquals(DiagnosticsLevel.DETAILED, stats.level)
    }

    @Test
    fun ringBufferKeepsNewestEntriesInOrderAndCountsDropped() {
        val buffer = DiagnosticsRingBuffer<Int>(3)
        (1..5).forEach(buffer::add)
        assertEquals(listOf(3, 4, 5), buffer.snapshot())
        assertEquals(3, buffer.size)
        assertEquals(3, buffer.capacity)
        assertEquals(2L, buffer.dropped)

        buffer.add(6)
        assertEquals(listOf(4, 5, 6), buffer.snapshot())
        assertEquals(3L, buffer.dropped)
    }

    @Test
    fun ringBufferResizeKeepsNewestEntriesAndTracksDropped() {
        val buffer = DiagnosticsRingBuffer<Int>(3)
        (1..5).forEach(buffer::add)
        buffer.resize(5)
        assertEquals(listOf(3, 4, 5), buffer.snapshot())
        assertEquals(5, buffer.capacity)
        assertEquals(2L, buffer.dropped)

        buffer.add(6)
        buffer.add(7)
        assertEquals(listOf(3, 4, 5, 6, 7), buffer.snapshot())
        buffer.resize(2)
        assertEquals(listOf(6, 7), buffer.snapshot())
        assertEquals(2, buffer.capacity)
        assertEquals(5L, buffer.dropped)

        buffer.add(8)
        assertEquals(listOf(7, 8), buffer.snapshot())
        assertEquals(6L, buffer.dropped)
        buffer.clear()
        assertTrue(buffer.snapshot().isEmpty())
        assertEquals(0L, buffer.dropped)
    }

    @Test
    fun standardCapacityDropsOldestEvent() {
        var now = 0L
        val recorder = DiagnosticsRecorder(
            clock = { now },
            initialSettings = DiagnosticsSettings(enabled = true),
        )
        repeat(DiagnosticsLevel.STANDARD.capacity + 1) {
            recorder.recordLifecycle(LifecycleAction.ACTIVITY_RESUMED)
            now += 1L
        }
        val stats = recorder.stats()
        assertEquals(4_000, stats.size)
        assertEquals(4_000, stats.capacity)
        assertEquals(1L, stats.dropped)
        val events = recorder.snapshot().events
        assertEquals(4_000, events.size)
        assertEquals(1L, events.first().uptimeMs)
        assertEquals(4_000L, events.last().uptimeMs)
    }

    @Test
    fun detailedCapacityDropsOldestEventOnlyAtTwentyThousand() {
        var now = 0L
        val recorder = DiagnosticsRecorder(
            clock = { now },
            initialSettings = DiagnosticsSettings(enabled = true, level = DiagnosticsLevel.DETAILED),
        )
        repeat(19_999) {
            recorder.recordLifecycle(LifecycleAction.ACTIVITY_RESUMED)
            now += 1L
        }
        assertEquals(19_999, recorder.stats().size)
        assertEquals(0L, recorder.stats().dropped)

        recorder.recordLifecycle(LifecycleAction.ACTIVITY_RESUMED)
        now += 1L
        assertEquals(20_000, recorder.stats().size)
        assertEquals(0L, recorder.stats().dropped)

        recorder.recordLifecycle(LifecycleAction.ACTIVITY_RESUMED)
        val stats = recorder.stats()
        assertEquals(20_000, stats.size)
        assertEquals(20_000, stats.capacity)
        assertEquals(1L, stats.dropped)
        val events = recorder.snapshot().events
        assertEquals(1L, events.first().uptimeMs)
        assertEquals(20_000L, events.last().uptimeMs)
    }

    @Test
    fun frameSummariesOnlyRecordInEnabledDetailedMode() {
        val recorder = DiagnosticsRecorder(
            clock = { 0L },
            initialSettings = DiagnosticsSettings(enabled = false, level = DiagnosticsLevel.DETAILED),
        )
        assertFalse(recorder.recordFrameSummary(FrameSample(1L, 60, 0, 16L)))
        recorder.updateSettings(DiagnosticsSettings(enabled = true, level = DiagnosticsLevel.STANDARD))
        assertFalse(recorder.recordFrameSummary(FrameSample(2L, 60, 0, 16L)))
        recorder.updateSettings(DiagnosticsSettings(enabled = true, level = DiagnosticsLevel.DETAILED))
        assertTrue(recorder.recordFrameSummary(FrameSample(20L, 60, 2, 55L)))
        assertFalse(recorder.recordFrameSummary(FrameSample(21L, 0, 2, 55L)))

        val frames = recorder.snapshot().events.filterIsInstance<DiagnosticEvent.FrameSummary>()
        assertEquals(1, frames.size)
        assertEquals(20L, frames.single().uptimeMs)
        assertEquals(60, frames.single().frames)
        assertEquals(2, frames.single().slowFrames)
        assertEquals(55L, frames.single().maxFrameMs)
    }

    @Test
    fun clearResetsEventsAndDroppedCount() {
        var now = 5L
        val recorder = DiagnosticsRecorder(
            clock = { now },
            initialSettings = DiagnosticsSettings(enabled = true),
        )
        repeat(4_005) { recorder.recordLifecycle(LifecycleAction.ACTIVITY_RESUMED) }
        assertEquals(5L, recorder.stats().dropped)
        recorder.clear()
        assertEquals(0, recorder.stats().size)
        assertEquals(0L, recorder.stats().dropped)
        assertTrue(recorder.snapshot().events.isEmpty())
        assertEquals(0L, recorder.snapshot().originUptimeMs)

        now = 9L
        recorder.recordLifecycle(LifecycleAction.APP_STARTED)
        assertEquals(9L, recorder.snapshot().originUptimeMs)
    }

    @Test
    fun exportabilityReflectsRecordedEventsOrPendingMarker() {
        assertFalse(DiagnosticsUiState().canExport)
        assertTrue(
            DiagnosticsUiState(
                stats = DiagnosticsStats(
                    size = 1,
                    capacity = 4_000,
                    dropped = 0L,
                    enabled = true,
                    level = DiagnosticsLevel.STANDARD,
                )
            ).canExport
        )
        assertTrue(
            DiagnosticsUiState(
                pendingExit = PendingExitMarker(AbnormalExitReason.ANR, 1L, true, false)
            ).canExport
        )
    }
}
