package com.huanchengfly.tieba.post.ui.page.main.notifications.list

import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.agreeMe.AgreeItem
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class LikeGroupsTest {
    @Test
    fun combinesSameTargetInLocalDayWithoutCountingDuplicatePeople() {
        val events = listOf(event(5L, sender = 1L), event(4L, sender = 2L), event(3L, sender = 1L))
        val group = groupLikes(events, TimeZone.getTimeZone("UTC")).single()
        assertEquals(3, group.events.size)
        assertEquals(listOf(1L, 2L), group.participants.map { it.agreeer?.id })
    }

    @Test
    fun separatesDifferentTargetsAndAppliesTheLocalMidnight() {
        val before = event(5L, time = 57_599)
        val after = event(4L, time = 57_600)
        assertEquals(1, groupLikes(listOf(before, after), TimeZone.getTimeZone("UTC")).size)
        assertEquals(2, groupLikes(listOf(before, after), TimeZone.getTimeZone("GMT+08:00")).size)
        assertEquals(2, groupLikes(listOf(before, before.copy(id = 3L, post_info = Post(id = 8L)))).size)
        assertEquals(2, groupLikes(listOf(before, before.copy(id = 3L, type = 2))).size)
    }

    private fun event(id: Long, sender: Long = 1L, time: Int = 57_600) = AgreeItem(
        id = id, time = time, thread_info = ThreadInfo(id = 3L), post_info = Post(id = 6L), agreeer = User(id = sender),
    )
}
