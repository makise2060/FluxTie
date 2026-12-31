package com.huanchengfly.tieba.post.ui.page.main.explore.personalized

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed as staggeredItemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.common.ImageRequestWarmup
import com.huanchengfly.tieba.post.ui.common.imageRequestWindow
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.ui.common.LocalContentFilters
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.personalized.DislikeReason
import com.huanchengfly.tieba.post.arch.CommonUiEvent.ScrollToTop.bindScrollToTopEvent
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.models.ThreadItemData
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.main.adaptive.AdaptiveFeedLayout
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberOpenFeedThread
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.ForumFilteredEmpty
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.feedCardListSpacing
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberBlockForumAction
import com.huanchengfly.tieba.post.ui.widgets.compose.states.AdaptiveFeedSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.BlockRules
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.FollowedForumsCache
import com.huanchengfly.tieba.post.utils.forumNameForBlock
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun PersonalizedPage(
    viewModel: PersonalizedViewModel = pageViewModel()
) {
    val accountUid = LocalAccount.current?.uid
    val viewState by viewModel.uiState.collectAsStateWithLifecycle()
    val state = viewState.takeIf { it.accountUid == accountUid } ?: PersonalizedUiState()
    val navigator = LocalNavigator.current
    val openThread = rememberOpenFeedThread(navigator)
    val isRefreshing = state.isRefreshing
    val isLoadingMore = state.isLoadingMore
    val currentPage = state.currentPage
    val data = state.data
    val error = state.error
    val refreshPosition = state.refreshPosition
    val hiddenThreadIds = state.hiddenThreadIds
    val reducedMotion = LocalReducedMotion.current
    val rules by BlockManager.rules.collectAsStateWithLifecycle()
    val filters = LocalContentFilters.current
    val showFollowedOnly by LocalContext.current.dataStore.collectPreferenceAsState(booleanPreferencesKey("showFollowedOnly"), false)
    val followedForums by FollowedForumsCache.snapshots.collectAsStateWithLifecycle()
    val forumIds = followedForums.forums.keys.takeIf { followedForums.uid == accountUid }.orEmpty()
    val visibleData = remember(data, rules, filters, showFollowedOnly, forumIds) {
        val snapshot = rules
        if (snapshot == null) persistentListOf() else data.filterNot { item ->
            item.thread.get {
                snapshot.forumMatch(forumNameForBlock()) != null || filters.hidesThread(this) ||
                    (showFollowedOnly && forumId !in forumIds)
            }
        }.toImmutableList()
    }
    val visibleRefreshPosition = remember(visibleData, data, refreshPosition) {
        val precedingIds = data.take(refreshPosition.coerceAtLeast(0)).map { it.thread.get { id } }.toSet()
        visibleData.count { it.thread.get { id } in precedingIds }
    }
    val blockForum = rememberBlockForumAction()
    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = { viewModel.send(PersonalizedUiIntent.Refresh) }
    )
    val lazyListState = key(accountUid) { rememberLazyListState() }
    val staggeredGridState = key(accountUid) { rememberLazyStaggeredGridState() }
    viewModel.bindScrollToTopEvent(lazyListState = lazyListState, staggeredGridState = staggeredGridState)
    val loadNext: () -> Unit = {
        if (!isRefreshing && !isLoadingMore) viewModel.send(PersonalizedUiIntent.LoadMore(currentPage + 1))
    }
    var refreshCount by remember(accountUid) {
        mutableIntStateOf(0)
    }
    var showRefreshTip by remember(accountUid) {
        mutableStateOf(false)
    }

    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "personalized" }
    ) {
        viewModel.send(PersonalizedUiIntent.Refresh)
    }
    viewModel.onEvent<PersonalizedUiEvent.RefreshSuccess> {
        refreshCount = it.count
        showRefreshTip = true
    }

    if (showRefreshTip) {
        // 以 refreshCount 为 key：仅在每次刷新成功时回顶一次。
        // 若以 data 为 key，提示窗内「加载更多」也会重启本 Effect，把浏览到半途的用户拽回顶部。
        LaunchedEffect(refreshCount) {
            launch {
                delay(20)
                lazyListState.scrollToItem(0, 0)
                staggeredGridState.scrollToItem(0, 0)
                staggeredGridState.scrollToItem(0, 0)
            }
            delay(2000)
            showRefreshTip = false
        }
    }
