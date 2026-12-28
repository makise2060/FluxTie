package com.huanchengfly.tieba.post.ui.common

import java.util.Locale
import java.io.InputStream

internal fun isAnimatedPostImage(dynamic: String, imageType: String, vararg urls: String): Boolean {
    val type = imageType.trim().lowercase(Locale.ROOT)
    if (type in setOf("gif", "image/gif", "apng", "image/apng", "animated_webp")) return true
    if (dynamic.trim().lowercase(Locale.ROOT) in setOf("1", "true")) return true
    return (sequenceOf(dynamic) + urls.asSequence()).any { url ->
        val path = url.substringBefore('?').substringBefore('#').lowercase(Locale.ROOT)
        path.endsWith(".gif") || path.endsWith(".apng")
    }
}

internal fun isAnimatedGif(input: InputStream): Boolean {
    val header = input.readGifBytes(6) ?: return false
    if (header.toString(Charsets.US_ASCII) !in setOf("GIF87a", "GIF89a")) return false
    val screen = input.readGifBytes(7) ?: return false
    val packed = screen[4].toInt() and 0xff
    if (packed and 0x80 != 0 && !input.skipGifBytes(3 * (1 shl ((packed and 7) + 1)))) return false
    var frames = 0
    while (true) {
        when (input.read()) {
            0x2c -> {
                val descriptor = input.readGifBytes(9) ?: return false
                val local = descriptor[8].toInt() and 0xff
                if (local and 0x80 != 0 && !input.skipGifBytes(3 * (1 shl ((local and 7) + 1)))) return false
                if (++frames > 1) return true
                if (input.read() < 0 || !input.skipGifBlocks()) return false
            }
            0x21 -> if (input.read() < 0 || !input.skipGifBlocks()) return false
            0x00 -> Unit
            else -> return false
        }
    }
}

private fun InputStream.readGifBytes(count: Int): ByteArray? {
    val bytes = ByteArray(count)
    var offset = 0
    while (offset < count) {
        val read = read(bytes, offset, count - offset)
        if (read < 0) return null
        if (read == 0) {
            val next = read()
            if (next < 0) return null
            bytes[offset++] = next.toByte()
        } else offset += read
    }
    return bytes
}

private fun InputStream.skipGifBytes(count: Int): Boolean {
    var remaining = count.toLong()
    while (remaining > 0) {
        val skipped = skip(remaining)
        if (skipped > 0) remaining -= skipped else {
            if (read() < 0) return false
            remaining--
        }
    }
    return true
}

private fun InputStream.skipGifBlocks(): Boolean {
    while (true) {
        val length = read()
        if (length < 0) return false
        if (length == 0) return true
        if (!skipGifBytes(length)) return false
    }
}
