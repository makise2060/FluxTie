package com.huanchengfly.tieba.post.ui.page.main.explore.concern

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.api.models.protos.hasAgree
import com.huanchengfly.tieba.post.arch.CommonUiEvent.ScrollToTop.bindScrollToTopEvent
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.LocalContentFilters
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberOpenFeedThread
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.main.explore.personalized.ThreadFeedbackMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.ForumFilteredEmpty
import com.huanchengfly.tieba.post.ui.widgets.compose.feedCardListSpacing
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberBlockForumAction
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.forumNameForBlock

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun ConcernPage(
    viewModel: ConcernViewModel = pageViewModel()
) {
    val accountUid = LocalAccount.current?.uid
    val viewState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = viewState.takeIf { it.accountUid == accountUid } ?: ConcernUiState()
    val navigator = LocalNavigator.current
    val openThread = rememberOpenFeedThread(navigator)
    val data = state.data
    val isRefreshing = state.isRefreshing
    val isLoadingMore = state.isLoadingMore
    val hasMore = state.hasMore && state.nextPageTag.isNotEmpty()
    val rules by BlockManager.rules.collectAsStateWithLifecycle()
    val filters = LocalContentFilters.current
    val visibleData = remember(rules, data, filters) {
        val snapshot = rules
        if (snapshot == null) emptyList() else data.filter { item ->
            item.recommendType == 1 && item.threadList?.let {
                snapshot.forumMatch(it.forumNameForBlock()) == null && !filters.hidesThread(it)
            } == true
        }
    }
    val blockForum = rememberBlockForumAction()
    val loadNext: () -> Unit = {
        if (hasMore && !isRefreshing && !isLoadingMore) {
            viewModel.send(ConcernUiIntent.LoadMore(state.nextPageTag, state.requestUnix))
        }
    }
    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = { viewModel.send(ConcernUiIntent.Refresh) })

    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "concern" }
    ) {
        viewModel.send(ConcernUiIntent.Refresh)
    }

    val lazyListState = key(accountUid) { rememberLazyListState() }
    viewModel.bindScrollToTopEvent(lazyListState = lazyListState)

    Box(
        modifier = Modifier.pullRefresh(pullRefreshState)
    ) {
        LoadMoreLayout(
            isLoading = isLoadingMore,
            onLoadMore = loadNext,
            lazyListState = lazyListState,
            isEmpty = visibleData.isEmpty(),
            loadEnd = !hasMore,
            // 真悬浮底栏胶囊浮于内容之上,加载提示胶囊需停在呼吸位上(经典贴底模式为 0)
            indicatorBottomInset = LocalMainBottomInsets.current,
        ) {
            if (rules != null && visibleData.isEmpty() && data.isNotEmpty()) {
                ForumFilteredEmpty(onNext = loadNext.takeIf { hasMore }, loading = isLoadingMore)
            } else MyLazyColumn(
                state = lazyListState,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(feedCardListSpacing()),
                contentPadding = PaddingValues(top = 4.dp, bottom = LocalMainBottomInsets.current),
                modifier = Modifier.fillMaxWidth(),
            ) {
                itemsIndexed(
                    items = visibleData,
                    key = { _, item -> "${item.recommendType}_${item.threadList?.id}" },
                    contentType = { _, item -> item.recommendType }
                ) { index, item ->
                    Container {
                        if (item.recommendType == 1) {
                            Column(
                                modifier = Modifier.padding(vertical = 6.dp)
                            ) {
                                FeedCard(
                                    item = wrapImmutable(item.threadList!!),
                                    onClick = {
                                        openThread(it.threadId, it.forumId, it, false)
                                    },
                                    onClickReply = {
                                        openThread(it.threadId, it.forumId, null, true)
                                    },
                                    onAgree = {
                                        viewModel.send(
                                            ConcernUiIntent.Agree(
                                                it.threadId,
                                                it.firstPostId,
                                                it.hasAgree
                                            )
                                        )
                                    },
                                    onClickForum = { navigator.navigate(ForumPageDestination(it.name)) },
                                    onClickUser = { navigator.navigate(UserProfilePageDestination(it.id)) },
                                ) {
                                    ThreadFeedbackMenu(item.threadList.forumNameForBlock(), blockForum)
                                }
                            }
                        } else {
                            Box {}
                        }
                    }
                }
            }
        }

        PullRefreshLogoIndicator(
            refreshing = isRefreshing,
            state = pullRefreshState,
            modifier = Modifier.align(Alignment.TopCenter),
            backgroundColor = ExtendedTheme.colors.pullRefreshIndicator,
            contentColor = ExtendedTheme.colors.onPrimary,
        )
    }
}
