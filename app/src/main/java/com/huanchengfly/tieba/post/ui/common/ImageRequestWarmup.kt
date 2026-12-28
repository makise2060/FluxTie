package com.huanchengfly.tieba.post.ui.common

import android.content.Context
import com.github.panpf.sketch.request.DownloadRequest
import com.github.panpf.sketch.request.DownloadResult
import com.github.panpf.sketch.request.execute
import com.huanchengfly.tieba.post.ui.widgets.compose.shouldLoadImage
import com.huanchengfly.tieba.post.utils.NetworkUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull

internal object ImageRequestWarmup {
    private const val MAX_PENDING = 10
    private const val MAX_RECENT = 128
    private val lock = Any()
    private val workers = Semaphore(2)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val jobs = mutableMapOf<String, Job>()
    private val warmed = linkedSetOf<String>()

    fun submit(context: Context, urls: List<String>) {
        val application = context.applicationContext
        if (!shouldLoadImage(application, skipNetworkCheck = false) || !NetworkUtil.isWifiConnected(application)) return
        urls.asSequence().map(::normalizedTiebaImageUri).filter(::canWarmImage).distinct().take(MAX_PENDING).forEach { url ->
            val job = synchronized(lock) {
                if (url in jobs || url in warmed || jobs.size >= MAX_PENDING) return@forEach
                scope.launch(start = CoroutineStart.LAZY) { warm(application, url) }.also { pending ->
                    jobs[url] = pending
                    pending.invokeOnCompletion { synchronized(lock) { jobs.remove(url) } }
                }
            }
            job.start()
        }
    }

    private suspend fun warm(context: Context, url: String) {
        try {
            workers.withPermit {
                if (!NetworkUtil.isWifiConnected(context) || !shouldLoadImage(context, skipNetworkCheck = false)) return@withPermit
                val success = withTimeoutOrNull(12_000) { DownloadRequest(context, url).execute() is DownloadResult.Success }
                if (success == true) synchronized(lock) {
                    warmed.add(url)
                    if (warmed.size > MAX_RECENT) warmed.remove(warmed.first())
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
        }
    }
}
