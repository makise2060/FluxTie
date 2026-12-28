package com.huanchengfly.tieba.post.ui.page.thread

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal class OfflineThreadSaver(
    private val store: OfflineThreadStore,
    private val downloader: OfflineThreadMediaDownloader = HttpsOfflineThreadImageDownloader(),
) {
    fun save(
        document: ThreadToolDocument,
        ownerKey: String,
        savedAtMillis: Long = System.currentTimeMillis(),
    ): OfflineThreadSaveResult {
        if (!store.isSafeOwnerKey(ownerKey)) {
            return OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.INVALID_OWNER)
        }
        if (document.threadId <= 0L || !document.offlineSummary().hasContent) {
            return OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.INVALID_SNAPSHOT)
        }

        val entryId = offlineThreadEntryId(document.threadId)
        if (!store.isSafeEntryId(entryId)) {
            return OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.INVALID_ENTRY)
        }
        val entryExisted = store.entryExists(ownerKey, entryId)
        if (!entryExisted && store.entryCount(ownerKey) >= store.limits.maxEntriesPerOwner) {
            return OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.TOO_MANY_ENTRIES)
        }
        val entryDir = store.ensureEntryDirectory(ownerKey, entryId)
            ?: return OfflineThreadSaveResult.Failed("无法创建离线目录")

        val baseOwnerBytes = store.totalSize(ownerKey)
        val baseEntryBytes = store.entrySize(ownerKey, entryId)
        val localImages = mutableMapOf<String, String?>()
        val imageUrls = document.collectOfflineImageUrls()
            .filter { OfflineThreadMediaPolicy.isAllowedImageUrl(it) }
            .take(store.limits.maxImagesPerEntry.coerceAtLeast(0))
        var extraBytes = 0L
        imageUrls.forEachIndexed { index, url ->
            val remainingTotal = store.limits.maxTotalBytesPerOwner - baseOwnerBytes - extraBytes
            val remainingEntry = store.limits.maxEntryBytes - baseEntryBytes - extraBytes
            val budget = minOf(store.limits.maxImageBytes, remainingTotal, remainingEntry)
            if (budget <= 0L) return@forEachIndexed
            val fileName = OfflineThreadMediaPolicy.safeMediaFileName(index)
            val destination = store.mediaFile(ownerKey, entryId, fileName) ?: return@forEachIndexed
            val downloaded = runCatching { downloader.download(url, destination, budget) }
                .getOrDefault(false)
            if (downloaded && destination.isFile && destination.length() > 0L) {
                extraBytes += destination.length()
                localImages[url] = fileName
            } else {
                destination.delete()
            }
        }

        val snapshot = document.toOfflineThreadSnapshot(savedAtMillis, localImages)
        val result = store.save(ownerKey, snapshot)
        if (result is OfflineThreadSaveResult.Saved) {
            pruneUnreferencedMedia(entryDir, snapshot)
        } else if (!entryExisted) {
            store.delete(ownerKey, entryId)
        }
        return result
    }

    private fun pruneUnreferencedMedia(entryDir: java.io.File, snapshot: OfflineThreadSnapshot) {
        val keptFiles = snapshot.allPosts
            .flatMap { post -> post.images + post.subPosts.flatMap { it.images } }
            .mapNotNull { it.localFile }
            .toSet() + "manifest.json"
        (entryDir.listFiles() ?: emptyArray()).forEach { file ->
            if (file.isFile && file.name !in keptFiles) file.delete()
        }
    }
}

internal suspend fun saveOfflineThread(
    context: Context,
    document: ThreadToolDocument,
    ownerKey: String,
): OfflineThreadSaveResult = withContext(Dispatchers.IO) {
    val store = OfflineThreadStore(context.applicationContext.filesDir)
    OfflineThreadSaver(store).save(document, ownerKey)
}
