package com.huanchengfly.tieba.post.ui.page.threadstore

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.dataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/**
 * 本地收藏分类持久化：按账号 UID 使用独立 DataStore key，写入统一走 DataStore edit 串行化。
 */
class FavoriteFolderRepository(private val context: Context) {
    fun dataFlow(uid: String?): Flow<FavoriteFolderData> {
        val key = preferenceKey(uid) ?: return flowOf(FavoriteFolderData())
        return context.dataStore.data
            .map { preferences -> decodeOrEmpty(preferences[key]) }
            .distinctUntilChanged()
    }

    suspend fun edit(
        uid: String?,
        transform: (FavoriteFolderData) -> FavoriteFolderData?,
    ): FavoriteFolderData? {
        val key = preferenceKey(uid) ?: return null
        var result: FavoriteFolderData? = null
        context.dataStore.edit { preferences ->
            val current = decodeOrEmpty(preferences[key])
            val next = transform(current) ?: return@edit
            result = next
            preferences[key] = FavoriteFolders.encode(next)
        }
        return result
    }

    suspend fun writeBackup(uri: Uri, data: FavoriteFolderData): Boolean = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openOutputStream(uri, "wt") ?: return@withContext false
            stream.use { it.write(FavoriteFolders.encode(data).toByteArray(Charsets.UTF_8)) }
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun readBackup(uri: Uri): FavoriteFolders.FolderResult =
        withContext(Dispatchers.IO) {
            try {
                val input = context.contentResolver.openInputStream(uri)
                    ?: return@withContext FavoriteFolders.FolderResult.Failure(FavoriteFolders.Error.INVALID_BACKUP)
                val bytes = input.use { stream ->
                    val out = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = stream.read(buffer)
                        if (read < 0) break
                        if (out.size() + read > FavoriteFolders.MAX_BACKUP_BYTES) {
                            return@withContext FavoriteFolders.FolderResult.Failure(FavoriteFolders.Error.INVALID_BACKUP)
                        }
                        out.write(buffer, 0, read)
                    }
                    out.toByteArray()
                }
                FavoriteFolders.decode(bytes)
            } catch (_: Exception) {
                FavoriteFolders.FolderResult.Failure(FavoriteFolders.Error.INVALID_BACKUP)
            }
        }

    private fun decodeOrEmpty(raw: String?): FavoriteFolderData {
        if (raw.isNullOrBlank()) return FavoriteFolderData()
        return when (val decoded = FavoriteFolders.decode(raw.toByteArray(Charsets.UTF_8))) {
            is FavoriteFolders.FolderResult.Success -> decoded.data
            is FavoriteFolders.FolderResult.Failure -> FavoriteFolderData()
        }
    }

    companion object {
        private const val KEY_PREFIX = "favorite_folders_v1_"

        fun preferenceKey(uid: String?): androidx.datastore.preferences.core.Preferences.Key<String>? {
            val normalized = uid?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            return stringPreferencesKey(KEY_PREFIX + normalized)
        }
    }
}
