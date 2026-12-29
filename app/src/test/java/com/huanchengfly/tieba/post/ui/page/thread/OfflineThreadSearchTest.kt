package com.huanchengfly.tieba.post.ui.page.thread

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineThreadSearchTest {
    private val snapshot = OfflineThreadSnapshot(entryId = "thread-1", threadId = 1, title = "Compose 阅读记录", forumName = "客户端", authorName = "测试作者", savedAtMillis = 1)

    @Test fun emptyQueriesKeepEverySavedThread() { assertTrue(matchesOfflineThread(snapshot, "   ")) }
    @Test fun titleAuthorAndForumAreAllSearchable() {
        assertTrue(matchesOfflineThread(snapshot, "compose"))
        assertTrue(matchesOfflineThread(snapshot, " 作者 "))
        assertTrue(matchesOfflineThread(snapshot, "客户端"))
    }
    @Test fun unrelatedKeywordsDoNotMatch() { assertFalse(matchesOfflineThread(snapshot, "没有的关键词")) }
}
