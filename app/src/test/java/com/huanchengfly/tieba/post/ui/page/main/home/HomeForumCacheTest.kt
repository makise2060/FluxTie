package com.huanchengfly.tieba.post.ui.page.main.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeForumCacheTest {
    @Test
    fun snapshotOnlyWorksForItsOwnerAndDoesNotRestoreYesterdaySignStatus() {
        val forum = HomeUiState.Forum("https://example.org/avatar", "42", "关注吧", true, "7", 100)
        val bytes = encodeHomeForumSnapshot("101", listOf(forum))

        assertEquals(listOf(forum.copy(isSign = false)), decodeHomeForumSnapshot("101", bytes))
        assertNull(decodeHomeForumSnapshot("202", bytes))
    }

    @Test
    fun corruptSnapshotDoesNotBlockRefresh() {
        assertNull(decodeHomeForumSnapshot("101", "{invalid".encodeToByteArray()))
        assertEquals(emptyList<HomeUiState.Forum>(), decodeHomeForumSnapshot("101", encodeHomeForumSnapshot("101", emptyList())))
    }
}
