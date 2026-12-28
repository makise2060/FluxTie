package com.huanchengfly.tieba.post.widget

import com.huanchengfly.tieba.post.utils.BlockRules
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class HotWidgetEntry(val id: Long, val title: String, val rank: Int, val forum: String = "")

@Serializable
internal data class HotWidgetSnapshot(
    val topics: List<HotWidgetEntry> = emptyList(),
    val threads: List<HotWidgetEntry> = emptyList(),
) {
    fun replacing(topics: List<HotWidgetEntry>?, threads: List<HotWidgetEntry>?): HotWidgetSnapshot =
        HotWidgetSnapshot(topics?.normalized() ?: this.topics, threads?.normalized() ?: this.threads)

    fun filtered(rules: BlockRules?): HotWidgetSnapshot {
        if (rules == null) return HotWidgetSnapshot()
        return HotWidgetSnapshot(topics.visible(rules), threads.visible(rules))
    }

    fun encode(): String = Json.encodeToString(this)

    companion object {
        private const val MAX_SNAPSHOT_CHARS = 24_000

        fun decode(value: String?): HotWidgetSnapshot {
            if (value.isNullOrBlank() || value.length > MAX_SNAPSHOT_CHARS) return HotWidgetSnapshot()
            return runCatching {
                val parsed = Json.decodeFromString<HotWidgetSnapshot>(value)
                HotWidgetSnapshot(parsed.topics.normalized(), parsed.threads.normalized())
            }.getOrDefault(HotWidgetSnapshot())
        }
    }
}

private val whitespace = Regex("[\\s\\p{Cc}]+")

private fun List<HotWidgetEntry>.normalized(): List<HotWidgetEntry> = asSequence()
    .filter { it.id > 0 && it.rank > 0 }
    .map { item -> item.copy(title = item.title.replace(whitespace, " ").trim().take(120), forum = item.forum.trim().take(80)) }
    .filter { it.title.isNotEmpty() }
    .distinctBy { it.id }
    .take(10)
    .toList()

private fun List<HotWidgetEntry>.visible(rules: BlockRules): List<HotWidgetEntry> = filterNot {
    rules.forumMatch(it.forum) != null || rules.keywordMatch(it.title) != null
}.take(2)
