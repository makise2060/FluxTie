package com.huanchengfly.tieba.post.ui.page.main.home

import android.util.AtomicFile
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException

private const val MaxSnapshotBytes = 512 * 1024

@Serializable
private data class HomeForumSnapshot(val uid: String, val forums: List<HomeUiState.Forum>)

internal fun encodeHomeForumSnapshot(uid: String, forums: List<HomeUiState.Forum>): ByteArray =
    Json.encodeToString(HomeForumSnapshot(uid, forums.map { it.copy(isSign = false) })).encodeToByteArray()

internal fun decodeHomeForumSnapshot(uid: String, bytes: ByteArray): List<HomeUiState.Forum>? {
    if (bytes.isEmpty() || bytes.size > MaxSnapshotBytes) return null
    return try {
        val snapshot = Json.decodeFromString<HomeForumSnapshot>(bytes.decodeToString())
        snapshot.forums.takeIf { snapshot.uid == uid }
    } catch (_: IllegalArgumentException) {
        null
    }
}

internal object HomeForumCache {
    private val lock = Mutex()

    suspend fun read(directory: File, uid: String): List<HomeUiState.Forum>? =
        lock.withLock { readSnapshot(directory, uid) }

    suspend fun write(directory: File, uid: String, forums: List<HomeUiState.Forum>) =
        lock.withLock { writeSnapshot(directory, uid, forums) }

    suspend fun remove(directory: File, uid: String, forumId: String) = lock.withLock {
        val snapshot = readSnapshot(directory, uid) ?: return@withLock
        writeSnapshot(directory, uid, snapshot.filterNot { it.forumId == forumId })
    }

    private fun file(directory: File, uid: String): AtomicFile? =
        uid.takeIf { it.length in 1..24 && it.all { digit -> digit in '0'..'9' } }
            ?.let { AtomicFile(File(directory, "home-forums-v1/$it.json")) }

    private fun readSnapshot(directory: File, uid: String): List<HomeUiState.Forum>? {
        val snapshot = file(directory, uid) ?: return null
        if (snapshot.baseFile.length() > MaxSnapshotBytes) return null
        return try {
            decodeHomeForumSnapshot(uid, snapshot.readFully())
        } catch (_: IOException) {
            null
        }
    }

    private fun writeSnapshot(directory: File, uid: String, forums: List<HomeUiState.Forum>) {
        val snapshot = file(directory, uid) ?: return
        val bytes = encodeHomeForumSnapshot(uid, forums)
        if (bytes.size > MaxSnapshotBytes) return
        try {
            val output = snapshot.startWrite()
            try {
                output.write(bytes)
                snapshot.finishWrite(output)
            } catch (error: IOException) {
                snapshot.failWrite(output)
                throw error
            }
        } catch (_: IOException) {
            return
        }
    }
}
