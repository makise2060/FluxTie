package com.huanchengfly.tieba.post.ui.page.main.notifications.list

import com.huanchengfly.tieba.post.api.models.protos.agreeMe.AgreeItem
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal data class LikeGroupKey(val threadId: Long, val postId: Long, val type: Int, val localDay: String) {
    val stableId: String get() = listOf(threadId, postId, type, localDay).joinToString(":")
}

internal data class LikeGroup(val key: LikeGroupKey, val events: ImmutableList<AgreeItem>) {
    val participants: ImmutableList<AgreeItem> = events.distinctBy { event ->
        val sender = event.agreeer
        when {
            sender != null && sender.id > 0L -> "uid:" + sender.id
            !sender?.portrait.isNullOrBlank() -> "portrait:" + sender?.portrait
            else -> "event:" + event.id
        }
    }.toImmutableList()
}

internal fun groupLikes(events: List<AgreeItem>, timeZone: TimeZone = TimeZone.getDefault()): ImmutableList<LikeGroup> {
    val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { this.timeZone = timeZone }
    val groups = linkedMapOf<LikeGroupKey, MutableList<AgreeItem>>()
    events.distinctBy(AgreeItem::id).forEach { event ->
        val threadId = event.thread_info?.id ?: return@forEach
        val postId = event.post_info?.id ?: return@forEach
        if (threadId <= 0L || postId <= 0L || event.agreeer == null) return@forEach
        val timestamp = event.time.toLong() and 0xFFFF_FFFFL
        val day = if (timestamp > 0L) dayFormat.format(Date(timestamp * 1000L)) else "event:" + event.id
        groups.getOrPut(LikeGroupKey(threadId, postId, event.type, day), ::mutableListOf).add(event)
    }
    return groups.map { (key, items) -> LikeGroup(key, items.toImmutableList()) }.toImmutableList()
}
