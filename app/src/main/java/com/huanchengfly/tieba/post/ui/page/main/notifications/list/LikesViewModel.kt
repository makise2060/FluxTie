package com.huanchengfly.tieba.post.ui.page.main.notifications.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.protos.agreeMe.AgreeItem
import com.huanchengfly.tieba.post.api.models.protos.agreeMe.AgreeMeResponseData
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

data class LikesUiState(
    val accountUid: String? = null,
    val data: List<AgreeItem> = emptyList(),
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val error: Throwable? = null,
)

@HiltViewModel
class LikesViewModel @Inject constructor() : ViewModel() {
    val state = MutableStateFlow(LikesUiState())
    private var accountUid: String? = null
    private var nextId = 0L
    private var requestedIds = emptySet<Long>()
    private var request: Job? = null

    fun setAccount(uid: String?) {
        if (accountUid == uid) return
        accountUid = uid
        request?.cancel()
        nextId = 0L
        requestedIds = emptySet()
        state.value = LikesUiState(accountUid = uid)
        if (uid != null) refresh()
    }

    fun refresh() = load(afterId = 0L, refreshing = true)

    fun loadMore() {
        val current = state.value
        if (current.data.isNotEmpty() && current.hasMore && !current.isLoadingMore && !current.isRefreshing) {
            load(afterId = nextId, refreshing = false)
        }
    }

    private fun load(afterId: Long, refreshing: Boolean) {
        val uid = accountUid ?: return
        if (request?.isActive == true) return
        state.value = state.value.copy(isRefreshing = refreshing, isLoadingMore = !refreshing, error = null)
        request = viewModelScope.launch {
            try {
                val page = TiebaApi.getInstance().agreeMeFlow(afterId).firstOrNull()?.data_
                    ?: error("点赞列表没有响应数据")
                if (accountUid != uid) return@launch
                val raw = page.agree_list
                val rawLastId = raw.lastOrNull()?.id ?: 0L
                val advances = rawLastId > afterId
                val filtered = page.visibleLikes()
                val existing = if (refreshing) emptyList() else state.value.data
                val pageItems = if (refreshing) filtered else filtered.filterNot { it.id in requestedIds }
                val uniqueRawIds = raw.map { it.id }.filter { it > 0 }.toSet()
                requestedIds = if (refreshing) uniqueRawIds else requestedIds + uniqueRawIds
                nextId = rawLastId.takeIf { advances } ?: afterId
                state.value = state.value.copy(
                    data = (existing + pageItems).distinctBy { it.id },
                    isRefreshing = false,
                    isLoadingMore = false,
                    hasMore = page.has_more == 1 && advances,
                    error = null,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (accountUid == uid) state.value = state.value.copy(isRefreshing = false, isLoadingMore = false, error = error)
            }
        }
    }
}

internal fun AgreeMeResponseData.visibleLikes(): List<AgreeItem> = agree_list.filter {
    it.id > 0L && it.thread_info?.id?.takeIf { id -> id > 0L } != null &&
        it.post_info?.id?.takeIf { id -> id > 0L } != null && it.agreeer != null
}
