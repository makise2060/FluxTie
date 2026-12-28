package com.huanchengfly.tieba.post.ui.page.settings.sync

import com.huanchengfly.tieba.post.ui.page.settings.meme.LocalStickerData
import com.huanchengfly.tieba.post.ui.page.settings.meme.LocalStickers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal object StickerSync {
    suspend fun sync(
        local: LocalStickerData,
        transport: WebDavTransport,
        fileName: String,
        validate: suspend (LocalStickerData) -> Boolean,
        checkTarget: () -> Unit,
    ): LocalStickerData = webDavWithConflictRetry(canRetry = { checkTarget() }) {
        currentCoroutineContext().ensureActive()
        checkTarget()
        val file = transport.fetch(fileName, LocalStickers.MAX_DOCUMENT_BYTES)
        val remote = file.bytes?.let { LocalStickers.decode(it) ?: throw WebDavException(WebDavError.INVALID_DOCUMENT) }
            ?: LocalStickerData()
        if (!validate(remote)) throw WebDavException(WebDavError.INVALID_DOCUMENT)
        val merged = LocalStickers.merge(local, remote) ?: throw WebDavException(WebDavError.INVALID_DOCUMENT)
        currentCoroutineContext().ensureActive()
        checkTarget()
        if (merged != remote) transport.store(fileName, file, LocalStickers.payload(merged))
        merged
    }
}
