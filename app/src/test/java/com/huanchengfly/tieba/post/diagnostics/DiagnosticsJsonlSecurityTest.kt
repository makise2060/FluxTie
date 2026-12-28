package com.huanchengfly.tieba.post.diagnostics

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsJsonlSecurityTest {
    @Test
    fun sanitizerRejectsSecretsUrlsAndInjection() {
        assertEquals("1.6.0-beta.3+abc", DiagnosticsSanitizer.version(" 1.6.0-beta.3+abc "))
        assertEquals("unknown", DiagnosticsSanitizer.version("1.6.0 https://evil.example"))
        assertEquals("unknown", DiagnosticsSanitizer.version("1.6.0/SECRET"))
        assertEquals("14", DiagnosticsSanitizer.androidRelease(" 14 "))
        assertEquals("unknown", DiagnosticsSanitizer.androidRelease("14 Cookie=SECRET"))
        assertEquals(
            "IllegalStateException",
            DiagnosticsSanitizer.exceptionClass("IllegalStateException"),
        )
        assertEquals(
            "Throwable",
            DiagnosticsSanitizer.exceptionClass("java.lang.IllegalStateException: SECRET"),
        )
        assertEquals("Throwable", DiagnosticsSanitizer.exceptionClass("https://evil.example/x"))
        assertEquals("Throwable", DiagnosticsSanitizer.exceptionClass("A".repeat(81)))
    }

    @Test
    fun environmentLineWhitelistsFieldsAndSanitizesUnsafeCharacters() {
        val environment = environment(
            appVersion = "1.6.0\nCookie: session=SECRET-TOKEN",
            androidRelease = "14; deviceId=SECRET-DEVICE",
            dropped = -5L,
            pendingExitReason = AbnormalExitReason.ANR,
            systemExitDetectionSupported = true,
        )
        val line = DiagnosticsJsonlEncoder.environmentLine(environment)
        val obj = parse(line)
        assertEquals(
            setOf(
                "schema",
                "type",
                "appVersion",
                "versionCode",
                "androidApi",
                "androidRelease",
                "diagnosticsLevel",
                "capacity",
                "eventCount",
                "dropped",
                "pendingExitReason",
                "systemExitDetection",
            ),
            obj.keys,
        )
        assertEquals("environment", stringValue(obj, "type"))
        assertEquals("unknown", stringValue(obj, "appVersion"))
        assertEquals("unknown", stringValue(obj, "androidRelease"))
        assertEquals("detailed", stringValue(obj, "diagnosticsLevel"))
        assertEquals("anr", stringValue(obj, "pendingExitReason"))
        assertEquals("available", stringValue(obj, "systemExitDetection"))
        assertEquals("0", stringValue(obj, "dropped"))
        assertFalse(line.contains("SECRET"))

        val valid = parse(DiagnosticsJsonlEncoder.environmentLine(environment()))
        assertEquals("1.6.0", stringValue(valid, "appVersion"))
        assertEquals("14", stringValue(valid, "androidRelease"))
        assertEquals("unsupported", stringValue(valid, "systemExitDetection"))
    }

    @Test
    fun eventLinesOnlyContainWhitelistedFields() {
        val origin = 1_000L
        val lifecycle = parse(
            DiagnosticsJsonlEncoder.eventLine(
                DiagnosticEvent.Lifecycle(1_100L, LifecycleAction.APP_STARTED),
                origin,
                DiagnosticsSession.CURRENT,
            )
        )
        assertEquals(setOf("tMs", "session", "type", "action"), lifecycle.keys)
        assertEquals("100", stringValue(lifecycle, "tMs"))
        assertEquals("current", stringValue(lifecycle, "session"))
        assertEquals("app_started", stringValue(lifecycle, "action"))

        val settings = parse(
            DiagnosticsJsonlEncoder.eventLine(
                DiagnosticEvent.SettingsChanged(900L, SettingsAction.LEVEL_CHANGED, DiagnosticsLevel.DETAILED),
                origin,
                DiagnosticsSession.CURRENT,
            )
        )
        assertEquals(setOf("tMs", "session", "type", "action", "level"), settings.keys)
        assertEquals("0", stringValue(settings, "tMs"))
        assertEquals("level_changed", stringValue(settings, "action"))
        assertEquals("detailed", stringValue(settings, "level"))

        val frame = parse(
            DiagnosticsJsonlEncoder.eventLine(
                DiagnosticEvent.FrameSummary(1_500L, 60, 99, -7L),
                origin,
                DiagnosticsSession.CURRENT,
            )
        )
        assertEquals(setOf("tMs", "session", "type", "frames", "slow", "maxMs"), frame.keys)
        assertEquals("60", stringValue(frame, "frames"))
        assertEquals("60", stringValue(frame, "slow"))
        assertEquals("0", stringValue(frame, "maxMs"))

        val crashLine = DiagnosticsJsonlEncoder.eventLine(
            DiagnosticEvent.Crash(2_000L, "java.lang.IllegalStateException: token=SECRET"),
            origin,
            DiagnosticsSession.CURRENT,
        )
        val crash = parse(crashLine)
        assertEquals(setOf("tMs", "session", "type", "error"), crash.keys)
        assertEquals("Throwable", stringValue(crash, "error"))
        assertFalse(crashLine.contains("SECRET"))

        val previousExit = parse(
            DiagnosticsJsonlEncoder.eventLine(
                DiagnosticEvent.PreviousExit(0L, AbnormalExitReason.LOW_MEMORY),
                originUptimeMs = 0L,
                DiagnosticsSession.PREVIOUS,
            )
        )
        assertEquals(setOf("tMs", "session", "type", "reason"), previousExit.keys)
        assertEquals("previous", stringValue(previousExit, "session"))
        assertEquals("low_memory", stringValue(previousExit, "reason"))
    }

    @Test
    fun exportTextSanitizesStoredLinesAndDropsUnknownFields() {
        val storedLines = listOf(
            """{"type":"lifecycle","tMs":12,"session":"current","action":"activity_resumed","token":"SECRET-TOKEN","cookie":"SECRET-COOKIE","url":"https://evil.example/SECRET","deviceId":"SECRET-DEVICE"}""",
            """{"type":"crash","tMs":20,"error":"IllegalStateException","stack":"SECRET-STACK","message":"token=SECRET-MESSAGE"}""",
            """{"type":"frame","tMs":1073741824,"frames":10000000000,"slow":99999999999,"maxMs":999999999,"deviceId":"SECRET"}""",
            """{"type":"logcat","tMs":1,"message":"SECRET"}""",
            """{"type":"lifecycle","tMs":1,"action":"https://evil/SECRET"}""",
            """{"type":"settings","tMs":1,"action":"enabled","level":"SECRET"}""",
            """{"type":"previous_exit","tMs":1,"reason":"SECRET"}""",
            """{"type":"lifecycle","tMs":"1","action":"app_started"}""",
            """{"type":"lifecycle","tMs":1,"action":"app_started","pad":"${"x".repeat(1200)}"}""",
            "{\"type\":\"lifecycle\",\"tMs\":1,\"action\":\"app_started\"}\n{\"token\":\"SECRET\"}",
        )
        val environment = environment(pendingExitReason = AbnormalExitReason.CRASH)
        val currentOrigin = 5_000L
        val currentEvents = listOf(
            DiagnosticEvent.Lifecycle(5_100L, LifecycleAction.APP_STARTED),
            DiagnosticEvent.FrameSummary(5_500L, 60, 2, 55L),
            DiagnosticEvent.Crash(6_000L, "IllegalStateException"),
        )
        val text = DiagnosticsJsonlEncoder.exportText(
            environment = environment,
            pendingExit = PendingExitMarker(AbnormalExitReason.CRASH, 1_234L, false, true),
            pendingEventLines = storedLines,
            currentEvents = currentEvents,
            currentOriginUptimeMs = currentOrigin,
        )
        val lines = text.trimEnd('\n').split('\n')
        assertEquals(8, lines.size)
        assertTrue(lines.all { runCatching { parse(it) }.isSuccess })
        assertFalse(text.contains("SECRET"))
        assertFalse(text.contains("https://"))
        assertFalse(text.contains("deviceId"))
        assertFalse(text.contains("cookie"))
        assertFalse(text.contains("token"))
        assertFalse(text.contains("stack"))
        assertFalse(text.contains("message"))
        assertFalse(text.contains("logcat"))

        val previousExit = parse(lines[1])
        assertEquals("previous_exit", stringValue(previousExit, "type"))
        assertEquals("crash", stringValue(previousExit, "reason"))
        assertEquals("previous", stringValue(previousExit, "session"))

        val lifecycle = parse(lines[2])
        assertEquals(setOf("type", "tMs", "session", "action"), lifecycle.keys)
        assertEquals("12", stringValue(lifecycle, "tMs"))
        assertEquals("previous", stringValue(lifecycle, "session"))
        assertEquals("activity_resumed", stringValue(lifecycle, "action"))

        val storedCrash = parse(lines[3])
        assertEquals(setOf("type", "tMs", "session", "error"), storedCrash.keys)
        assertEquals("IllegalStateException", stringValue(storedCrash, "error"))
        assertEquals("previous", stringValue(storedCrash, "session"))

        val frame = parse(lines[4])
        assertEquals("1073741824", stringValue(frame, "tMs"))
        assertEquals("1000000000", stringValue(frame, "frames"))
        assertEquals("1000000000", stringValue(frame, "slow"))
        assertEquals("600000", stringValue(frame, "maxMs"))

        val currentLifecycle = parse(lines[5])
        assertEquals("100", stringValue(currentLifecycle, "tMs"))
        assertEquals("current", stringValue(currentLifecycle, "session"))
        assertEquals("app_started", stringValue(currentLifecycle, "action"))

        val currentFrame = parse(lines[6])
        assertEquals("500", stringValue(currentFrame, "tMs"))
        assertEquals("60", stringValue(currentFrame, "frames"))
        assertEquals("2", stringValue(currentFrame, "slow"))
        assertEquals("55", stringValue(currentFrame, "maxMs"))

        val currentCrash = parse(lines[7])
        assertEquals("1000", stringValue(currentCrash, "tMs"))
        assertEquals("IllegalStateException", stringValue(currentCrash, "error"))
        assertEquals("current", stringValue(currentCrash, "session"))
    }

    @Test
    fun storedLineSanitizerClampsValuesAndIgnoresPendingLinesWithoutMarker() {
        val clamped = DiagnosticsJsonlEncoder.sanitizeStoredEventLine(
            """{"type":"frame","tMs":-5,"frames":-10,"slow":99,"maxMs":-1,"token":"SECRET"}"""
        )
        assertNotNull(clamped)
        val obj = parse(clamped!!)
        assertEquals("0", stringValue(obj, "tMs"))
        assertEquals("0", stringValue(obj, "frames"))
        assertEquals("0", stringValue(obj, "slow"))
        assertEquals("0", stringValue(obj, "maxMs"))
        assertFalse(clamped.contains("SECRET"))

        assertNull(
            DiagnosticsJsonlEncoder.sanitizeStoredEventLine(
                """{"type":"lifecycle","tMs":1,"action":"app_started","pad":"${"x".repeat(1200)}"}"""
            )
        )
        assertNull(
            DiagnosticsJsonlEncoder.sanitizeStoredEventLine(
                """{"type":"lifecycle","tMs":1,"action":"app_started"}""" + "\n" + """{"token":"SECRET"}"""
            )
        )

        val withoutMarker = DiagnosticsJsonlEncoder.exportText(
            environment = environment(),
            pendingExit = null,
            pendingEventLines = listOf(
                """{"type":"lifecycle","tMs":1,"action":"app_started"}"""
            ),
            currentEvents = emptyList(),
            currentOriginUptimeMs = 0L,
        )
        assertEquals(1, withoutMarker.trimEnd('\n').split('\n').size)
    }

    @Test
    fun feedbackSummaryTemplateAndUrlOnlyCarrySanitizedSummary() {
        val environment = environment(
            pendingExitReason = AbnormalExitReason.CRASH,
            dropped = 2L,
            systemExitDetectionSupported = false,
        )
        val summary = DiagnosticsFeedback.deviceSummary(environment)
        assertTrue(summary.contains("FluxTie v1.6.0 (160)"))
        assertTrue(summary.contains("Android：14 (API 34)"))
        assertTrue(summary.contains("诊断档位：详细 · 上限 20000 条"))
        assertTrue(summary.contains("事件：3 条 · 已丢弃 2 条"))
        assertTrue(summary.contains("上次异常退出：应用崩溃"))
        assertTrue(summary.contains("系统级退出检测：当前系统版本不支持"))

        val supported = DiagnosticsFeedback.deviceSummary(
            environment(pendingExitReason = null, systemExitDetectionSupported = true)
        )
        assertTrue(supported.contains("上次异常退出：无"))
        assertTrue(supported.contains("系统级退出检测：可用（Android 11+）"))

        val template = DiagnosticsFeedback.issueTemplate(environment)
        assertTrue(template.contains("### 设备概要"))
        assertTrue(template.contains("导出 JSONL"))
        assertTrue(template.contains("不会自动上传"))

        val url = DiagnosticsFeedback.issueUrl(environment)
        assertTrue(url.startsWith("https://github.com/makise2060/FluxTie/issues/new?title="))
        assertTrue(url.contains("&body="))
        assertFalse(url.contains(" "))
        assertFalse(url.contains("\n"))

        val unsafe = environment.copy(
            appVersion = "1.6.0\nSECRET-TOKEN",
            androidRelease = "14 SECRET-COOKIE",
        )
        assertFalse(DiagnosticsFeedback.deviceSummary(unsafe).contains("SECRET"))
        assertFalse(DiagnosticsFeedback.issueTemplate(unsafe).contains("SECRET"))
        assertFalse(DiagnosticsFeedback.issueUrl(unsafe).contains("SECRET"))

        val name = DiagnosticsExportNaming.suggestedFileName(0L)
        assertTrue(Regex("fluxtie-diagnostics-\\d{8}-\\d{6}\\.jsonl").matches(name))
    }

    private fun environment(
        appVersion: String = "1.6.0",
        versionCode: Long = 160L,
        androidApi: Int = 34,
        androidRelease: String = "14",
        level: DiagnosticsLevel = DiagnosticsLevel.DETAILED,
        capacity: Int = 20_000,
        eventCount: Int = 3,
        dropped: Long = 0L,
        pendingExitReason: AbnormalExitReason? = null,
        systemExitDetectionSupported: Boolean = false,
    ): DiagnosticsEnvironment = DiagnosticsEnvironment(
        appVersion = appVersion,
        versionCode = versionCode,
        androidApi = androidApi,
        androidRelease = androidRelease,
        level = level,
        capacity = capacity,
        eventCount = eventCount,
        dropped = dropped,
        pendingExitReason = pendingExitReason,
        systemExitDetectionSupported = systemExitDetectionSupported,
    )

    private fun parse(line: String): JsonObject =
        Json.parseToJsonElement(line) as JsonObject

    private fun stringValue(obj: JsonObject, key: String): String =
        (obj[key] as JsonPrimitive).content
}
