package com.huanchengfly.tieba.post.ui.page.main.home

import android.database.SQLException
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.CommonResponse
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.arch.BaseViewModel
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.arch.PartialChange
import com.huanchengfly.tieba.post.arch.PartialChangeProducer
import com.huanchengfly.tieba.post.arch.UiEvent
import com.huanchengfly.tieba.post.arch.UiIntent
import com.huanchengfly.tieba.post.arch.UiState
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.ui.page.main.latestAccountRequests
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AutoSignDashboard
import com.huanchengfly.tieba.post.utils.SignCounts
import com.huanchengfly.tieba.post.utils.SignForumFilter
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.huanchengfly.tieba.post.utils.FollowedForumsCache
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transform
import kotlinx.serialization.Serializable

@Stable
class HomeViewModel : BaseViewModel<HomeUiIntent, HomePartialChange, HomeUiState, HomeUiEvent>() {
    override fun createInitialState(): HomeUiState = HomeUiState()

    override fun createPartialChangeProducer(): PartialChangeProducer<HomeUiIntent, HomePartialChange, HomeUiState> =
        HomePartialChangeProducer

    override fun dispatchEvent(partialChange: HomePartialChange): UiEvent? =
        when (partialChange) {
            is HomePartialChange.TopForums.Delete.Failure -> CommonUiEvent.Toast(partialChange.errorMessage)
            is HomePartialChange.TopForums.Add.Failure -> CommonUiEvent.Toast(partialChange.errorMessage)
            is HomePartialChange.Unfollow.Failure -> CommonUiEvent.Toast(partialChange.errorMessage)
            is HomePartialChange.Refresh.Failure -> CommonUiEvent.Toast(partialChange.error.getErrorMessage())
            else -> null
        }

