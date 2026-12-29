package com.huanchengfly.tieba.post.ui.page.history.list

import com.huanchengfly.tieba.post.models.database.History
import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryPresentationStateTest {
    @Test fun refreshStartsLoadingAndClearsThePreviousError() {
        val previous = HistoryListUiState(isRefreshing = false, error = IOException("读取失败"))
        val next = HistoryListPartialChange.Refresh.Start.reduce(previous)
        assertTrue(next.isRefreshing)
        assertNull(next.error)
    }

    @Test fun aFailedReadStopsLoadingAndKeepsExistingRecords() {
        val record = History(id = 1, title = "已读取的记录")
        val failure = IOException("读取失败")
        val next = HistoryListPartialChange.Refresh.Failure(failure).reduce(HistoryListUiState(todayHistoryData = listOf(record)))
        assertFalse(next.isRefreshing)
        assertSame(failure, next.error)
        assertEquals(listOf(record), next.todayHistoryData)
    }

    @Test fun aSuccessfulEmptyReadCanDisplayTheEmptyState() {
        val next = HistoryListPartialChange.Refresh.Success(emptyList(), emptyList(), false).reduce(HistoryListUiState(error = IOException("读取失败"), currentPage = 3))
        assertFalse(next.isRefreshing)
        assertFalse(next.hasMore)
        assertNull(next.error)
        assertEquals(0, next.currentPage)
        assertTrue(next.todayHistoryData.isEmpty())
    }

    @Test fun clearingRecordsAlsoResetsLoadingAndFailure() {
        val previous = HistoryListUiState(error = IOException("读取失败"), isLoadingMore = true, todayHistoryData = listOf(History(id = 1)))
        val next = HistoryListPartialChange.DeleteAll.reduce(previous)
        assertFalse(next.isRefreshing)
        assertFalse(next.isLoadingMore)
        assertFalse(next.hasMore)
        assertNull(next.error)
        assertTrue(next.todayHistoryData.isEmpty())
    }
}
