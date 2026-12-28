package com.huanchengfly.tieba.post.diagnostics

enum class DiagnosticsLevel(
    val storageValue: String,
    val capacity: Int,
) {
    STANDARD("standard", 4_000),
    DETAILED("detailed", 20_000);

    companion object {
        fun fromStorage(value: String?): DiagnosticsLevel =
            entries.firstOrNull { it.storageValue == value } ?: STANDARD
    }
}

data class DiagnosticsSettings(
    val enabled: Boolean = false,
    val level: DiagnosticsLevel = DiagnosticsLevel.STANDARD,
)

data class DiagnosticsStats(
    val size: Int,
    val capacity: Int,
    val dropped: Long,
    val enabled: Boolean,
    val level: DiagnosticsLevel,
)

enum class LifecycleAction(val code: String) {
    APP_STARTED("app_started"),
    ACTIVITY_RESUMED("activity_resumed"),
    ACTIVITY_PAUSED("activity_paused"),
}

enum class SettingsAction(val code: String) {
    ENABLED("enabled"),
    DISABLED("disabled"),
    LEVEL_CHANGED("level_changed"),
}

enum class DiagnosticsSession(val code: String) {
    PREVIOUS("previous"),
    CURRENT("current"),
}

enum class AbnormalExitReason(val code: String) {
    CRASH("crash"),
    ANR("anr"),
    NATIVE_CRASH("native_crash"),
    LOW_MEMORY("low_memory"),
    SIGNALED("signaled"),
    INITIALIZATION_FAILURE("initialization_failure"),
    UNKNOWN("unknown");

    companion object {
        fun fromCode(value: String?): AbnormalExitReason? =
            entries.firstOrNull { it.code == value }
    }
}

sealed interface DiagnosticEvent {
    val uptimeMs: Long

    data class Lifecycle(
        override val uptimeMs: Long,
        val action: LifecycleAction,
    ) : DiagnosticEvent

    data class SettingsChanged(
        override val uptimeMs: Long,
        val action: SettingsAction,
        val level: DiagnosticsLevel,
    ) : DiagnosticEvent

    data class FrameSummary(
        override val uptimeMs: Long,
        val frames: Int,
        val slowFrames: Int,
        val maxFrameMs: Long,
    ) : DiagnosticEvent

    data class Crash(
        override val uptimeMs: Long,
        val errorClass: String,
    ) : DiagnosticEvent

    data class PreviousExit(
        override val uptimeMs: Long,
        val reason: AbnormalExitReason,
    ) : DiagnosticEvent
}

data class DiagnosticsSnapshot(
    val settings: DiagnosticsSettings,
    val events: List<DiagnosticEvent>,
    val originUptimeMs: Long,
    val dropped: Long,
)

data class DiagnosticsEnvironment(
    val appVersion: String,
    val versionCode: Long,
    val androidApi: Int,
    val androidRelease: String,
    val level: DiagnosticsLevel,
    val capacity: Int,
    val eventCount: Int,
    val dropped: Long,
    val pendingExitReason: AbnormalExitReason?,
    val systemExitDetectionSupported: Boolean,
)

data class FrameSample(
    val emittedAtUptimeMs: Long,
    val frames: Int,
    val slowFrames: Int,
    val maxFrameMs: Long,
)

data class DiagnosticsUiState(
    val settings: DiagnosticsSettings = DiagnosticsSettings(),
    val stats: DiagnosticsStats = DiagnosticsStats(
        size = 0,
        capacity = DiagnosticsLevel.STANDARD.capacity,
        dropped = 0L,
        enabled = false,
        level = DiagnosticsLevel.STANDARD,
    ),
    val pendingExit: PendingExitMarker? = null,
    val systemExitDetectionSupported: Boolean = false,
    val environment: DiagnosticsEnvironment? = null,
) {
    val canExport: Boolean
        get() = stats.size > 0 || pendingExit != null
}
