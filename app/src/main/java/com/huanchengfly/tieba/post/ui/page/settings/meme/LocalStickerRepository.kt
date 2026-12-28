package com.huanchengfly.tieba.post.ui.page.settings.meme

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException

internal class LocalStickerRepository(private val context: Context) {
    fun dataFlow(uid: String): Flow<LocalStickerData> = revisions.map { current(uid) }.distinctUntilChanged()

    suspend fun current(uid: String): LocalStickerData = lock.withLock {
        withContext(Dispatchers.IO) { read(uid) }
    }

    suspend fun import(uid: String, uri: Uri, name: String, stillCurrent: () -> Boolean) {
        val imported = withContext(Dispatchers.IO) {
            val bytes = checkNotNull(context.contentResolver.openInputStream(uri)).use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    require(output.size() + count <= LocalStickers.MAX_IMAGE_BYTES)
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
            require(validImage(bytes))
            requireNotNull(LocalStickers.create(bytes, name, System.currentTimeMillis()))
        }
        update(uid, stillCurrent) { current -> requireNotNull(LocalStickers.merge(current, LocalStickerData(stickers = listOf(imported)))) }
    }

    suspend fun remove(uid: String, id: String, stillCurrent: () -> Boolean) {
        update(uid, stillCurrent) { data -> data.copy(stickers = data.stickers.filterNot { it.id == id }) }
    }

    suspend fun merge(uid: String, incoming: LocalStickerData, stillCurrent: () -> Boolean) {
        update(uid, stillCurrent) { current ->
            requireNotNull(LocalStickers.merge(current, incoming))
        }
    }

    suspend fun localFile(uid: String, item: LocalSticker): File? = lock.withLock {
        withContext(Dispatchers.IO) {
            if (!item.id.matches(Regex("[0-9a-f]{64}"))) return@withContext null
            if (read(uid).stickers.none { it.id == item.id }) return@withContext null
            val bytes = item.bytes() ?: return@withContext null
            val type = LocalStickers.format(bytes) ?: return@withContext null
            val directory = File(root(uid), "images")
            check(directory.mkdirs() || directory.isDirectory)
            val file = File(directory, "${item.id}.${type.extension}")
            if (!file.isFile || file.length() != bytes.size.toLong()) write(AtomicFile(file), bytes)
            file
        }
    }

    fun replyImagePath(uid: String, uri: Uri): String? {
        if (uri.scheme != "file" || uri.authority?.isNotEmpty() == true || uri.query != null || uri.fragment != null) return null
        val directory = File(root(uid), "images").canonicalFile
        val path = uri.path ?: return null
        val candidate = File(path).canonicalFile
        return candidate.path.takeIf {
            candidate.parentFile == directory && candidate.isFile &&
                candidate.name.matches(Regex("[0-9a-f]{64}[.](png|jpg|webp|gif)"))
        }
    }

    suspend fun validMedia(data: LocalStickerData): Boolean = withContext(Dispatchers.IO) {
        data.stickers.all { item -> item.bytes()?.let(::validImage) == true }
    }

    private suspend fun update(uid: String, stillCurrent: () -> Boolean, change: (LocalStickerData) -> LocalStickerData) {
        lock.withLock {
            withContext(Dispatchers.IO) {
                check(stillCurrent())
                val before = read(uid)
                val after = change(before)
                if (before == after) return@withContext
                check(stillCurrent())
                write(document(uid), LocalStickers.payload(after))
                cached = uid to after
                val accepted = after.stickers.mapTo(hashSetOf()) { it.id }
                File(root(uid), "images").listFiles()?.filter { it.nameWithoutExtension !in accepted }?.forEach { it.delete() }
                revisions.update { it + 1 }
            }
        }
    }

    private fun read(uid: String): LocalStickerData {
        cached?.takeIf { it.first == uid }?.let { return it.second }
        val storage = document(uid)
        if (!storage.baseFile.exists()) return LocalStickerData()
        require(storage.baseFile.length() <= LocalStickers.MAX_DOCUMENT_BYTES)
        return try {
            requireNotNull(LocalStickers.decode(storage.readFully())).also { cached = uid to it }
        } catch (_: FileNotFoundException) {
            LocalStickerData()
        }
    }

    private fun document(uid: String) = AtomicFile(File(root(uid), "stickers.json"))

    private fun root(uid: String): File {
        require(uid.length in 1..24 && uid.all { it in '0'..'9' })
        return File(context.noBackupFilesDir, "local-stickers/$uid")
    }

    private fun write(file: AtomicFile, bytes: ByteArray) {
        val output = file.startWrite()
        try {
            output.write(bytes)
            file.finishWrite(output)
        } catch (error: Exception) {
            file.failWrite(output)
            throw error
        }
    }

    private fun validImage(bytes: ByteArray): Boolean {
        val format = LocalStickers.format(bytes) ?: return false
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        return options.outWidth in 1..2048 && options.outHeight in 1..2048 && options.outMimeType == format.mime
    }

    private companion object {
        val lock = Mutex()
        val revisions = MutableStateFlow(0L)
        var cached: Pair<String, LocalStickerData>? = null
    }
}
