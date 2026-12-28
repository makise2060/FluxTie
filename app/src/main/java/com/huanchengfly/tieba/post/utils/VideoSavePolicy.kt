package com.huanchengfly.tieba.post.utils

import java.net.URI
import java.net.URLDecoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class VideoSaveFailure {
    UNSUPPORTED_URL,
    UNSUPPORTED_STREAM,
    UNSUPPORTED_CONTENT,
    PERMISSION_DENIED,
    NETWORK,
    HTTP,
    EMPTY,
    INCOMPLETE,
    STORAGE,
    UNKNOWN,
}

sealed interface VideoSaveResult {
    data class Success(val savedPath: String) : VideoSaveResult

    data class Failure(
        val reason: VideoSaveFailure,
        val httpCode: Int? = null,
    ) : VideoSaveResult
}

enum class VideoSaveUrlCheck {
    OK,
    INVALID,
    STREAMING,
}

enum class VideoSaveDownloadCheck {
    OK,
    EMPTY,
    INCOMPLETE,
}

sealed interface VideoSaveContentCheck {
    data class Ok(
        val extension: String,
        val mimeType: String,
    ) : VideoSaveContentCheck

    data object Streaming : VideoSaveContentCheck

    data object NotVideo : VideoSaveContentCheck
}

/**
 * 视频保存纯逻辑：URL/内容类型校验、文件名、进度与下载完整性判断。
 * 不依赖 Android 框架，便于 JVM 单测覆盖。
 */
object VideoSavePolicy {
    private val STREAMING_EXTENSIONS = setOf("m3u8", "m3u", "mpd", "ism", "isml")
    private val STREAMING_CONTENT_TYPES = setOf(
        "application/vnd.apple.mpegurl",
        "application/x-mpegurl",
        "audio/mpegurl",
        "audio/x-mpegurl",
        "application/dash+xml",
        "application/vnd.ms-sstr+xml",
    )
    private val VIDEO_CONTENT_TYPE_EXTENSIONS = mapOf(
        "video/mp4" to "mp4",
        "video/x-m4v" to "mp4",
        "video/m4v" to "mp4",
        "application/mp4" to "mp4",
        "video/webm" to "webm",
        "video/x-matroska" to "mkv",
        "video/matroska" to "mkv",
        "video/quicktime" to "mov",
        "video/3gpp" to "3gp",
        "video/mp2t" to "ts",
        "video/x-flv" to "flv",
        "video/flv" to "flv",
    )
    private val EXTENSION_MIME_TYPES = mapOf(
        "mp4" to "video/mp4",
        "m4v" to "video/mp4",
        "webm" to "video/webm",
        "mkv" to "video/x-matroska",
        "mov" to "video/quicktime",
        "3gp" to "video/3gpp",
        "ts" to "video/mp2t",
        "flv" to "video/x-flv",
    )
    private val ALLOWED_EXTENSIONS = EXTENSION_MIME_TYPES.keys
    private val FORBIDDEN_FILE_CHARS = charArrayOf('/', '\\', ':', '*', '?', '"', '<', '>', '|')
    private val SENSITIVE_HEADER_NAMES = setOf(
        "cookie",
        "authorization",
        "proxy-authorization",
        "set-cookie",
    )
    private val WHITESPACE_REGEX = Regex("\\s+")
    private const val MAX_STEM_LENGTH = 80

    fun checkUrl(url: String?): VideoSaveUrlCheck {
        val trimmed = url?.trim().orEmpty()
        if (trimmed.isEmpty()) return VideoSaveUrlCheck.INVALID
        val uri = try {
            URI(trimmed)
        } catch (_: Exception) {
            return VideoSaveUrlCheck.INVALID
        }
        val scheme = uri.scheme?.lowercase(Locale.US)
        if (scheme != "http" && scheme != "https") return VideoSaveUrlCheck.INVALID
        if (uri.host.isNullOrBlank()) return VideoSaveUrlCheck.INVALID
        val lastSegment = uri.rawPath?.substringAfterLast('/').orEmpty()
        val extension = lastSegment.substringAfterLast('.', "").lowercase(Locale.US)
        if (extension in STREAMING_EXTENSIONS) return VideoSaveUrlCheck.STREAMING
        return VideoSaveUrlCheck.OK
    }

    fun extensionFromUrl(url: String?): String? {
        val segment = lastPathSegment(url) ?: return null
        val dot = segment.lastIndexOf('.')
        if (dot < 0 || dot == segment.length - 1) return null
        val extension = segment.substring(dot + 1).lowercase(Locale.US)
        return extension.takeIf { it in ALLOWED_EXTENSIONS }
    }

    fun normalizeContentType(contentType: String?): String =
        contentType?.substringBefore(';')?.trim()?.lowercase(Locale.US).orEmpty()

    fun isStreamContentType(contentType: String?): Boolean =
        normalizeContentType(contentType) in STREAMING_CONTENT_TYPES

    fun checkResponse(url: String?, contentType: String?): VideoSaveContentCheck {
        if (checkUrl(url) == VideoSaveUrlCheck.STREAMING) return VideoSaveContentCheck.Streaming
        val normalized = normalizeContentType(contentType)
        val urlExtension = extensionFromUrl(url)
        if (normalized in STREAMING_CONTENT_TYPES) return VideoSaveContentCheck.Streaming
        if (normalized.isNotEmpty()) {
            VIDEO_CONTENT_TYPE_EXTENSIONS[normalized]?.let { extension ->
                return VideoSaveContentCheck.Ok(extension, mimeTypeForExtension(extension))
            }
            if (normalized == "application/octet-stream" || normalized == "binary/octet-stream") {
                return urlExtension?.let { VideoSaveContentCheck.Ok(it, mimeTypeForExtension(it)) }
                    ?: VideoSaveContentCheck.NotVideo
            }
            if (normalized.startsWith("video/")) {
                return VideoSaveContentCheck.Ok(urlExtension ?: "mp4", normalized)
            }
            return VideoSaveContentCheck.NotVideo
        }
        return urlExtension?.let { VideoSaveContentCheck.Ok(it, mimeTypeForExtension(it)) }
            ?: VideoSaveContentCheck.NotVideo
    }

