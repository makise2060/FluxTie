package com.huanchengfly.tieba.post.ui.page.forum.generaltablist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed as staggeredItemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.MaterialTheme
import androidx.compose.material.SnackbarResult
import androidx.compose.material.Text
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.LocalContentFilters
import com.huanchengfly.tieba.post.api.models.protos.FrsTabInfo
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.abstractText
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import androidx.compose.foundation.layout.widthIn
import com.huanchengfly.tieba.post.ui.page.main.adaptive.AdaptiveFeedLayout
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberOpenFeedThread
import com.huanchengfly.tieba.post.ui.models.ThreadItemData
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.ForumFilteredEmpty
import com.huanchengfly.tieba.post.ui.widgets.compose.feedCardListSpacing
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalSnackbarHostState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun GeneralTabListPage(
    forum: SimpleForum,
    navTabInfo: FrsTabInfo,
    viewModel: GeneralTabListViewModel = pageViewModel(),
    isHeaderExpanded: Boolean = true,
) {
    val forumId = forum.id
    val forumName = forum.name
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val snackbarHostState = LocalSnackbarHostState.current
    val coroutineScope = rememberCoroutineScope()
    val lazyListState = rememberLazyListState()
    val staggeredGridState = rememberLazyStaggeredGridState()

    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(
            GeneralTabListUiIntent.FirstLoad(
                forumId = forumId,
                forumName = forumName,
                navTabInfo = navTabInfo,
                sortType = navTabInfo.sort_menu.firstOrNull()?.source_id ?: -1,
            )
        )
        viewModel.initialized = true
    }

    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = GeneralTabListUiState::isRefreshing,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = GeneralTabListUiState::isLoadingMore,
        initial = false
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = GeneralTabListUiState::hasMore,
        initial = true
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = GeneralTabListUiState::currentPage,
        initial = 1
    )
    val threadList by viewModel.uiState.collectPartialAsState(
        prop1 = GeneralTabListUiState::threadList,
        initial = persistentListOf()
    )
    val sortType by viewModel.uiState.collectPartialAsState(
        prop1 = GeneralTabListUiState::sortType,
        initial = -1
    )
    val filters = LocalContentFilters.current
    val visibleThreads = remember(threadList, filters) {
        threadList.filterNot { item -> filters.hidesThread(item.thread.get()) }.toImmutableList()
    }
    val loadNext = {
        viewModel.send(
            GeneralTabListUiIntent.LoadMore(
                forumId = forumId,
                forumName = forumName,
                navTabInfo = navTabInfo,
                currentPage = currentPage,
                lastThreadId = threadList.lastOrNull()?.thread?.get { id } ?: 0,
                sortType = sortType,
            )
        )
    }

    onGlobalEvent<GeneralTabListUiEvent.BackToTop> {
        lazyListState.animateScrollToItem(0)
        staggeredGridState.animateScrollToItem(0)
    }
    onGlobalEvent<GeneralTabListUiEvent.Refresh> { event ->
        viewModel.send(
            GeneralTabListUiIntent.Refresh(
                forumId = forumId,
                forumName = forumName,
                navTabInfo = navTabInfo,
                sortType = event.sortType.takeIf { it >= 0 } ?: sortType,
            )
        )
    }
    viewModel.onEvent<GeneralTabListUiEvent.AgreeFail> {
        coroutineScope.launch {
            val snackbarResult = snackbarHostState.showSnackbar(
                message = context.getString(
                    R.string.snackbar_agree_fail,
                    it.errorCode,
                    it.errorMsg
                ),
                actionLabel = context.getString(R.string.button_retry)
            )
            if (snackbarResult == SnackbarResult.ActionPerformed) {
                viewModel.send(
                    GeneralTabListUiIntent.Agree(
                        threadId = it.threadId,
                        postId = it.postId,
                        hasAgree = it.hasAgree,
                    )
                )
            }
        }
    }

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = {
            viewModel.send(
                GeneralTabListUiIntent.Refresh(
                    forumId = forumId,
                    forumName = forumName,
                    navTabInfo = navTabInfo,
                    sortType = sortType,
                )
            )
        }
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pullRefresh(pullRefreshState, enabled = isHeaderExpanded)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            if (navTabInfo.sub_tab_list.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(
                        items = navTabInfo.sub_tab_list,
                        key = { it.class_id }
                    ) { menu ->
                        Chip(
                            text = menu.class_name,
                            invertColor = false,
                            onClick = { }
                        )
                    }
                }
            }

            LoadMoreLayout(
                isLoading = isLoadingMore,
                onLoadMore = loadNext,
                loadEnd = !hasMore,
                lazyListState = lazyListState,
                staggeredGridState = staggeredGridState,
                isEmpty = visibleThreads.isEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                val openFeedThread = rememberOpenFeedThread(navigator)
                if (visibleThreads.isEmpty() && threadList.isNotEmpty()) {
                    ForumFilteredEmpty(onNext = loadNext.takeIf { hasMore }, loading = isLoadingMore)
                } else ThreadList(
                    state = lazyListState,
                    staggeredGridState = staggeredGridState,
                    items = visibleThreads,
                    forum = forum,
                    onItemClicked = {
                        openFeedThread(it.threadId, it.forumId, it, false)
                    },
                    onItemReplyClicked = {
                        openFeedThread(it.threadId, it.forumId, it, true)
                    },
                    onAgree = { threadInfo ->
                        viewModel.send(
                            GeneralTabListUiIntent.Agree(
                                threadId = threadInfo.id,
                                postId = threadInfo.firstPostId,
                                hasAgree = threadInfo.agree?.hasAgree ?: 0,
                            )
                        )
                    },
                    onUserClicked = {
                        navigator.navigate(UserProfilePageDestination(it.id))
                    }
                )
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

private enum class ItemType { Top, PlainText, SingleMedia, MultiMedia, Video }

@Composable
private fun TopThreadItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    type: String = stringResource(id = R.string.content_top),
    inGrid: Boolean = false,
) {
    val colors = ExtendedTheme.colors
    val cardBg = if (colors.card == colors.background) colors.floorCard else colors.card
    Row(
        modifier = modifier
            .then(if (inGrid) Modifier else Modifier.padding(horizontal = 10.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .debounceClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Chip(
            text = type,
            invertColor = true,
            shape = RoundedCornerShape(100)
        )
        Text(
            text = title,
            color = colors.text,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            fontSize = 14.sp
        )
    }
}

@Composable
private fun ThreadList(
    state: androidx.compose.foundation.lazy.LazyListState,
    staggeredGridState: LazyStaggeredGridState,
    items: ImmutableList<ThreadItemData>,
    forum: SimpleForum,
    onItemClicked: (ThreadInfo) -> Unit,
    onItemReplyClicked: (ThreadInfo) -> Unit,
    onAgree: (ThreadInfo) -> Unit,
    onUserClicked: (User) -> Unit,
) {
    val spacing = feedCardListSpacing()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    AdaptiveFeedLayout(
        lazyListState = state,
        staggeredGridState = staggeredGridState,
        singleColumnContent = { listState ->
            MyLazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(spacing),
                contentPadding = PaddingValues(top = 4.dp, bottom = navBarBottom),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                itemsIndexed(
                    items = items,
                    key = { index, (holder) ->
                        val (item) = holder
                        "${index}_${item.id}"
                    },
                    contentType = { _, (holder) ->
                        val (item) = holder
                        if (item.isTop == 1) ItemType.Top
                        else {
                            if (item.media.isNotEmpty())
                                if (item.media.size == 1) ItemType.SingleMedia else ItemType.MultiMedia
                            else if (item.videoInfo != null) ItemType.Video
                            else ItemType.PlainText
                        }
                    }
                ) { _, (holder, blocked) ->
                    BlockableContent(
                        blocked = blocked,
                        blockedTip = { BlockTip(text = { Text(text = stringResource(id = R.string.tip_blocked_thread)) }) },
                        modifier = Modifier
                            .widthIn(max = ContentWidth.FeedSingle)
                            .fillMaxWidth()
                            .padding(vertical = 6.dp, horizontal = 10.dp),
                    ) {
                        val (item) = holder
                        Column(
                            modifier = Modifier
                                .widthIn(max = ContentWidth.FeedSingle)
                                .fillMaxWidth()
                        ) {
                            if (item.isTop == 1) {
                                val title = item.title.takeUnless { it.isBlank() } ?: item.abstractText
                                TopThreadItem(
                                    title = title,
                                    onClick = { onItemClicked(item) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                FeedCard(
                                    item = holder,
                                    fallbackForum = forum,
                                    onClick = onItemClicked,
                                    onClickReply = onItemReplyClicked,
                                    onAgree = onAgree,
                                    onClickUser = onUserClicked,
                                )
                            }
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp + navBarBottom),
                modifier = Modifier.fillMaxSize(),
            ) {
                staggeredItemsIndexed(
                    items = items,
                    key = { index, (holder) ->
                        val (item) = holder
                        "${index}_${item.id}"
                    },
                    contentType = { _, (holder) ->
                        val (item) = holder
                        if (item.isTop == 1) ItemType.Top
                        else {
                            if (item.media.isNotEmpty())
                                if (item.media.size == 1) ItemType.SingleMedia else ItemType.MultiMedia
                            else if (item.videoInfo != null) ItemType.Video
                            else ItemType.PlainText
                        }
                    },
                    span = { _, (holder) ->
                        if (holder.get { isTop } == 1) StaggeredGridItemSpan.FullLine
                        else StaggeredGridItemSpan.SingleLane
                    },
                ) { _, (holder, blocked) ->
                    BlockableContent(
                        blocked = blocked,
                        blockedTip = { BlockTip(text = { Text(text = stringResource(id = R.string.tip_blocked_thread)) }) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                    ) {
                        val (item) = holder
                        if (item.isTop == 1) {
                            val title = item.title.takeUnless { it.isBlank() } ?: item.abstractText
                            TopThreadItem(
                                title = title,
                                onClick = { onItemClicked(item) },
                                modifier = Modifier.fillMaxWidth(),
                                inGrid = true,
                            )
                        } else {
                            FeedCard(
                                item = holder,
                                fallbackForum = forum,
                                onClick = onItemClicked,
                                onClickReply = onItemReplyClicked,
                                onAgree = onAgree,
                                onClickUser = onUserClicked,
                            )
                        }
                    }
                }
            }
        },
    )
}
