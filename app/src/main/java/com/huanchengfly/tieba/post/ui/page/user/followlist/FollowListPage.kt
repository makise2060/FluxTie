package com.huanchengfly.tieba.post.ui.page.user.followlist

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import com.huanchengfly.tieba.post.api.models.FollowListBean
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.getOrNull
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import androidx.compose.foundation.layout.widthIn
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PageSegments
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.selectPage
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.StringUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch

private enum class FollowListFilter { All, Mutual }

@Destination
@OptIn(ExperimentalMaterialApi::class)
@Composable
fun FollowListPage(
    uid: Long = 0,
    navigator: DestinationsNavigator,
    viewModel: FollowListViewModel = pageViewModel(key = "follow_list_" + if (uid == 0L) AccountUtil.LocalAccount.current?.uid.orEmpty() else uid.toString()),
) {
    val showActions = (uid == 0L || uid == AccountUtil.LocalAccount.current?.uid?.toLong())

    fun refresh() {
        if (showActions) {
            viewModel.send(FollowListUiIntent.Refresh())
        } else {
            viewModel.send(FollowListUiIntent.Refresh(uid))
        }
    }

    LazyLoad(loaded = viewModel.initialized) {
        refresh()
        viewModel.initialized = true
    }
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::isRefreshing,
        initial = true
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::isLoadingMore,
        initial = false
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::error,
        initial = null
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::currentPage,
        initial = 1
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::hasMore,
        initial = false
    )
    val totalFollowNum by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::totalFollowNum,
        initial = 0
    )
    val tipsText by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::tipsText,
        initial = null
    )
    val users by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::users,
        initial = persistentListOf()
    )
    val unfollowedIds by viewModel.uiState.collectPartialAsState(
        prop1 = FollowListUiState::unfollowedIds,
        initial = emptySet()
    )

    val pagerState = rememberPagerState { if (showActions) 2 else 1 }
    val coroutineScope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val filter = if (showActions && pagerState.currentPage == 1) FollowListFilter.Mutual else FollowListFilter.All

    val isError by remember {
        derivedStateOf { error != null }
    }

    MyScaffold(
        topBar = {
            TitleCentredToolbar(
                title = {
                    Text(
                        text = stringResource(id = R.string.title_follow_list),
                        style = MaterialTheme.typography.h6,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                }
            )
        }
    ) { contentPaddings ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPaddings),
            contentAlignment = Alignment.TopCenter,
        ) {
            val gridColumns = if (maxWidth >= 760.dp) 2 else 1
            Column(
                modifier = Modifier
                    .widthIn(max = if (gridColumns > 1) 960.dp else ContentWidth.FeedSingle)
                    .fillMaxSize()
            ) {
            FollowListHeader(
                filter = filter,
                pagerState = pagerState,
                onFilterChange = { target ->
                    val index = if (target == FollowListFilter.Mutual) 1 else 0
                    coroutineScope.launch { pagerState.selectPage(index, reducedMotion) }
                },
                totalFollowNum = totalFollowNum,
                tipsText = tipsText,
                showFilter = showActions,
                isWide = gridColumns > 1,
            )
            HorizontalPager(
                state = pagerState,
                key = { it },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalAlignment = Alignment.Top,
                userScrollEnabled = showActions,
            ) { page ->
                val pageFilter = if (page == 1) FollowListFilter.Mutual else FollowListFilter.All
                val pageUsers = remember(users, pageFilter) {
                    when (pageFilter) {
                        FollowListFilter.All -> users
                        FollowListFilter.Mutual -> users.filter { it.hasConcerned == 2 }
                    }
                }
                StateScreen(
                    modifier = Modifier.fillMaxSize(),
                    isEmpty = pageUsers.isEmpty(),
                    isError = isError,
                    isLoading = isRefreshing,
                    onReload = ::refresh,
                    errorScreen = { ErrorScreen(error = error.getOrNull()) },
                    emptyScreen = {
                        EmptyState(
                            title = stringResource(if (pageFilter == FollowListFilter.Mutual) R.string.personal_follow_mutual_empty else R.string.title_empty),
                            subtitle = if (pageFilter == FollowListFilter.Mutual) stringResource(R.string.personal_follow_mutual_summary) else null,
                            illustration = EmptyIllustration.Box,
                            modifier = Modifier.fillMaxSize(),
                        )
                    },
                ) {
                    val pullRefreshState = rememberPullRefreshState(
                        refreshing = isRefreshing,
                        onRefresh = ::refresh
                    )
                    val lazyListState = rememberLazyListState()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pullRefresh(pullRefreshState)
                    ) {
                        LoadMoreLayout(
                            isLoading = isLoadingMore,
                            onLoadMore = {
                                if (hasMore) {
                                    if (showActions) {
                                        viewModel.send(FollowListUiIntent.LoadMore(currentPage))
                                    } else {
                                        viewModel.send(FollowListUiIntent.LoadMore(currentPage, uid))
                                    }
                                }
                            },
                            loadEnd = !hasMore,
                            lazyListState = lazyListState
                        ) {
                            FollowList(
                                data = pageUsers,
                                unfollowedIds = unfollowedIds,
                                showButton = showActions,
                                columns = gridColumns,
                                onUnfollow = { item ->
                                    val portrait = item.portrait
                                    val tbs = AccountUtil.getAccountInfo { this.tbs }
                                    if (portrait != null && tbs != null) {
                                        viewModel.send(
                                            FollowListUiIntent.Unfollow(
                                                item.id,
                                                portrait,
                                                tbs
                                            )
                                        )
                                    }
                                },
                                onFollow = { item ->
                                    val portrait = item.portrait
                                    val tbs = AccountUtil.getAccountInfo { this.tbs }
                                    if (portrait != null && tbs != null) {
                                        viewModel.send(
                                            FollowListUiIntent.Follow(
                                                item.id,
                                                portrait,
                                                tbs
                                            )
                                        )
                                    }
                                },
                                onClick = { item ->
                                    navigator.navigate(UserProfilePageDestination(item.id))
                                },
                                lazyListState = lazyListState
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
        }
        }
    }
}

@Composable
private fun FollowListHeader(
    filter: FollowListFilter,
    pagerState: PagerState,
    onFilterChange: (FollowListFilter) -> Unit,
    totalFollowNum: Int,
    tipsText: String?,
    showFilter: Boolean = true,
    isWide: Boolean = false,
) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.text_follow_list_count, totalFollowNum), color = ExtendedTheme.colors.textSecondary, style = MaterialTheme.typography.body2)
        if (showFilter) PageSegments(
            labels = persistentListOf(stringResource(R.string.filter_follow_all), stringResource(R.string.filter_follow_mutual)),
            selectedIndex = if (filter == FollowListFilter.All) 0 else 1,
            onSelect = { onFilterChange(if (it == 0) FollowListFilter.All else FollowListFilter.Mutual) },
            pagerState = pagerState,
            modifier = if (isWide) Modifier.widthIn(max = 360.dp).fillMaxWidth() else Modifier.fillMaxWidth(),
        )
        tipsText?.takeIf(String::isNotBlank)?.let { Text(it, color = ExtendedTheme.colors.textSecondary, style = MaterialTheme.typography.caption) }
    }
}

