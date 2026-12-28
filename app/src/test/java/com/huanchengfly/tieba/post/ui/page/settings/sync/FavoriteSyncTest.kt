package com.huanchengfly.tieba.post.ui.page.settings.sync

import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolder
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolderData
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolderEntry
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolders
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteSyncTest {
    @Test
    fun mergesByTimeAndDoesNotPropagateDeletion() {
        val local = FavoriteFolderData(
            folders = listOf(folder("left", "稍后读", 1), folder("shared", "旧分类名", 1)),
            entries = listOf(entry("old", "left", "10", 1), entry("local", "left", "11", 1)),
        )
        val remote = FavoriteFolderData(
            folders = listOf(folder("shared", "新分类名", 3), folder("right", "离线看", 2)),
            entries = listOf(entry("new", "shared", "10", 4), entry("remote", "right", "12", 2)),
        )
        val merged = FavoriteSync.merge(local, remote)
        assertEquals(listOf("shared", "right", "left"), merged.folders.map { it.id })
        assertEquals("新分类名", merged.folders.first().name)
        assertEquals(mapOf("10" to "shared", "11" to "left", "12" to "right"), merged.entries.associate { it.threadId to it.folderId })
        assertEquals(merged, FavoriteSync.merge(remote, local))
        assertEquals(merged, FavoriteSync.merge(merged, remote))
        FavoriteSync.checkedPayload(merged)
    }

    @Test
    fun sameNameAndEntryIdsConvergeWithoutDroppingDistinctThreads() {
        val local = FavoriteFolderData(
            folders = listOf(folder("first", "资料", 1)),
            entries = listOf(entry("same", "first", "10", 1)),
        )
        val remote = FavoriteFolderData(
            folders = listOf(folder("next", "资料", 2)),
            entries = listOf(entry("same", "next", "12", 2)),
        )
        val merged = FavoriteSync.merge(local, remote)
        assertEquals(listOf("next"), merged.folders.map { it.id })
        assertEquals(listOf("next", "next"), merged.entries.map { it.folderId })
        assertEquals(2, merged.entries.map { it.id }.distinct().size)
        assertEquals(merged, FavoriteSync.merge(remote, local))
        FavoriteSync.checkedPayload(merged)
    }

    @Test
    fun changedAccountAndInvalidRemoteNeverWrite() = runBlocking {
        val data = FavoriteFolderData(folders = listOf(folder("local", "稍后读", 1)))
        val missing = FakeTransport(null)
        val changed = runCatching { FavoriteSync.sync(data, missing, "favorites.json") { false } }.exceptionOrNull()
        assertEquals(WebDavError.ACCOUNT_CHANGED, (changed as? WebDavException)?.failure)
        assertNull(missing.written)

        val corrupted = FakeTransport("{\"version\":2}".encodeToByteArray())
        val invalid = runCatching { FavoriteSync.sync(data, corrupted, "favorites.json") }.exceptionOrNull()
        assertEquals(WebDavError.INVALID_DOCUMENT, (invalid as? WebDavException)?.failure)
        assertNull(corrupted.written)
    }

    @Test
    fun stagesOnlyMergedContentsAndDoesNotRewriteIdenticalFile() = runBlocking {
        val data = FavoriteFolderData(folders = listOf(folder("local", "稍后读", 1)))
        val missing = FakeTransport(null)
        assertEquals(data, FavoriteSync.sync(data, missing, "favorites.json"))
        assertNotNull(missing.written)
        assertEquals(null, missing.writeCondition?.bytes)

        val identical = FakeTransport(FavoriteFolders.encode(data).encodeToByteArray())
        assertEquals(data, FavoriteSync.sync(data, identical, "favorites.json"))
        assertNull(identical.written)
    }

    @Test
    fun retriesConflictOnceByRefetchingAndMergingNewerRemote() = runBlocking {
        val initial = FavoriteFolders.encode(FavoriteFolderData()).encodeToByteArray()
        val concurrent = FavoriteFolderData(folders = listOf(folder("right", "远端新分类", 2)))
        var remoteBytes = initial
        var tag = "\"v1\""
        var fetches = 0
        var writes = 0
        val transport = object : WebDavTransport {
            override suspend fun fetch(fileName: String, maxBytes: Int): WebDavRemoteFile {
                fetches++
                return WebDavRemoteFile(remoteBytes, tag)
            }

            override suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray) {
                writes++
                if (writes == 1) {
                    remoteBytes = FavoriteFolders.encode(concurrent).encodeToByteArray()
                    tag = "\"v2\""
                    throw WebDavException(WebDavError.CONFLICT)
                }
                assertEquals("\"v2\"", previous.entityTag)
                remoteBytes = payload
            }
        }
        val result = FavoriteSync.sync(FavoriteFolderData(folders = listOf(folder("left", "稍后读", 1))), transport, "favorites.json")
        assertEquals(setOf("left", "right"), result.folders.map { it.id }.toSet())
        assertEquals(2, fetches)
        assertEquals(2, writes)
    }

    @Test
    fun stopsAfterSecondConflictOrWhenTargetChangesDuringRetry() = runBlocking {
        val conflicting = object : WebDavTransport {
            var fetches = 0
            override suspend fun fetch(fileName: String, maxBytes: Int): WebDavRemoteFile {
                fetches++
                return WebDavRemoteFile("""{"version":1,"folders":[],"entries":[]}""".encodeToByteArray(), "\"tag\"")
            }
            override suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray) {
                throw WebDavException(WebDavError.CONFLICT)
            }
        }
        val local = FavoriteFolderData(folders = listOf(folder("left", "稍后读", 1)))
        val error = runCatching { FavoriteSync.sync(local, conflicting, "favorites.json") }.exceptionOrNull()
        assertEquals(WebDavError.CONFLICT, (error as? WebDavException)?.failure)
        assertEquals(2, conflicting.fetches)

        var allowed = true
        val failing = object : WebDavTransport {
            override suspend fun fetch(fileName: String, maxBytes: Int) = WebDavRemoteFile(null, null)
            override suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray) {
                throw WebDavException(WebDavError.CONFLICT)
            }
        }
        val cancelled = runCatching {
            FavoriteSync.sync(local, failing, "favorites.json") {
                val current = allowed
                allowed = false
                current
            }
        }.exceptionOrNull()
        assertEquals(WebDavError.ACCOUNT_CHANGED, (cancelled as? WebDavException)?.failure)
    }

    private fun folder(id: String, name: String, updated: Long) = FavoriteFolder(id, name, updatedAt = updated)

    private fun entry(id: String, folder: String, thread: String, updated: Long) =
        FavoriteFolderEntry(id, folder, thread, updatedAt = updated)

    private class FakeTransport(bytes: ByteArray?) : WebDavTransport {
        private val remote = WebDavRemoteFile(bytes, "\"fixture\"")
        var written: ByteArray? = null
        var writeCondition: WebDavRemoteFile? = null

        override suspend fun fetch(fileName: String, maxBytes: Int) = remote

        override suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray) {
            writeCondition = previous
            written = payload
        }
    }
}
