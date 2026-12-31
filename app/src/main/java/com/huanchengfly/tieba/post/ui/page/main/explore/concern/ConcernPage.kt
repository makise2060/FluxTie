package com.huanchengfly.tieba.post.ui.page.main.explore.concern

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed as staggeredItemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.hasAgree
import com.huanchengfly.tieba.post.arch.CommonUiEvent.ScrollToTop.bindScrollToTopEvent
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.common.LocalContentFilters
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.page.main.adaptive.AdaptiveFeedLayout
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberOpenFeedThread
import com.huanchengfly.tieba.post.ui.page.main.explore.personalized.ThreadFeedbackMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCardPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.ForumFilteredEmpty
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.feedCardListSpacing
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberBlockForumAction
import com.huanchengfly.tieba.post.ui.widgets.compose.states.AdaptiveFeedSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.BlockManager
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
        onRefresh = { viewModel.send(ConcernUiIntent.Refresh) }
    )

    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "concern" }
    ) {
        viewModel.send(ConcernUiIntent.Refresh)
    }

    val lazyListState = key(accountUid) { rememberLazyListState() }
    val staggeredGridState = key(accountUid) { rememberLazyStaggeredGridState() }
    viewModel.bindScrollToTopEvent(lazyListState = lazyListState, staggeredGridState = staggeredGridState)

    val allFiltered = rules != null && visibleData.isEmpty() && data.isNotEmpty()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pullRefresh(pullRefreshState)
    ) {
        StateScreen(
            isEmpty = visibleData.isEmpty() && !allFiltered,
            isError = false,
            isLoading = isRefreshing && data.isEmpty(),
            onReload = { viewModel.send(ConcernUiIntent.Refresh) },
            loadingScreen = {
                AdaptiveFeedSkeleton()
            },
            emptyScreen = {
                EmptyState(
                    title = stringResource(id = R.string.title_empty),
                    illustration = EmptyIllustration.Box,
                )
            },
            modifier = Modifier.fillMaxSize(),
        ) {
            LoadMoreLayout(
                isLoading = isLoadingMore,
                onLoadMore = loadNext,
                lazyListState = lazyListState,
                staggeredGridState = staggeredGridState,
                isEmpty = visibleData.isEmpty(),
                loadEnd = !hasMore,
                indicatorBottomInset = LocalMainBottomInsets.current,
            ) {
                if (allFiltered) {
                    ForumFilteredEmpty(onNext = loadNext.takeIf { hasMore }, loading = isLoadingMore)
                } else {
                    val spacing = feedCardListSpacing()
                    val bottomInset = LocalMainBottomInsets.current
                    AdaptiveFeedLayout(
                        lazyListState = lazyListState,
                        staggeredGridState = staggeredGridState,
                        singleColumnContent = { listState ->
                            MyLazyColumn(
                                state = listState,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(spacing),
                                contentPadding = PaddingValues(top = 6.dp, bottom = 12.dp + bottomInset),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                itemsIndexed(
                                    items = visibleData,
                                    key = { _, item -> "${item.recommendType}_${item.threadList?.id}" },
                                    contentType = { _, item -> item.recommendType }
                                ) { _, item ->
                                    val thread = item.threadList ?: return@itemsIndexed
                                    Container {
                                        FeedCard(
                                            item = wrapImmutable(thread),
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
                                            ThreadFeedbackMenu(thread.forumNameForBlock(), blockForum)
                                        }
                                    }
                                }
                            }
                        },
                        staggeredGridContent = { columns, gridState ->
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(columns),
                                state = gridState,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalItemSpacing = spacing,
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp + bottomInset),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                staggeredItemsIndexed(
                                    items = visibleData,
                                    key = { _, item -> "${item.recommendType}_${item.threadList?.id}" },
                                    contentType = { _, item -> item.recommendType }
                                ) { _, item ->
                                    val thread = item.threadList ?: return@staggeredItemsIndexed
                                    Box(modifier = Modifier.animateItem()) {
                                        FeedCard(
                                            item = wrapImmutable(thread),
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
                                            ThreadFeedbackMenu(thread.forumNameForBlock(), blockForum)
                                        }
                                    }
                                }
                            }
                        },
                    )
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
