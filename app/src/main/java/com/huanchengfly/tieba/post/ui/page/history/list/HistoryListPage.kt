package com.huanchengfly.tieba.post.ui.page.history.list

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.fromJson
import com.huanchengfly.tieba.post.models.ThreadHistoryInfoBean
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPageFrom
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.page.main.adaptive.SplitThreadRequest
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberOpenSplitThreadRequest
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalSnackbarHostState
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.PageMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadCardActionRow
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.AdaptiveFeedSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.HistoryUtil
import kotlinx.coroutines.delay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryListPage(
    type: Int,
    searchQuery: String = "",
    onClearSearch: (() -> Unit)? = null,
    viewModel: HistoryListViewModel = if (type == HistoryUtil.TYPE_THREAD) pageViewModel<ThreadHistoryListViewModel>() else pageViewModel<ForumHistoryListViewModel>(),
) {
    LaunchedEffect(searchQuery) {
        delay(MotionTokens.DurationFast.toLong())
        viewModel.send(HistoryListUiIntent.Refresh(searchQuery))
    }
    onGlobalEvent<HistoryListUiEvent.DeleteAll> { viewModel.send(HistoryListUiIntent.DeleteAll) }
    val refreshing by viewModel.uiState.collectPartialAsState(HistoryListUiState::isRefreshing, initial = true)
    val error by viewModel.uiState.collectPartialAsState(HistoryListUiState::error, initial = null)
    val loadingMore by viewModel.uiState.collectPartialAsState(HistoryListUiState::isLoadingMore, initial = false)
    val hasMore by viewModel.uiState.collectPartialAsState(HistoryListUiState::hasMore, initial = true)
    val currentPage by viewModel.uiState.collectPartialAsState(HistoryListUiState::currentPage, initial = 0)
    val today by viewModel.uiState.collectPartialAsState(HistoryListUiState::todayHistoryData, initial = emptyList())
    val earlier by viewModel.uiState.collectPartialAsState(HistoryListUiState::beforeHistoryData, initial = emptyList())
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val snackbar = LocalSnackbarHostState.current
    val listState = rememberLazyListState()
    viewModel.onEvent<HistoryListUiEvent.Delete.Failure> { snackbar.showSnackbar(context.getString(R.string.delete_history_failure, it.errorMsg)) }
    viewModel.onEvent<HistoryListUiEvent.Delete.Success> { snackbar.showSnackbar(context.getString(R.string.delete_history_success)) }
    val openSplitThread = rememberOpenSplitThreadRequest(navigator)
    fun open(info: History) {
        if (info.type == HistoryUtil.TYPE_FORUM) navigator.navigate(ForumPageDestination(info.data))
        else info.data.toLongOrNull()?.let { threadId ->
            val extra = info.extras?.fromJson<ThreadHistoryInfoBean>()
            openSplitThread(
                SplitThreadRequest(
                    threadId = threadId,
                    postId = extra?.pid?.toLongOrNull() ?: 0L,
                    seeLz = extra?.isSeeLz ?: false,
                )
            )
        }
    }
    StateScreen(
        isEmpty = today.isEmpty() && earlier.isEmpty(),
        isError = error != null,
        isLoading = refreshing,
        loadingScreen = { AdaptiveFeedSkeleton() },
        modifier = Modifier.fillMaxSize(),
        emptyScreen = { HistoryEmptyState(type, searchQuery, onClearSearch = onClearSearch) },
        errorScreen = {
            EmptyState(
                title = stringResource(R.string.personal_history_load_failed),
                subtitle = stringResource(R.string.personal_history_load_failed_summary),
                illustration = EmptyIllustration.Box,
                actions = { Button(onClick = { viewModel.send(HistoryListUiIntent.Refresh(searchQuery)) }) { Text(stringResource(R.string.btn_reload)) } },
            )
        },
    ) {
        val staggeredGridState = androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState()
        LoadMoreLayout(
            isLoading = loadingMore,
            onLoadMore = { viewModel.send(HistoryListUiIntent.LoadMore(currentPage + 1, searchQuery)) },
            loadEnd = !hasMore,
            lazyListState = listState,
            staggeredGridState = staggeredGridState,
        ) {
            val navBarBottom = androidx.compose.foundation.layout.WindowInsets.navigationBars
                .asPaddingValues()
                .calculateBottomPadding()
            com.huanchengfly.tieba.post.ui.page.main.adaptive.AdaptiveFeedLayout(
                lazyListState = listState,
                staggeredGridState = staggeredGridState,
                singleColumnContent = { activeListState ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        MyLazyColumn(
                            state = activeListState,
                            modifier = Modifier
                                .widthIn(max = ContentWidth.FeedSingle)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp + navBarBottom),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (today.isNotEmpty()) {
                                stickyHeader(key = "TodayHistoryHeader") { HistorySectionLabel(stringResource(R.string.title_history_today)) }
                                items(today, key = { it.id }) { info -> HistoryItem(info, onClick = { open(info) }, onDelete = { viewModel.send(HistoryListUiIntent.Delete(info.id)) }) }
                            }
                            if (earlier.isNotEmpty()) {
                                stickyHeader(key = "BeforeHistoryHeader") { HistorySectionLabel(stringResource(R.string.title_history_before)) }
                                items(earlier, key = { it.id }) { info -> HistoryItem(info, onClick = { open(info) }, onDelete = { viewModel.send(HistoryListUiIntent.Delete(info.id)) }) }
                            }
                        }
                    }
                },
                staggeredGridContent = { columns, gridState ->
                    androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid(
                        columns = androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells.Fixed(columns),
                        state = gridState,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalItemSpacing = 12.dp,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp + navBarBottom),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (today.isNotEmpty()) {
                            item(key = "TodayHistoryHeader", span = androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan.FullLine) {
                                HistorySectionLabel(stringResource(R.string.title_history_today))
                            }
                            items(today.size, key = { today[it].id }) { idx ->
                                val info = today[idx]
                                Box(modifier = Modifier.animateItem()) {
                                    HistoryItem(info, onClick = { open(info) }, onDelete = { viewModel.send(HistoryListUiIntent.Delete(info.id)) })
                                }
                            }
                        }
                        if (earlier.isNotEmpty()) {
                            item(key = "BeforeHistoryHeader", span = androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan.FullLine) {
                                HistorySectionLabel(stringResource(R.string.title_history_before))
                            }
                            items(earlier.size, key = { earlier[it].id }) { idx ->
                                val info = earlier[idx]
                                Box(modifier = Modifier.animateItem()) {
                                    HistoryItem(info, onClick = { open(info) }, onDelete = { viewModel.send(HistoryListUiIntent.Delete(info.id)) })
                                }
                            }
                        }
                    }
                },
            )
        }
    }
}

