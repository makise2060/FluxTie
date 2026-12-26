package com.huanchengfly.tieba.post.ui.page.main.explore.hot

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.RankedForum
import com.huanchengfly.tieba.post.api.models.RankedThread
import com.huanchengfly.tieba.post.api.models.protos.topicList.NewTopicList
import com.huanchengfly.tieba.post.api.retrofit.RetrofitTiebaApi
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.wrapImmutable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.PersistentList
import kotlinx.collections.immutable.PersistentMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toPersistentList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HotViewModel @Inject constructor() : ViewModel() {
    private val requests = mutableMapOf<String, Job>()
    private val state = MutableStateFlow(HotUiState())
    private val errors = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    internal val uiState = state.asStateFlow()
    internal val actionErrors = errors.asSharedFlow()

    internal fun setAccount(uid: String?) {
        if (state.value.accountUid == uid) return
        requests.values.forEach { it.cancel() }
        requests.clear()
        state.value = HotUiState(accountUid = uid)
    }

    internal fun topics(refresh: Boolean = false) = load(
        key = "topics",
        refresh = refresh,
        current = { state.value.topics },
        update = { state.value = state.value.copy(topics = it) },
    ) {
        RankSection(items = TiebaApi.getInstance().topicListFlow().first().data_?.topic_list
            .orEmpty().filter { it.topic_id > 0L && it.topic_name.isNotBlank() }
            .distinctBy { it.topic_id }.map { it.wrapImmutable() }.toPersistentList())
    }

    internal fun threads(metric: ThreadMetric, refresh: Boolean = false) = load(
        key = metric.code,
        refresh = refresh,
        current = { state.value.threads[metric] ?: RankSection() },
        update = { state.value = state.value.copy(threads = state.value.threads.put(metric, it)) },
    ) {
        val tab = RetrofitTiebaApi.WEB_RANKING_TIEBA_API
            .threadRankingFlow(RetrofitTiebaApi.rankingQuery(metric.code)).first().tab(metric.code)
        RankSection(items = tab.rankedThreads().toPersistentList(), rule = tab.sortRule.orEmpty())
    }

    internal fun forums(metric: ForumMetric, refresh: Boolean = false) = load(
        key = metric.code,
        refresh = refresh,
        current = { state.value.forums[metric] ?: RankSection() },
        update = { state.value = state.value.copy(forums = state.value.forums.put(metric, it)) },
    ) {
        val tab = RetrofitTiebaApi.WEB_RANKING_TIEBA_API
            .forumRankingFlow(RetrofitTiebaApi.rankingQuery(metric.code)).first().tab(metric.code)
        RankSection(items = tab.rankedForums().toPersistentList(), rule = tab.sortRule.orEmpty())
    }

    private fun <Item> load(
        key: String,
        refresh: Boolean,
        current: () -> RankSection<Item>,
        update: (RankSection<Item>) -> Unit,
        request: suspend () -> RankSection<Item>,
    ) {
        val previous = current()
        if (requests[key]?.isActive == true || (!refresh && previous.requested)) return
        update(previous.copy(requested = true, loading = true, failed = false))
        requests[key] = viewModelScope.launch {
            try {
                update(request().copy(requested = true))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                update(previous.copy(requested = true, failed = true, loading = false))
            }
        }
    }

    internal fun agree(item: RankedThread) {
        if (item.firstPostId <= 0 || state.value.accountUid == null) return
        val key = "agree:${item.id}"
        if (requests[key]?.isActive == true) return
        val previous = state.value.agreements[item.id]
        val agreed = previous ?: item.agreed
        val api = TiebaApi.getInstance()
        state.value = state.value.copy(agreements = state.value.agreements.put(item.id, !agreed))
        requests[key] = viewModelScope.launch {
            try {
                api.opAgreeFlow(item.id.toString(), item.firstPostId.toString(), if (agreed) 1 else 0, objType = 3).first()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                val agreements = state.value.agreements
                state.value = state.value.copy(agreements = if (previous == null) agreements.remove(item.id) else agreements.put(item.id, previous))
                errors.tryEmit(Unit)
            }
        }
    }

    internal fun follow(item: RankedForum, tbs: String) {
        if (state.value.accountUid == null) return
        val key = "follow:${item.id}"
        if (requests[key]?.isActive == true) return
        val previous = state.value.follows[item.id]
        val followed = previous ?: item.followed
        val api = TiebaApi.getInstance()
        state.value = state.value.copy(follows = state.value.follows.put(item.id, !followed))
        requests[key] = viewModelScope.launch {
            try {
                if (followed) api.unlikeForumFlow(item.id.toString(), item.name, tbs).first()
                else api.likeForumFlow(item.id.toString(), item.name, tbs).first()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                val follows = state.value.follows
                state.value = state.value.copy(follows = if (previous == null) follows.remove(item.id) else follows.put(item.id, previous))
                errors.tryEmit(Unit)
            }
        }
    }
}

internal data class RankSection<Item>(
    val items: PersistentList<Item> = persistentListOf(),
    val rule: String = "",
    val requested: Boolean = false,
    val loading: Boolean = false,
    val failed: Boolean = false,
)

internal data class HotUiState(
    val accountUid: String? = null,
    val topics: RankSection<ImmutableHolder<NewTopicList>> = RankSection(),
    val threads: PersistentMap<ThreadMetric, RankSection<RankedThread>> = persistentMapOf(),
    val forums: PersistentMap<ForumMetric, RankSection<RankedForum>> = persistentMapOf(),
    val agreements: PersistentMap<Long, Boolean> = persistentMapOf(),
    val follows: PersistentMap<Long, Boolean> = persistentMapOf(),
)