//    if (lazyListState.isScrollInProgress) {
//        DisposableEffect(Unit) {
//            PauseLoadWhenScrollingDrawableDecodeInterceptor.scrolling = true
//            onDispose {
//                PauseLoadWhenScrollingDrawableDecodeInterceptor.scrolling = false
//            }
//        }
//    }
    StateScreen(
        modifier = Modifier.fillMaxSize().pullRefresh(pullRefreshState),
        isEmpty = data.isEmpty(),
        isError = error != null,
        isLoading = isRefreshing,
        clickToReload = true,
        onReload = { viewModel.send(PersonalizedUiIntent.Refresh) },
        loadingScreen = { AdaptiveFeedSkeleton() },
        errorScreen = {
            error?.let {
                ErrorScreen(
                    error = it.get()
                )
            }
        }
    ) {
        Box {
            LoadMoreLayout(
                isLoading = isLoadingMore,
                onLoadMore = loadNext,
                loadEnd = false,
                lazyListState = lazyListState,
                staggeredGridState = staggeredGridState,
                isEmpty = visibleData.isEmpty(),
                // 真悬浮底栏胶囊浮于内容之上,加载提示胶囊需停在呼吸位上(经典贴底模式为 0)
                indicatorBottomInset = LocalMainBottomInsets.current,
            ) {
                if (visibleData.isEmpty() && data.isNotEmpty() && rules != null) {
                    ForumFilteredEmpty(
                        modifier = Modifier.align(Alignment.Center),
                        onNext = loadNext,
                        loading = isLoadingMore,
                    )
                } else FeedList(
                    state = lazyListState,
                    staggeredGridState = staggeredGridState,
                    dataProvider = { visibleData },
                    refreshPositionProvider = { visibleRefreshPosition },
                    hiddenThreadIdsProvider = { hiddenThreadIds },
                    rules = rules,
                    onBlockForum = blockForum,
                    onItemClick = {
                        openThread(it.id, it.forumId, it, false)
                    },
                    onItemReplyClick = {
                        openThread(it.id, it.forumId, null, true)
                    },
                    onAgree = {
                        viewModel.send(
                            PersonalizedUiIntent.Agree(
                                it.threadId,
                                it.firstPostId,
                                it.agree?.hasAgree ?: 0
                            )
                        )
                    },
                    onDislike = { item, clickTime, reasons ->
                        viewModel.send(
                            PersonalizedUiIntent.Dislike(
                                item.forumInfo?.id ?: 0,
                                item.threadId,
                                reasons,
                                clickTime
                            )
                        )
                    },
                    onRefresh = { viewModel.send(PersonalizedUiIntent.Refresh) },
                    onOpenForum = { navigator.navigate(ForumPageDestination(it)) },
                    onClickUser = { navigator.navigate(UserProfilePageDestination(it.id)) }
                )
            }

            PullRefreshLogoIndicator(
                refreshing = isRefreshing,
                state = pullRefreshState,
                modifier = Modifier.align(Alignment.TopCenter),
                backgroundColor = ExtendedTheme.colors.pullRefreshIndicator,
                contentColor = ExtendedTheme.colors.onPrimary,
            )

            AnimatedVisibility(
                visible = showRefreshTip,
                enter = if (reducedMotion) EnterTransition.None else
                    fadeIn(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingEnter)) +
                        slideInVertically(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard)) { -it / 2 },
                exit = if (reducedMotion) ExitTransition.None else
                    fadeOut(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)),
                modifier = Modifier.align(Alignment.TopCenter)
            ) {
                RefreshTip(refreshCount = refreshCount)
            }
        }
    }
}

