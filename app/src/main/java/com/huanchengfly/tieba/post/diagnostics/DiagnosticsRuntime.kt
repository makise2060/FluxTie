package com.huanchengfly.tieba.post.diagnostics

import android.content.Context
import android.os.Build
import android.os.SystemClock
import androidx.activity.ComponentActivity
import com.huanchengfly.tieba.post.BuildConfig
import com.huanchengfly.tieba.post.dataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

object DiagnosticsRuntime {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val settingsFlow = MutableStateFlow(DiagnosticsSettings())
    private val statsFlow = MutableStateFlow(
        DiagnosticsStats(
            size = 0,
            capacity = DiagnosticsLevel.STANDARD.capacity,
            dropped = 0L,
            enabled = false,
            level = DiagnosticsLevel.STANDARD,
        )
    )
    private val pendingExitFlow = MutableStateFlow<PendingExitMarker?>(null)
    private val systemExitSupportedFlow = MutableStateFlow(false)

    val state: StateFlow<DiagnosticsUiState> = combine(
        settingsFlow,
        statsFlow,
        pendingExitFlow,
        systemExitSupportedFlow,
    ) { settings, stats, pendingExit, systemExitSupported ->
        DiagnosticsUiState(
            settings = settings,
            stats = stats,
            pendingExit = pendingExit,
            systemExitDetectionSupported = systemExitSupported,
            environment = createEnvironment(
                stats = stats,
                pendingExit = pendingExit,
                systemExitDetectionSupported = systemExitSupported,
            ),
        )
    }.stateIn(scope, SharingStarted.Eagerly, DiagnosticsUiState())

    @Volatile
    private var initialized = false

    private lateinit var appContext: Context
    private lateinit var recorder: DiagnosticsRecorder
    private lateinit var settingsSource: DataStoreDiagnosticsSettingsSource
    private lateinit var exitMarkerStore: SharedPreferencesExitMarkerStore
    private lateinit var exitDetector: AndroidSystemExitDetector
    private lateinit var exitCoordinator: PendingExitCoordinator

