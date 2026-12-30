package com.huanchengfly.tieba.post.ui.page.main.notifications.list

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.agreeMe.AgreeItem
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SubPostsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.main.adaptive.AdaptiveFeedLayout
import com.huanchengfly.tieba.post.ui.page.main.adaptive.SplitThreadRequest
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberOpenSplitSubPosts
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberOpenSplitThreadRequest
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.EmoticonText
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.FollowedForumsCache
import com.huanchengfly.tieba.post.utils.StringUtil
import kotlinx.collections.immutable.ImmutableList

@OptIn(androidx.compose.material.ExperimentalMaterialApi::class)
@Composable
fun LikesNotificationsPage(viewModel: LikesViewModel = hiltViewModel()) {
    val account = LocalAccount.current
    val uid = account?.uid
    val latest by viewModel.state.collectAsState()
    val state = latest.takeIf { it.accountUid == uid } ?: LikesUiState(isRefreshing = uid != null)
    val groups = remember(state.data) { groupLikes(state.data) }
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    LaunchedEffect(uid) { viewModel.setAccount(uid) }
    val refresh = rememberPullRefreshState(state.isRefreshing, viewModel::refresh)
    val listState = rememberLazyListState()
    Box(Modifier.fillMaxSize().pullRefresh(refresh)) {
        when {
            account == null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = LocalMainBottomInsets.current),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = stringResource(R.string.title_empty_login),
                    subtitle = stringResource(R.string.notifications_empty_login_subtitle),
                    illustration = EmptyIllustration.Hide,
                    modifier = Modifier.fillMaxWidth(),
                    actions = {
                        Button(
                            onClick = { navigator.navigate(LoginPageDestination) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.button_login))
                        }
                    },
                )
            }
            state.data.isEmpty() && !state.isRefreshing -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = LocalMainBottomInsets.current),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = if (state.error != null) stringResource(R.string.notifications_likes_error) else stringResource(R.string.notifications_likes_empty_title),
                    subtitle = state.error?.message ?: stringResource(R.string.notifications_likes_empty_subtitle),
                    illustration = EmptyIllustration.Hide,
                    modifier = Modifier.fillMaxWidth(),
                    actions = {
                        if (state.error != null) {
                            Button(onClick = viewModel::refresh) {
                                Text(stringResource(R.string.btn_refresh))
                            }
                        }
                    },
                )
            }
            else -> {
                val staggeredGridState = rememberLazyStaggeredGridState()
                var activeColumns by remember { mutableStateOf(1) }
                val openSplitThread = rememberOpenSplitThreadRequest(navigator)
                val openSplitSubPosts = rememberOpenSplitSubPosts(navigator)
                LoadMoreLayout(
                    isLoading = state.isLoadingMore,
                    onLoadMore = viewModel::loadMore,
                    loadEnd = !state.hasMore,
                    lazyListState = if (activeColumns > 1) null else listState,
                    staggeredGridState = if (activeColumns > 1) staggeredGridState else null,
                    indicatorBottomInset = LocalMainBottomInsets.current,
                ) {
                    AdaptiveFeedLayout(
                        lazyListState = listState,
                        staggeredGridState = staggeredGridState,
                        onColumnsChanged = { activeColumns = it },
                        singleColumnContent = { singleListState ->
                            MyLazyColumn(
                                state = singleListState,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = 6.dp,
                                    bottom = 14.dp + LocalMainBottomInsets.current,
                                ),
                            ) {
                                state.error?.let { error ->
                                    item(key = "LikesError") {
                                        Container {
                                            Column(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(ExtendedTheme.colors.floorCard)
                                                    .padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(error.message ?: context.getString(R.string.notifications_likes_error), color = ExtendedTheme.colors.textSecondary, fontSize = 13.sp)
                                                Button(onClick = viewModel::refresh) { Text(stringResource(R.string.btn_refresh)) }
                                            }
                                        }
                                    }
                                }
                                items(groups, key = { "like_" + uid + ":" + it.key.stableId }) { group ->
                                    val item = group.participants.first()
                                    LikeNotificationCard(
                                        item = item.wrapImmutable(),
                                        participants = group.participants,
                                        inGrid = false,
                                        onClick = {
                                            val thread = item.thread_info ?: return@LikeNotificationCard
                                            val post = item.post_info ?: return@LikeNotificationCard
                                            if (item.type == 2) {
                                                openSplitSubPosts(
                                                    thread.id,
                                                    0L,
                                                    post.quote_id.toLongOrNull() ?: 0L,
                                                    post.id,
                                                    true,
                                                )
                                            } else {
                                                openSplitThread(SplitThreadRequest(threadId = thread.id, postId = post.id))
                                            }
                                        },
                                        onUserClick = { userId -> navigator.navigate(UserProfilePageDestination(userId)) },
                                        onForumClick = { forumName -> navigator.navigate(ForumPageDestination(forumName)) },
                                    )
                                }
                            }
                        },
                        staggeredGridContent = { columns, gridState ->
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(columns),
                                state = gridState,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalItemSpacing = 12.dp,
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 16.dp + LocalMainBottomInsets.current,
                                ),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                state.error?.let { error ->
                                    item(key = "LikesError", span = StaggeredGridItemSpan.FullLine) {
                                        Column(
                                            Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(ExtendedTheme.colors.floorCard)
                                                .padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(error.message ?: context.getString(R.string.notifications_likes_error), color = ExtendedTheme.colors.textSecondary, fontSize = 13.sp)
                                            Button(onClick = viewModel::refresh) { Text(stringResource(R.string.btn_refresh)) }
                                        }
                                    }
                                }
                                staggeredItems(groups, key = { "like_" + uid + ":" + it.key.stableId }) { group ->
                                    val item = group.participants.first()
                                    Box(modifier = Modifier.animateItem()) {
                                        LikeNotificationCard(
                                            item = item.wrapImmutable(),
                                            participants = group.participants,
                                            inGrid = true,
                                            onClick = {
                                                val thread = item.thread_info ?: return@LikeNotificationCard
                                                val post = item.post_info ?: return@LikeNotificationCard
                                                if (item.type == 2) {
                                                    openSplitSubPosts(
                                                        thread.id,
                                                        0L,
                                                        post.quote_id.toLongOrNull() ?: 0L,
                                                        post.id,
                                                        true,
                                                    )
                                                } else {
                                                    openSplitThread(SplitThreadRequest(threadId = thread.id, postId = post.id))
                                                }
                                            },
                                            onUserClick = { userId -> navigator.navigate(UserProfilePageDestination(userId)) },
                                            onForumClick = { forumName -> navigator.navigate(ForumPageDestination(forumName)) },
                                        )
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
        if (account != null) PullRefreshLogoIndicator(
            refreshing = state.isRefreshing,
            state = refresh,
            modifier = Modifier.align(Alignment.TopCenter),
            backgroundColor = ExtendedTheme.colors.pullRefreshIndicator,
            contentColor = ExtendedTheme.colors.onPrimary,
        )
    }
}

@Composable
private fun LikeNotificationCard(
    item: ImmutableHolder<AgreeItem>,
    participants: ImmutableList<AgreeItem>,
    inGrid: Boolean = false,
    onClick: () -> Unit,
    onUserClick: (Long) -> Unit,
    onForumClick: (String) -> Unit,
) {
    val colors = ExtendedTheme.colors
    val cardSurface = if (colors.card == colors.background) colors.floorCard else colors.card
    val followedSnapshot by FollowedForumsCache.snapshots.collectAsStateWithLifecycle()
    val thread = item.get { thread_info } ?: return
    val post = item.get { post_info } ?: return
    val user = item.get { agreeer } ?: return
    var expanded by rememberSaveable { mutableStateOf(false) }
    val forumName = (thread.forumInfo?.name?.takeIf(String::isNotBlank) ?: thread.forumName).trim()
    val forumAvatar = remember(thread, followedSnapshot, forumName) {
        thread.forumInfo?.avatar?.takeIf(String::isNotBlank)
            ?: followedSnapshot.forums.values.firstOrNull {
                it.forumName.equals(forumName, ignoreCase = true)
            }?.avatar?.takeIf(String::isNotBlank)
    }

    Container(fluid = inGrid) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(cardSurface)
                .then(
                    if (inGrid) Modifier.border(
                        0.5.dp,
                        colors.divider.copy(alpha = 0.55f),
                        RoundedCornerShape(16.dp),
                    ) else Modifier
                )
                .debounceClickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LikeParticipant(user, item.get { time }.toLong(), onUserClick)
            val deleted = item.get { is_del } == 1
            EmoticonText(
                text = if (deleted) stringResource(R.string.notifications_likes_deleted) else post.content.plainText.ifBlank { thread.title },
                color = colors.textSecondary,
                fontSize = 13.5.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.floorCard)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            )
            if (forumName.isNotEmpty() || participants.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (forumName.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(100))
                                .background(colors.floorCard)
                                .debounceClickable(onClick = { onForumClick(forumName) })
                                .padding(start = 4.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Avatar(
                                data = forumAvatar,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                                placeholderIcon = Icons.Rounded.Forum,
                            )
                            Text(
                                text = stringResource(R.string.title_forum_name, forumName),
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (participants.size > 1) {
                        Surface(
                            color = colors.primaryContainer.copy(alpha = if (colors.isNightMode) 0.55f else 0.72f),
                            shape = RoundedCornerShape(100),
                            modifier = Modifier
                                .clip(RoundedCornerShape(100))
                                .clickable { expanded = !expanded },
                        ) {
                            Text(
                                text = if (expanded) stringResource(R.string.action_show_less) else stringResource(R.string.notifications_like_group, participants.size),
                                color = colors.onPrimaryContainer,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.5.dp),
                            )
                        }
                    }
                }
            }
            if (expanded && participants.size > 1) {
                participants.drop(1).forEach { event ->
                    event.agreeer?.let { LikeParticipant(it, event.time.toLong(), onUserClick) }
                }
            }
        }
    }
}

@Composable
private fun LikeParticipant(user: User, timestamp: Long, onUserClick: (Long) -> Unit) {
    val colors = ExtendedTheme.colors
    val name = user.nameShow.ifBlank { user.name }
    UserHeader(
        avatar = { Avatar(data = StringUtil.getAvatarUrl(user.portrait), size = Sizes.Small, contentDescription = name) },
        name = { Text(name) },
        onClick = { if (user.id > 0L) onUserClick(user.id) },
        desc = { Text(DateTimeUtils.getRelativeTimeString(LocalContext.current, timestamp)) },
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(100))
                .background(colors.accent.copy(alpha = if (colors.isNightMode) 0.18f else 0.12f))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = stringResource(R.string.notifications_like_badge),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = colors.accent,
            )
        }
    }
}
