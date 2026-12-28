package com.huanchengfly.tieba.post.ui.common

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SubPostList
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.abstractText
import com.huanchengfly.tieba.post.dataStore
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toPersistentSet
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal enum class ThreadFilterKind(val preferenceKey: String, @StringRes val title: Int) {
    Poll("filter_thread_poll", R.string.filter_thread_poll),
    Goods("filter_thread_goods", R.string.filter_thread_goods),
    Promotion("filter_thread_promotion", R.string.filter_thread_promotion),
    Lottery("filter_thread_lottery", R.string.filter_thread_lottery),
    Rating("filter_thread_rating", R.string.filter_thread_rating),
    ;

    val key = booleanPreferencesKey(preferenceKey)
}

internal fun Preferences.hiddenThreadKinds() = ThreadFilterKind.entries
    .filter { this[it.key] == true }
    .toPersistentSet()

internal fun MutablePreferences.setHiddenThreadKinds(selection: Set<ThreadFilterKind>) {
    ThreadFilterKind.entries.forEach { this[it.key] = it in selection }
}

internal const val REPLY_LEVEL_KEY = "filter_reply_minimum_level"
private const val RATING_KIND = 75
private const val LOTTERY_KIND = 76
private val lotteryIndicators = listOf("抽奖", "中奖", "大奖")
private val activityDetails = listOf("开奖", "活动时间", "活动奖品", "盖楼")
internal val replyLevelChoices = setOf(0) + (2..18)

@Immutable
internal data class ContentFilterSettings(
    val hiddenTypes: ImmutableSet<ThreadFilterKind> = persistentSetOf(),
    val minReplyLevel: Int = 0,
) {
    fun hidesThread(thread: ThreadInfo): Boolean = hiddenTypes.any { thread.matches(it) }

    fun foldsReply(post: Post, threadAuthorId: Long, selfId: Long?, keepPostId: Long = 0L): Boolean =
        post.floor > 1 && !matchesKnownId(post.id, keepPostId) &&
            foldsAuthor(post.author_id, post.author, threadAuthorId, selfId)

    fun foldsReply(post: SubPostList, threadAuthorId: Long, selfId: Long?, keepPostId: Long = 0L): Boolean =
        !matchesKnownId(post.id, keepPostId) && foldsAuthor(post.author_id, post.author, threadAuthorId, selfId)

    private fun foldsAuthor(id: Long, author: User?, threadAuthorId: Long, selfId: Long?): Boolean {
        val level = author?.level_id ?: return false
        if (minReplyLevel !in replyLevelChoices || level !in 1 until minReplyLevel) return false
        val effectiveId = id.takeIf { it > 0L } ?: author.id
        return !matchesKnownId(effectiveId, threadAuthorId) && !matchesKnownId(effectiveId, selfId)
    }
}

private fun matchesKnownId(id: Long, target: Long?) = id > 0L && id == target

private fun ThreadInfo.matches(kind: ThreadFilterKind): Boolean = when (kind) {
    ThreadFilterKind.Poll -> !poll_info?.options.isNullOrEmpty() || !origin_thread_info?.poll_info?.options.isNullOrEmpty()
    ThreadFilterKind.Goods -> pb_goods_info.isNotEmpty()
    ThreadFilterKind.Promotion -> is_tiebaplus_ad == "1" ||
        (item?.item_id ?: 0L) > 0L || (origin_thread_info?.item?.item_id ?: 0L) > 0L
    ThreadFilterKind.Lottery -> {
        val origin = origin_thread_info
        (thread_type == LOTTERY_KIND && hasLotteryDetails(title, abstractText)) ||
            (origin?.thread_type == LOTTERY_KIND && hasLotteryDetails(origin.title, origin._abstract.joinToString(" ") { it.text }))
    }
    ThreadFilterKind.Rating -> thread_type == RATING_KIND || origin_thread_info?.thread_type == RATING_KIND
}

private fun hasLotteryDetails(title: String, summary: String): Boolean {
    val text = "$title $summary"
    return lotteryIndicators.any(text::contains) && activityDetails.any(text::contains)
}

internal val LocalContentFilters = staticCompositionLocalOf { ContentFilterSettings() }

@Composable
internal fun currentContentFilters(): ContentFilterSettings {
    val context = LocalContext.current.applicationContext
    val flow = remember(context) {
        context.dataStore.data.map { preferences ->
            ContentFilterSettings(
                hiddenTypes = preferences.hiddenThreadKinds(),
                minReplyLevel = preferences[stringPreferencesKey(REPLY_LEVEL_KEY)]?.toIntOrNull()
                    ?.takeIf { it in replyLevelChoices } ?: 0,
            )
        }.distinctUntilChanged()
    }
    val filters by flow.collectAsState(initial = ContentFilterSettings())
    return filters
}
