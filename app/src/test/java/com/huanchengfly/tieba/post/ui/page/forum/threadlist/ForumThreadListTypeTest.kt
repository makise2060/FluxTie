package com.huanchengfly.tieba.post.ui.page.forum.threadlist

import com.huanchengfly.tieba.post.ui.page.forum.resolveInitialForumTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForumThreadListTypeTest {
    @Test
    fun hot_alwaysUsesSortType3_regardlessOfUserSetting() {
        assertEquals(3, ForumThreadListType.Hot.resolveSortType(0))
        assertEquals(3, ForumThreadListType.Hot.resolveSortType(1))
        assertEquals(3, ForumThreadListType.Hot.resolveSortType(6))
    }

    @Test
    fun latest_passesUserSortTypeThrough() {
        assertEquals(0, ForumThreadListType.Latest.resolveSortType(0))
        assertEquals(1, ForumThreadListType.Latest.resolveSortType(1))
    }

    @Test
    fun good_alwaysUsesMinusOne() {
        assertEquals(-1, ForumThreadListType.Good.resolveSortType(0))
        assertEquals(-1, ForumThreadListType.Good.resolveSortType(1))
    }

    @Test
    fun resolveHasMore_allowsNextPageWhenServerHasMoreOrPendingIdsExist() {
        assertTrue(ForumThreadListType.Hot.resolveHasMore(serverHasMore = true))
        assertFalse(ForumThreadListType.Hot.resolveHasMore(serverHasMore = false))
        assertTrue(ForumThreadListType.Latest.resolveHasMore(serverHasMore = false, pendingThreadIdsCount = 30))
        assertTrue(ForumThreadListType.Good.resolveHasMore(serverHasMore = true, pendingThreadIdsCount = 0))
        assertFalse(ForumThreadListType.Latest.resolveHasMore(serverHasMore = false, pendingThreadIdsCount = 0))
    }

    @Test
    fun resolveLoadMoreHasMore_stopsOnDuplicatePageWithZeroNewThreads() {
        // 热门或最新遇到服务端返回全重复页（addedCount == 0）且无待拉 threadIds 时自动收尾
        assertFalse(resolveLoadMoreHasMore(rawHasMore = true, addedCount = 0, remainingThreadIdsCount = 0))
        // 有新增帖子且 rawHasMore = true 时继续翻页（例如热门第 2 页新增 30 条）
        assertTrue(resolveLoadMoreHasMore(rawHasMore = true, addedCount = 30, remainingThreadIdsCount = 0))
        // 即使某批 threadIds 过滤后新增为 0，只要后面还有未消费 threadIds 就不能提前到底
        assertTrue(resolveLoadMoreHasMore(rawHasMore = false, addedCount = 0, remainingThreadIdsCount = 15))
        // 服务端明确无更多且无剩余 threadIds
        assertFalse(resolveLoadMoreHasMore(rawHasMore = false, addedCount = 10, remainingThreadIdsCount = 0))
    }

    @Test
    fun resolveInitialForumTab_defaultsToLatestEvenWhenHotTabExists() {
        // 有热门 tab（hot=0, latest=1, good=2, general=3..6），首次进入（lastTab=-1）必须落「最新」(1)
        assertEquals(1, resolveInitialForumTab(lastTab = -1, latestIndex = 1, totalPageCount = 7))
        // 无热门 tab（latest=0, good=1），首次进入落「最新」(0)
        assertEquals(0, resolveInitialForumTab(lastTab = -1, latestIndex = 0, totalPageCount = 2))
        // 记住用户主动切去「热门」(0)
        assertEquals(0, resolveInitialForumTab(lastTab = 0, latestIndex = 1, totalPageCount = 7))
        // 记住自定义分区(4)
        assertEquals(4, resolveInitialForumTab(lastTab = 4, latestIndex = 1, totalPageCount = 7))
        // 记忆越界（板块减少）时安全回退到「最新」
        assertEquals(1, resolveInitialForumTab(lastTab = 9, latestIndex = 1, totalPageCount = 4))
    }
}