@Composable
internal fun HistoryEmptyState(type: Int, query: String, onClearSearch: (() -> Unit)? = null) {
    EmptyState(
        title = stringResource(when { query.isNotBlank() -> R.string.personal_search_empty; type == HistoryUtil.TYPE_THREAD -> R.string.personal_history_thread_empty; else -> R.string.personal_history_forum_empty }),
        subtitle = stringResource(if (query.isBlank()) R.string.personal_history_empty_summary else R.string.personal_search_empty_summary),
        illustration = EmptyIllustration.Box,
        modifier = Modifier.fillMaxSize(),
        actions = { if (query.isNotBlank() && onClearSearch != null) Button(onClick = onClearSearch) { Text(stringResource(R.string.button_clear)) } },
    )
}

@Composable
private fun HistorySectionLabel(title: String) {
    Text(title, color = ExtendedTheme.colors.primary, fontWeight = FontWeight.Medium, modifier = Modifier.fillMaxWidth().background(ExtendedTheme.colors.background).padding(vertical = 8.dp))
}

@Composable
private fun HistoryItem(info: History, onClick: () -> Unit, onDelete: () -> Unit) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val colors = ExtendedTheme.colors
    val borderColor = colors.divider.copy(alpha = if (colors.isNightMode) 0.35f else 0.42f)
    val menu = rememberMenuState()
    LongClickMenu(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(0.5.dp, borderColor, RoundedCornerShape(18.dp)),
        menuState = menu,
        onClick = onClick,
        menuContent = { PageMenuItem(Icons.Rounded.DeleteOutline, stringResource(R.string.title_delete), onClick = { menu.dismiss(); onDelete() }, destructive = true) },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            UserHeader(
                avatar = { Avatar(info.avatar, Sizes.Small, contentDescription = null) },
                name = { Text((if (info.type == HistoryUtil.TYPE_THREAD) info.username else info.title).orEmpty(), color = colors.text, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            ) { Text(DateTimeUtils.getRelativeTimeString(context, info.timestamp), color = colors.textSecondary, style = androidx.compose.material.MaterialTheme.typography.caption) }
            if (info.type == HistoryUtil.TYPE_THREAD) {
                Text(info.title, color = colors.text, style = androidx.compose.material.MaterialTheme.typography.subtitle1, maxLines = 3, overflow = TextOverflow.Ellipsis)
                info.data.toLongOrNull()?.takeIf { it > 0 }?.let { threadId ->
                    val extra = info.extras?.fromJson<ThreadHistoryInfoBean>()
                    val forumName = extra?.forumName.orEmpty()
                    ThreadCardActionRow(threadId, forumName, forumAvatar = extra?.forumAvatar, onForumClick = { navigator.navigate(ForumPageDestination(forumName)) }, onReply = { navigator.navigate(ThreadPageDestination(threadId, scrollToReply = true)) })
                }
            }
        }
    }
}
