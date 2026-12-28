package com.huanchengfly.tieba.post.ui.page.threadstore

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

const val FAVORITE_FOLDER_SCHEMA_VERSION = 1

/** 本地收藏分类（只存在本机，不影响贴吧官方收藏）。 */
@Serializable
data class FavoriteFolder(
    val id: String,
    val name: String,
    val pinned: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

/** 帖子与分类的映射；保留稳定 ID 与条目时间，便于后续同步。 */
@Serializable
data class FavoriteFolderEntry(
    val id: String,
    val folderId: String,
    val threadId: String,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

@Serializable
data class FavoriteFolderData(
    val version: Int = FAVORITE_FOLDER_SCHEMA_VERSION,
    val folders: List<FavoriteFolder> = emptyList(),
    val entries: List<FavoriteFolderEntry> = emptyList(),
)

fun FavoriteFolderData.folderOfThread(threadId: String): FavoriteFolder? {
    val folderId = entries.firstOrNull { it.threadId == threadId }?.folderId ?: return null
    return folders.firstOrNull { it.id == folderId }
}

object FavoriteFolders {
    const val MAX_NAME_LENGTH = 24
    const val MAX_FOLDERS = 64
    const val MAX_ENTRIES = 2000
    const val MAX_BACKUP_BYTES = 512 * 1024
    const val MAX_ID_LENGTH = 64
    const val MAX_THREAD_ID_LENGTH = 24

    enum class Error {
        EMPTY_NAME,
        NAME_TOO_LONG,
        DUPLICATE_NAME,
        FOLDER_NOT_FOUND,
        FOLDER_LIMIT,
        ENTRY_LIMIT,
        INVALID_THREAD_ID,
        INVALID_BACKUP,
    }

    sealed interface FolderResult {
        data class Success(val data: FavoriteFolderData) : FolderResult
        data class Failure(val error: Error) : FolderResult
    }

    data class MergeResult(
        val data: FavoriteFolderData,
        val addedFolders: Int,
        val addedEntries: Int,
    )

    private val whitespace = Regex("[\\s\\u3000]+")
    private val json = Json {
        prettyPrint = true
        encodeDefaults = true
    }

    fun normalizeName(raw: String): String = raw.trim().replace(whitespace, " ")

    fun isValidThreadId(threadId: String): Boolean =
        threadId.isNotEmpty() && threadId.length <= MAX_THREAD_ID_LENGTH && threadId.all { it.isDigit() }

    fun createFolder(
        data: FavoriteFolderData,
        rawName: String,
        now: Long,
        id: String,
    ): FolderResult {
        val name = normalizeName(rawName)
        validateName(data, name, excludeFolderId = null)?.let { return FolderResult.Failure(it) }
        if (data.folders.size >= MAX_FOLDERS) return FolderResult.Failure(Error.FOLDER_LIMIT)
        val folder = FavoriteFolder(id = id, name = name, pinned = false, createdAt = now, updatedAt = now)
        return FolderResult.Success(data.copy(folders = data.folders + folder))
    }

    fun renameFolder(
        data: FavoriteFolderData,
        folderId: String,
        rawName: String,
        now: Long,
    ): FolderResult {
        val index = data.folders.indexOfFirst { it.id == folderId }
        if (index < 0) return FolderResult.Failure(Error.FOLDER_NOT_FOUND)
        val name = normalizeName(rawName)
        validateName(data, name, excludeFolderId = folderId)?.let { return FolderResult.Failure(it) }
        val folders = data.folders.toMutableList()
        folders[index] = folders[index].copy(name = name, updatedAt = now)
        return FolderResult.Success(data.copy(folders = folders))
    }

    fun deleteFolder(data: FavoriteFolderData, folderId: String): FolderResult {
        if (data.folders.none { it.id == folderId }) return FolderResult.Failure(Error.FOLDER_NOT_FOUND)
        return FolderResult.Success(
            data.copy(
                folders = data.folders.filterNot { it.id == folderId },
                entries = data.entries.filterNot { it.folderId == folderId },
            )
        )
    }

    fun setFolderPinned(
        data: FavoriteFolderData,
        folderId: String,
        pinned: Boolean,
        now: Long,
    ): FolderResult {
        val index = data.folders.indexOfFirst { it.id == folderId }
        if (index < 0) return FolderResult.Failure(Error.FOLDER_NOT_FOUND)
        val updated = data.folders[index].copy(pinned = pinned, updatedAt = now)
        val folders = data.folders.filterIndexed { i, _ -> i != index }.toMutableList()
        if (pinned) {
            folders.add(0, updated)
        } else {
            folders.add(index.coerceIn(0, folders.size), updated)
        }
        return FolderResult.Success(data.copy(folders = folders))
    }

    fun moveFolder(
        data: FavoriteFolderData,
        folderId: String,
        targetIndex: Int,
        now: Long,
    ): FolderResult {
        val index = data.folders.indexOfFirst { it.id == folderId }
        if (index < 0) return FolderResult.Failure(Error.FOLDER_NOT_FOUND)
        val target = targetIndex.coerceIn(0, data.folders.lastIndex)
        if (target == index) return FolderResult.Success(data)
        val folders = data.folders.toMutableList()
        val folder = folders.removeAt(index).copy(updatedAt = now)
        folders.add(target, folder)
        return FolderResult.Success(data.copy(folders = folders))
    }

    fun assignThread(
        data: FavoriteFolderData,
        threadId: String,
        folderId: String?,
        now: Long,
        entryId: String,
    ): FolderResult {
        if (!isValidThreadId(threadId)) return FolderResult.Failure(Error.INVALID_THREAD_ID)
        if (folderId == null) {
            return FolderResult.Success(data.copy(entries = data.entries.filterNot { it.threadId == threadId }))
        }
        if (data.folders.none { it.id == folderId }) return FolderResult.Failure(Error.FOLDER_NOT_FOUND)
        val existing = data.entries.firstOrNull { it.threadId == threadId }
        if (existing == null && data.entries.size >= MAX_ENTRIES) return FolderResult.Failure(Error.ENTRY_LIMIT)
        val entry = FavoriteFolderEntry(
            id = existing?.id ?: entryId,
            folderId = folderId,
            threadId = threadId,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        return FolderResult.Success(
            data.copy(entries = data.entries.filterNot { it.threadId == threadId } + entry)
        )
    }

    fun folderIdOfThread(data: FavoriteFolderData, threadId: String): String? =
        data.entries.firstOrNull { it.threadId == threadId }?.folderId

    fun countInFolder(data: FavoriteFolderData, folderId: String): Int =
        data.entries.count { it.folderId == folderId }

    fun matches(
        data: FavoriteFolderData,
        threadId: String,
        title: String,
        forumName: String,
        selectedFolderId: String?,
        query: String,
    ): Boolean {
        if (selectedFolderId != null && folderIdOfThread(data, threadId) != selectedFolderId) return false
        val keyword = query.trim()
        if (keyword.isEmpty()) return true
        return title.contains(keyword, ignoreCase = true) || forumName.contains(keyword, ignoreCase = true)
    }

    fun encode(data: FavoriteFolderData): String {
        require(data.folders.size <= MAX_FOLDERS && data.entries.size <= MAX_ENTRIES)
        return json.encodeToString(data.copy(version = FAVORITE_FOLDER_SCHEMA_VERSION))
    }

    fun decode(bytes: ByteArray): FolderResult {
        if (bytes.isEmpty() || bytes.size > MAX_BACKUP_BYTES) return FolderResult.Failure(Error.INVALID_BACKUP)
        val text = bytes.decodeToString().removePrefix("\uFEFF").trim()
        if (text.isEmpty()) return FolderResult.Failure(Error.INVALID_BACKUP)
        val data: FavoriteFolderData = try {
            val version = json.parseToJsonElement(text).jsonObject["version"]
                ?.jsonPrimitive?.content?.toIntOrNull()
            if (version != FAVORITE_FOLDER_SCHEMA_VERSION) return FolderResult.Failure(Error.INVALID_BACKUP)
            json.decodeFromString<FavoriteFolderData>(text)
        } catch (_: Exception) {
            return FolderResult.Failure(Error.INVALID_BACKUP)
        }
        if (validateBackup(data) != null) return FolderResult.Failure(Error.INVALID_BACKUP)
        return FolderResult.Success(data.copy(version = FAVORITE_FOLDER_SCHEMA_VERSION))
    }

    fun merge(current: FavoriteFolderData, incoming: FavoriteFolderData, now: Long): MergeResult {
        val folders = current.folders.toMutableList()
        val entries = current.entries.toMutableList()
        val folderIdMap = HashMap<String, String>()
        var addedFolders = 0
        var addedEntries = 0
        for (incomingFolder in incoming.folders) {
            val existingById = folders.firstOrNull { it.id == incomingFolder.id }
            if (existingById != null) {
                folderIdMap[incomingFolder.id] = existingById.id
                continue
            }
            val normalized = normalizeName(incomingFolder.name)
            val existingByName = folders.firstOrNull {
                normalizeName(it.name).equals(normalized, ignoreCase = true)
            }
            if (existingByName != null) {
                folderIdMap[incomingFolder.id] = existingByName.id
                continue
            }
            if (folders.size >= MAX_FOLDERS) continue
            folders.add(
                FavoriteFolder(
                    id = incomingFolder.id,
                    name = normalized,
                    pinned = incomingFolder.pinned,
                    createdAt = incomingFolder.createdAt.takeIf { it > 0L } ?: now,
                    updatedAt = now,
                )
            )
            folderIdMap[incomingFolder.id] = incomingFolder.id
            addedFolders++
        }
        val entryIds = entries.mapTo(HashSet()) { it.id }
        val threadIds = entries.mapTo(HashSet()) { it.threadId }
        for (incomingEntry in incoming.entries) {
            val targetFolderId = folderIdMap[incomingEntry.folderId] ?: continue
            if (!threadIds.add(incomingEntry.threadId)) continue
            if (entries.size >= MAX_ENTRIES) break
            var entryId = incomingEntry.id
            if (!entryIds.add(entryId)) {
                entryId = "${incomingEntry.id}-${entries.size + 1}"
                entryIds.add(entryId)
            }
            entries.add(
                FavoriteFolderEntry(
                    id = entryId,
                    folderId = targetFolderId,
                    threadId = incomingEntry.threadId,
                    createdAt = incomingEntry.createdAt.takeIf { it > 0L } ?: now,
                    updatedAt = now,
                )
            )
            addedEntries++
        }
        return MergeResult(
            data = current.copy(
                version = FAVORITE_FOLDER_SCHEMA_VERSION,
                folders = folders,
                entries = entries,
            ),
            addedFolders = addedFolders,
            addedEntries = addedEntries,
        )
    }

    private fun validateName(data: FavoriteFolderData, name: String, excludeFolderId: String?): Error? {
        if (name.isEmpty()) return Error.EMPTY_NAME
        if (name.length > MAX_NAME_LENGTH) return Error.NAME_TOO_LONG
        val duplicated = data.folders.any {
            it.id != excludeFolderId && it.name.equals(name, ignoreCase = true)
        }
        if (duplicated) return Error.DUPLICATE_NAME
        return null
    }

    private fun validateBackup(data: FavoriteFolderData): Error? {
        if (data.version != FAVORITE_FOLDER_SCHEMA_VERSION) return Error.INVALID_BACKUP
        if (data.folders.size > MAX_FOLDERS || data.entries.size > MAX_ENTRIES) return Error.INVALID_BACKUP
        val folderIds = HashSet<String>()
        val folderNames = HashSet<String>()
        for (folder in data.folders) {
            if (folder.id.isBlank() || folder.id.length > MAX_ID_LENGTH) return Error.INVALID_BACKUP
            if (!folderIds.add(folder.id)) return Error.INVALID_BACKUP
            val name = normalizeName(folder.name)
            if (name.isEmpty() || name.length > MAX_NAME_LENGTH) return Error.INVALID_BACKUP
            if (!folderNames.add(name.lowercase())) return Error.INVALID_BACKUP
            if (folder.createdAt < 0L || folder.updatedAt < 0L) return Error.INVALID_BACKUP
        }
        val entryIds = HashSet<String>()
        val threadIds = HashSet<String>()
        for (entry in data.entries) {
            if (entry.id.isBlank() || entry.id.length > MAX_ID_LENGTH) return Error.INVALID_BACKUP
            if (!entryIds.add(entry.id)) return Error.INVALID_BACKUP
            if (entry.folderId !in folderIds) return Error.INVALID_BACKUP
            if (!isValidThreadId(entry.threadId)) return Error.INVALID_BACKUP
            if (!threadIds.add(entry.threadId)) return Error.INVALID_BACKUP
            if (entry.createdAt < 0L || entry.updatedAt < 0L) return Error.INVALID_BACKUP
        }
        return null
    }
}
