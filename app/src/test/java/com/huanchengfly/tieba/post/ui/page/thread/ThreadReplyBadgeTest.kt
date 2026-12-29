package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.Post
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThreadReplyBadgeTest {
    @Test
    fun serverFlagsKeepTheirDistinctLabels() {
        assertEquals(R.string.tag_hot_reply, replyBadgeLabel(Post(floor = 2, is_hot_post = 1)))
        assertEquals(R.string.tag_top_agree_reply, replyBadgeLabel(Post(floor = 2, is_top_agree_post = 1)))
        assertEquals(R.string.tag_wonderful_reply, replyBadgeLabel(Post(floor = 2, is_wonderful_post = 1)))
    }

    @Test
    fun aReplyUsesOnlyTheHighestPriorityFlag() {
        val reply = Post(floor = 8, is_hot_post = 1, is_top_agree_post = 1, is_wonderful_post = 1)
        assertEquals(R.string.tag_hot_reply, replyBadgeLabel(reply))
        assertEquals(R.string.tag_top_agree_reply, replyBadgeLabel(reply.copy(is_hot_post = 0)))
    }

    @Test
    fun firstFloorAndUnmarkedRepliesHaveNoBadge() {
        assertNull(replyBadgeLabel(Post(floor = 1, is_hot_post = 1)))
        assertNull(replyBadgeLabel(Post(is_top_agree_post = 1)))
        assertNull(replyBadgeLabel(Post(floor = 2)))
    }

    @Test
    fun disablesAllReplyBadgesWhenPreferenceTurnedOff() {
        assertNull(replyBadgeLabel(Post(floor = 2, is_hot_post = 1), showHotReplyBadge = false))
        assertNull(replyBadgeLabel(Post(floor = 2, is_top_agree_post = 1), showHotReplyBadge = false))
        assertNull(replyBadgeLabel(Post(floor = 2, is_wonderful_post = 1), showHotReplyBadge = false))
    }
}
