package com.huanchengfly.tieba.post.ui.page.settings.meme

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.ByteString.Companion.decodeBase64
import okio.ByteString.Companion.toByteString

internal enum class StickerFormat(val extension: String, val mime: String) {
    Png("png", "image/png"),
    Jpeg("jpg", "image/jpeg"),
    Webp("webp", "image/webp"),
    Gif("gif", "image/gif"),
}

@Serializable
internal data class LocalSticker(val id: String, val name: String, val updatedAt: Long, val image: String) {
    fun bytes(): ByteArray? = image.decodeBase64()?.toByteArray()
}

@Serializable
internal data class LocalStickerData(val version: Int = 1, val stickers: List<LocalSticker> = emptyList())

internal object LocalStickers {
    const val MAX_ITEMS = 32
    const val MAX_IMAGE_BYTES = 192 * 1024
    const val MAX_DOCUMENT_BYTES = 9 * 1024 * 1024
    private const val MAX_NAME = 48
    private const val MAX_ENCODED = 4 * ((MAX_IMAGE_BYTES + 2) / 3)
    private val priority = compareBy<LocalSticker> { it.updatedAt }.thenBy { it.name }

    fun create(bytes: ByteArray, rawName: String, updatedAt: Long): LocalSticker? {
        if (bytes.size > MAX_IMAGE_BYTES || format(bytes) == null || updatedAt < 0L) return null
        val image = bytes.toByteString()
        val name = rawName.filterNot(Char::isISOControl).trim().take(MAX_NAME)
        return LocalSticker(image.sha256().hex(), name, updatedAt, image.base64())
    }

    fun format(bytes: ByteArray): StickerFormat? = when {
        bytes.size < 12 -> null
        bytes[0] == 0x89.toByte() && bytes.copyOfRange(1, 8).contentEquals(byteArrayOf(80, 78, 71, 13, 10, 26, 10)) -> StickerFormat.Png
        bytes[0] == 0xff.toByte() && bytes[1] == 0xd8.toByte() && bytes[2] == 0xff.toByte() -> StickerFormat.Jpeg
        bytes.decodeToString(0, 4) == "RIFF" && bytes.decodeToString(8, 12) == "WEBP" -> StickerFormat.Webp
        bytes.decodeToString(0, 6) in setOf("GIF87a", "GIF89a") -> StickerFormat.Gif
        else -> null
    }

    fun payload(data: LocalStickerData): ByteArray = Json.encodeToString(data).encodeToByteArray()
        .also { require(it.size <= MAX_DOCUMENT_BYTES) }

    fun decode(value: ByteArray): LocalStickerData? = runCatching {
        require(value.isNotEmpty() && value.size <= MAX_DOCUMENT_BYTES)
        val data = Json.decodeFromString<LocalStickerData>(value.decodeToString(throwOnInvalidSequence = true))
        require(data.version == 1 && data.stickers.size <= MAX_ITEMS)
        require(data.stickers.map { it.id }.distinct().size == data.stickers.size)
        require(data.stickers.all { sticker ->
            sticker.image.length <= MAX_ENCODED && sticker.name.length <= MAX_NAME && sticker.name.none(Char::isISOControl) &&
                sticker.updatedAt >= 0L && sticker.bytes()?.let { bytes ->
                    val encoded = bytes.toByteString()
                    bytes.size <= MAX_IMAGE_BYTES && format(bytes) != null && encoded.sha256().hex() == sticker.id &&
                        encoded.base64() == sticker.image
                } == true
        })
        data
    }.getOrNull()

    fun merge(first: LocalStickerData, second: LocalStickerData): LocalStickerData? {
        val stickers = (first.stickers + second.stickers).groupBy { it.id }.values
            .map { it.maxWith(priority) }.sortedWith(priority.reversed().thenBy { it.id })
        return if (stickers.size <= MAX_ITEMS) LocalStickerData(stickers = stickers) else null
    }
}
