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
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.main.explore.personalized.ThreadFeedbackMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.ForumFilteredEmpty
import com.huanchengfly.tieba.post.ui.widgets.compose.feedCardListSpacing
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberBlockForumAction
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.forumNameForBlock
import kotlinx.collections.immutable.persistentListOf

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun ConcernPage(
    viewModel: ConcernViewModel = pageViewModel()
) {
    val accountUid = com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount.current?.uid
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.loadedAccountUid = accountUid
        viewModel.send(ConcernUiIntent.Refresh)
        viewModel.initialized = true
    }
    androidx.compose.runtime.LaunchedEffect(accountUid) {
        if (viewModel.initialized && viewModel.loadedAccountUid != accountUid) {
            viewModel.loadedAccountUid = accountUid
            if (accountUid != null) {
                viewModel.send(ConcernUiIntent.ResetAndRefresh)
            }
        }
    }
    val navigator = LocalNavigator.current
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = ConcernUiState::isRefreshing,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = ConcernUiState::isLoadingMore,
        initial = false
    )
    val nextPageTag by viewModel.uiState.collectPartialAsState(
        prop1 = ConcernUiState::nextPageTag,
        initial = ""
    )
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = ConcernUiState::data,
        initial = persistentListOf()
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = ConcernUiState::hasMore,
        initial = true
    )
    val rules by BlockManager.rules.collectAsStateWithLifecycle()
    val visibleData = remember(rules, data) {
        val snapshot = rules
        if (snapshot == null) emptyList() else data.filter { item ->
            item.recommendType == 1 && item.threadList?.let { snapshot.forumMatch(it.forumNameForBlock()) == null } == true
        }
    }
    val blockForum = rememberBlockForumAction()
    val loadNext = { viewModel.send(ConcernUiIntent.LoadMore(nextPageTag)) }
    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = { viewModel.send(ConcernUiIntent.Refresh) })

    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "concern" }
    ) {
        viewModel.send(ConcernUiIntent.Refresh)
    }

    val lazyListState = rememberLazyListState()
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
                                        navigator.navigate(
                                            ThreadPageDestination(
                                                it.threadId,
                                                it.forumId,
                                                threadInfo = it
                                            )
                                        )
                                    },
                                    onClickReply = {
                                        navigator.navigate(
                                            ThreadPageDestination(
                                                it.threadId,
                                                it.forumId,
                                                scrollToReply = true
                                            )
                                        )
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