    object HomePartialChangeProducer :
        PartialChangeProducer<HomeUiIntent, HomePartialChange, HomeUiState> {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun toPartialChangeFlow(intentFlow: Flow<HomeUiIntent>): Flow<HomePartialChange> =
            AccountUtil.activeUidChanges.latestAccountRequests { uid ->
                flow {
                    emit(HomePartialChange.AccountChanged(uid))
                    if (uid == null) return@flow
                    val cached = HomeForumCache.read(App.INSTANCE.cacheDir, uid)
                    if (!cached.isNullOrEmpty()) {
                        val pinned = try {
                            findPinnedForums(cached)
                        } catch (_: SQLException) {
                            emptyList()
                        }
                        emit(HomePartialChange.CachedForums(cached, pinned))
                    }
                    emitAll(merge(
                        intentFlow.filterIsInstance<HomeUiIntent.Refresh>()
                            .onStart { emit(HomeUiIntent.Refresh) }
                            .flatMapLatest { produceRefreshPartialChangeFlow(uid) },
                        HistoryUtil.getFlow(HistoryUtil.TYPE_FORUM, 0)
                            .map<List<History>, HomePartialChange> { HomePartialChange.RefreshHistory(it) }
                            .catch { },
                        intentFlow.filterIsInstance<HomeUiIntent.TopForums.Delete>()
                            .flatMapConcat { it.toPartialChangeFlow() },
                        intentFlow.filterIsInstance<HomeUiIntent.TopForums.Add>()
                            .flatMapConcat { it.toPartialChangeFlow() },
                        intentFlow.filterIsInstance<HomeUiIntent.Unfollow>()
                            .flatMapConcat { it.toPartialChangeFlow(uid) },
                        intentFlow.filterIsInstance<HomeUiIntent.ToggleHistory>()
                            .flatMapConcat { it.toPartialChangeFlow() },
                    ))
                }
            }

        private fun produceRefreshPartialChangeFlow(uid: String): Flow<HomePartialChange.Refresh> =
            TiebaApi.getInstance().allForumGuideFlow()
                .transform<_, HomePartialChange.Refresh> { forumGuideBean ->
                    val allLikeForums = forumGuideBean.likeForum
                    val forums = allLikeForums.distinctBy { it.forumId }.map {
                        HomeUiState.Forum(
                            it.avatar, it.forumId.toString(), it.forumName, it.isSign == 1,
                            it.levelId.toString(), it.hotNum,
                        )
                    }

                    if (AccountUtil.currentAccount?.uid == uid) {
                        val skipped = SignForumFilter.parse(App.INSTANCE.appPreferences.oksignForumBlacklist)
                        val included = forums.filterNot { SignForumFilter.normalize(it.forumName) in skipped }
                        AutoSignDashboard.recordKnownCounts(App.INSTANCE, uid, SignCounts.normalized(included.size, included.count { it.isSign }, 0))
                    }
                    FollowedForumsCache.updateAll(uid, allLikeForums)
                    emit(HomePartialChange.Refresh.Success(forums, findPinnedForums(forums)))
                    HomeForumCache.write(App.INSTANCE.cacheDir, uid, forums)
                }
                .onStart { emit(HomePartialChange.Refresh.Start) }
                .catch { emit(HomePartialChange.Refresh.Failure(it)) }

        private suspend fun findPinnedForums(forums: List<HomeUiState.Forum>): List<HomeUiState.Forum> {
            val pinnedIds = DatabaseUtil.getTopForums().map { it.forumId }.toHashSet()
            return forums.filter { it.forumId in pinnedIds }
        }

        private fun HomeUiIntent.TopForums.Delete.toPartialChangeFlow() =
            flow<HomePartialChange.TopForums.Delete> {
                DatabaseUtil.deleteTopForum(forumId)
                emit(HomePartialChange.TopForums.Delete.Success(forumId))
            }.flowOn(Dispatchers.IO)
                .catch { emit(HomePartialChange.TopForums.Delete.Failure(it.getErrorMessage())) }

        private fun HomeUiIntent.TopForums.Add.toPartialChangeFlow() =
            flow<HomePartialChange.TopForums.Add> {
                DatabaseUtil.addTopForum(forum.forumId)
                emit(HomePartialChange.TopForums.Add.Success(forum))
            }.flowOn(Dispatchers.IO)
                .catch { emit(HomePartialChange.TopForums.Add.Failure(it.getErrorMessage())) }

        private fun HomeUiIntent.Unfollow.toPartialChangeFlow(uid: String) =
            flow<HomePartialChange.Unfollow> {
                val tbs = AccountUtil.getLoginInfo()?.takeIf { it.uid == uid }?.tbs
                if (tbs.isNullOrBlank()) {
                    emit(HomePartialChange.Unfollow.Failure("未登录"))
                    return@flow
                }
                emitAll(
                    TiebaApi.getInstance()
                        .unlikeForumFlow(forumId, forumName, tbs)
                        .map<CommonResponse, HomePartialChange.Unfollow> {
                            HomeForumCache.remove(App.INSTANCE.cacheDir, uid, forumId)
                            HomePartialChange.Unfollow.Success(forumId)
                        }
                )
            }
                .flowOn(Dispatchers.IO)
                .catch { emit(HomePartialChange.Unfollow.Failure(it.getErrorMessage())) }

        private fun HomeUiIntent.ToggleHistory.toPartialChangeFlow() =
            flowOf(HomePartialChange.ToggleHistory(!currentExpand))
    }
}

sealed interface HomeUiIntent : UiIntent {
    data object Refresh : HomeUiIntent

    data class Unfollow(val forumId: String, val forumName: String) : HomeUiIntent

    sealed interface TopForums : HomeUiIntent {
        data class Delete(val forumId: String) : TopForums

        data class Add(val forum: HomeUiState.Forum) : TopForums
    }

    data class ToggleHistory(val currentExpand: Boolean) : HomeUiIntent
}

sealed interface HomePartialChange : PartialChange<HomeUiState> {
    data class AccountChanged(val uid: String?) : HomePartialChange {
        override fun reduce(oldState: HomeUiState): HomeUiState = HomeUiState(accountUid = uid, isLoading = uid != null)
    }

