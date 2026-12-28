package com.huanchengfly.tieba.post.utils

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.annotation.RequiresApi
import com.huanchengfly.tieba.post.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.EOFException
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/**
 * 视频保存器：只根据播放源 URL 流式下载并写入系统媒体库。
 * - API 29+：先插入 IS_PENDING=1 的 MediaStore 记录，写完清零；失败/取消删除待发布记录。
 * - API 23–28：写 `Movies/TiebaLite/xxx.part` 临时文件，完成后 rename 并触发媒体扫描；失败/取消删除临时文件。
 * - 独立 OkHttpClient，不携带任何 Cookie/鉴权头，不记录原始 URL。
 */
class VideoSaveManager(context: Context) {
    private val appContext: Context = context.applicationContext

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var activeCall: Call? = null

    fun cancel() {
        runCatching { activeCall?.cancel() }
    }

    suspend fun save(
        url: String,
        headers: Map<String, String> = emptyMap(),
        onProgress: (Long, Long) -> Unit = { _, _ -> },
    ): VideoSaveResult {
        when (VideoSavePolicy.checkUrl(url)) {
            VideoSaveUrlCheck.INVALID ->
                return VideoSaveResult.Failure(VideoSaveFailure.UNSUPPORTED_URL)

            VideoSaveUrlCheck.STREAMING ->
                return VideoSaveResult.Failure(VideoSaveFailure.UNSUPPORTED_STREAM)

            VideoSaveUrlCheck.OK -> Unit
        }

        val requestBuilder = Request.Builder()
            .url(url.trim())
            .header("User-Agent", "FluxTie/${BuildConfig.VERSION_NAME}")
        VideoSavePolicy.sanitizeHeaders(headers).forEach { (name, value) ->
            if (name.isNotBlank() && value.isNotBlank()) {
                requestBuilder.header(name, value)
            }
        }

        val call = client.newCall(requestBuilder.build())
        activeCall = call
        return suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    activeCall = null
                    if (!continuation.isActive) return
                    continuation.resume(VideoSaveResult.Failure(VideoSaveFailure.NETWORK))
                }