@Composable
private fun FollowList(
    data: List<FollowListBean.FollowUserBean>,
    unfollowedIds: Set<Long>,
    showButton: Boolean = true,
    columns: Int = 1,
    onUnfollow: (FollowListBean.FollowUserBean) -> Unit,
    onFollow: (FollowListBean.FollowUserBean) -> Unit,
    onClick: (FollowListBean.FollowUserBean) -> Unit,
    lazyListState: LazyListState = rememberLazyListState(),
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    if (columns > 1) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp + navBarBottom),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            gridItems(
                items = data,
                key = { it.id }
            ) {
                val unfollowed = it.id in unfollowedIds
                FollowListItem(
                    item = it,
                    unfollowed = unfollowed,
                    showButton = showButton,
                    onButtonClick = {
                        if (unfollowed) onFollow(it) else onUnfollow(it)
                    },
                    onClick = { onClick(it) }
                )
            }
        }
    } else {
        MyLazyColumn(
            state = lazyListState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp + navBarBottom),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(
                items = data,
                key = { it.id }
            ) {
                val unfollowed = it.id in unfollowedIds
                FollowListItem(
                    item = it,
                    unfollowed = unfollowed,
                    showButton = showButton,
                    onButtonClick = {
                        if (unfollowed) {
                            onFollow(it)
                        } else {
                            onUnfollow(it)
                        }
                    },
                    onClick = { onClick(it) }
                )
            }
        }
    }
}

@Composable
private fun FollowListItem(
    item: FollowListBean.FollowUserBean,
    unfollowed: Boolean,
    showButton: Boolean = true,
    onButtonClick: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    val borderColor = colors.divider.copy(alpha = if (colors.isNightMode) 0.35f else 0.42f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(0.5.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(
            data = StringUtil.getAvatarUrl(item.portrait),
            size = Sizes.Small,
            contentDescription = item.name
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = StringUtil.getUsernameAnnotatedString(
                    LocalContext.current,
                    item.name.orEmpty(),
                    item.nameShow
                ),
                style = MaterialTheme.typography.subtitle1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subText = item.intro
            if (!subText.isNullOrBlank()) {
                Text(
                    text = subText,
                    style = MaterialTheme.typography.body2,
                    color = ExtendedTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (showButton) {
            FollowListFollowButton(
                text = when {
                    unfollowed -> stringResource(id = R.string.button_follow)
                    item.hasConcerned == 2 -> stringResource(id = R.string.filter_follow_mutual)
                    else -> stringResource(id = R.string.text_followed)
                },
                followed = !unfollowed,
                onClick = onButtonClick,
            )
        }
    }
}

@Composable
private fun FollowListFollowButton(
    text: String,
    followed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val background =
        if (followed) ExtendedTheme.colors.primary.copy(alpha = 0.15f) else ExtendedTheme.colors.primary
    val contentColor =
        if (followed) ExtendedTheme.colors.primary else ExtendedTheme.colors.onPrimary
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color = background)
            .clickable(onClick = onClick)
            .widthIn(min = 72.dp)
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
