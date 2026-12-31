package com.huanchengfly.tieba.post.ui.page.search.forum

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MarkUnreadChatAlt
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.SearchForumBean
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import androidx.compose.foundation.layout.widthIn
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.search.SearchUiEvent
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalShouldLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import kotlinx.collections.immutable.persistentListOf

@OptIn(ExperimentalMaterialApi::class, ExperimentalFoundationApi::class)
@Composable
fun SearchForumPage(
    keyword: String,
    onForumSelected: ((SearchForumBean.ForumInfoBean) -> Unit)? = null,
    viewModel: SearchForumViewModel = pageViewModel(),
) {
    val navigator = LocalNavigator.current
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(SearchForumUiIntent.Refresh(keyword))
        viewModel.initialized = true
    }
    val currentKeyword by viewModel.uiState.collectPartialAsState(
        prop1 = SearchForumUiState::keyword,
        initial = ""
    )
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = SearchForumUiState::isRefreshing,
        initial = true
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = SearchForumUiState::error,
        initial = null
    )
    val exactMatchForum by viewModel.uiState.collectPartialAsState(
        prop1 = SearchForumUiState::exactMatchForum,
        initial = null
    )
    val fuzzyMatchForumList by viewModel.uiState.collectPartialAsState(
        prop1 = SearchForumUiState::fuzzyMatchForumList,
        initial = persistentListOf()
    )

    val showExactMatchResult by remember {
        derivedStateOf { exactMatchForum != null }
    }
    val showFuzzyMatchResult by remember {
        derivedStateOf { fuzzyMatchForumList.isNotEmpty() }
    }

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = { viewModel.send(SearchForumUiIntent.Refresh(keyword)) }
    )

    val isEmpty by remember {
        derivedStateOf { !showExactMatchResult && !showFuzzyMatchResult }
    }

    onGlobalEvent<SearchUiEvent.KeywordChanged> {
        viewModel.send(SearchForumUiIntent.Refresh(it.keyword))
    }
    val shouldLoad = LocalShouldLoad.current
    LaunchedEffect(currentKeyword) {
        if (currentKeyword.isNotEmpty() && keyword != currentKeyword) {
            if (shouldLoad) {
                viewModel.send(SearchForumUiIntent.Refresh(keyword))
            } else {
                viewModel.initialized = false
            }
        }
    }

    StateScreen(
        modifier = Modifier.fillMaxSize(),
        isEmpty = isEmpty,
        isError = error != null,
        isLoading = isRefreshing,
        onReload = { viewModel.send(SearchForumUiIntent.Refresh(keyword)) },
        errorScreen = {
            error?.let {
                val (e) = it
                ErrorScreen(error = e)
            }
        }
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pullRefresh(pullRefreshState),
            contentAlignment = Alignment.TopCenter,
        ) {
            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val columns = when {
                maxWidth >= 960.dp -> 3
                maxWidth >= 600.dp -> 2
                else -> 1
            }
            if (columns > 1) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(columns),
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp + navBarBottom),
                ) {
                    if (showExactMatchResult) {
                        item(key = "ExactMatchHeader", span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = stringResource(id = R.string.title_exact_match),
                                color = ExtendedTheme.colors.primary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                            )
                        }
                        item(key = "ExactMatch", span = { GridItemSpan(if (columns >= 3) 2 else maxLineSpan) }) {
                            SearchForumItem(
                                item = exactMatchForum!!,
                                onClick = {
                                    onForumSelected?.invoke(exactMatchForum!!)
                                        ?: navigator.navigate(ForumPageDestination(exactMatchForum!!.forumName.orEmpty()))
                                }
                            )
                        }
                    }
                    if (showFuzzyMatchResult) {
                        item(key = "FuzzyMatchHeader", span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = stringResource(id = R.string.title_fuzzy_match),
                                color = ExtendedTheme.colors.textSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                            )
                        }
                        gridItems(fuzzyMatchForumList) {
                            SearchForumItem(
                                item = it,
                                onClick = {
                                    onForumSelected?.invoke(it)
                                        ?: navigator.navigate(ForumPageDestination(it.forumName.orEmpty()))
                                }
                            )
                        }
                    }
                }
            } else {
                MyLazyColumn(
                    modifier = Modifier
                        .widthIn(max = ContentWidth.FeedSingle)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 12.dp + navBarBottom),
                ) {
                    if (showExactMatchResult) {
                        stickyHeader(key = "ExactMatchHeader") {
                            Text(
                                text = stringResource(id = R.string.title_exact_match),
                                color = ExtendedTheme.colors.primary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ExtendedTheme.colors.background)
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                            )
                        }
                        item(key = "ExactMatch") {
                            SearchForumItem(
                                item = exactMatchForum!!,
                                onClick = {
                                    onForumSelected?.invoke(exactMatchForum!!)
                                        ?: navigator.navigate(ForumPageDestination(exactMatchForum!!.forumName.orEmpty()))
                                }
                            )
                        }
                    }
                    if (showFuzzyMatchResult) {
                        stickyHeader(key = "FuzzyMatchHeader") {
                            Text(
                                text = stringResource(id = R.string.title_fuzzy_match),
                                color = ExtendedTheme.colors.textSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ExtendedTheme.colors.background)
                                    .padding(horizontal = 4.dp, vertical = 6.dp),
                            )
                        }
                        items(fuzzyMatchForumList) {
                            SearchForumItem(
                                item = it,
                                onClick = {
                                    onForumSelected?.invoke(it)
                                        ?: navigator.navigate(ForumPageDestination(it.forumName.orEmpty()))
                                }
                            )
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

}

@Composable
private fun SearchForumItem(
    item: SearchForumBean.ForumInfoBean,
    iconColor: Color = ExtendedTheme.colors.primary,
    onClick: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    val cardBg = if (colors.card == colors.background) colors.floorCard else colors.card
    val borderColor = colors.divider.copy(alpha = if (colors.isNightMode) 0.35f else 0.42f)
    val postNumSting = stringResource(id = R.string.forum_concern_num, item.postNum)
    val concernNumString = stringResource(id = R.string.forum_concern_num, item.concernNum)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(0.5.dp, borderColor, RoundedCornerShape(16.dp))
            .debounceClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(
            data = item.avatar,
            size = 42.dp,
            contentDescription = item.forumNameShow,
            shape = RoundedCornerShape(12.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(id = R.string.title_forum, item.forumNameShow.orEmpty()),
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Chip(
                    text = item.concernNum,
                    prefixIcon = {
                        Icon(
                            imageVector = Icons.Default.PersonOutline,
                            contentDescription = concernNumString
                        )
                    },
                    shape = RoundedCornerShape(100)
                )
                Chip(
                    text = item.postNum,
                    prefixIcon = {
                        Icon(
                            imageVector = Icons.Default.MarkUnreadChatAlt,
                            postNumSting
                        )
                    },
                    shape = RoundedCornerShape(100)
                )
            }
            if (!item.intro.isNullOrEmpty() && !item.slogan.isNullOrEmpty()) {
                Text(
                    text = item.slogan,
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
