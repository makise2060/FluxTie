package com.huanchengfly.tieba.post.ui.page.settings.sync

import com.huanchengfly.tieba.post.ui.page.settings.meme.LocalSticker
import com.huanchengfly.tieba.post.ui.page.settings.meme.LocalStickerData
import com.huanchengfly.tieba.post.ui.page.settings.meme.LocalStickers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import kotlinx.coroutines.CancellationException
import org.junit.Test

class StickerSyncTest {
    @Test
    fun mergesByImageAndKeepLatestMetadataWithoutPropagatingAbsence() {
        val local = sticker(1, "本机", 120L)
        val stale = sticker(1, "旧名称", 110L)
        val onlyRemote = sticker(2, "远端", 100L)
        val first = LocalStickerData(stickers = listOf(local))
        val second = LocalStickerData(stickers = listOf(stale, onlyRemote))
        val merged = requireNotNull(LocalStickers.merge(first, second))
        assertEquals(listOf(local, onlyRemote), merged.stickers)
        assertEquals(merged, LocalStickers.merge(second, first))
        assertEquals(merged, LocalStickers.decode(LocalStickers.payload(merged)))
    }

    @Test
    fun rejectsInvalidIdentityAndDocumentOverflow() {
        val fake = sticker(1, "表情", 0L).copy(id = "fake")
        assertNull(LocalStickers.decode(LocalStickers.payload(LocalStickerData(stickers = listOf(fake)))))
        val full = LocalStickerData(stickers = (1..LocalStickers.MAX_ITEMS).map { sticker(it, "", 1L) })
        assertNull(LocalStickers.merge(full, LocalStickerData(stickers = listOf(sticker(99, "", 1L)))))
    }

    @Test
    fun syncUsesConditionalRemoteSnapshotAndRejectsUnreadableImages() = runBlocking {
        val remote = LocalStickerData(stickers = listOf(sticker(1, "远端", 1L)))
        val before = WebDavRemoteFile(LocalStickers.payload(remote), "\"expected\"")
        val local = LocalStickerData(stickers = listOf(sticker(2, "本机", 2L)))
        val writes = mutableListOf<LocalStickerData?>()
        val transport = object : WebDavTransport {
            override suspend fun fetch(fileName: String, maxBytes: Int) = before
            override suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray) {
                assertEquals(before, previous)
                writes.add(LocalStickers.decode(payload))
            }
        }
        assertTrue(runCatching { StickerSync.sync(local, transport, "test.json", { false }, {}) }.isFailure)
        assertTrue(writes.isEmpty())
        val merged = StickerSync.sync(local, transport, "test.json", { true }, {})
        assertEquals(listOf(merged), writes)
        assertEquals(2, merged.stickers.size)
    }

    @Test
    fun conflictRetryRefetchesRemoteAndHonoursCancellation() = runBlocking {
        val first = LocalStickerData(stickers = listOf(sticker(1, "远端", 1L)))
        val concurrent = LocalStickerData(stickers = listOf(sticker(1, "远端", 1L), sticker(3, "新表情", 3L)))
        var current = WebDavRemoteFile(LocalStickers.payload(first), "\"v1\"")
        var fetches = 0
        var writes = 0
        val transport = object : WebDavTransport {
            override suspend fun fetch(fileName: String, maxBytes: Int): WebDavRemoteFile {
                fetches++
                return current
            }
            override suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray) {
                writes++
                if (writes == 1) {
                    current = WebDavRemoteFile(LocalStickers.payload(concurrent), "\"v2\"")
                    throw WebDavException(WebDavError.CONFLICT)
                }
                current = WebDavRemoteFile(payload, "\"v3\"")
            }
        }
        val merged = StickerSync.sync(LocalStickerData(stickers = listOf(sticker(2, "本机", 2L))), transport, "s.json", { true }) {}
        assertEquals(3, merged.stickers.size)
        assertEquals(2, fetches)
        assertEquals(2, writes)

        val cancelledTransport = object : WebDavTransport {
            override suspend fun fetch(fileName: String, maxBytes: Int) = WebDavRemoteFile(null, null)
            override suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray) {
                throw WebDavException(WebDavError.CONFLICT)
            }
        }
        val cancelled = runCatching {
            StickerSync.sync(LocalStickerData(stickers = listOf(sticker(2, "本机", 2L))), cancelledTransport, "s.json", { true }) {
                throw CancellationException("cancelled")
            }
        }.exceptionOrNull()
        assertTrue(cancelled is CancellationException)
    }

    private fun sticker(number: Int, name: String, time: Long): LocalSticker = requireNotNull(
        LocalStickers.create(byteArrayOf(0x89.toByte(), 80, 78, 71, 13, 10, 26, 10, 0, 0, 0, number.toByte()), name, time),
    )
}
