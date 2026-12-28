package com.huanchengfly.tieba.post.ui.page.main.notifications.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.api.models.protos.agreeMe.AgreeItem
import com.huanchengfly.tieba.post.api.models.protos.User
import kotlinx.collections.immutable.ImmutableList
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.SubPostsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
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
import com.huanchengfly.tieba.post.utils.StringUtil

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
            account == null -> EmptyState(
                title = stringResource(R.string.title_empty_login),
                subtitle = stringResource(R.string.notifications_empty_login_subtitle),
                illustration = EmptyIllustration.Hide,
                modifier = Modifier.align(Alignment.Center),
            )
            state.data.isEmpty() && !state.isRefreshing -> Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                EmptyState(
                    title = if (state.error != null) stringResource(R.string.notifications_likes_error) else stringResource(R.string.notifications_likes_empty_title),
                    subtitle = state.error?.message ?: stringResource(R.string.notifications_likes_empty_subtitle),
                    illustration = EmptyIllustration.Hide,
                )
                if (state.error != null) Button(onClick = viewModel::refresh) {
                    Text(stringResource(R.string.btn_refresh))
                }
            }
            else -> LoadMoreLayout(
                isLoading = state.isLoadingMore,
                onLoadMore = viewModel::loadMore,
                loadEnd = !state.hasMore,
                lazyListState = listState,
                indicatorBottomInset = LocalMainBottomInsets.current,
            ) {
                MyLazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 4.dp,
                        bottom = 4.dp + LocalMainBottomInsets.current,
                    ),
                ) {
                    state.error?.let { error ->
                        item(key = "LikesError") {
                            Container {
                                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                                    Text(error.message ?: context.getString(R.string.notifications_likes_error), color = ExtendedTheme.colors.textSecondary)
                                    Button(onClick = viewModel::refresh) { Text(stringResource(R.string.btn_refresh)) }
                                }
                            }
                        }
                    }
                    items(groups, key = { "like_" + uid + ":" + it.key.stableId }) { group ->
                        val item = group.participants.first()
                        LikeNotificationCard(item.wrapImmutable(), group.participants, onClick = {
                            val thread = item.thread_info ?: return@LikeNotificationCard
                            val post = item.post_info ?: return@LikeNotificationCard
                            if (item.type == 2) {
                                navigator.navigate(SubPostsPageDestination(
                                    threadId = thread.id,
                                    postId = post.quote_id.toLongOrNull() ?: 0L,
                                    subPostId = post.id,
                                    loadFromSubPost = true,
                                ))
                            } else {
                                navigator.navigate(ThreadPageDestination(threadId = thread.id, postId = post.id))
                            }
                        }, onUserClick = { userId -> navigator.navigate(UserProfilePageDestination(userId)) })
                    }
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
    onClick: () -> Unit,
    onUserClick: (Long) -> Unit,
) {
    val thread = item.get { thread_info } ?: return
    val post = item.get { post_info } ?: return
    val user = item.get { agreeer } ?: return
    var expanded by rememberSaveable { mutableStateOf(false) }
    Container {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)
                .debounceClickable(onClick = onClick),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            LikeParticipant(user, item.get { time }.toLong(), onUserClick)
            val deleted = item.get { is_del } == 1
            EmoticonText(
                text = if (deleted) stringResource(R.string.notifications_likes_deleted) else post.content.plainText.ifBlank { thread.title },
                color = ExtendedTheme.colors.textSecondary,
            )
            Text(
                text = if (thread.forumName.isNotBlank()) thread.forumName else thread.title,
                color = ExtendedTheme.colors.text,
                fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth(),
                maxLines = 1,
            )
            if (participants.size > 1) {
                TextButton(onClick = { expanded = !expanded }) {
                    Text(if (expanded) stringResource(R.string.action_show_less) else stringResource(R.string.notifications_like_group, participants.size))
                }
                if (expanded) {
                    participants.drop(1).forEach { event ->
                        event.agreeer?.let { LikeParticipant(it, event.time.toLong(), onUserClick) }
                    }
                }
            }
        }
    }
}

@Composable
private fun LikeParticipant(user: User, timestamp: Long, onUserClick: (Long) -> Unit) {
    val name = user.nameShow.ifBlank { user.name }
    UserHeader(
        avatar = { Avatar(data = StringUtil.getAvatarUrl(user.portrait), size = Sizes.Small, contentDescription = name) },
        name = { Text(name) },
        onClick = { if (user.id > 0L) onUserClick(user.id) },
        desc = { Text(DateTimeUtils.getRelativeTimeString(LocalContext.current, timestamp)) },
    ) { Text(stringResource(R.string.title_notifications_likes), fontSize = 12.sp) }
}
