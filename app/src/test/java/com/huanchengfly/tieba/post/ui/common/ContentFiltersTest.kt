package com.huanchengfly.tieba.post.ui.common

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.api.models.protos.Item
import com.huanchengfly.tieba.post.api.models.protos.OriginThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.PbGoodsInfo
import com.huanchengfly.tieba.post.api.models.protos.PollInfo
import com.huanchengfly.tieba.post.api.models.protos.PollOption
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SubPostList
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import kotlinx.collections.immutable.persistentSetOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentFiltersTest {
    @Test
    fun multiSelectionReplacesExistingKindsWithoutChangingReplyLevel() {
        val replyKey = stringPreferencesKey(REPLY_LEVEL_KEY)
        val preferences = mutablePreferencesOf(booleanPreferencesKey("filter_thread_poll") to true, replyKey to "5")
        assertEquals(setOf(ThreadFilterKind.Poll), preferences.hiddenThreadKinds())

        preferences.setHiddenThreadKinds(setOf(ThreadFilterKind.Goods, ThreadFilterKind.Lottery))
        assertEquals(setOf(ThreadFilterKind.Goods, ThreadFilterKind.Lottery), preferences.hiddenThreadKinds())
        assertEquals("5", preferences[replyKey])

        preferences.setHiddenThreadKinds(emptySet())
        assertTrue(preferences.hiddenThreadKinds().isEmpty())
        assertEquals("5", preferences[replyKey])
    }

    @Test
    fun threadFiltersAreOptInAndDetectOnlyTheirOwnType() {
        val examples = listOf(
            ThreadFilterKind.Poll to ThreadInfo(origin_thread_info = OriginThreadInfo(poll_info = PollInfo(options = listOf(PollOption(id = 1))))),
            ThreadFilterKind.Goods to ThreadInfo(pb_goods_info = listOf(PbGoodsInfo(goods_id = 12L))),
            ThreadFilterKind.Promotion to ThreadInfo(item = Item(item_id = 3L)),
            ThreadFilterKind.Lottery to ThreadInfo(thread_type = 76, title = "抽奖通知：活动时间已公布"),
            ThreadFilterKind.Rating to ThreadInfo(thread_type = 75),
        )
        examples.forEach { (kind, thread) ->
            assertFalse(ContentFilterSettings().hidesThread(thread))
            ThreadFilterKind.entries.forEach { selected ->
                val hidden = ContentFilterSettings(hiddenTypes = persistentSetOf(selected)).hidesThread(thread)
                if (selected == kind) assertTrue(hidden) else assertFalse(hidden)
            }
        }
    }

    @Test
    fun textAndAmbiguousFlagsDoNotHideNormalPosts() {
        val lottery = ContentFilterSettings(hiddenTypes = persistentSetOf(ThreadFilterKind.Lottery))
        assertFalse(lottery.hidesThread(ThreadInfo(title = "今天的开奖消息和抽奖结果")))
        assertFalse(lottery.hidesThread(ThreadInfo(thread_type = 76, title = "普通活动")))
        val promotions = ContentFilterSettings(hiddenTypes = persistentSetOf(ThreadFilterKind.Promotion))
        assertTrue(promotions.hidesThread(ThreadInfo(is_tiebaplus_ad = "1")))
        assertFalse(promotions.hidesThread(ThreadInfo(item = Item())))
    }

    @Test
    fun replyLevelKeepsFloorOneAuthorSelfAndLookupTargets() {
        val filters = ContentFilterSettings(minReplyLevel = 5)
        val reply = Post(id = 25L, floor = 3, author_id = 7L, author = User(id = 7L, level_id = 4))
        assertTrue(filters.foldsReply(reply, threadAuthorId = 1L, selfId = 2L))
        assertFalse(filters.foldsReply(reply.copy(floor = 1), threadAuthorId = 1L, selfId = 2L))
        assertFalse(filters.foldsReply(reply, threadAuthorId = 7L, selfId = 2L))
        assertFalse(filters.foldsReply(reply, threadAuthorId = 1L, selfId = 7L))
        assertFalse(filters.foldsReply(reply, threadAuthorId = 1L, selfId = 2L, keepPostId = 25L))
        assertFalse(filters.foldsReply(reply.copy(author = null), threadAuthorId = 1L, selfId = 2L))
        assertFalse(filters.foldsReply(reply.copy(author = User(id = 7L, level_id = 5)), threadAuthorId = 1L, selfId = null))
        assertFalse(ContentFilterSettings().foldsReply(reply, threadAuthorId = 1L, selfId = null))
    }

    @Test
    fun nestedRepliesUseAuthorFallbackAndNeverFoldUnknownLevel() {
        val filters = ContentFilterSettings(minReplyLevel = 5)
        val reply = SubPostList(id = 31L, author = User(id = 9L, level_id = 2))
        assertTrue(filters.foldsReply(reply, threadAuthorId = 1L, selfId = 2L))
        assertFalse(filters.foldsReply(reply, threadAuthorId = 9L, selfId = 2L))
        assertFalse(filters.foldsReply(reply, threadAuthorId = 1L, selfId = 9L))
        assertFalse(filters.foldsReply(reply, threadAuthorId = 1L, selfId = 2L, keepPostId = 31L))
        assertFalse(filters.foldsReply(reply.copy(author = User(id = 9L)), threadAuthorId = 1L, selfId = null))
    }
}