@Composable
private fun BoxScope.RefreshTip(refreshCount: Int) {
    Box(
        modifier = Modifier
            .padding(top = 12.dp)
            .clip(RoundedCornerShape(100))
            .background(
                color = ExtendedTheme.colors.primaryContainer,
                shape = RoundedCornerShape(100)
            )
            .padding(horizontal = 16.dp, vertical = 7.dp)
            .align(Alignment.TopCenter)
    ) {
        Text(
            text = stringResource(id = R.string.toast_feed_refresh, refreshCount),
            color = ExtendedTheme.colors.onPrimaryContainer,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun FeedList(
    state: LazyListState,
    staggeredGridState: LazyStaggeredGridState,
    dataProvider: () -> ImmutableList<ThreadItemData>,
    refreshPositionProvider: () -> Int,
    hiddenThreadIdsProvider: () -> ImmutableList<Long>,
    rules: BlockRules?,
    onBlockForum: (String, (() -> Unit)?) -> Unit,
    onItemClick: (ThreadInfo) -> Unit,
    onItemReplyClick: (ThreadInfo) -> Unit,
    onAgree: (ThreadInfo) -> Unit,
    onDislike: (ThreadInfo, Long, ImmutableList<ImmutableHolder<DislikeReason>>) -> Unit,
    onRefresh: () -> Unit,
    onOpenForum: (forumName: String) -> Unit = {},
    onClickUser: (User) -> Unit = {},
) {
    val data = dataProvider()
    val refreshPosition = refreshPositionProvider()
    val hiddenThreadIds = hiddenThreadIdsProvider()
    val context = LocalContext.current
    val latestData by rememberUpdatedState(data)
    val latestRules by rememberUpdatedState(rules)
    val latestHidden by rememberUpdatedState(hiddenThreadIds)
    val spacing = feedCardListSpacing()
    val bottomInset = LocalMainBottomInsets.current

    LaunchedEffect(state, staggeredGridState, context) {
        snapshotFlow {
            val loadedRules = latestRules ?: return@snapshotFlow emptyList()
            val source = latestData
            val visibleIndices = staggeredGridState.layoutInfo.visibleItemsInfo
                .takeIf { it.isNotEmpty() }
                ?.map { it.index }
                ?: state.layoutInfo.visibleItemsInfo.map { it.index }
            val first = visibleIndices.minOrNull() ?: return@snapshotFlow emptyList()
            val last = visibleIndices.maxOrNull() ?: return@snapshotFlow emptyList()
            imageRequestWindow(first, last, source.size).mapNotNull { index ->
                val thread = source[index].thread.get()
                if (thread.threadId in latestHidden || loadedRules.threadMatch(thread) != null || thread.videoInfo != null) return@mapNotNull null
                thread.media.firstOrNull()?.let { media ->
                    ImageUtil.getUrl(context, true, media.originPic, media.bigPic, media.dynamicPic, media.srcPic)
                }
            }
        }.collect { urls -> ImageRequestWarmup.submit(context, urls) }
    }

    AdaptiveFeedLayout(
        lazyListState = state,
        staggeredGridState = staggeredGridState,
        singleColumnContent = { listState ->
            MyLazyColumn(
                state = listState,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing),
                contentPadding = PaddingValues(top = 4.dp, bottom = bottomInset),
                modifier = Modifier.fillMaxWidth(),
            ) {
                itemsIndexed(
                    items = data,
                    key = { _, (item) -> "${item.get { id }}" },
                    contentType = { _, (item) ->
                        when {
                            item.get { videoInfo } != null -> "Video"
                            item.get { media }.size == 1 -> "SingleMedia"
                            item.get { media }.size > 1 -> "MultiMedia"
                            else -> "PlainText"
                        }
                    }
                ) { index, (item, _, personalized) ->
                    val isHidden = remember(hiddenThreadIds, item) {
                        hiddenThreadIds.contains(item.get { threadId })
                    }
                    val reason = remember(rules, item) { rules?.threadMatch(item.get()) }
                    val isRefreshPosition = remember(index, refreshPosition) {
                        index + 1 == refreshPosition
                    }
                    Container {
                        AnimatedVisibility(
                            visible = !isHidden,
                            enter = EnterTransition.None,
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column {
                                BlockableContent(
                                    blocked = reason != null,
                                    reason = reason,
                                    blockedTip = { BlockTip(text = { Text(text = stringResource(id = R.string.tip_blocked_thread)) }) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp, horizontal = 10.dp)
                                ) {
                                    FeedCard(
                                        item = item,
                                        onClick = onItemClick,
                                        onClickReply = onItemReplyClick,
                                        onAgree = onAgree,
                                        onClickForum = remember { { onOpenForum(it.name) } },
                                        onClickUser = onClickUser,
                                    ) {
                                        ThreadFeedbackMenu(
                                            forumName = item.get { forumNameForBlock() },
                                            onBlockForum = onBlockForum,
                                            personalized = personalized,
                                            onDislike = { clickTime, reasons -> onDislike(item.get(), clickTime, reasons) },
                                        )
                                    }
                                }
                                if (isRefreshPosition) {
                                    RefreshTip(onRefresh)
                                }
                            }
                        }
                    }
                }
            }
        },
        staggeredGridContent = { columns, gridState ->
            val validRefreshPos = refreshPosition.takeIf { it in 1..data.size }
            val headData = remember(data, validRefreshPos) {
                if (validRefreshPos != null) data.subList(0, validRefreshPos) else data
            }
            val tailData = remember(data, validRefreshPos) {
                if (validRefreshPos != null && validRefreshPos < data.size) data.subList(validRefreshPos, data.size)
                else emptyList()
            }
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(columns),
                state = gridState,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalItemSpacing = spacing,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 12.dp + bottomInset),
                modifier = Modifier.fillMaxSize(),
            ) {
                staggeredItemsIndexed(
                    items = headData,
                    key = { _, (item) -> "${item.get { id }}" },
                    contentType = { _, (item) ->
                        when {
                            item.get { videoInfo } != null -> "Video"
                            item.get { media }.size == 1 -> "SingleMedia"
                            item.get { media }.size > 1 -> "MultiMedia"
                            else -> "PlainText"
                        }
                    },
                ) { _, (item, _, personalized) ->
                    val isHidden = remember(hiddenThreadIds, item) {
                        hiddenThreadIds.contains(item.get { threadId })
                    }
                    val reason = remember(rules, item) { rules?.threadMatch(item.get()) }
                    AnimatedVisibility(
                        visible = !isHidden,
                        enter = EnterTransition.None,
                        exit = shrinkVertically() + fadeOut(),
                        modifier = Modifier.animateItem(),
                    ) {
                        BlockableContent(
                            blocked = reason != null,
                            reason = reason,
                            blockedTip = { BlockTip(text = { Text(text = stringResource(id = R.string.tip_blocked_thread)) }) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            FeedCard(
                                item = item,
                                onClick = onItemClick,
                                onClickReply = onItemReplyClick,
                                onAgree = onAgree,
                                onClickForum = remember { { onOpenForum(it.name) } },
                                onClickUser = onClickUser,
                            ) {
                                ThreadFeedbackMenu(
                                    forumName = item.get { forumNameForBlock() },
                                    onBlockForum = onBlockForum,
                                    personalized = personalized,
                                    onDislike = { clickTime, reasons -> onDislike(item.get(), clickTime, reasons) },
                                )
                            }
                        }
                    }
                }
                if (validRefreshPos != null) {
                    item(
                        key = "personalized_refresh_tip",
                        span = StaggeredGridItemSpan.FullLine,
                    ) {
                        RefreshTip(onRefresh)
                    }
                }
                if (tailData.isNotEmpty()) {
                    staggeredItemsIndexed(
                        items = tailData,
                        key = { _, (item) -> "${item.get { id }}" },
                        contentType = { _, (item) ->
                            when {
                                item.get { videoInfo } != null -> "Video"
                                item.get { media }.size == 1 -> "SingleMedia"
                                item.get { media }.size > 1 -> "MultiMedia"
                                else -> "PlainText"
                            }
                        },
                    ) { _, (item, _, personalized) ->
                        val isHidden = remember(hiddenThreadIds, item) {
                            hiddenThreadIds.contains(item.get { threadId })
                        }
                        val reason = remember(rules, item) { rules?.threadMatch(item.get()) }
                        AnimatedVisibility(
                            visible = !isHidden,
                            enter = EnterTransition.None,
                            exit = shrinkVertically() + fadeOut(),
                            modifier = Modifier.animateItem(),
                        ) {
                            BlockableContent(
                                blocked = reason != null,
                                reason = reason,
                                blockedTip = { BlockTip(text = { Text(text = stringResource(id = R.string.tip_blocked_thread)) }) },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                FeedCard(
                                    item = item,
                                    onClick = onItemClick,
                                    onClickReply = onItemReplyClick,
                                    onAgree = onAgree,
                                    onClickForum = remember { { onOpenForum(it.name) } },
                                    onClickUser = onClickUser,
                                ) {
                                    ThreadFeedbackMenu(
                                        forumName = item.get { forumNameForBlock() },
                                        onBlockForum = onBlockForum,
                                        personalized = personalized,
                                        onDislike = { clickTime, reasons -> onDislike(item.get(), clickTime, reasons) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun RefreshTip(
    onRefresh: () -> Unit
) {
    val colors = ExtendedTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(100))
                .background(colors.primaryContainer.copy(alpha = if (colors.isNightMode) 0.65f else 0.78f))
                .clickable(onClick = onRefresh)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = null,
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(id = R.string.tip_refresh),
                color = colors.onPrimaryContainer,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}
