package com.huanchengfly.tieba.post.ui.page.main.notifications.list

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import android.app.NotificationManager
import android.content.Context
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.services.NotifyJobService
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SubPostsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.main.adaptive.AdaptiveFeedLayout
import com.huanchengfly.tieba.post.ui.page.main.adaptive.SplitThreadRequest
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberOpenSplitSubPosts
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberOpenSplitThreadRequest
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.EmoticonText
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.FollowedForumsCache
import com.huanchengfly.tieba.post.utils.StringUtil
import kotlinx.collections.immutable.persistentListOf

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun NotificationsListPage(
    type: NotificationsType,
    viewModel: NotificationsListViewModel = when (type) {
        NotificationsType.ReplyMe -> pageViewModel<NotificationsListUiIntent, ReplyMeListViewModel>()
        NotificationsType.AtMe -> pageViewModel<NotificationsListUiIntent, AtMeListViewModel>()
        NotificationsType.Likes -> error("点赞消息使用 LikesNotificationsPage")
    }
) {
    val account = LocalAccount.current
    val accountUid = account?.uid
    val loggedIn = account != null
    // 未登录时首个 Refresh 跳过，避免刷出「请登录」错误；登录/切号由 LaunchedEffect(accountUid) 清空并刷新
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.loadedAccountUid = accountUid
        if (loggedIn) {
            viewModel.send(NotificationsListUiIntent.Refresh)
        }
        viewModel.initialized = true
    }
    LaunchedEffect(accountUid) {
        if (viewModel.initialized && viewModel.loadedAccountUid != accountUid) {
            viewModel.loadedAccountUid = accountUid
            viewModel.send(NotificationsListUiIntent.Clear)
            if (accountUid != null) {
                viewModel.send(NotificationsListUiIntent.Refresh)
            }
        }
    }
    val context = LocalContext.current
    // 进入消息页即视为已读：清掉消息轮询挂上的系统通知（只清消息两类，不波及更新进度等）
    LaunchedEffect(Unit) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(NotifyJobService.ID_REPLY)
        notificationManager.cancel(NotifyJobService.ID_AT)
    }
    val navigator = LocalNavigator.current
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::isRefreshing,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::isLoadingMore,
        initial = false
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::hasMore,
        initial = true
    )
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::data,
        initial = persistentListOf()
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = NotificationsListUiState::currentPage,
        initial = 1
    )
    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = { viewModel.send(NotificationsListUiIntent.Refresh) }
    )
    val lazyListState = rememberLazyListState()
    Box(
        modifier = Modifier.pullRefresh(pullRefreshState)
    ) {
        when {
            !loggedIn -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = LocalMainBottomInsets.current),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = stringResource(id = R.string.title_empty_login),
                    subtitle = stringResource(id = R.string.notifications_empty_login_subtitle),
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

            data.isEmpty() && !isRefreshing -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = LocalMainBottomInsets.current),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = stringResource(id = R.string.notifications_empty_title),
                    subtitle = stringResource(id = R.string.notifications_empty_subtitle),
                    illustration = EmptyIllustration.Hide,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            else -> {
                val staggeredGridState = rememberLazyStaggeredGridState()
                var activeColumns by remember { mutableStateOf(1) }
                LoadMoreLayout(
                    isLoading = isLoadingMore,
                    onLoadMore = { viewModel.send(NotificationsListUiIntent.LoadMore(currentPage + 1)) },
                    loadEnd = !hasMore,
                    lazyListState = if (activeColumns > 1) null else lazyListState,
                    staggeredGridState = if (activeColumns > 1) staggeredGridState else null,
                    indicatorBottomInset = LocalMainBottomInsets.current,
                ) {
                    val colors = ExtendedTheme.colors
                    val cardSurface = if (colors.card == colors.background) colors.floorCard else colors.card
                    val followedSnapshot by FollowedForumsCache.snapshots.collectAsStateWithLifecycle()
                    val openSplitThread = rememberOpenSplitThreadRequest(navigator)
                    val openSplitSubPosts = rememberOpenSplitSubPosts(navigator)

                    @Composable
                    fun NotificationItemCard(
                        item: MessageItemData,
                        inGrid: Boolean,
                    ) {
                        val (info, blocked) = item
                        val content: @Composable () -> Unit = {
                            BlockableContent(
                                blocked = blocked,
                                blockedTip = {
                                    BlockTip {
                                        Text(text = stringResource(id = R.string.tip_blocked_message))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val openTarget: () -> Unit = {
                                    if (info.isFloor == "1") {
                                        openSplitSubPosts(
                                            info.threadId!!.toLong(),
                                            0L,
                                            0L,
                                            info.postId!!.toLong(),
                                            true,
                                        )
                                    } else {
                                        openSplitThread(
                                            SplitThreadRequest(
                                                threadId = info.threadId!!.toLong(),
                                                postId = info.postId!!.toLong(),
                                            )
                                        )
                                    }
                                }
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
                                        .debounceClickable(onClick = openTarget)
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (info.replyer != null) {
                                        UserHeader(
                                            avatar = {
                                                Avatar(
                                                    data = StringUtil.getAvatarUrl(info.replyer.portrait),
                                                    size = Sizes.Small,
                                                    contentDescription = null
                                                )
                                            },
                                            name = {
                                                Text(
                                                    text = info.replyer.nameShow ?: info.replyer.name ?: ""
                                                )
                                            },
                                            onClick = {
                                                navigator.navigate(UserProfilePageDestination(info.replyer.id!!.toLong()))
                                            },
                                            desc = {
                                                Text(
                                                    text = DateTimeUtils.getRelativeTimeString(
                                                        LocalContext.current,
                                                        info.time!!
                                                    )
                                                )
                                            },
                                        ) {}
                                    }
                                    EmoticonText(text = info.content ?: "", fontSize = 14.sp)
                                    val quoteText = if (type == NotificationsType.ReplyMe) {
                                        if ("1" == info.isFloor) {
                                            info.quoteContent
                                        } else {
                                            stringResource(
                                                id = R.string.text_message_list_item_reply_my_thread,
                                                info.title ?: ""
                                            )
                                        }
                                    } else {
                                        info.title
                                    }
                                    if (quoteText != null) {
                                        EmoticonText(
                                            text = quoteText,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(colors.floorCard)
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            color = colors.textSecondary,
                                            fontSize = 12.5.sp,
                                        )
                                    }
                                    val forumName = info.forumName?.trim().orEmpty()
                                    if (forumName.isNotEmpty()) {
                                        val cachedAvatar = remember(followedSnapshot, forumName) {
                                            followedSnapshot.forums.values.firstOrNull {
                                                it.forumName.equals(forumName, ignoreCase = true)
                                            }?.avatar?.takeIf(String::isNotBlank)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(100))
                                                .background(colors.floorCard)
                                                .debounceClickable(onClick = { navigator.navigate(ForumPageDestination(forumName)) })
                                                .padding(start = 4.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Avatar(
                                                data = cachedAvatar,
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
                                }
                            }
                        }
                        if (inGrid) content() else Container { content() }
                    }

                    AdaptiveFeedLayout(
                        lazyListState = lazyListState,
                        staggeredGridState = staggeredGridState,
                        onColumnsChanged = { activeColumns = it },
                        singleColumnContent = { listState ->
                            MyLazyColumn(
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = 6.dp,
                                    bottom = 14.dp + LocalMainBottomInsets.current
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                state = listState,
                            ) {
                                items(
                                    items = data,
                                    key = { "${it.info.postId}_${it.info.replyer?.id}_${it.info.time}" },
                                ) { item ->
                                    NotificationItemCard(item = item, inGrid = false)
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
                                staggeredItems(
                                    items = data,
                                    key = { "${it.info.postId}_${it.info.replyer?.id}_${it.info.time}" },
                                ) { item ->
                                    Box(modifier = Modifier.animateItem()) {
                                        NotificationItemCard(item = item, inGrid = true)
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }

        if (loggedIn && data.isNotEmpty()) {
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
