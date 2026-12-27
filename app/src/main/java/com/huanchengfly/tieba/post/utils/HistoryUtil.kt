package com.huanchengfly.tieba.post.utils

import androidx.compose.runtime.staticCompositionLocalOf
import com.huanchengfly.tieba.post.models.database.History
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val LocalReadThreadIds = staticCompositionLocalOf<Set<Long>> { emptySet() }

object HistoryUtil {
    const val PAGE_SIZE = 100
    const val TYPE_FORUM = 1
    const val TYPE_THREAD = 2

    suspend fun deleteAll() {
        DatabaseUtil.deleteAllHistory()
    }

    suspend fun saveHistory(history: History) {
        DatabaseUtil.upsertHistory(history)
    }

    suspend fun getAll(): List<History> = DatabaseUtil.getAllHistory()

    suspend fun get(type: Int, page: Int, query: String = ""): List<History> {
        val normalizedQuery = normalizeQuery(query)
        return DatabaseUtil.getHistoryByType(
            type = type,
            pageSize = PAGE_SIZE,
            offset = page * PAGE_SIZE,
            keyword = normalizedQuery,
        ).filter { matchesSearchQuery(it, normalizedQuery) }
    }

    fun normalizeQuery(query: String): String =
        query.trim().replace(Regex("\\s+"), " ")

    fun matchesSearchQuery(history: History, query: String): Boolean {
        val normalizedQuery = normalizeQuery(query)
        if (normalizedQuery.isBlank()) return true
        return sequenceOf(history.title, history.username, history.data, history.extras)
            .filterNotNull()
            .any { it.contains(normalizedQuery, ignoreCase = true) }
    }

    fun getFlow(type: Int, page: Int): Flow<List<History>> =
        DatabaseUtil.getHistoryFlowByType(type, PAGE_SIZE, page * PAGE_SIZE)

    fun getThreadIdsFlow(): Flow<Set<Long>> =
        DatabaseUtil.getHistoryDataFlowByType(TYPE_THREAD).map(::threadIds)

    fun threadIds(data: List<String>): Set<Long> =
        data.mapNotNull(String::toLongOrNull).toSet()
}
