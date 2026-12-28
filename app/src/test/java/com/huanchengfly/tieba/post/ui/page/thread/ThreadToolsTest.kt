package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.api.models.protos.PbContent
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.User
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class ThreadToolsTest {
    @Test
    fun findsLoadedFloorsAndSubReplyIdsWithoutMatchingUnknownTargets() {
        val nestedReply = ThreadToolSubPost(301L, 3L, "访客", 3600L, richText("关键语句"))
        val document = sampleDocument(listOf(samplePost(201L, 2, 2L, "这里也有关键语句", listOf(nestedReply))))
        assertEquals(ThreadToolLocation(101L, 1, isFirstPost = true), document.findFloor(1))
        assertEquals(ThreadToolLocation(201L, 2, isFirstPost = false, subPostId = 301L), document.findPostId(301L))
        assertEquals(listOf(null, 301L), document.search("关键语句").map { it.subPostId })
        assertTrue(document.search("关键语句", onlyAuthor = true).isEmpty())
        assertNull(document.findFloor(999))
        assertNull(document.findPostId(0L))
    }

    @Test
    fun prefersLoadedFloorOverDuplicateSnapshotAndExcludesTheFirstFloorFromReplies() {
        val firstPost = Post(id = 101L, floor = 1, author_id = 1L)
        val reply = Post(id = 201L, floor = 2, author_id = 2L, title = "实况")
        val document = buildThreadToolDocument(42L, "标题", "测试吧", User(id = 1L), firstPost,
            posts = listOf(firstPost, reply), latestPosts = listOf(reply.copy(title = "重复")))
        assertEquals(1, document.loadedFirstPostCount)
        assertEquals(1, document.loadedReplyCount)
        assertTrue(document.search("重复").isEmpty())
        assertEquals(201L, document.search("实况").single().postId)
    }

    @Test
    fun markdownEscapesMarkupKeepsRemoteImageAndLimitsAuthorScope() {
        val rich = parseThreadRichContent(listOf(
            PbContent(type = 0, text = "[文字]&lt;标签&gt;"),
            PbContent(type = 3, originSrc = "https://example.test/图(1).png"),
        ))
        val authorPost = samplePost(201L, 2, 1L, "").copy(content = rich)
        val otherPost = samplePost(202L, 3, 2L, "只在全部导出展示")
        val document = sampleDocument(listOf(authorPost, otherPost))
        val markdown = document.buildMarkdown(ThreadExportScope.THREAD_AUTHOR_ONLY)
        assertTrue(markdown.contains("https://example.test/图%281%29.png"))
        assertTrue(markdown.contains(Char(92).toString() + "[文字"))
        assertFalse(markdown.contains("<标签>"))
        assertFalse(markdown.contains("只在全部导出展示"))
        assertTrue(document.buildMarkdown(ThreadExportScope.ALL_LOADED).contains("只在全部导出展示"))
    }

    @Test
    fun statsDeduplicateUsersAndCountOnlyReplyTimeInTheSelectedTimeZone() {
        val nested = ThreadToolSubPost(301L, 2L, "", 7200L, richText("回复"))
        val hot = samplePost(201L, 2, 2L, "回复", listOf(nested)).copy(timeSeconds = 7200L, agreeCount = 8L)
        val anonymous = samplePost(202L, 3, 0L, "回复").copy(timeSeconds = 0L, authorName = "")
        val stats = sampleDocument(listOf(hot, anonymous)).calculateThreadStats(timeZone = TimeZone.getTimeZone("GMT+08:00"))
        assertEquals(2, stats.participantCount)
        assertEquals(1, stats.missingAuthorCount)
        assertEquals(2, stats.hourlyCounts[10])
        assertEquals(1, stats.missingTimeCount)
        assertEquals(201L, stats.hotFloors.first().postId)
    }

    private fun sampleDocument(replies: List<ThreadToolPost>) = ThreadToolDocument(
        42L, "标题", "测试吧", 1L, "楼主", false,
        samplePost(101L, 1, 1L, "主楼").copy(isFirstPost = true), replies,
    )

    private fun samplePost(id: Long, floor: Int, authorId: Long, text: String, subPosts: List<ThreadToolSubPost> = emptyList()) =
        ThreadToolPost(id, floor, authorId, "作者" + authorId, 3600L, richText(text), 0L, false, false, false, subPosts)

    private fun richText(text: String) = ThreadToolRichContent(text, text)
}
