package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.api.models.protos.PbContent
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ThreadReadingTest {
    @Test
    fun snapshotUsesOnlyMatchingThreadAndKnownText() {
        val thread = ThreadInfo(
            id = 12L, title = " 标题 ", forumName = "示例", author = User(name = "用户名", nameShow = "昵称"),
            richAbstract = listOf(PbContent(type = 3, text = "不是文字"), PbContent(type = 0, text = "摘要")),
        )
        assertNull(thread.entryPreview(14L))
        assertEquals(ThreadEntryPreview("标题", "昵称", "示例", "摘要"), thread.entryPreview(12L))
        assertNull(ThreadInfo(threadId = 12L).entryPreview(12L))
    }

    @Test
    fun stepsSkipUnloadedFloorsWithoutWrapping() {
        val floors = listOf(14, 1, 4, 8)
        assertEquals(4, floorStep(floors, 8, forward = false))
        assertEquals(14, floorStep(floors, 8, forward = true))
        assertNull(floorStep(floors, 1, forward = false))
        assertNull(floorStep(floors, 14, forward = true))
    }
}
