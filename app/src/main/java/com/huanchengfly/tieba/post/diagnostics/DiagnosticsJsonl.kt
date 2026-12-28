package com.huanchengfly.tieba.post.diagnostics

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

internal object DiagnosticsSanitizer {
    private val VERSION_PATTERN = Regex("^[A-Za-z0-9._+-]{1,48}$")
    private val RELEASE_PATTERN = Regex("^[A-Za-z0-9._-]{1,24}$")
    private val EXCEPTION_PATTERN = Regex("^[A-Za-z_][A-Za-z0-9_]{0,79}$")

    fun version(value: String?): String {
        val candidate = value?.trim().orEmpty()
        return if (VERSION_PATTERN.matches(candidate)) candidate else "unknown"
    }

    fun androidRelease(value: String?): String {
        val candidate = value?.trim().orEmpty()
        return if (RELEASE_PATTERN.matches(candidate)) candidate else "unknown"
    }

    fun exceptionClass(value: String?): String {
        val candidate = value?.trim().orEmpty()
        return if (EXCEPTION_PATTERN.matches(candidate)) candidate else "Throwable"
    }
}

object DiagnosticsJsonlEncoder {
    private const val MAX_STORED_LINE_LENGTH = 1_024

    fun environmentLine(environment: DiagnosticsEnvironment): String {
        val fields = LinkedHashMap<String, JsonElement>()
        fields["schema"] = JsonPrimitive(1)
        fields["type"] = JsonPrimitive("environment")
        fields["appVersion"] = JsonPrimitive(DiagnosticsSanitizer.version(environment.appVersion))
        fields["versionCode"] = JsonPrimitive(environment.versionCode.coerceAtLeast(0L))
        fields["androidApi"] = JsonPrimitive(environment.androidApi.coerceAtLeast(0))
        fields["androidRelease"] = JsonPrimitive(
            DiagnosticsSanitizer.androidRelease(environment.androidRelease)
        )
        fields["diagnosticsLevel"] = JsonPrimitive(environment.level.storageValue)
        fields["capacity"] = JsonPrimitive(environment.capacity.coerceAtLeast(0))
        fields["eventCount"] = JsonPrimitive(environment.eventCount.coerceAtLeast(0))
        fields["dropped"] = JsonPrimitive(environment.dropped.coerceAtLeast(0L))
        environment.pendingExitReason?.let { reason ->
            fields["pendingExitReason"] = JsonPrimitive(reason.code)
        }
        fields["systemExitDetection"] = JsonPrimitive(
            if (environment.systemExitDetectionSupported) "available" else "unsupported"
        )
        return JsonObject(fields).toString()
    }

    fun eventLine(
        event: DiagnosticEvent,
        originUptimeMs: Long,
        session: DiagnosticsSession,
    ): String {
        val fields = LinkedHashMap<String, JsonElement>()
        fields["tMs"] = JsonPrimitive((event.uptimeMs - originUptimeMs).coerceAtLeast(0L))
        fields["session"] = JsonPrimitive(session.code)
        when (event) {
            is DiagnosticEvent.Lifecycle -> {
                fields["type"] = JsonPrimitive("lifecycle")
                fields["action"] = JsonPrimitive(event.action.code)
            }

            is DiagnosticEvent.SettingsChanged -> {
                fields["type"] = JsonPrimitive("settings")
                fields["action"] = JsonPrimitive(event.action.code)
                fields["level"] = JsonPrimitive(event.level.storageValue)
            }

            is DiagnosticEvent.FrameSummary -> {
                val frames = event.frames.coerceAtLeast(0)
                val slow = event.slowFrames.coerceIn(0, frames)
                fields["type"] = JsonPrimitive("frame")
                fields["frames"] = JsonPrimitive(frames)
                fields["slow"] = JsonPrimitive(slow)
                fields["maxMs"] = JsonPrimitive(event.maxFrameMs.coerceAtLeast(0L))
            }

            is DiagnosticEvent.Crash -> {
                fields["type"] = JsonPrimitive("crash")
                fields["error"] = JsonPrimitive(DiagnosticsSanitizer.exceptionClass(event.errorClass))
            }

            is DiagnosticEvent.PreviousExit -> {
                fields["type"] = JsonPrimitive("previous_exit")
                fields["reason"] = JsonPrimitive(event.reason.code)
            }
        }
        return JsonObject(fields).toString()
    }

