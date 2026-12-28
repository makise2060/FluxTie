package com.huanchengfly.tieba.post.im

import androidx.annotation.StringRes
import com.huanchengfly.tieba.post.R
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import java.net.URI

internal enum class ImRichKind(@StringRes val label: Int) {
    Image(R.string.chat_media_image),
    Sticker(R.string.chat_media_sticker),
    Voice(R.string.chat_media_voice),
    Card(R.string.chat_media_card),
}

internal data class ImRichItem(
    val title: String = "",
    val body: String = "",
    val image: String? = null,
    val link: String? = null,
)

internal data class ImRichContent(
    val kind: ImRichKind,
    val items: List<ImRichItem> = emptyList(),
    val audio: String? = null,
    val duration: Int = 0,
) {
    val searchable: String
        get() = items.joinToString("\n") { listOf(it.title, it.body).filter(String::isNotBlank).joinToString(" ") }.trim()
}

internal object ImRichMessages {
    const val MAX_PAYLOAD_CHARS = 64 * 1024
    private const val MAX_ITEMS = 8
    private const val MAX_LABEL_CHARS = 800

    fun kindOf(type: Int): ImRichKind? = when (type) {
        2, 101, 102 -> ImRichKind.Image
        4 -> ImRichKind.Sticker
        3 -> ImRichKind.Voice
        6, 7, 10, 11, 23, 32, 33, 35, 38 -> ImRichKind.Card
        else -> null
    }

    fun decode(type: Int, payload: String): ImRichContent? {
        val kind = kindOf(type) ?: return null
        if (payload.length > MAX_PAYLOAD_CHARS) return ImRichContent(kind)
        val document = runCatching { Json.parseToJsonElement(payload.trim()) }.getOrNull()
        if (kind == ImRichKind.Voice) {
            val voice = document as? JsonObject
            return ImRichContent(
                kind,
                audio = safeMedia(voice?.value("voice_url", "url")),
                duration = voice?.value("during_time", "duration")?.toIntOrNull()?.coerceIn(0, 600) ?: 0,
            )
        }
        val objects = when (document) {
            is JsonObject -> listOf(document)
            is JsonArray -> document.filterIsInstance<JsonObject>().take(MAX_ITEMS)
            else -> emptyList()
        }
        val items = objects.mapNotNull { value ->
            val text = value["text"] as? JsonObject
            val pictureFields = if (kind == ImRichKind.Sticker) listOf("src", "big_src", "pic_url", "thumb_url")
                else listOf("big_src", "src", "pic_url", "thumb_url")
            val image = pictureFields.firstNotNullOfOrNull { safeMedia(value.value(it)) }
                ?: safeMedia(text?.value("pic_url"))
            val item = ImRichItem(
                title = value.value("title").orEmpty().take(MAX_LABEL_CHARS),
                body = (value.value("text", "desc", "summary") ?: text?.value("text", "content")).orEmpty().take(MAX_LABEL_CHARS),
                image = image,
                link = if (kind == ImRichKind.Card) listOf("url", "jump_url", "jumpUrl").firstNotNullOfOrNull {
                    secureUrl(value.value(it))?.toString()
                } else null,
            )
            item.takeIf { it.title.isNotBlank() || it.body.isNotBlank() || it.image != null || it.link != null }
        }
        val imageFallback = if (kind == ImRichKind.Image || kind == ImRichKind.Sticker) {
            safeMedia((document as? JsonPrimitive)?.content ?: payload)?.let { listOf(ImRichItem(image = it)) }
        } else null
        return ImRichContent(kind, items.ifEmpty { imageFallback.orEmpty() })
    }

    private fun JsonObject.value(vararg keys: String): String? = keys.firstNotNullOfOrNull { key ->
        (get(key) as? JsonPrimitive)?.content?.trim()?.takeIf { it.isNotEmpty() && it != "null" }
    }

    private fun secureUrl(raw: String?): URI? {
        if (raw.isNullOrBlank() || raw.length > 4_096) return null
        val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return null
        return uri.takeIf {
            it.scheme.equals("https", ignoreCase = true) && !it.host.isNullOrEmpty() &&
                it.userInfo == null && (it.port == -1 || it.port == 443)
        }
    }

    private fun safeMedia(raw: String?): String? {
        val uri = secureUrl(raw) ?: return null
        val host = uri.host.lowercase()
        return uri.toString().takeIf {
            host == "baidu.com" || host.endsWith(".baidu.com") || host == "bdimg.com" || host.endsWith(".bdimg.com")
        }
    }
}
