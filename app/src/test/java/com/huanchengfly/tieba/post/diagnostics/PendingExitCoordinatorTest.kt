package com.huanchengfly.tieba.post.diagnostics

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PendingExitCoordinatorTest {
    @Test
    fun supportedDetectionWritesPendingExitWhenPreviouslyEnabled() {
        val store = FakeExitMarkerStore().apply { lastSystemCheck = 500L }
        val detector = FakeSystemExitDetector().apply {
            detected = DetectedExit(AbnormalExitReason.ANR, 2_000L, true)
        }
        val coordinator = PendingExitCoordinator(store, detector, nowMs = { 3_000L })
        assertTrue(coordinator.systemDetectionSupported)

        val marker = coordinator.detectOnStartup(diagnosticsEnabledInPreviousSession = true)
        assertNotNull(marker)
        assertEquals(AbnormalExitReason.ANR, marker!!.reason)
        assertEquals(2_000L, marker.timestampMs)
        assertTrue(marker.systemDetected)
        assertFalse(marker.hasSnapshot)
        assertEquals(marker, store.pending)
        assertEquals(1, detector.calls)
        assertEquals(500L, detector.lastAfterTimestampMs)
        assertEquals(3_000L, store.lastSystemCheck)
    }

    @Test
    fun disabledPreviousSessionDoesNotWriteMarker() {
        val store = FakeExitMarkerStore().apply { lastSystemCheck = 100L }
        val detector = FakeSystemExitDetector().apply {
            detected = DetectedExit(AbnormalExitReason.ANR, 2_000L, true)
        }
        val coordinator = PendingExitCoordinator(store, detector, nowMs = { 3_000L })

        val marker = coordinator.detectOnStartup(diagnosticsEnabledInPreviousSession = false)
        assertNull(marker)
        assertNull(store.pending)
        assertEquals(3_000L, store.lastSystemCheck)
    }

    @Test
    fun checkpointUsesLaterOfNowAndDetectionTimestamp() {
        val store = FakeExitMarkerStore()
        val detector = FakeSystemExitDetector().apply {
            detected = DetectedExit(AbnormalExitReason.LOW_MEMORY, 4_000L, true)
        }
        val coordinator = PendingExitCoordinator(store, detector, nowMs = { 3_000L })

        coordinator.detectOnStartup(diagnosticsEnabledInPreviousSession = true)
        assertEquals(4_000L, store.lastSystemCheck)
    }

    @Test
    fun unsupportedDetectorKeepsExistingMarkerWithoutQueryingSystem() {
        val existing = PendingExitMarker(AbnormalExitReason.CRASH, 100L, false, true)
        val store = FakeExitMarkerStore().apply { pending = existing }
        val detector = FakeSystemExitDetector(isSupported = false)
        val coordinator = PendingExitCoordinator(store, detector, nowMs = { 3_000L })
        assertFalse(coordinator.systemDetectionSupported)

        val marker = coordinator.detectOnStartup(diagnosticsEnabledInPreviousSession = true)
        assertEquals(existing, marker)
        assertEquals(existing, store.pending)
        assertEquals(0, detector.calls)
        assertEquals(0L, store.lastSystemCheck)
    }

    @Test
    fun noSystemDetectionAdvancesCheckpointAndKeepsExisting() {
        val existing = PendingExitMarker(AbnormalExitReason.SIGNALED, 100L, true, false)
        val store = FakeExitMarkerStore().apply {
            pending = existing
            lastSystemCheck = 100L
        }
        val detector = FakeSystemExitDetector()
        val coordinator = PendingExitCoordinator(store, detector, nowMs = { 5_000L })

        val marker = coordinator.detectOnStartup(diagnosticsEnabledInPreviousSession = false)
        assertEquals(existing, marker)
        assertEquals(5_000L, store.lastSystemCheck)
        assertEquals(1, detector.calls)
        assertEquals(100L, detector.lastAfterTimestampMs)
    }

    @Test
    fun detectedSystemExitDoesNotOverwriteExistingManualMarker() {
        val existing = PendingExitMarker(AbnormalExitReason.CRASH, 100L, false, true)
        val store = FakeExitMarkerStore().apply { pending = existing }
        val detector = FakeSystemExitDetector().apply {
            detected = DetectedExit(AbnormalExitReason.ANR, 2_000L, true)
        }
        val coordinator = PendingExitCoordinator(store, detector, nowMs = { 3_000L })

        val marker = coordinator.detectOnStartup(diagnosticsEnabledInPreviousSession = true)
        assertEquals(existing, marker)
        assertEquals(existing, store.pending)
        assertEquals(3_000L, store.lastSystemCheck)
    }

    @Test
    fun detectorFailureIsContainedAndKeepsExistingMarker() {
        val existing = PendingExitMarker(AbnormalExitReason.NATIVE_CRASH, 100L, true, false)
        val store = FakeExitMarkerStore().apply { pending = existing }
        val detector = FakeSystemExitDetector().apply {
            failure = IllegalStateException("detector failed")
        }
        val coordinator = PendingExitCoordinator(store, detector, nowMs = { 3_000L })

        val marker = coordinator.detectOnStartup(diagnosticsEnabledInPreviousSession = true)
        assertEquals(existing, marker)
        assertEquals(1, detector.calls)
        assertEquals(0L, store.lastSystemCheck)
    }

    @Test
    fun recordCrashStoresMarkerAndSanitizedSnapshotLines() {
        val store = FakeExitMarkerStore()
        val detector = FakeSystemExitDetector()
        val coordinator = PendingExitCoordinator(store, detector, nowMs = { 777L })
        val lines = listOf("line-a", "line-b")

        val marker = coordinator.recordCrash(lines)
        assertEquals(AbnormalExitReason.CRASH, marker.reason)
        assertEquals(777L, marker.timestampMs)
        assertFalse(marker.systemDetected)
        assertTrue(marker.hasSnapshot)
        assertEquals(marker, store.pending)
        assertEquals(lines, store.readPendingSnapshotLines())
    }

    @Test
    fun clearAfterExportClearsPendingMarkerAndSnapshot() {
        val store = FakeExitMarkerStore().apply {
            pending = PendingExitMarker(AbnormalExitReason.CRASH, 100L, false, true)
        }
        val coordinator = PendingExitCoordinator(
            store,
            FakeSystemExitDetector(),
            nowMs = { 3_000L },
        )

        coordinator.clearAfterExport()
        assertNull(store.pending)
        assertTrue(store.readPendingSnapshotLines().isEmpty())
        assertEquals(1, store.clearCalls)
    }

    @Test
    fun markSessionActiveOnlyAdvancesCheckpointWhenSupported() {
        val store = FakeExitMarkerStore().apply { lastSystemCheck = 100L }
        val detector = FakeSystemExitDetector()
        var now = 900L
        val coordinator = PendingExitCoordinator(store, detector, nowMs = { now })

        coordinator.markSessionActive()
        assertEquals(900L, store.lastSystemCheck)

        detector.isSupported = false
        now = 1_200L
        coordinator.markSessionActive()
        assertEquals(900L, store.lastSystemCheck)
    }

    @Test
    fun uncaughtExceptionRecordsSanitizedCrashSnapshotAndDelegates() {
        val recorder = DiagnosticsRecorder(
            clock = { 100L },
            initialSettings = DiagnosticsSettings(enabled = true, level = DiagnosticsLevel.DETAILED),
        )
        recorder.recordLifecycle(LifecycleAction.ACTIVITY_RESUMED)
        val store = FakeExitMarkerStore()
        val coordinator = PendingExitCoordinator(
            store,
            FakeSystemExitDetector(),
            nowMs = { 250L },
        )
        val previous = RecordingHandler()
        val handler = DiagnosticsUncaughtExceptionHandler(recorder, coordinator, previous)
        val thread = Thread("crash-test")
        val error = IllegalStateException("token=SECRET-MESSAGE")

        handler.uncaughtException(thread, error)
        assertSame(thread, previous.thread)
        assertSame(error, previous.error)
        val marker = store.pending
        assertNotNull(marker)
        assertEquals(AbnormalExitReason.CRASH, marker!!.reason)
        assertEquals(250L, marker.timestampMs)
        assertFalse(marker.systemDetected)
        assertTrue(marker.hasSnapshot)
        val lines = store.readPendingSnapshotLines()
        assertEquals(2, lines.size)
        assertTrue(lines.all { !it.contains("SECRET") })
        val crash = Json.parseToJsonElement(lines.last()) as JsonObject
        assertEquals(setOf("tMs", "session", "type", "error"), crash.keys)
        assertEquals("crash", (crash["type"] as JsonPrimitive).content)
        assertEquals("previous", (crash["session"] as JsonPrimitive).content)
        assertEquals("IllegalStateException", (crash["error"] as JsonPrimitive).content)
    }

    @Test
    fun uncaughtExceptionStillDelegatesWhenDiagnosticsWriteFails() {
        val recorder = DiagnosticsRecorder(
            clock = { 100L },
            initialSettings = DiagnosticsSettings(enabled = true),
        )
        val store = FakeExitMarkerStore().apply { failWrite = true }
        val coordinator = PendingExitCoordinator(
            store,
            FakeSystemExitDetector(),
            nowMs = { 250L },
        )
        val previous = RecordingHandler()
        val handler = DiagnosticsUncaughtExceptionHandler(recorder, coordinator, previous)
        val error = IllegalStateException("boom")

        handler.uncaughtException(Thread.currentThread(), error)
        assertSame(error, previous.error)
        assertNull(store.pending)
    }

    @Test
    fun uncaughtExceptionDelegatesWithoutCollectingWhenDisabled() {
        val recorder = DiagnosticsRecorder(clock = { 100L })
        val store = FakeExitMarkerStore()
        val coordinator = PendingExitCoordinator(
            store,
            FakeSystemExitDetector(),
            nowMs = { 250L },
        )
        val previous = RecordingHandler()
        val handler = DiagnosticsUncaughtExceptionHandler(recorder, coordinator, previous)
        val error = IllegalStateException("boom")

        handler.uncaughtException(Thread.currentThread(), error)
        assertSame(error, previous.error)
        assertNull(store.pending)
        assertTrue(store.readPendingSnapshotLines().isEmpty())
    }

    @Test
    fun uncaughtExceptionRethrowsOriginalWhenNoPreviousHandler() {
        val recorder = DiagnosticsRecorder(clock = { 100L })
        val store = FakeExitMarkerStore()
        val coordinator = PendingExitCoordinator(
            store,
            FakeSystemExitDetector(),
            nowMs = { 250L },
        )
        val handler = DiagnosticsUncaughtExceptionHandler(recorder, coordinator, null)
        val error = IllegalStateException("boom")
        var thrown: Throwable? = null

        try {
            handler.uncaughtException(Thread.currentThread(), error)
        } catch (t: Throwable) {
            thrown = t
        }
        assertSame(error, thrown)
    }
}