    fun initialize(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            appContext = context.applicationContext
            recorder = DiagnosticsRecorder(
                clock = { SystemClock.elapsedRealtime() },
            )
            exitMarkerStore = SharedPreferencesExitMarkerStore(appContext)
            exitDetector = AndroidSystemExitDetector(appContext)
            exitCoordinator = PendingExitCoordinator(
                store = exitMarkerStore,
                detector = exitDetector,
                nowMs = { System.currentTimeMillis() },
            )
            settingsSource = DataStoreDiagnosticsSettingsSource(appContext.dataStore)
            recorder.onStatsChanged = { stats ->
                statsFlow.value = stats
            }
            systemExitSupportedFlow.value = exitDetector.isSupported
            installCrashHandler()
            initialized = true
        }
        scope.launch { observeSettings() }
    }

    fun attachFrameMonitor(activity: ComponentActivity) {
        if (!initialized) return
        AndroidDiagnosticsFrameMonitor(activity).attach()
    }

    fun setEnabled(enabled: Boolean) {
        if (!initialized) return
        scope.launch {
            runCatching { settingsSource.setEnabled(enabled) }
        }
    }

    fun setLevel(level: DiagnosticsLevel) {
        if (!initialized) return
        scope.launch {
            runCatching { settingsSource.setLevel(level) }
        }
    }

    fun hasExportableData(): Boolean = state.value.canExport

    fun buildExportText(): String? {
        if (!initialized) return null
        val snapshot = recorder.snapshot()
        val pendingMarker = runCatching { exitMarkerStore.readPendingExit() }.getOrNull()
        if (snapshot.events.isEmpty() && pendingMarker == null) return null

        val pendingLines = if (pendingMarker != null) {
            runCatching { exitMarkerStore.readPendingSnapshotLines() }
                .getOrDefault(emptyList())
        } else {
            emptyList()
        }
        val environment = DiagnosticsEnvironment(
            appVersion = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE.toLong(),
            androidApi = Build.VERSION.SDK_INT,
            androidRelease = Build.VERSION.RELEASE.orEmpty(),
            level = snapshot.settings.level,
            capacity = snapshot.settings.level.capacity,
            eventCount = snapshot.events.size,
            dropped = snapshot.dropped,
            pendingExitReason = pendingMarker?.reason,
            systemExitDetectionSupported = exitDetector.isSupported,
        )
        return DiagnosticsJsonlEncoder.exportText(
            environment = environment,
            pendingExit = pendingMarker,
            pendingEventLines = pendingLines,
            currentEvents = snapshot.events,
            currentOriginUptimeMs = snapshot.originUptimeMs,
        )
    }

    fun clearDiagnostics() {
        if (!initialized) return
        recorder.clear()
        runCatching { exitCoordinator.clearAfterExport() }
        pendingExitFlow.value = null
        statsFlow.value = recorder.stats()
    }

    fun onExportSucceeded() {
        clearDiagnostics()
    }

    fun feedbackDeviceSummary(): String =
        DiagnosticsFeedback.deviceSummary(feedbackEnvironment())

    fun feedbackIssueTemplate(): String =
        DiagnosticsFeedback.issueTemplate(feedbackEnvironment())

    fun feedbackIssueUrl(): String =
        DiagnosticsFeedback.issueUrl(feedbackEnvironment())

    fun defaultExportFileName(): String =
        DiagnosticsExportNaming.suggestedFileName(System.currentTimeMillis())

    internal fun recordLifecycle(action: LifecycleAction) {
        if (initialized) recorder.recordLifecycle(action)
    }

    internal fun recordFrameSample(sample: FrameSample) {
        if (initialized) recorder.recordFrameSummary(sample)
    }

    private suspend fun observeSettings() {
        var first = true
        var last = DiagnosticsSettings()
        settingsSource.settings.collect { newSettings ->
            if (first) {
                first = false
                last = newSettings
                applySettings(newSettings)
                pendingExitFlow.value = runCatching {
                    exitCoordinator.detectOnStartup(newSettings.enabled)
                }.getOrNull()
                if (newSettings.enabled) {
                    recorder.recordLifecycle(LifecycleAction.APP_STARTED)
                }
            } else if (newSettings != last) {
                val previous = last
                last = newSettings
                if (!previous.enabled && newSettings.enabled) {
                    runCatching { exitCoordinator.markSessionActive() }
                }
                applySettings(newSettings)
            }
        }
    }

    private fun applySettings(settings: DiagnosticsSettings) {
        settingsFlow.value = settings
        recorder.updateSettings(settings)
        statsFlow.value = recorder.stats()
    }

    private fun installCrashHandler() {
        val current = Thread.getDefaultUncaughtExceptionHandler()
        if (current is DiagnosticsUncaughtExceptionHandler) return
        Thread.setDefaultUncaughtExceptionHandler(
            DiagnosticsUncaughtExceptionHandler(
                recorder = recorder,
                coordinator = exitCoordinator,
                previousHandler = current,
            )
        )
    }

    private fun feedbackEnvironment(): DiagnosticsEnvironment =
        createEnvironment(
            stats = statsFlow.value,
            pendingExit = pendingExitFlow.value,
            systemExitDetectionSupported = systemExitSupportedFlow.value,
        )
}

private fun createEnvironment(
    stats: DiagnosticsStats,
    pendingExit: PendingExitMarker?,
    systemExitDetectionSupported: Boolean,
): DiagnosticsEnvironment = DiagnosticsEnvironment(
    appVersion = BuildConfig.VERSION_NAME,
    versionCode = BuildConfig.VERSION_CODE.toLong(),
    androidApi = Build.VERSION.SDK_INT,
    androidRelease = Build.VERSION.RELEASE.orEmpty(),
    level = stats.level,
    capacity = stats.capacity,
    eventCount = stats.size,
    dropped = stats.dropped,
    pendingExitReason = pendingExit?.reason,
    systemExitDetectionSupported = systemExitDetectionSupported,
)
