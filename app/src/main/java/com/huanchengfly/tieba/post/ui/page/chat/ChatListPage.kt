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
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.TextButton
import androidx.compose.material.Text
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.im.ImManager
import com.huanchengfly.tieba.post.im.ImStatus
import com.huanchengfly.tieba.post.models.database.ImSession
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ChatPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import androidx.compose.foundation.layout.widthIn
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberOpenSplitChat
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.page.user.PermissionSettingDialogM2
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getAvatarUrl
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val collapseKey = remember { booleanPreferencesKey(COLLAPSE_STRANGER_CHATS) }
    val collapseStrangers by context.dataStore.collectPreferenceAsState(key = collapseKey, defaultValue = false)
    val contacted by key(uid) {
        remember(uid) {
            if (uid.isBlank()) flowOf<Set<Long>?>(null) else DatabaseUtil.getImContactedPeers(uid).map { it.toSet() }
        }.collectAsState(initial = null)
    }
    val rules by BlockManager.rules.collectAsState()
    val chatKeywords = rememberChatKeywords(uid)
    var showKeywordEditor by remember(uid) { mutableStateOf(false) }
    var showBlocked by rememberSaveable(uid) { mutableStateOf(false) }
    var showStrangers by rememberSaveable(uid) { mutableStateOf(false) }
    LaunchedEffect(chatListViewModel, uid) {
        chatListViewModel.onAccountChanged(uid)
        chatListViewModel.send(ChatListUiIntent.Subscribe(uid))
    }
    LaunchedEffect(chatListViewModel, context) {
        chatListViewModel.actionEvents.collect { event ->
            when (event) {
                is ChatListActionEvent.Toast -> context.toastShort(event.messageRes)
            }
        }
    }
    val uiState by chatListViewModel.uiState.collectAsState()
    val groups = remember(uiState.sessions, uid, rules, contacted, collapseStrangers, chatKeywords) {
        groupChatSessions(uiState.sessions, uid, rules, contacted, collapseStrangers, chatKeywords.orEmpty())
    }
    val actionState by chatListViewModel.actionState.collectAsState()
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
            if (loggedIn) {
                val colors = ExtendedTheme.colors
                val pillBg = if (colors.card == colors.background) colors.floorCard else colors.card
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = ContentWidth.FeedSingle)
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100))
                                .background(pillBg)
                                .clickable(enabled = chatKeywords != null) { showKeywordEditor = true }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.chat_keyword_settings),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textSecondary,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100))
                                .background(if (collapseStrangers) colors.primaryContainer else pillBg)
                                .clickable {
                                    scope.launch { context.dataStore.edit { it[collapseKey] = !collapseStrangers } }
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = stringResource(if (collapseStrangers) R.string.chat_expand_strangers_setting else R.string.chat_collapse_strangers_setting),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (collapseStrangers) colors.onPrimaryContainer else colors.textSecondary,
                            )
                        }
                    }
                }
            }
            if (loggedIn && (chatKeywords == null || rules == null)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (groups.visible.isEmpty() && groups.blocked.isEmpty() && groups.strangers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = LocalMainBottomInsets.current),
                    contentAlignment = Alignment.Center,
                ) {
                    EmptyState(
                        title = stringResource(
                            id = if (loggedIn) R.string.chat_empty_title else R.string.title_empty_login
                        ),
                        subtitle = stringResource(
                            id = if (loggedIn) R.string.chat_empty_subtitle else R.string.chat_empty_login_subtitle
                        ),
                        illustration = EmptyIllustration.Box,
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
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = ContentWidth.FeedSingle)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = 4.dp,
                            bottom = 14.dp + LocalMainBottomInsets.current,
                        ),
                    ) {
                        items(groups.visible, key = { it.peerUid }) { session ->
                            GroupedChatSessionItem(session, chatListViewModel)
                        }
                        if (groups.strangers.isNotEmpty()) {
                            item("strangers") {
                                ChatGroupFoldPill(
                                    text = stringResource(if (showStrangers) R.string.chat_fold_stranger_group else R.string.chat_stranger_group, groups.strangers.size),
                                    onClick = { showStrangers = !showStrangers },
                                )
                            }
                            if (showStrangers) items(groups.strangers, key = { it.peerUid }) { session ->
                                GroupedChatSessionItem(session, chatListViewModel)
                            }
                        }
                        if (groups.blocked.isNotEmpty()) {
                            item("blocked") {
                                ChatGroupFoldPill(
                                    text = stringResource(if (showBlocked) R.string.chat_fold_blocked_group else R.string.chat_blocked_group, groups.blocked.size),
                                    onClick = { showBlocked = !showBlocked },
                                )
                            }
                            if (showBlocked) items(groups.blocked, key = { it.peerUid }) { session ->
                                GroupedChatSessionItem(session, chatListViewModel, hidePreview = true)
                            }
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

    if (loggedIn && showKeywordEditor && chatKeywords != null) {
        ChatKeywordEditor(uid, chatKeywords) { showKeywordEditor = false }
    }
    val permissionDialog = actionState.permissionDialog?.takeIf { it.target.accountUid == uid }
    if (permissionDialog != null) {
        val dialogState = rememberDialogState()
        LaunchedEffect(permissionDialog.requestId) {
            dialogState.show = true
        }
        PermissionSettingDialogM2(
            dialogState = dialogState,
            initialPermissionList = permissionDialog.permissions,
            onDismissRequest = {
                chatListViewModel.dismissPermissionDialog(permissionDialog.requestId)
            },
            onConfirm = { updatedBean ->
                chatListViewModel.confirmBlockUser(permissionDialog.requestId, updatedBean)
            },
        )
    }
}

@Composable
private fun GroupedChatSessionItem(session: ImSession, viewModel: ChatListViewModel, hidePreview: Boolean = false) {
    val navigator = LocalNavigator.current
    val openSplitChat = rememberOpenSplitChat(navigator)
    ChatSessionItem(
        session = session,
        preview = if (hidePreview) stringResource(R.string.chat_filtered_message) else session.lastMsgPreview,
        actionable = ChatActionTarget(session.uid, session.peerUid).isActionable,
        onClick = {
            viewModel.onSessionSelected(session.peerUid)
            openSplitChat(session.peerUid, session.peerName, session.peerPortrait)
        },
        onBlockUser = { viewModel.requestBlockUser(session.peerUid) },
        onAddToLocalBlockList = { viewModel.addLocalBlock(session.peerUid, session.peerName) },
    )
}

@Composable
private fun ChatGroupFoldPill(text: String, onClick: () -> Unit) {
    val colors = ExtendedTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(100))
                .background(colors.floorCard)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Text(
                text = text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun ChatStatusBanner(message: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(ExtendedTheme.colors.floorCard)
            .clickable(onClick = onRetry)
            .padding(horizontal = 14.dp, vertical = 9.dp),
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
private fun ChatSessionItem(
    session: ImSession,
    preview: String,
    actionable: Boolean,
    onClick: () -> Unit,
    onBlockUser: () -> Unit,
    onAddToLocalBlockList: () -> Unit,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val handleClick: () -> Unit = {
        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onClick()
    }
    if (actionable) {
        val menuState = rememberMenuState()
        LongClickMenu(
            menuContent = {
                DropdownMenuItem(
                    onClick = {
                        menuState.dismiss()
                        onBlockUser()
                    }
                ) {
                    Text(text = stringResource(id = R.string.chat_action_block_user))
                }
                DropdownMenuItem(
                    onClick = {
                        menuState.dismiss()
                        onAddToLocalBlockList()
                    }
                ) {
                    Text(text = stringResource(id = R.string.menu_add_user_to_black_list))
                }
            },
            modifier = Modifier.fillMaxWidth(),
            menuState = menuState,
            shape = RoundedCornerShape(14.dp),
            onClick = handleClick,
        ) {
            ChatSessionContent(session = session, preview = preview)
        }
    } else {
        ChatSessionContent(
            session = session,
            preview = preview,
            modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = handleClick),
        )
    }
}

@Composable
private fun ChatSessionContent(session: ImSession, preview: String, modifier: Modifier = Modifier) {
    val colors = ExtendedTheme.colors
    val cardSurface = if (colors.card == colors.background) colors.floorCard else colors.card
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(cardSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Avatar(
            data = getAvatarUrl(session.peerPortrait),
            size = 44.dp,
            contentDescription = session.peerName,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = session.peerName.ifEmpty { "用户${session.peerUid}" },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                    color = colors.text,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatChatTime(session.lastMsgTime),
                    fontSize = 11.5.sp,
                    color = colors.textSecondary,
                )
            }
            Text(
                text = preview,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = colors.textSecondary,
            )
        }
        if (session.unreadCount > 0) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100))
                    .background(colors.primary)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (session.unreadCount > 99) "99+" else session.unreadCount.toString(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onPrimary,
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