private class FakeExitMarkerStore : ExitMarkerStore {
    var pending: PendingExitMarker? = null
    private var lines: List<String> = emptyList()
    var lastSystemCheck: Long = 0L
    var clearCalls: Int = 0
    var failWrite: Boolean = false

    override fun readPendingExit(): PendingExitMarker? = pending

    override fun readPendingSnapshotLines(): List<String> = lines

    override fun writePendingExit(marker: PendingExitMarker, snapshotLines: List<String>) {
        if (failWrite) error("write failed")
        pending = marker
        lines = snapshotLines
    }

    override fun clearPendingExit() {
        clearCalls += 1
        pending = null
        lines = emptyList()
    }

    override fun readLastSystemCheckTimestampMs(): Long = lastSystemCheck

    override fun writeLastSystemCheckTimestampMs(timestampMs: Long) {
        lastSystemCheck = timestampMs
    }
}

private class FakeSystemExitDetector(
    override var isSupported: Boolean = true,
) : SystemExitDetector {
    var detected: DetectedExit? = null
    var failure: Throwable? = null
    var calls: Int = 0
    var lastAfterTimestampMs: Long? = null

    override fun latestAbnormalExit(afterTimestampMs: Long): DetectedExit? {
        calls += 1
        lastAfterTimestampMs = afterTimestampMs
        failure?.let { throw it }
        return detected
    }
}

private class RecordingHandler : Thread.UncaughtExceptionHandler {
    var thread: Thread? = null
    var error: Throwable? = null

    override fun uncaughtException(t: Thread, e: Throwable) {
        thread = t
        error = e
    }
}