    fun mimeTypeForExtension(extension: String): String =
        EXTENSION_MIME_TYPES[extension.lowercase(Locale.US)] ?: "video/mp4"

    fun buildFileName(
        url: String?,
        extension: String,
        timestamp: Long,
        prefix: String = "video",
    ): String {
        val safeExtension = extension.lowercase(Locale.US).takeIf { it in ALLOWED_EXTENSIONS } ?: "mp4"
        val stem = fileNameStemFromUrl(url) ?: fallbackStem(timestamp, prefix)
        return "$stem.$safeExtension"
    }

    fun sanitizeFileStem(raw: String?): String? {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val replaced = buildString(trimmed.length) {
            for (ch in trimmed) {
                when {
                    ch.isISOControl() || ch in FORBIDDEN_FILE_CHARS -> append('_')
                    ch.isWhitespace() -> append(' ')
                    else -> append(ch)
                }
            }
        }
        val normalized = replaced
            .replace(WHITESPACE_REGEX, " ")
            .trim()
            .trim('.', ' ')
            .take(MAX_STEM_LENGTH)
            .trim('.', ' ')
        if (normalized.isEmpty() || normalized == "." || normalized == "..") return null
        if (normalized.none { it.isLetterOrDigit() }) return null
        return normalized
    }

    fun uniqueFileName(fileName: String, taken: (String) -> Boolean): String {
        if (!taken(fileName)) return fileName
        val dot = fileName.lastIndexOf('.')
        val stem = if (dot > 0) fileName.substring(0, dot) else fileName
        val extension = if (dot > 0) fileName.substring(dot) else ""
        var index = 1
        while (true) {
            val candidate = "${stem}_$index$extension"
            if (!taken(candidate)) return candidate
            index += 1
        }
    }

    fun validateDownload(totalBytes: Long, bytesWritten: Long): VideoSaveDownloadCheck {
        if (bytesWritten <= 0L) return VideoSaveDownloadCheck.EMPTY
        if (totalBytes > 0L && bytesWritten < totalBytes) return VideoSaveDownloadCheck.INCOMPLETE
        return VideoSaveDownloadCheck.OK
    }

    fun progressPercent(bytesRead: Long, totalBytes: Long): Int? {
        if (totalBytes <= 0L) return null
        val clamped = bytesRead.coerceAtLeast(0L)
        return ((clamped.toDouble() / totalBytes.toDouble()) * 100.0).toInt().coerceIn(0, 100)
    }

    fun formatByteCount(bytes: Long): String {
        val value = bytes.coerceAtLeast(0L)
        if (value < 1024L) return "$value B"
        val units = arrayOf("KB", "MB", "GB", "TB")
        var size = value.toDouble() / 1024.0
        var unitIndex = 0
        while (size >= 1024.0 && unitIndex < units.lastIndex) {
            size /= 1024.0
            unitIndex += 1
        }
        return String.format(Locale.US, "%.1f %s", size, units[unitIndex])
    }

    fun sanitizeHeaders(headers: Map<String, String>): Map<String, String> {
        if (headers.isEmpty()) return emptyMap()
        return headers.filterKeys { key ->
            val name = key.trim().lowercase(Locale.US)
            name.isNotEmpty() && name !in SENSITIVE_HEADER_NAMES
        }
    }

    fun isRetryable(failure: VideoSaveFailure): Boolean = when (failure) {
        VideoSaveFailure.UNSUPPORTED_URL,
        VideoSaveFailure.UNSUPPORTED_STREAM,
        VideoSaveFailure.UNSUPPORTED_CONTENT -> false

        else -> true
    }

    private fun fileNameStemFromUrl(url: String?): String? {
        val segment = lastPathSegment(url) ?: return null
        val decoded = percentDecode(segment).trim()
        if (decoded.isEmpty()) return null
        val dot = decoded.lastIndexOf('.')
        val candidateExtension = if (dot > 0) decoded.substring(dot + 1).lowercase(Locale.US) else ""
        val stem = if (dot > 0 && candidateExtension in ALLOWED_EXTENSIONS) {
            decoded.substring(0, dot)
        } else {
            decoded
        }
        return sanitizeFileStem(stem)
    }

    private fun fallbackStem(timestamp: Long, prefix: String): String {
        val safePrefix = sanitizeFileStem(prefix.take(16)) ?: "video"
        val formatted = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestamp))
        return "${safePrefix}_$formatted"
    }

    private fun lastPathSegment(url: String?): String? {
        val trimmed = url?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val rawPath = try {
            URI(trimmed).rawPath
        } catch (_: Exception) {
            trimmed.substringBefore('#').substringBefore('?')
        }
        return rawPath?.substringAfterLast('/')?.takeIf { it.isNotEmpty() }
    }

    private fun percentDecode(raw: String): String {
        if ('%' !in raw) return raw
        return try {
            URLDecoder.decode(raw.replace("+", "%2B"), Charsets.UTF_8.name())
        } catch (_: Exception) {
            raw
        }
    }
}
