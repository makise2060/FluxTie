package com.huanchengfly.tieba.post.diagnostics

class DiagnosticsRecorder(
    private val clock: () -> Long,
    initialSettings: DiagnosticsSettings = DiagnosticsSettings(),
) {
    private val lock = Any()
    private val buffer = DiagnosticsRingBuffer<DiagnosticEvent>(initialSettings.level.capacity)

    @Volatile
    private var settings = initialSettings
    private var originUptimeMs: Long? = null

    @Volatile
    var onStatsChanged: ((DiagnosticsStats) -> Unit)? = null

    val currentSettings: DiagnosticsSettings
        get() = settings

    val isEnabled: Boolean
        get() = settings.enabled

    val isDetailedEnabled: Boolean
        get() = settings.let { it.enabled && it.level == DiagnosticsLevel.DETAILED }

    fun updateSettings(newSettings: DiagnosticsSettings) {
        if (settings == newSettings) return
        synchronized(lock) {
            val old = settings
            if (old == newSettings) return
            settings = newSettings
            buffer.resize(newSettings.level.capacity)
            val event = when {
                !old.enabled && newSettings.enabled -> DiagnosticEvent.SettingsChanged(
                    clock(),
                    SettingsAction.ENABLED,
                    newSettings.level,
                )

                old.enabled && !newSettings.enabled -> DiagnosticEvent.SettingsChanged(
                    clock(),
                    SettingsAction.DISABLED,
                    newSettings.level,
                )

                old.enabled && newSettings.level != old.level -> DiagnosticEvent.SettingsChanged(
                    clock(),
                    SettingsAction.LEVEL_CHANGED,
                    newSettings.level,
                )

                else -> null
            }
            if (event != null) appendUnsafe(event)
        }
        notifyStats()
    }

    fun recordLifecycle(action: LifecycleAction): Boolean {
        if (!settings.enabled) return false
        var appended = false
        synchronized(lock) {
            if (settings.enabled) {
                appendUnsafe(DiagnosticEvent.Lifecycle(clock(), action))
                appended = true
            }
        }
        if (appended) notifyStats()
        return appended
    }

    fun recordFrameSummary(sample: FrameSample): Boolean {
        if (sample.frames <= 0 || !isDetailedEnabled) return false
        var appended = false
        synchronized(lock) {
            if (settings.enabled && settings.level == DiagnosticsLevel.DETAILED) {
                appendUnsafe(
                    DiagnosticEvent.FrameSummary(
                        uptimeMs = sample.emittedAtUptimeMs,
                        frames = sample.frames,
                        slowFrames = sample.slowFrames,
                        maxFrameMs = sample.maxFrameMs,
                    )
                )
                appended = true
            }
        }
        if (appended) notifyStats()
        return appended
    }

    fun recordCrashAndSnapshot(error: Throwable): DiagnosticsSnapshot? {
        if (!settings.enabled) return null
        val rawClass = error.javaClass.simpleName.ifBlank { error.javaClass.name }
        val safeClass = DiagnosticsSanitizer.exceptionClass(rawClass)
        var snapshot: DiagnosticsSnapshot? = null
        synchronized(lock) {
            if (settings.enabled) {
                val now = clock()
                appendUnsafe(DiagnosticEvent.Crash(now, safeClass))
                snapshot = DiagnosticsSnapshot(
                    settings = settings,
                    events = buffer.snapshot(),
                    originUptimeMs = originUptimeMs ?: now,
                    dropped = buffer.dropped,
                )
            }
        }
        if (snapshot != null) notifyStats()
        return snapshot
    }

    fun stats(): DiagnosticsStats = synchronized(lock) {
        DiagnosticsStats(
            size = buffer.size,
            capacity = buffer.capacity,
            dropped = buffer.dropped,
            enabled = settings.enabled,
            level = settings.level,
        )
    }

    fun snapshot(): DiagnosticsSnapshot = synchronized(lock) {
        DiagnosticsSnapshot(
            settings = settings,
            events = buffer.snapshot(),
            originUptimeMs = originUptimeMs ?: 0L,
            dropped = buffer.dropped,
        )
    }

    fun clear() {
        synchronized(lock) {
            buffer.clear()
            originUptimeMs = null
        }
        notifyStats()
    }

    private fun appendUnsafe(event: DiagnosticEvent) {
        if (buffer.size == 0) {
            originUptimeMs = event.uptimeMs
        }
        buffer.add(event)
    }

    private fun notifyStats() {
        val stats = stats()
        runCatching { onStatsChanged?.invoke(stats) }
    }
}
