package com.huanchengfly.tieba.post.ui.page.hottopic.detail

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.remember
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
    viewModel.bindScrollToTopEvent(lazyListState = lazyListState)

    val density = LocalDensity.current
    val heroCollapseRangePx = with(density) { 180.dp.toPx() }.coerceAtLeast(1f)
    val topBarProgress by remember(heroCollapseRangePx, topicInfo != null) {
        derivedStateOf {
            when {
                topicInfo == null -> 1f
                lazyListState.firstVisibleItemIndex > 0 -> 1f
                else -> (lazyListState.firstVisibleItemScrollOffset / heroCollapseRangePx).coerceIn(0f, 1f)
            }
        }
    }

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing && topicInfo != null,
        onRefresh = { viewModel.send(TopicDetailUiIntent.Refresh(topicId, topicName, pageSize)) }
    )

    ProvideNavigator(navigator = navigator) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ExtendedTheme.colors.background)
        ) {
            StateScreen(
                modifier = Modifier.fillMaxSize(),
                isEmpty = topicInfo == null,
                isLoading = isRefreshing && topicInfo == null,
                isError = isError && topicInfo == null,
                onReload = {
                    viewModel.send(TopicDetailUiIntent.Refresh(topicId, topicName, pageSize))
                }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pullRefresh(pullRefreshState)
                ) {
                    LoadMoreLayout(
                        isLoading = isLoadingMore,
                        onLoadMore = loadNextPage,
                        lazyListState = lazyListState,
                        isEmpty = visibleThreads.isEmpty(),
                        loadEnd = !hasMore,
                    ) {
                        MyLazyColumn(
                            state = lazyListState,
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
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(40.dp)
                .clip(CircleShape)
                .background(backButtonBg),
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
