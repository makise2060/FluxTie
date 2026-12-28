package com.huanchengfly.tieba.post.ui.page.thread

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit

internal object OfflineThreadMediaPolicy {
    private val SAFE_FILE_NAME = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,79}$")
    private val ALLOWED_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp")
    private const val MAX_URL_LENGTH = 2048

    fun isAllowedImageUrl(rawUrl: String): Boolean {
        if (rawUrl.isBlank() || rawUrl.length > MAX_URL_LENGTH) return false
        val uri = runCatching { URI(rawUrl) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (uri.host.isNullOrBlank()) return false
        if (!uri.userInfo.isNullOrBlank()) return false
        return true
    }

    fun safeMediaFileName(index: Int, mimeType: String? = null): String {
        val extension = when (mimeType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT)) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "image/bmp" -> "bmp"
            "image/jpeg" -> "jpg"
            else -> "jpg"
        }
        return "image_%04d.%s".format(Locale.ROOT, index.coerceAtLeast(0), extension)
    }

    fun isSafeMediaFileName(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        if (name == "." || name == "..") return false
        if (name.contains('/') || name.contains('\\') || name.contains("..")) return false
        if (!SAFE_FILE_NAME.matches(name)) return false
        val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return extension in ALLOWED_EXTENSIONS
    }

    fun resolveSafeMediaFile(entryDir: File, relativePath: String): File? {
        if (!isSafeMediaFileName(relativePath)) return null
        val entryCanonical = runCatching { entryDir.canonicalFile }.getOrNull() ?: return null
        val candidateCanonical = runCatching { File(entryDir, relativePath).canonicalFile }.getOrNull()
            ?: return null
        if (candidateCanonical.parentFile != entryCanonical) return null
        return candidateCanonical
    }
}

internal interface OfflineThreadMediaDownloader {
    fun download(url: String, destination: File, maxBytes: Long): Boolean
}

internal class HttpsOfflineThreadImageDownloader(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build(),
) : OfflineThreadMediaDownloader {
    override fun download(url: String, destination: File, maxBytes: Long): Boolean {
        if (maxBytes <= 0L || !OfflineThreadMediaPolicy.isAllowedImageUrl(url)) return false
        val parent = destination.parentFile ?: return false
        if (!parent.exists() && !parent.mkdirs()) return false
        val part = File(parent, "${destination.name}.part")
        val request = Request.Builder()
            .url(url)
            .get()
            .build()
        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    false
                } else {
                    val contentType = response.header("Content-Type").orEmpty()
                    val body = response.body
                    if (!contentType.lowercase(Locale.ROOT).startsWith("image/") ||
                        body.contentLength() > maxBytes
                    ) {
                        part.delete()
                        false
                    } else {
                        var withinLimit = true
                        FileOutputStream(part).use { output ->
                            body.byteStream().use { input ->
                                val buffer = ByteArray(16 * 1024)
                                var total = 0L
                                while (withinLimit) {
                                    val read = input.read(buffer)
                                    if (read < 0) break
                                    total += read
                                    if (total > maxBytes) {
                                        withinLimit = false
                                        break
                                    }
                                    output.write(buffer, 0, read)
                                }
                                if (withinLimit) {
                                    output.flush()
                                    output.fd.sync()
                                }
                            }
                        }
                        if (withinLimit) replaceFile(part, destination) else {
                            part.delete()
                            false
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            part.delete()
            false
        }
    }

    private fun replaceFile(temp: File, target: File): Boolean {
        if (temp.renameTo(target)) return true
        if (target.exists() && target.delete() && temp.renameTo(target)) return true
        temp.delete()
        return false
    }
}
