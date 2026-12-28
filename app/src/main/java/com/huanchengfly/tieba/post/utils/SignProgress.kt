package com.huanchengfly.tieba.post.utils

internal class SignProgress private constructor(val completed: Int, val total: Int) {
    companion object {
        fun normalized(completed: Int, total: Int): SignProgress {
            val count = total.coerceAtLeast(0)
            return SignProgress(completed.coerceIn(0, count), count)
        }
    }
}

internal class SignProgressUpdates {
    private var lastPublishedAt: Long? = null

    fun shouldPublish(now: Long, progress: SignProgress): Boolean {
        if (progress.total > 0 && progress.completed >= progress.total) return false
        if (lastPublishedAt?.let { now - it < INTERVAL_MILLIS } == true) return false
        lastPublishedAt = now
        return true
    }

    private companion object {
        const val INTERVAL_MILLIS = 500L
    }
}
