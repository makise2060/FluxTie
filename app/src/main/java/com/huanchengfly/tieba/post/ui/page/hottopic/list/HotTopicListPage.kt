package com.huanchengfly.tieba.post.ui.page.hottopic.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.destinations.TopicDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.main.adaptive.AdaptiveFeedLayout
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalFeedCardGridMode
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIsland
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIslandButton
import com.huanchengfly.tieba.post.ui.widgets.compose.TopicCard
import com.huanchengfly.tieba.post.ui.widgets.compose.feedCardListSpacing
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

/**
 * 话题榜：单列 TopicCard 列表，名次独立成列，统一 RankBadge 名次体系。
 * 榜单加载失败/无内容时使用 EmptyState 两态。
 */
@OptIn(ExperimentalMaterialApi::class)
@Destination
@Composable
fun HotTopicListPage(
    viewModel: HotTopicListViewModel = pageViewModel<HotTopicListUiIntent, HotTopicListViewModel>(
        listOf(HotTopicListUiIntent.Load)
    ),
    navigator: DestinationsNavigator,
) {
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = HotTopicListUiState::isRefreshing,
        initial = false
    )
    val isError by viewModel.uiState.collectPartialAsState(
        prop1 = HotTopicListUiState::isError,
        initial = false
    )
    val topicList by viewModel.uiState.collectPartialAsState(
        prop1 = HotTopicListUiState::topicList,
        initial = emptyList()
    )
    val colors = ExtendedTheme.colors
    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(58.dp)
                    .padding(horizontal = 16.dp),
            ) {
                TopActionIsland(modifier = Modifier.align(Alignment.CenterStart)) {
                    TopActionIslandButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        description = stringResource(id = R.string.button_back),
                        onClick = { navigator.navigateUp() },
                    )
                }
                Text(
                    text = stringResource(id = R.string.title_hot_message_list),
                    color = colors.text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        },
    ) { contentPaddings ->
        val pullRefreshState = rememberPullRefreshState(
            refreshing = isRefreshing,
            onRefresh = { viewModel.send(HotTopicListUiIntent.Load) }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPaddings)
                .pullRefresh(pullRefreshState)
        ) {
            if (!isRefreshing && topicList.isEmpty()) {
                val reload: () -> Unit = { viewModel.send(HotTopicListUiIntent.Load) }
                EmptyState(
                    title = stringResource(
                        id = if (isError) R.string.title_topic_list_failed else R.string.title_topic_list_empty
                    ),
                    subtitle = if (isError) stringResource(id = R.string.tip_load_failed_retry) else null,
                    illustration = EmptyIllustration.Box,
                    modifier = Modifier.align(Alignment.Center),
                    actions = {
                        Button(onClick = reload) {
                            Text(text = stringResource(id = R.string.button_retry))
                        }
                    }
                )
            } else {
                val lazyListState = rememberLazyListState()
                val staggeredGridState = rememberLazyStaggeredGridState()
                val orderedGridState = rememberLazyGridState()
                var activeColumns by remember { mutableIntStateOf(1) }
                var syncedColumns by remember { mutableIntStateOf(1) }
                LaunchedEffect(activeColumns) {
                    if (syncedColumns != activeColumns) {
                        if (syncedColumns == 1 && activeColumns > 1) {
                            val anchor = lazyListState.firstVisibleItemIndex.coerceAtLeast(0)
                            if (anchor > 0) orderedGridState.scrollToItem(anchor)
                        } else if (syncedColumns > 1 && activeColumns == 1) {
                            val anchor = orderedGridState.firstVisibleItemIndex.coerceAtLeast(0)
                            if (anchor > 0) lazyListState.scrollToItem(anchor)
                        }
                        syncedColumns = activeColumns
                    }
                }
                AdaptiveFeedLayout(
                    lazyListState = lazyListState,
                    staggeredGridState = staggeredGridState,
                    onColumnsChanged = { activeColumns = it },
                    singleColumnContent = { listState ->
                        MyLazyColumn(
                            state = listState,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(feedCardListSpacing()),
                            contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            itemsIndexed(
                                items = topicList,
                                key = { _, item -> item.topic_id },
                                contentType = { _, _ -> "TopicCard" }
                            ) { index, item ->
                                Box(modifier = Modifier.widthIn(max = ContentWidth.FeedSingle).fillMaxWidth()) {
                                    TopicCard(
                                        rank = index + 1,
                                        title = item.topic_name,
                                        intro = item.topic_desc,
                                        discussNum = item.discuss_num,
                                        tag = item.topic_tag,
                                        imageUrl = item.topic_image,
                                        onClick = {
                                            navigator.navigate(
                                                TopicDetailPageDestination(
                                                    item.topic_id,
                                                    item.topic_name,
                                                    rank = index + 1,
                                                    tag = item.topic_tag
                                                )
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    },
                    staggeredGridContent = { columns, _ ->
                        // 榜单带严格名次序号，使用行优先等宽网格而非瀑布流，避免按列高贪心填充导致数字乱序
                        CompositionLocalProvider(LocalFeedCardGridMode provides true) {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(columns),
                                state = orderedGridState,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .navigationBarsPadding(),
                            ) {
                                gridItemsIndexed(
                                    items = topicList,
                                    key = { _, item -> item.topic_id },
                                    contentType = { _, _ -> "TopicCard" },
                                ) { index, item ->
                                    Box(modifier = Modifier.animateItem()) {
                                        TopicCard(
                                            rank = index + 1,
                                            title = item.topic_name,
                                            intro = item.topic_desc,
                                            discussNum = item.discuss_num,
                                            tag = item.topic_tag,
                                            imageUrl = item.topic_image,
                                            onClick = {
                                                navigator.navigate(
                                                    TopicDetailPageDestination(
                                                        item.topic_id,
                                                        item.topic_name,
                                                        rank = index + 1,
                                                        tag = item.topic_tag
                                                    )
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    },
                )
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
}
