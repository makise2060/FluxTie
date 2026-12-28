package com.huanchengfly.tieba.post.diagnostics

data class PendingExitMarker(
    val reason: AbnormalExitReason,
    val timestampMs: Long,
    val systemDetected: Boolean,
    val hasSnapshot: Boolean,
)

data class DetectedExit(
    val reason: AbnormalExitReason,
    val timestampMs: Long,
    val systemDetected: Boolean,
)

interface SystemExitDetector {
    val isSupported: Boolean
    fun latestAbnormalExit(afterTimestampMs: Long): DetectedExit?
}

interface ExitMarkerStore {
    fun readPendingExit(): PendingExitMarker?
    fun readPendingSnapshotLines(): List<String>
    fun writePendingExit(marker: PendingExitMarker, snapshotLines: List<String>)
    fun clearPendingExit()
    fun readLastSystemCheckTimestampMs(): Long
    fun writeLastSystemCheckTimestampMs(timestampMs: Long)
}

class PendingExitCoordinator(
    private val store: ExitMarkerStore,
    private val detector: SystemExitDetector,
    private val nowMs: () -> Long,
) {
    val systemDetectionSupported: Boolean
        get() = detector.isSupported

    fun detectOnStartup(diagnosticsEnabledInPreviousSession: Boolean): PendingExitMarker? {
        val existing = store.readPendingExit()
        if (!detector.isSupported) return existing

        val lastChecked = store.readLastSystemCheckTimestampMs()
        val detection = runCatching { detector.latestAbnormalExit(lastChecked) }
        if (detection.isFailure) return existing

        val now = nowMs()
        val detected = detection.getOrNull()
        if (detected != null) {
            if (existing == null && diagnosticsEnabledInPreviousSession) {
                store.writePendingExit(
                    PendingExitMarker(
                        reason = detected.reason,
                        timestampMs = detected.timestampMs,
                        systemDetected = true,
                        hasSnapshot = false,
                    ),
                    emptyList(),
                )
            }
            store.writeLastSystemCheckTimestampMs(maxOf(now, detected.timestampMs))
        } else {
            store.writeLastSystemCheckTimestampMs(now)
        }
        return store.readPendingExit() ?: existing
    }

    fun markSessionActive() {
        if (detector.isSupported) {
            store.writeLastSystemCheckTimestampMs(nowMs())
        }
    }

    fun recordCrash(snapshotLines: List<String>): PendingExitMarker {
        val marker = PendingExitMarker(
            reason = AbnormalExitReason.CRASH,
            timestampMs = nowMs(),
            systemDetected = false,
            hasSnapshot = snapshotLines.isNotEmpty(),
        )
        store.writePendingExit(marker, snapshotLines)
        return marker
    }

    fun clearAfterExport() {
        store.clearPendingExit()
    }
}

class DiagnosticsUncaughtExceptionHandler(
    private val recorder: DiagnosticsRecorder,
    private val coordinator: PendingExitCoordinator,
    private val previousHandler: Thread.UncaughtExceptionHandler?,
) : Thread.UncaughtExceptionHandler {
    override fun uncaughtException(thread: Thread, error: Throwable) {
        try {
            val snapshot = recorder.recordCrashAndSnapshot(error)
            if (snapshot != null) {
                val lines = snapshot.events.map { event ->
                    DiagnosticsJsonlEncoder.eventLine(
                        event = event,
                        originUptimeMs = snapshot.originUptimeMs,
                        session = DiagnosticsSession.PREVIOUS,
                    )
                }
                coordinator.recordCrash(lines)
            }
        } catch (_: Throwable) {
            // 诊断写入失败不能吞掉原始崩溃。
        }

        if (previousHandler != null) {
            previousHandler.uncaughtException(thread, error)
        } else {
            throw error
        }
    }
}