    data class CachedForums(
        val forums: List<HomeUiState.Forum>,
        val topForums: List<HomeUiState.Forum>,
    ) : HomePartialChange {
        override fun reduce(oldState: HomeUiState): HomeUiState = oldState.copy(
            hasLoaded = true,
            forums = forums.toImmutableList(),
            topForums = topForums.toImmutableList(),
        )
    }

    sealed class Unfollow : HomePartialChange {
        override fun reduce(oldState: HomeUiState): HomeUiState =
            when (this) {
                is Success -> {
                    oldState.copy(
                        forums = oldState.forums.filterNot { it.forumId == forumId }
                            .toImmutableList(),
                        topForums = oldState.topForums.filterNot { it.forumId == forumId }
                            .toImmutableList(),
                    )
                }

                is Failure -> oldState
            }

        data class Success(val forumId: String) : Unfollow()

        data class Failure(val errorMessage: String) : Unfollow()
    }

    sealed class Refresh : HomePartialChange {
        override fun reduce(oldState: HomeUiState): HomeUiState =
            when (this) {
                is Success -> oldState.copy(
                    isLoading = false,
                    hasLoaded = true,
                    forums = forums.toImmutableList(),
                    topForums = topForums.toImmutableList(),
                    error = null
                )

                is Failure -> oldState.copy(isLoading = false, hasLoaded = true, error = error)
                Start -> oldState.copy(isLoading = true)
            }

        data object Start : Refresh()

        data class Success(
            val forums: List<HomeUiState.Forum>,
            val topForums: List<HomeUiState.Forum>,
        ) : Refresh()

        data class Failure(
            val error: Throwable,
        ) : Refresh()
    }

    data class RefreshHistory(val historyForums: List<History>) : HomePartialChange {
        override fun reduce(oldState: HomeUiState): HomeUiState =
            oldState.copy(historyForums = historyForums.toImmutableList())
    }

    sealed interface TopForums : HomePartialChange {
        sealed interface Delete : HomePartialChange {
            override fun reduce(oldState: HomeUiState): HomeUiState =
                when (this) {
                    is Success -> oldState.copy(topForums = oldState.topForums.filterNot { it.forumId == forumId }
                        .toImmutableList())

                    is Failure -> oldState
                }

            data class Success(val forumId: String) : Delete

            data class Failure(val errorMessage: String) : Delete
        }

        sealed interface Add : HomePartialChange {
            override fun reduce(oldState: HomeUiState): HomeUiState =
                when (this) {
                    is Success -> {
                        val topForumsId = oldState.topForums.map { it.forumId }.toMutableList()
                        topForumsId.add(forum.forumId)
                        oldState.copy(
                            topForums = oldState.forums.filter { topForumsId.contains(it.forumId) }
                                .toImmutableList()
                        )
                    }

                    is Failure -> oldState
                }

            data class Success(val forum: HomeUiState.Forum) : Add

            data class Failure(val errorMessage: String) : Add
        }
    }

    data class ToggleHistory(val expand: Boolean) : HomePartialChange {
        override fun reduce(oldState: HomeUiState): HomeUiState =
            oldState.copy(expandHistoryForum = expand)
    }
}

@Immutable
data class HomeUiState(
    val accountUid: String? = null,
    val isLoading: Boolean = false,
    val hasLoaded: Boolean = false,
    val forums: ImmutableList<Forum> = persistentListOf(),
    val topForums: ImmutableList<Forum> = persistentListOf(),
    val historyForums: ImmutableList<History> = persistentListOf(),
    val expandHistoryForum: Boolean = true,
    val error: Throwable? = null,
) : UiState {
    @Immutable
    @Serializable
    data class Forum(
        val avatar: String,
        val forumId: String,
        val forumName: String,
        val isSign: Boolean,
        val levelId: String,
        val hotNum: Int,
    )
}

sealed interface HomeUiEvent : UiEvent
