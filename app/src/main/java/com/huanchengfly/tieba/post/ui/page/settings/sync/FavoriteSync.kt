package com.huanchengfly.tieba.post.ui.page.settings.sync

import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolder
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolderData
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolderEntry
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolders
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal object FavoriteSync {
    private val folderPriority = compareBy<FavoriteFolder> { it.updatedAt }
        .thenBy { it.createdAt }
        .thenBy { it.name }
        .thenBy { it.pinned }
        .thenBy { it.id }

    private val entryPriority = compareBy<FavoriteFolderEntry> { it.updatedAt }
        .thenBy { it.createdAt }
        .thenBy { it.folderId }
        .thenBy { it.id }

    private val orderPriority = compareBy<FavoriteFolderData> { it.folders.maxOfOrNull(FavoriteFolder::updatedAt) ?: 0L }
        .thenBy { data -> data.folders.joinToString("\u0000") { it.id } }

    fun merge(first: FavoriteFolderData, second: FavoriteFolderData): FavoriteFolderData {
        val byId = (first.folders + second.folders).groupBy { it.id }
            .values.map { it.maxWith(folderPriority) }
        val aliases = mutableMapOf<String, String>()
        val folders = byId.groupBy { FavoriteFolders.normalizeName(it.name).lowercase() }
            .values.associate { candidates ->
                val winner = candidates.maxWith(folderPriority)
                candidates.forEach { aliases[it.id] = winner.id }
                winner.id to winner
            }

        val order = listOf(first, second).sortedWith(orderPriority.reversed())
            .flatMap { data -> data.folders.mapNotNull { aliases[it.id] } }
            .distinct()
        val usedEntryIds = mutableSetOf<String>()
        val entries = (first.entries + second.entries).groupBy { it.threadId }.toSortedMap().values.map { matches ->
            val winner = matches.maxWith(entryPriority)
            val id = if (usedEntryIds.add(winner.id)) winner.id else {
                generateSequence(1) { it + 1 }
                    .map { attempt -> "thread-${winner.threadId}-$attempt" }
                    .first(usedEntryIds::add)
            }
            val folderId = aliases[winner.folderId] ?: throw WebDavException(WebDavError.INVALID_DOCUMENT)
            winner.copy(id = id, folderId = folderId)
        }
        return FavoriteFolderData(folders = order.map(folders::getValue), entries = entries)
    }

    suspend fun sync(
        local: FavoriteFolderData,
        transport: WebDavTransport,
        fileName: String,
        canWrite: () -> Boolean = { true },
    ): FavoriteFolderData = webDavWithConflictRetry {
        currentCoroutineContext().ensureActive()
        val remoteFile = transport.fetch(fileName, FavoriteFolders.MAX_BACKUP_BYTES)
        val remote = remoteFile.bytes?.let { bytes ->
            val result = FavoriteFolders.decode(bytes) as? FavoriteFolders.FolderResult.Success
                ?: throw WebDavException(WebDavError.INVALID_DOCUMENT)
            result.data
        } ?: FavoriteFolderData()
        if (local.folders.isEmpty() && remote.folders.isEmpty()) return@webDavWithConflictRetry local
        val merged = merge(local, remote)
        val payload = checkedPayload(merged)
        currentCoroutineContext().ensureActive()
        if (!canWrite()) throw WebDavException(WebDavError.ACCOUNT_CHANGED)
        if (merged != remote.copy(entries = remote.entries.sortedBy { it.threadId })) {
            transport.store(fileName, remoteFile, payload)
        }
        merged
    }

    fun checkedPayload(data: FavoriteFolderData): ByteArray {
        val bytes = try {
            FavoriteFolders.encode(data).encodeToByteArray()
        } catch (_: IllegalArgumentException) {
            throw WebDavException(WebDavError.INVALID_DOCUMENT)
        }
        if (FavoriteFolders.decode(bytes) !is FavoriteFolders.FolderResult.Success) {
            throw WebDavException(WebDavError.INVALID_DOCUMENT)
        }
        return bytes
    }
}

internal suspend fun <T> webDavWithConflictRetry(
    canRetry: suspend () -> Unit = {},
    block: suspend () -> T,
): T {
    var retries = 0
    while (true) {
        currentCoroutineContext().ensureActive()
        try {
            return block()
        } catch (error: WebDavException) {
            if (error.failure != WebDavError.CONFLICT || retries >= 1) throw error
            retries++
        }
        currentCoroutineContext().ensureActive()
        canRetry()
    }
}