    fun exportText(
        environment: DiagnosticsEnvironment,
        pendingExit: PendingExitMarker?,
        pendingEventLines: List<String>,
        currentEvents: List<DiagnosticEvent>,
        currentOriginUptimeMs: Long,
    ): String {
        val lines = ArrayList<String>(
            2 + pendingEventLines.size + currentEvents.size
        )
        lines += environmentLine(environment)
        if (pendingExit != null) {
            lines += eventLine(
                DiagnosticEvent.PreviousExit(0L, pendingExit.reason),
                originUptimeMs = 0L,
                session = DiagnosticsSession.PREVIOUS,
            )
            pendingEventLines.forEach { raw ->
                sanitizeStoredEventLine(raw)?.let { lines += it }
            }
        }
        currentEvents.forEach { event ->
            lines += eventLine(
                event = event,
                originUptimeMs = currentOriginUptimeMs,
                session = DiagnosticsSession.CURRENT,
            )
        }
        return lines.joinToString(separator = "\n", postfix = "\n")
    }

    internal fun sanitizeStoredEventLine(raw: String): String? {
        if (raw.length > MAX_STORED_LINE_LENGTH || raw.contains('\n') || raw.contains('\r')) {
            return null
        }
        val obj = runCatching { Json.parseToJsonElement(raw) as? JsonObject }
            .getOrNull()
            ?: return null
        val type = obj.stringField("type") ?: return null
        val tMs = obj.longField("tMs")?.coerceAtLeast(0L) ?: return null
        val fields = LinkedHashMap<String, JsonElement>()
        fields["type"] = JsonPrimitive(type)
        fields["tMs"] = JsonPrimitive(tMs)
        fields["session"] = JsonPrimitive(DiagnosticsSession.PREVIOUS.code)
        when (type) {
            "lifecycle" -> {
                val code = obj.stringField("action") ?: return null
                val action = LifecycleAction.entries.firstOrNull { it.code == code } ?: return null
                fields["action"] = JsonPrimitive(action.code)
            }

            "settings" -> {
                val actionCode = obj.stringField("action") ?: return null
                val action = SettingsAction.entries.firstOrNull { it.code == actionCode }
                    ?: return null
                val levelValue = obj.stringField("level") ?: return null
                val level = DiagnosticsLevel.entries.firstOrNull { it.storageValue == levelValue }
                    ?: return null
                fields["action"] = JsonPrimitive(action.code)
                fields["level"] = JsonPrimitive(level.storageValue)
            }

            "frame" -> {
                val frames = obj.longField("frames")?.coerceIn(0L, 1_000_000_000L)
                    ?: return null
                val slow = obj.longField("slow")?.coerceIn(0L, frames) ?: return null
                val maxMs = obj.longField("maxMs")?.coerceIn(0L, 600_000L) ?: return null
                fields["frames"] = JsonPrimitive(frames)
                fields["slow"] = JsonPrimitive(slow)
                fields["maxMs"] = JsonPrimitive(maxMs)
            }

            "crash" -> {
                val error = obj.stringField("error") ?: return null
                fields["error"] = JsonPrimitive(DiagnosticsSanitizer.exceptionClass(error))
            }

            "previous_exit" -> {
                val reasonCode = obj.stringField("reason") ?: return null
                val reason = AbnormalExitReason.fromCode(reasonCode) ?: return null
                fields["reason"] = JsonPrimitive(reason.code)
            }

            else -> return null
        }
        return JsonObject(fields).toString()
    }
}

private fun JsonObject.stringField(key: String): String? {
    val primitive = this[key] as? JsonPrimitive ?: return null
    if (!primitive.isString) return null
    return primitive.content
}

private fun JsonObject.longField(key: String): Long? {
    val primitive = this[key] as? JsonPrimitive ?: return null
    if (primitive.isString) return null
    return primitive.content.toLongOrNull()
}
