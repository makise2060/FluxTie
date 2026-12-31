package com.huanchengfly.tieba.post.ui.page.hottopic.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.semantics.Role
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIslandButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.shadow
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalFeedCardGridMode
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed as staggeredItemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.RelateForumBean
import com.huanchengfly.tieba.post.api.models.TopicInfoBean
import com.huanchengfly.tieba.post.arch.CommonUiEvent.ScrollToTop.bindScrollToTopEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.main.adaptive.AdaptiveFeedLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCard
import com.huanchengfly.tieba.post.ui.widgets.compose.ForumFilteredEmpty
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.NetworkImage
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.RankBadge
import com.huanchengfly.tieba.post.ui.widgets.compose.TopicTagChip
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.feedCardListSpacing
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.states.TopicDetailSkeleton
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf

private val TopicHeroBaseHeight = 256.dp

@OptIn(ExperimentalMaterialApi::class)
@Destination
@Composable
fun TopicDetailPage(
    topicId: Long,
    topicName: String,
    navigator: DestinationsNavigator,
    rank: Int = 0,
    tag: Int = 0,
    viewModel: TopicDetailViewModel = pageViewModel()
) {
    val pageSize = 10
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(TopicDetailUiIntent.Refresh(topicId, topicName, pageSize))
        viewModel.initialized = true
    }
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::isRefreshing,
        initial = false
    )
    val isError by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::isError,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::isLoadingMore,
        initial = false
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::currentPage,
        initial = 1
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::hasMore,
        initial = true
    )
    val topicInfo by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::topicInfo,
        initial = null
    )
    val relateForum by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::relateForum,
        initial = persistentListOf()
    )
    val relateThread by viewModel.uiState.collectPartialAsState(
        prop1 = TopicDetailUiState::relateThread,
        initial = persistentListOf()
    )
    val blockRules by BlockManager.rules.collectAsStateWithLifecycle()
    val visibleThreads = remember(relateThread, blockRules) {
        val snapshot = blockRules
        if (snapshot == null) emptyList() else relateThread.filterNot { snapshot.forumMatch(it.threadInfo.forumName) != null }
    }
    val loadNextPage = {
        val lastFeed = relateThread.lastOrNull()
        if (hasMore && lastFeed != null && !isLoadingMore) {
            viewModel.send(
                TopicDetailUiIntent.LoadMore(topicId, topicName, currentPage + 1, pageSize, lastFeed.feedId)
            )
        }
    }
    val lazyListState = rememberLazyListState()
    val staggeredGridState = rememberLazyStaggeredGridState()
    var activeColumns by remember { mutableIntStateOf(1) }
    viewModel.bindScrollToTopEvent(lazyListState = lazyListState, staggeredGridState = staggeredGridState)

    val density = LocalDensity.current
    val heroCollapseRangePx = with(density) { 180.dp.toPx() }.coerceAtLeast(1f)
    val topBarProgress by remember(heroCollapseRangePx, topicInfo != null) {
        derivedStateOf {
            val firstIdx = if (activeColumns > 1) staggeredGridState.firstVisibleItemIndex else lazyListState.firstVisibleItemIndex
            val firstOffset = if (activeColumns > 1) staggeredGridState.firstVisibleItemScrollOffset else lazyListState.firstVisibleItemScrollOffset
            when {
                topicInfo == null -> 1f
                firstIdx > 0 -> 1f
                else -> (firstOffset / heroCollapseRangePx).coerceIn(0f, 1f)
            }
        }
    }

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing && topicInfo != null,
        onRefresh = { viewModel.send(TopicDetailUiIntent.Refresh(topicId, topicName, pageSize)) }
    )

    ProvideNavigator(navigator = navigator) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ExtendedTheme.colors.background)
        ) {
            val useSplitLayout = maxWidth >= 840.dp && maxHeight >= 480.dp && maxWidth > maxHeight
            val leftPaneWidth = (maxWidth.value * 0.34f).coerceIn(320f, 420f).dp
            val rightColumns = if (useSplitLayout && (maxWidth - leftPaneWidth) >= 560.dp) 2 else 1
            val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val splitTopPadding = statusBarTop + 60.dp

            StateScreen(
                modifier = Modifier.fillMaxSize(),
                isEmpty = topicInfo == null,
                isLoading = isRefreshing && topicInfo == null,
                isError = isError && topicInfo == null,
                loadingScreen = { TopicDetailSkeleton() },
                onReload = {
                    viewModel.send(TopicDetailUiIntent.Refresh(topicId, topicName, pageSize))
                }
            ) {
                if (useSplitLayout) {
                    activeColumns = rightColumns
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                    ) {
                        // 左侧栏：清晰 16:9 头图 + 排名/热度/简介卡 + 关联贴吧卡（独立滚动）
                        Column(
                            modifier = Modifier
                                .width(leftPaneWidth)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState())
                                .padding(start = 14.dp, end = 8.dp, top = splitTopPadding, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            topicInfo?.let { info ->
                                TopicSplitInfoCard(
                                    topicInfo = info,
                                    fallbackRank = rank,
                                    tag = tag,
                                )
                            }
                            if (relateForum.isNotEmpty()) {
                                TopicSplitRelatedForumsCard(
                                    relateForums = relateForum,
                                    onForumClick = { name ->
                                        navigator.navigate(ForumPageDestination(name))
                                    },
                                )
                            }
                        }

                        // 右侧栏：2 列错落瀑布流信息流
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .pullRefresh(pullRefreshState),
                        ) {
                            LoadMoreLayout(
                                isLoading = isLoadingMore,
                                onLoadMore = loadNextPage,
                                staggeredGridState = staggeredGridState,
                                isEmpty = visibleThreads.isEmpty(),
                                loadEnd = !hasMore,
                                indicatorBottomInset = 18.dp,
                            ) {
                                CompositionLocalProvider(LocalFeedCardGridMode provides true) {
                                    LazyVerticalStaggeredGrid(
                                        columns = StaggeredGridCells.Fixed(rightColumns),
                                        state = staggeredGridState,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalItemSpacing = 12.dp,
                                        contentPadding = PaddingValues(
                                            start = 6.dp,
                                            end = 16.dp,
                                            top = splitTopPadding,
                                            bottom = 24.dp,
                                        ),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .navigationBarsPadding(),
                                    ) {
                                        if (blockRules != null && visibleThreads.isEmpty() && relateThread.isNotEmpty()) {
                                            item(key = "FilteredEmpty", span = StaggeredGridItemSpan.FullLine) {
                                                ForumFilteredEmpty(
                                                    onNext = loadNextPage.takeIf { hasMore },
                                                    loading = isLoadingMore,
                                                )
                                            }
                                        }
                                        staggeredItemsIndexed(
                                            items = visibleThreads,
                                            key = { _, item -> "${item.feedId}" },
                                        ) { _, item ->
                                            val thread = item.threadInfo
                                            val relatedForum = relateForum.firstOrNull { forum ->
                                                if (thread.forumId > 0L && forum.forumId > 0L) forum.forumId == thread.forumId
                                                else forum.forumName.equals(thread.forumName, ignoreCase = true)
                                            }
                                            Box(modifier = Modifier.animateItem()) {
                                                FeedCard(
                                                    item = wrapImmutable(item),
                                                    forumAvatar = relatedForum?.avatar,
                                                    onClick = {
                                                        navigator.navigate(
                                                            ThreadPageDestination(
                                                                item.threadInfo.threadId,
                                                                item.threadInfo.forumId
                                                            )
                                                        )
                                                    },
                                                    onClickReply = {
                                                        navigator.navigate(
                                                            ThreadPageDestination(
                                                                item.threadInfo.threadId,
                                                                item.threadInfo.forumId,
                                                                scrollToReply = true
                                                            )
                                                        )
                                                    },
                                                    onAgree = {
                                                        viewModel.send(
                                                            TopicDetailUiIntent.Agree(
                                                                item.threadInfo.threadId,
                                                                item.threadInfo.forumId,
                                                                item.threadInfo.userAgree
                                                            )
                                                        )
                                                    },
                                                    onClickForum = {
                                                        navigator.navigate(
                                                            ForumPageDestination(item.threadInfo.forumName)
                                                        )
                                                    },
                                                    onClickUser = {
                                                        navigator.navigate(
                                                            UserProfilePageDestination(item.threadInfo.userId)
                                                        )
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            PullRefreshLogoIndicator(
                                refreshing = isRefreshing && topicInfo != null,
                                state = pullRefreshState,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = splitTopPadding),
                                backgroundColor = ExtendedTheme.colors.pullRefreshIndicator,
                                contentColor = ExtendedTheme.colors.onPrimary,
                            )
                        }
                    }
                } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pullRefresh(pullRefreshState)
                ) {
                    LoadMoreLayout(
                        isLoading = isLoadingMore,
                        onLoadMore = loadNextPage,
                        lazyListState = if (activeColumns > 1) null else lazyListState,
                        staggeredGridState = if (activeColumns > 1) staggeredGridState else null,
                        isEmpty = visibleThreads.isEmpty(),
                        loadEnd = !hasMore,
                    ) {
                        AdaptiveFeedLayout(
                            lazyListState = lazyListState,
                            staggeredGridState = staggeredGridState,
                            onColumnsChanged = { activeColumns = it },
                            singleColumnContent = { singleState ->
                                MyLazyColumn(
                                    state = singleState,
                                    verticalArrangement = Arrangement.spacedBy(feedCardListSpacing()),
                                    contentPadding = PaddingValues(bottom = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .navigationBarsPadding(),
                                ) {
                                    topicInfo?.let { info ->
                                        item(key = "TopicHeader") {
                                            TopicImmersiveHeader(
                                                topicInfo = info,
                                                relateForums = relateForum,
                                                fallbackRank = rank,
                                                tag = tag,
                                                onForumClick = { name ->
                                                    navigator.navigate(ForumPageDestination(name))
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                    if (blockRules != null && visibleThreads.isEmpty() && relateThread.isNotEmpty()) {
                                        item(key = "FilteredEmpty") {
                                            ForumFilteredEmpty(
                                                onNext = loadNextPage.takeIf { hasMore },
                                                loading = isLoadingMore,
                                            )
                                        }
                                    }
                                    itemsIndexed(
                                        items = visibleThreads,
                                        key = { _, item -> "${item.feedId}" },
                                    ) { _, item ->
                                        val thread = item.threadInfo
                                        val relatedForum = relateForum.firstOrNull { forum ->
                                            if (thread.forumId > 0L && forum.forumId > 0L) forum.forumId == thread.forumId
                                            else forum.forumName.equals(thread.forumName, ignoreCase = true)
                                        }
                                        Container {
                                            FeedCard(
                                                item = wrapImmutable(item),
                                                forumAvatar = relatedForum?.avatar,
                                                onClick = {
                                                    navigator.navigate(
                                                        ThreadPageDestination(
                                                            item.threadInfo.threadId,
                                                            item.threadInfo.forumId
                                                        )
                                                    )
                                                },
                                                onClickReply = {
                                                    navigator.navigate(
                                                        ThreadPageDestination(
                                                            item.threadInfo.threadId,
                                                            item.threadInfo.forumId,
                                                            scrollToReply = true
                                                        )
                                                    )
                                                },
                                                onAgree = {
                                                    viewModel.send(
                                                        TopicDetailUiIntent.Agree(
                                                            item.threadInfo.threadId,
                                                            item.threadInfo.forumId,
                                                            item.threadInfo.userAgree
                                                        )
                                                    )
                                                },
                                                onClickForum = {
                                                    navigator.navigate(
                                                        ForumPageDestination(item.threadInfo.forumName)
                                                    )
                                                },
                                                onClickUser = {
                                                    navigator.navigate(
                                                        UserProfilePageDestination(item.threadInfo.userId)
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            },
                            staggeredGridContent = { columns, gridState ->
                                LazyVerticalStaggeredGrid(
                                    columns = StaggeredGridCells.Fixed(columns),
                                    state = gridState,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalItemSpacing = 12.dp,
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .navigationBarsPadding(),
                                ) {
                                    topicInfo?.let { info ->
                                        item(key = "TopicHeader", span = StaggeredGridItemSpan.FullLine) {
                                            TopicImmersiveHeader(
                                                topicInfo = info,
                                                relateForums = relateForum,
                                                fallbackRank = rank,
                                                tag = tag,
                                                onForumClick = { name ->
                                                    navigator.navigate(ForumPageDestination(name))
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
                                            )
                                        }
                                    }
                                    if (blockRules != null && visibleThreads.isEmpty() && relateThread.isNotEmpty()) {
                                        item(key = "FilteredEmpty", span = StaggeredGridItemSpan.FullLine) {
                                            ForumFilteredEmpty(
                                                onNext = loadNextPage.takeIf { hasMore },
                                                loading = isLoadingMore,
                                            )
                                        }
                                    }
                                    staggeredItemsIndexed(
                                        items = visibleThreads,
                                        key = { _, item -> "${item.feedId}" },
                                    ) { _, item ->
                                        val thread = item.threadInfo
                                        val relatedForum = relateForum.firstOrNull { forum ->
                                            if (thread.forumId > 0L && forum.forumId > 0L) forum.forumId == thread.forumId
                                            else forum.forumName.equals(thread.forumName, ignoreCase = true)
                                        }
                                        Box(modifier = Modifier.animateItem()) {
                                            FeedCard(
                                                item = wrapImmutable(item),
                                                forumAvatar = relatedForum?.avatar,
                                                onClick = {
                                                    navigator.navigate(
                                                        ThreadPageDestination(
                                                            item.threadInfo.threadId,
                                                            item.threadInfo.forumId
                                                        )
                                                    )
                                                },
                                                onClickReply = {
                                                    navigator.navigate(
                                                        ThreadPageDestination(
                                                            item.threadInfo.threadId,
                                                            item.threadInfo.forumId,
                                                            scrollToReply = true
                                                        )
                                                    )
                                                },
                                                onAgree = {
                                                    viewModel.send(
                                                        TopicDetailUiIntent.Agree(
                                                            item.threadInfo.threadId,
                                                            item.threadInfo.forumId,
                                                            item.threadInfo.userAgree
                                                        )
                                                    )
                                                },
                                                onClickForum = {
                                                    navigator.navigate(
                                                        ForumPageDestination(item.threadInfo.forumName)
                                                    )
                                                },
                                                onClickUser = {
                                                    navigator.navigate(
                                                        UserProfilePageDestination(item.threadInfo.userId)
                                                    )
                                                },
                                            )
                                        }
                                    }
                                }
                            },
                        )
                    }

                    PullRefreshLogoIndicator(
                        refreshing = isRefreshing && topicInfo != null,
                        state = pullRefreshState,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding(),
                        backgroundColor = ExtendedTheme.colors.pullRefreshIndicator,
                        contentColor = ExtendedTheme.colors.onPrimary,
                    )
                }
                }
            }

            if (useSplitLayout) {
                TopicSplitFloatingBackBar(
                    topicInfo = topicInfo,
                    topicName = topicName,
                    fallbackRank = rank,
                    onBack = { navigator.navigateUp() },
                    modifier = Modifier.align(Alignment.TopStart),
                )
            } else {
                TopicImmersiveTopBar(
                    topicInfo = topicInfo,
                    topicName = topicName,
                    fallbackRank = rank,
                    progress = topBarProgress,
                    onBack = { navigator.navigateUp() },
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        }
    }
}

@Composable
private fun TopicSplitFloatingBackBar(
    topicInfo: TopicInfoBean?,
    topicName: String,
    fallbackRank: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val displayRank = topicInfo?.idxNum?.takeIf { it > 0 } ?: fallbackRank
    val pillBg = colors.card.copy(alpha = if (colors.isNightMode) 0.90f else 0.94f)
    val pillBorder = colors.divider.copy(alpha = if (colors.isNightMode) 0.45f else 0.65f)
    Row(
        modifier = modifier
            .statusBarsPadding()
            .padding(start = 14.dp, top = 8.dp)
            .widthIn(max = 320.dp)
            .height(44.dp)
            .shadow(
                elevation = 6.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.16f),
                spotColor = Color.Black.copy(alpha = 0.22f),
            )
            .clip(CircleShape)
            .background(pillBg)
            .border(0.5.dp, pillBorder, CircleShape)
            .padding(start = 4.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TopActionIslandButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            description = stringResource(id = R.string.button_back),
            onClick = onBack,
        )
        if (displayRank > 0) {
            RankBadge(rank = displayRank)
        }
        Text(
            text = stringResource(id = R.string.title_topic, topicName),
            color = colors.text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TopicSplitInfoCard(
    topicInfo: TopicInfoBean,
    fallbackRank: Int,
    tag: Int,
) {
    val colors = ExtendedTheme.colors
    val cardBg = if (colors.card == colors.background) colors.floorCard else colors.card
    val borderColor = colors.divider.copy(alpha = if (colors.isNightMode) 0.35f else 0.42f)
    val displayRank = topicInfo.idxNum.takeIf { it > 0 } ?: fallbackRank

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(0.5.dp, borderColor, RoundedCornerShape(18.dp)),
    ) {
        if (topicInfo.topicImage.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(colors.chip),
            ) {
                NetworkImage(
                    imageUri = topicInfo.topicImage,
                    contentDescription = topicInfo.topicName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (displayRank > 0) {
                    RankBadge(rank = displayRank)
                }
                TopicTagChip(tag = tag)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Whatshot,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(id = R.string.hot_num, topicInfo.discussNum.getShortNumString()),
                        fontSize = 12.sp,
                        color = colors.textSecondary,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
            Text(
                text = topicInfo.topicName,
                fontSize = 18.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                color = colors.text,
            )
            if (topicInfo.topicDesc.isNotBlank()) {
                Text(
                    text = topicInfo.topicDesc,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = colors.textSecondary,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopicSplitRelatedForumsCard(
    relateForums: List<RelateForumBean>,
    onForumClick: (String) -> Unit,
) {
    val colors = ExtendedTheme.colors
    val cardBg = if (colors.card == colors.background) colors.floorCard else colors.card
    val borderColor = colors.divider.copy(alpha = if (colors.isNightMode) 0.35f else 0.42f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(0.5.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = stringResource(R.string.title_forum_relate),
            color = colors.text,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            relateForums.forEach { forum ->
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.background.copy(alpha = 0.72f))
                        .border(0.5.dp, borderColor, CircleShape)
                        .debounceClickable(onClick = { onForumClick(forum.forumName.trim()) })
                        .padding(start = 5.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Avatar(
                        data = forum.avatar,
                        contentDescription = null,
                        size = 22.dp,
                    )
                    Text(
                        text = stringResource(R.string.title_forum_name, forum.forumName),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun TopicImmersiveTopBar(
    topicInfo: TopicInfoBean?,
    topicName: String,
    fallbackRank: Int,
    progress: Float,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val hasCover = !topicInfo?.topicImage.isNullOrBlank()
    val effectiveProgress = if (hasCover) progress else 1f
    val barBg = colors.topBar.copy(alpha = effectiveProgress)
    val iconTint = lerp(Color.White, colors.onTopBar, effectiveProgress)
    val backButtonBg = Color.Black.copy(alpha = 0.34f * (1f - effectiveProgress))
    val titleAlpha = ((effectiveProgress - 0.55f) / 0.45f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(barBg)
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 8.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(40.dp)
                .clip(CircleShape)
                .background(backButtonBg)
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(id = R.string.button_back),
                tint = iconTint,
                modifier = Modifier.size(22.dp),
            )
        }

        if (titleAlpha > 0.01f) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 52.dp)
                    .graphicsLayer { alpha = titleAlpha },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val displayRank = topicInfo?.idxNum?.takeIf { it > 0 } ?: fallbackRank
                if (displayRank > 0) {
                    RankBadge(rank = displayRank)
                }
                Text(
                    text = stringResource(id = R.string.title_topic, topicName),
                    color = colors.onTopBar,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TopicImmersiveHeader(
    topicInfo: TopicInfoBean,
    relateForums: List<RelateForumBean>,
    fallbackRank: Int,
    tag: Int,
    onForumClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val heroHeight = TopicHeroBaseHeight + statusBarTop
    val infoCardBg = if (colors.card == colors.background) colors.floorCard else colors.card

    Column(modifier = modifier.fillMaxWidth()) {
        // Edge-to-edge immersive hero image extending behind the status bar & floating back button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight)
        ) {
            if (topicInfo.topicImage.isNotBlank()) {
                NetworkImage(
                    imageUri = topicInfo.topicImage,
                    contentDescription = topicInfo.topicName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    colors.primaryContainer.takeIf { it != Color.Unspecified } ?: colors.chip,
                                    colors.secondaryContainer.takeIf { it != Color.Unspecified } ?: colors.chip
                                )
                            )
                        )
                )
            }
            // Subtle top scrim for status bar & floating back button legibility
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp + statusBarTop)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.42f), Color.Transparent)
                        )
                    )
            )
            // Smooth bottom scrim for rank badge, hotness & title legibility
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val displayRank = topicInfo.idxNum.takeIf { it > 0 } ?: fallbackRank
                    if (displayRank > 0) {
                        RankBadge(rank = displayRank)
                    }
                    TopicTagChip(tag = tag)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Whatshot,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(
                                id = R.string.hot_num,
                                topicInfo.discussNum.getShortNumString()
                            ),
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
                Text(
                    text = topicInfo.topicName,
                    fontSize = 20.sp,
                    lineHeight = 25.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Seamless description & related forums strip beneath the hero
        if (topicInfo.topicDesc.isNotBlank() || relateForums.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = infoCardBg,
                        shape = RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp),
                    )
                    .padding(top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                if (topicInfo.topicDesc.isNotBlank()) {
                    Text(
                        text = topicInfo.topicDesc,
                        style = MaterialTheme.typography.body2,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                if (relateForums.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = relateForums,
                            key = { if (it.forumId > 0) it.forumId.toString() else it.forumName }
                        ) { forum ->
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100))
                                    .background(colors.floorCard)
                                    .debounceClickable(onClick = { onForumClick(forum.forumName.trim()) })
                                    .padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Avatar(
                                    data = forum.avatar,
                                    contentDescription = null,
                                    size = 20.dp,
                                )
                                Text(
                                    text = stringResource(R.string.title_forum_name, forum.forumName),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
