package com.huanchengfly.tieba.post.ui.page.thread

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

internal data class OfflineThreadStorageLimits(
    val maxEntriesPerOwner: Int = 50,
    val maxEntryBytes: Long = 20L * 1024L * 1024L,
    val maxTotalBytesPerOwner: Long = 100L * 1024L * 1024L,
    val maxSnapshotBytes: Long = 2L * 1024L * 1024L,
    val maxImageBytes: Long = 8L * 1024L * 1024L,
    val maxImagesPerEntry: Int = 40,
)

internal enum class OfflineThreadStorageRejection {
    INVALID_OWNER,
    INVALID_ENTRY,
    INVALID_SNAPSHOT,
    SNAPSHOT_TOO_LARGE,
    ENTRY_TOO_LARGE,
    TOTAL_TOO_LARGE,
    TOO_MANY_ENTRIES,
}

internal sealed interface OfflineThreadSaveResult {
    data class Saved(val snapshot: OfflineThreadSnapshot) : OfflineThreadSaveResult

    data class Rejected(val reason: OfflineThreadStorageRejection) : OfflineThreadSaveResult

    data class Failed(val message: String) : OfflineThreadSaveResult
}

internal class OfflineThreadStore(
    filesDir: File,
    val limits: OfflineThreadStorageLimits = OfflineThreadStorageLimits(),
) {
    private val rootDirectory = File(filesDir, ROOT_DIRECTORY)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun isSafeOwnerKey(ownerKey: String): Boolean = OfflineThreadOwnerScope.isValidKey(ownerKey)

    fun isSafeEntryId(entryId: String): Boolean {
        return entryId.isNotBlank() &&
            entryId != "." &&
            entryId != ".." &&
            !entryId.contains("..") &&
            SAFE_ENTRY_ID.matches(entryId)
    }

    fun ownerDirectory(ownerKey: String): File? {
        if (!isSafeOwnerKey(ownerKey)) return null
        val root = canonical(rootDirectory) ?: return null
        val owner = canonical(File(rootDirectory, ownerKey)) ?: return null
        return owner.takeIf { it.parentFile == root }
    }

    fun entryDirectory(ownerKey: String, entryId: String): File? {
        if (!isSafeEntryId(entryId)) return null
        val owner = ownerDirectory(ownerKey) ?: return null
        val entry = canonical(File(owner, entryId)) ?: return null
        return entry.takeIf { it.parentFile == owner }
    }

    fun manifestFile(ownerKey: String, entryId: String): File? {
        return entryDirectory(ownerKey, entryId)?.let { File(it, MANIFEST_FILE) }
    }

    fun mediaFile(ownerKey: String, entryId: String, fileName: String): File? {
        val entry = entryDirectory(ownerKey, entryId) ?: return null
        return OfflineThreadMediaPolicy.resolveSafeMediaFile(entry, fileName)
    }

    fun ensureEntryDirectory(ownerKey: String, entryId: String): File? {
        val entry = entryDirectory(ownerKey, entryId) ?: return null
        return entry.takeIf { it.exists() || it.mkdirs() }
    }

    fun entryExists(ownerKey: String, entryId: String): Boolean {
        return entryDirectory(ownerKey, entryId)?.isDirectory == true
    }

    fun entryCount(ownerKey: String): Int {
        val owner = ownerDirectory(ownerKey) ?: return 0
        if (!owner.isDirectory) return 0
        return owner.listFiles()?.count { it.isDirectory && !it.name.startsWith(".") } ?: 0
    }

    fun entrySize(ownerKey: String, entryId: String): Long {
        return entryDirectory(ownerKey, entryId)?.let(::directorySize) ?: 0L
    }

    fun totalSize(ownerKey: String): Long {
        return ownerDirectory(ownerKey)?.let(::directorySize) ?: 0L
    }

    fun list(ownerKey: String): List<OfflineThreadSnapshot> {
        val owner = ownerDirectory(ownerKey) ?: return emptyList()
        if (!owner.isDirectory) return emptyList()
        return (owner.listFiles() ?: emptyArray())
            .asSequence()
            .filter { it.isDirectory && !it.name.startsWith(".") }
            .mapNotNull { load(ownerKey, it.name) }
            .sortedWith(compareByDescending<OfflineThreadSnapshot> { it.savedAtMillis }.thenBy { it.entryId })
            .toList()
    }

    fun load(ownerKey: String, entryId: String): OfflineThreadSnapshot? {
        val manifest = manifestFile(ownerKey, entryId) ?: return null
        if (!manifest.isFile || manifest.length() > limits.maxSnapshotBytes) return null
        return runCatching {
            json.decodeFromString(OfflineThreadSnapshot.serializer(), manifest.readText(Charsets.UTF_8))
        }.getOrNull()?.takeIf { it.entryId == entryId }
    }

    fun delete(ownerKey: String, entryId: String): Boolean {
        val entry = entryDirectory(ownerKey, entryId) ?: return false
        if (!entry.exists()) return false
        return runCatching { entry.deleteRecursively() }.getOrDefault(false) || !entry.exists()
    }

    fun save(ownerKey: String, snapshot: OfflineThreadSnapshot): OfflineThreadSaveResult {
        if (!isSafeOwnerKey(ownerKey)) {
            return OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.INVALID_OWNER)
        }
        if (!isSafeEntryId(snapshot.entryId)) {
            return OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.INVALID_ENTRY)
        }
        if (snapshot.threadId <= 0L || snapshot.title.isBlank()) {
            return OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.INVALID_SNAPSHOT)
        }

        val manifestBytes = json.encodeToString(OfflineThreadSnapshot.serializer(), snapshot)
            .toByteArray(Charsets.UTF_8)
        if (manifestBytes.size.toLong() > limits.maxSnapshotBytes) {
            return OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.SNAPSHOT_TOO_LARGE)
        }

        val ownerDir = ownerDirectory(ownerKey)
            ?: return OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.INVALID_OWNER)
        val entryDir = entryDirectory(ownerKey, snapshot.entryId)
            ?: return OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.INVALID_ENTRY)
        val manifest = File(entryDir, MANIFEST_FILE)
        val entryExisted = entryDir.isDirectory
        if (!entryExisted && entryCount(ownerKey) >= limits.maxEntriesPerOwner) {
            return OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.TOO_MANY_ENTRIES)
        }

        val oldManifestBytes = if (manifest.isFile) manifest.length() else 0L
        val currentEntryBytes = directorySize(entryDir)
        val currentOwnerBytes = directorySize(ownerDir)
        val projectedEntryBytes = currentEntryBytes - oldManifestBytes + manifestBytes.size.toLong()
        if (projectedEntryBytes > limits.maxEntryBytes) {
            return OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.ENTRY_TOO_LARGE)
        }
        val projectedTotalBytes = currentOwnerBytes - oldManifestBytes + manifestBytes.size.toLong()
        if (projectedTotalBytes > limits.maxTotalBytesPerOwner) {
            return OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.TOTAL_TOO_LARGE)
        }

        if (!entryDir.exists() && !entryDir.mkdirs()) {
            return OfflineThreadSaveResult.Failed("无法创建离线目录")
        }
        val temp = File(entryDir, "$MANIFEST_FILE.${UUID.randomUUID()}.tmp")
        return try {
            FileOutputStream(temp).use { output ->
                output.write(manifestBytes)
                output.flush()
                output.fd.sync()
            }
            if (!replaceFile(temp, manifest)) {
                OfflineThreadSaveResult.Failed("无法写入离线清单")
            } else {
                OfflineThreadSaveResult.Saved(snapshot)
            }
        } catch (error: Throwable) {
            temp.delete()
            OfflineThreadSaveResult.Failed(error.message ?: "无法写入离线清单")
        }
    }

    private fun replaceFile(temp: File, target: File): Boolean {
        if (temp.renameTo(target)) return true
        if (target.exists() && target.delete() && temp.renameTo(target)) return true
        temp.delete()
        return false
    }

    private fun directorySize(directory: File): Long {
        if (!directory.exists()) return 0L
        return runCatching {
            directory.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    private fun canonical(file: File): File? = runCatching { file.canonicalFile }.getOrNull()

    companion object {
        private const val ROOT_DIRECTORY = "offline_threads"
        private const val MANIFEST_FILE = "manifest.json"
        private val SAFE_ENTRY_ID = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,79}$")
    }
}