                override fun onResponse(call: Call, response: Response) {
                    val isCancelled = { !continuation.isActive }
                    val result = try {
                        response.use { res -> handleResponse(res, onProgress, isCancelled) }
                    } catch (e: CancellationException) {
                        return
                    } catch (e: IOException) {
                        if (isCancelled()) return
                        VideoSaveResult.Failure(VideoSaveFailure.NETWORK)
                    } catch (e: Exception) {
                        if (isCancelled()) return
                        VideoSaveResult.Failure(VideoSaveFailure.UNKNOWN)
                    } finally {
                        activeCall = null
                    }
                    if (continuation.isActive) {
                        continuation.resume(result)
                    }
                }
            })
        }
    }

    private fun handleResponse(
        res: Response,
        onProgress: (Long, Long) -> Unit,
        isCancelled: () -> Boolean,
    ): VideoSaveResult {
        if (!res.isSuccessful) {
            return VideoSaveResult.Failure(VideoSaveFailure.HTTP, httpCode = res.code)
        }
        val finalUrl = res.request.url.toString()
        when (VideoSavePolicy.checkUrl(finalUrl)) {
            VideoSaveUrlCheck.INVALID ->
                return VideoSaveResult.Failure(VideoSaveFailure.UNSUPPORTED_URL)

            VideoSaveUrlCheck.STREAMING ->
                return VideoSaveResult.Failure(VideoSaveFailure.UNSUPPORTED_STREAM)

            VideoSaveUrlCheck.OK -> Unit
        }
        val body = res.body
        val contentType = body.contentType()?.toString() ?: res.header("Content-Type")
        val contentCheck = VideoSavePolicy.checkResponse(finalUrl, contentType)
        val extension: String
        val mimeType: String
        when (contentCheck) {
            VideoSaveContentCheck.Streaming ->
                return VideoSaveResult.Failure(VideoSaveFailure.UNSUPPORTED_STREAM)

            VideoSaveContentCheck.NotVideo ->
                return VideoSaveResult.Failure(VideoSaveFailure.UNSUPPORTED_CONTENT)

            is VideoSaveContentCheck.Ok -> {
                extension = contentCheck.extension
                mimeType = contentCheck.mimeType
            }
        }
        val totalBytes = body.contentLength()
        val fileName = VideoSavePolicy.buildFileName(
            url = finalUrl,
            extension = extension,
            timestamp = System.currentTimeMillis(),
        )
        val input = body.byteStream()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            writeToMediaStore(fileName, mimeType, totalBytes, input, onProgress, isCancelled)
        } else {
            writeToLegacyStorage(fileName, mimeType, totalBytes, input, onProgress, isCancelled)
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun writeToMediaStore(
        fileName: String,
        mimeType: String,
        totalBytes: Long,
        input: InputStream,
        onProgress: (Long, Long) -> Unit,
        isCancelled: () -> Boolean,
    ): VideoSaveResult {
        checkNotCancelled(isCancelled)
        val resolver = appContext.contentResolver
        val relativePath = "${Environment.DIRECTORY_MOVIES}/${FileUtil.FILE_FOLDER}"
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, mimeType)
            put(MediaStore.Video.Media.RELATIVE_PATH, relativePath)
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = try {
            resolver.insert(collection, values)
        } catch (e: Exception) {
            Log.w(TAG, "media insert failed: ${e.javaClass.simpleName}")
            null
        } ?: return VideoSaveResult.Failure(VideoSaveFailure.STORAGE)

        var committed = false
        try {
            val output = try {
                resolver.openOutputStream(uri, "w")
            } catch (e: Exception) {
                Log.w(TAG, "media open failed: ${e.javaClass.simpleName}")
                null
            } ?: return VideoSaveResult.Failure(VideoSaveFailure.STORAGE)

            val outcome = copyToOutput(input, output, totalBytes, onProgress, isCancelled)
            if (outcome is CopyOutcome.Failed) return VideoSaveResult.Failure(outcome.reason)
            checkNotCancelled(isCancelled)

            val doneValues = ContentValues().apply {
                put(MediaStore.Video.Media.IS_PENDING, 0)
            }
            val updated = try {
                resolver.update(uri, doneValues, null, null)
            } catch (e: Exception) {
                Log.w(TAG, "media update failed: ${e.javaClass.simpleName}")
                -1
            }
            if (updated <= 0) return VideoSaveResult.Failure(VideoSaveFailure.STORAGE)
            committed = true
            val displayName = queryDisplayName(uri) ?: fileName
            return VideoSaveResult.Success("$relativePath/$displayName")
        } finally {
            if (!committed) {
                runCatching { resolver.delete(uri, null, null) }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun writeToLegacyStorage(
        fileName: String,
        mimeType: String,
        totalBytes: Long,
        input: InputStream,
        onProgress: (Long, Long) -> Unit,
        isCancelled: () -> Boolean,
    ): VideoSaveResult {
        checkNotCancelled(isCancelled)
        val moviesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
        val targetDir = File(moviesDir, FileUtil.FILE_FOLDER)
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            return VideoSaveResult.Failure(VideoSaveFailure.STORAGE)
        }
        val displayDir = "${Environment.DIRECTORY_MOVIES}/${FileUtil.FILE_FOLDER}"
        val partSuffix = ".part"
        val targetName = VideoSavePolicy.uniqueFileName(fileName) { candidate ->
            File(targetDir, candidate).exists() || File(targetDir, candidate + partSuffix).exists()
        }
        val partFile = File(targetDir, targetName + partSuffix)
        var committed = false
        try {
            val output = try {
                partFile.outputStream()
            } catch (e: IOException) {
                Log.w(TAG, "legacy open failed: ${e.javaClass.simpleName}")
                return VideoSaveResult.Failure(VideoSaveFailure.STORAGE)
            }
            val outcome = copyToOutput(input, output, totalBytes, onProgress, isCancelled)
            if (outcome is CopyOutcome.Failed) return VideoSaveResult.Failure(outcome.reason)
            checkNotCancelled(isCancelled)

            var destFile = File(targetDir, targetName)
            if (destFile.exists()) {
                val renamed = VideoSavePolicy.uniqueFileName(fileName) { candidate ->
                    File(targetDir, candidate).exists() || candidate == partFile.name
                }
                destFile = File(targetDir, renamed)
            }
            if (!partFile.renameTo(destFile)) {
                return VideoSaveResult.Failure(VideoSaveFailure.STORAGE)
            }
            committed = true
            MediaScannerConnection.scanFile(
                appContext,
                arrayOf(destFile.absolutePath),
                arrayOf(mimeType),
                null,
            )
            return VideoSaveResult.Success("$displayDir/${destFile.name}")
        } finally {
            if (!committed) {
                runCatching { partFile.delete() }
            }
        }
    }

    private fun copyToOutput(
        input: InputStream,
        output: OutputStream,
        totalBytes: Long,
        onProgress: (Long, Long) -> Unit,
        isCancelled: () -> Boolean,
    ): CopyOutcome {
        val buffer = ByteArray(BUFFER_SIZE)
        var bytesRead = 0L
        var lastReportedAt = 0L
        onProgress(0L, totalBytes)
        try {
            input.use { source ->
                output.use { sink ->
                    while (true) {
                        checkNotCancelled(isCancelled)
                        val read = try {
                            source.read(buffer)
                        } catch (e: EOFException) {
                            checkNotCancelled(isCancelled)
                            return CopyOutcome.Failed(VideoSaveFailure.INCOMPLETE)
                        } catch (e: IOException) {
                            checkNotCancelled(isCancelled)
                            return CopyOutcome.Failed(VideoSaveFailure.NETWORK)
                        }
                        if (read == -1) break
                        if (read > 0) {
                            try {
                                sink.write(buffer, 0, read)
                            } catch (e: IOException) {
                                checkNotCancelled(isCancelled)
                                return CopyOutcome.Failed(VideoSaveFailure.STORAGE)
                            }
                            bytesRead += read
                            val now = System.nanoTime()
                            if (bytesRead == totalBytes ||
                                now - lastReportedAt >= PROGRESS_REPORT_INTERVAL_NANOS
                            ) {
                                lastReportedAt = now
                                onProgress(bytesRead, totalBytes)
                            }
                        }
                    }
                    try {
                        sink.flush()
                    } catch (e: IOException) {
                        checkNotCancelled(isCancelled)
                        return CopyOutcome.Failed(VideoSaveFailure.STORAGE)
                    }
                }
            }
        } catch (e: IOException) {
            checkNotCancelled(isCancelled)
            return CopyOutcome.Failed(VideoSaveFailure.STORAGE)
        }
        checkNotCancelled(isCancelled)
        onProgress(bytesRead, totalBytes)
        return when (VideoSavePolicy.validateDownload(totalBytes, bytesRead)) {
            VideoSaveDownloadCheck.OK -> CopyOutcome.Done
            VideoSaveDownloadCheck.EMPTY -> CopyOutcome.Failed(VideoSaveFailure.EMPTY)
            VideoSaveDownloadCheck.INCOMPLETE -> CopyOutcome.Failed(VideoSaveFailure.INCOMPLETE)
        }
    }

    private fun checkNotCancelled(isCancelled: () -> Boolean) {
        if (isCancelled()) throw CancellationException("video save cancelled")
    }

    private fun queryDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(
                uri,
                arrayOf(MediaStore.Video.Media.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    private sealed interface CopyOutcome {
        data object Done : CopyOutcome

        data class Failed(val reason: VideoSaveFailure) : CopyOutcome
    }

    private companion object {
        const val TAG = "VideoSaveManager"
        const val BUFFER_SIZE = 64 * 1024
        const val PROGRESS_REPORT_INTERVAL_NANOS = 100_000_000L
    }
}
