package com.huanchengfly.tieba.post.ui.page.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Text
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.im.ImManager
import com.huanchengfly.tieba.post.im.ImStatus
import com.huanchengfly.tieba.post.models.database.ImSession
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ChatPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil.getAvatarUrl
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 私信会话列表（嵌入「消息」页 pager 的「私信」tab）。
 */
@OptIn(ExperimentalMaterialApi::class)
@Composable
fun ChatListPage(chatListViewModel: ChatListViewModel = viewModel()) {
    val navigator = LocalNavigator.current
    val account = LocalAccount.current
    val uid = account?.uid.orEmpty()
    val loggedIn = uid.isNotEmpty()
    LaunchedEffect(chatListViewModel, uid) {
        chatListViewModel.send(ChatListUiIntent.Subscribe(uid))
    }
    val uiState by chatListViewModel.uiState.collectAsState()
    val imStatus by ImManager.imStatus.collectAsState()
    val pullRefreshState = rememberPullRefreshState(
        refreshing = uiState.refreshing,
        onRefresh = {
            if (loggedIn) {
                chatListViewModel.send(ChatListUiIntent.PullNow)
            }
        },
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pullRefresh(pullRefreshState, enabled = loggedIn),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (loggedIn && imStatus is ImStatus.Error) {
                ChatStatusBanner(
                    message = (imStatus as ImStatus.Error).throwable.message
                        ?.takeIf { it.isNotBlank() }
                        ?: stringResource(id = R.string.chat_status_disconnected),
                    onRetry = { ImManager.reconnect() },
                )
            }
            if (uiState.sessions.isEmpty()) {
                // 外层 Box 负责居中：EmptyState 内容块宽 0.9 屏宽，直接放进 pager 页会贴左
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = stringResource(
                            id = if (loggedIn) R.string.chat_empty_title else R.string.title_empty_login
                        ),
                        subtitle = stringResource(
                            id = if (loggedIn) R.string.chat_empty_subtitle else R.string.chat_empty_login_subtitle
                        ),
                        illustration = EmptyIllustration.Hide,
                        modifier = Modifier.fillMaxWidth(),
                        actions = {
                            if (!loggedIn) {
                                Button(
                                    onClick = { navigator.navigate(LoginPageDestination) },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(text = stringResource(id = R.string.button_login))
                                }
                            }
                        },
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 12.dp + LocalMainBottomInsets.current),
                ) {
                    items(uiState.sessions, key = { "${it.uid}-${it.peerUid}" }) { session ->
                        ChatSessionItem(session = session) {
                            navigator.navigate(
                                ChatPageDestination(
                                    peerUid = session.peerUid,
                                    peerName = session.peerName,
                                    peerPortrait = session.peerPortrait,
                                )
                            )
                        }
                    }
                }
            }
        }

        if (loggedIn) {
            PullRefreshLogoIndicator(
                refreshing = uiState.refreshing,
                state = pullRefreshState,
                modifier = Modifier.align(Alignment.TopCenter),
                backgroundColor = ExtendedTheme.colors.pullRefreshIndicator,
                contentColor = ExtendedTheme.colors.onPrimary,
            )
        }
    }
}

@Composable
private fun ChatStatusBanner(message: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(ExtendedTheme.colors.chip)
            .clickable(onClick = onRetry)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(id = R.string.chat_status_error_banner, message),
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = ExtendedTheme.colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(id = R.string.button_retry),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = ExtendedTheme.colors.primary,
        )
    }
}

@Composable
private fun ChatSessionItem(session: ImSession, onClick: () -> Unit) {
    val hapticFeedback = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(
            data = getAvatarUrl(session.peerPortrait),
            size = 48.dp,
            contentDescription = session.peerName,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = session.peerName.ifEmpty { "用户${session.peerUid}" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                    color = ExtendedTheme.colors.text,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatChatTime(session.lastMsgTime),
                    fontSize = 12.sp,
                    color = ExtendedTheme.colors.textSecondary,
                )
            }
            Text(
                text = session.lastMsgPreview,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = ExtendedTheme.colors.textSecondary,
            )
        }
        if (session.unreadCount > 0) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(ExtendedTheme.colors.primary),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (session.unreadCount > 99) "99+" else session.unreadCount.toString(),
                    fontSize = 11.sp,
                    color = ExtendedTheme.colors.onPrimary,
                )
            }
        }
    }
}

/** 会话时间显示：当日显示时分，跨日显示日期 */
internal fun formatChatTime(timestampSeconds: Long): String {
    if (timestampSeconds <= 0L) return ""
    val date = Date(timestampSeconds * 1000)
    val todayStart = java.util.Calendar.getInstance().apply {
        timeInMillis = System.currentTimeMillis()
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val pattern = if (date.time >= todayStart) "HH:mm" else "yyyy-MM-dd"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(date)
}
