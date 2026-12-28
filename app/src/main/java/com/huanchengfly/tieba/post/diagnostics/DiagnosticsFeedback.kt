package com.huanchengfly.tieba.post.diagnostics

import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiagnosticsFeedback {
    private const val ISSUES_URL = "https://github.com/makise2060/FluxTie/issues/new"

    fun deviceSummary(environment: DiagnosticsEnvironment): String {
        val version = DiagnosticsSanitizer.version(environment.appVersion)
        val release = DiagnosticsSanitizer.androidRelease(environment.androidRelease)
        val level = when (environment.level) {
            DiagnosticsLevel.STANDARD -> "标准"
            DiagnosticsLevel.DETAILED -> "详细"
        }
        val pendingExit = environment.pendingExitReason?.let(::exitReasonLabel) ?: "无"
        val exitDetection = if (environment.systemExitDetectionSupported) {
            "可用（Android 11+）"
        } else {
            "当前系统版本不支持"
        }
        return buildString {
            append("应用：FluxTie v").append(version)
            append(" (").append(environment.versionCode.coerceAtLeast(0L)).append(")\n")
            append("Android：").append(release)
            append(" (API ").append(environment.androidApi.coerceAtLeast(0)).append(")\n")
            append("诊断档位：").append(level)
            append(" · 上限 ").append(environment.capacity.coerceAtLeast(0)).append(" 条\n")
            append("事件：").append(environment.eventCount.coerceAtLeast(0)).append(" 条")
            if (environment.dropped > 0L) {
                append(" · 已丢弃 ").append(environment.dropped).append(" 条")
            }
            append('\n')
            append("上次异常退出：").append(pendingExit).append('\n')
            append("系统级退出检测：").append(exitDetection)
        }
    }

    fun issueTemplate(environment: DiagnosticsEnvironment): String = """
### 问题描述

（请描述遇到的问题和预期结果）

### 复现步骤

1. （填写复现步骤）
2. （填写复现步骤）
3. （填写复现步骤）

### 设备概要

${deviceSummary(environment)}

### 诊断文件

- [ ] 我已通过应用内「应用日志 → 导出 JSONL」手动导出诊断文件，并附在本 Issue 中（如涉及敏感信息请先自行检查）。
- 诊断文件只包含白名单字段，不包含令牌、Cookie、账号/私信、URL 或设备标识；FluxTie 不会自动上传任何诊断文件。
""".trimIndent()

    fun issueUrl(environment: DiagnosticsEnvironment): String {
        val version = DiagnosticsSanitizer.version(environment.appVersion)
        val title = "问题反馈：FluxTie v$version"
        return "$ISSUES_URL?title=${encode(title)}&body=${encode(issueTemplate(environment))}"
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun exitReasonLabel(reason: AbnormalExitReason): String = when (reason) {
        AbnormalExitReason.CRASH -> "应用崩溃"
        AbnormalExitReason.ANR -> "无响应（ANR）"
        AbnormalExitReason.NATIVE_CRASH -> "Native 崩溃"
        AbnormalExitReason.LOW_MEMORY -> "内存不足"
        AbnormalExitReason.SIGNALED -> "被系统终止"
        AbnormalExitReason.INITIALIZATION_FAILURE -> "初始化失败"
        AbnormalExitReason.UNKNOWN -> "未知异常"
    }
}

object DiagnosticsExportNaming {
    fun suggestedFileName(nowMs: Long): String {
        val formatter = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
        return "fluxtie-diagnostics-${formatter.format(Date(nowMs))}.jsonl"
    }
}
