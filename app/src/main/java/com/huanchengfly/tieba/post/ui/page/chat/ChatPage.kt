package com.huanchengfly.tieba.post.ui.page.chat

import com.huanchengfly.tieba.post.ui.feedback.AppFeedback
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.Divider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.panpf.sketch.compose.AsyncImage
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.im.ImRichContent
import com.huanchengfly.tieba.post.im.ImRichMessages
import com.huanchengfly.tieba.post.models.database.ImMessage
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalInSplitDetailPane
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIslandButton
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.StringUtil.getAvatarUrl
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

/**
 * 1v1 私信聊天页（一期：文本收发）。
 */
@Destination(
    deepLinks = [
        DeepLink(uriPattern = "tblite://chat/{peerUid}")
    ]
)
@Composable
fun ChatPage(
    navigator: DestinationsNavigator,
    peerUid: Long,
    peerName: String = "",
    peerPortrait: String = "",
    chatViewModel: ChatViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by chatViewModel.uiState.collectAsState()
    val uid = LocalAccount.current?.uid.orEmpty()
    val chatKeywords = rememberChatKeywords(uid)
    val rules by BlockManager.rules.collectAsState()
    val filtersReady = chatKeywords != null && rules != null
    val messages = remember(uiState.messages, uid, peerUid, filtersReady) {
        if (filtersReady) uiState.messages.filter { uid.isNotEmpty() && it.uid == uid && it.peerUid == peerUid }
        else emptyList()
    }
    var input by remember(uid, peerUid) { mutableStateOf("") }
    val listState = rememberLazyListState()
    val hapticFeedback = LocalHapticFeedback.current

    LaunchedEffect(chatViewModel, uid, peerUid) {
        chatViewModel.send(ChatUiIntent.Load(peerUid))
    }
    LaunchedEffect(uid, peerUid, messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }
    LaunchedEffect(chatViewModel) {
        chatViewModel.uiEventFlow.collect { event ->
            when (event) {
                is ChatUiEvent.SendFailed -> {
                    // 发送失败把原文退回输入框，避免重打
                    if (input.isEmpty()) input = event.content
                    AppFeedback.show(
                        context,
                        context.getString(R.string.toast_chat_send_failed, event.message)
                    )
                }
            }
        }
    }

    val inSplitPane = LocalInSplitDetailPane.current
    val session = uiState.session?.takeIf { it.uid == uid && it.peerUid == peerUid }
    val displayName = session?.peerName?.ifEmpty { peerName }
        ?.ifEmpty { "用户$peerUid" } ?: peerName.ifEmpty { "用户$peerUid" }
    val displayPortrait = session?.peerPortrait?.ifEmpty { peerPortrait } ?: peerPortrait

    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            if (inSplitPane) {
                // 双栏右窗格嵌入态：外层已消化 statusBars 与顶栏，避免双重状态栏实心留白
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (displayPortrait.isNotEmpty()) {
                            AsyncImage(
                                imageUri = getAvatarUrl(displayPortrait),
                                contentDescription = displayName,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape),
                            )
                        }
                        Text(
                            text = displayName,
                            color = ExtendedTheme.colors.text,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        TopActionIslandButton(
                            icon = Icons.Rounded.Close,
                            description = stringResource(id = R.string.btn_close),
                            onClick = { navigator.navigateUp() },
                        )
                    }
                    Divider(
                        thickness = 0.5.dp,
                        color = ExtendedTheme.colors.divider.copy(alpha = 0.35f),
                    )
                }
            } else {
                TitleCentredToolbar(
                    title = {
                        Text(
                            text = displayName,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        BackNavigationIcon {
                            navigator.navigateUp()
                        }
                    },
                    actions = {
                        if (displayPortrait.isNotEmpty()) {
                            AsyncImage(
                                imageUri = getAvatarUrl(displayPortrait),
                                contentDescription = displayName,
                                modifier = Modifier
                                    .padding(end = 16.dp)
                                    .size(32.dp)
                                    .clip(CircleShape),
                            )
                        }
                    },
                )
            }
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = ContentWidth.Reading)
                    .fillMaxSize(),
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(messages, key = { "${it.uid}-${it.peerUid}-${it.msgId}" }) { message ->
                        val richContent = remember(message.msgType, message.content) {
                            ImRichMessages.decode(message.msgType, message.content)
                        }
                        ChatMessageItem(
                            message = message,
                            peerName = displayName,
                            peerPortrait = displayPortrait,
                            richContent = richContent,
                            filtered = !message.isMine && (rules?.userMatch(peerUid, displayName) != null ||
                                isFilteredChatText(richContent?.searchable ?: message.content, fromMe = false, rules, chatKeywords.orEmpty())),
                        )
                    }
                }
                ChatInputBar(
                    value = input,
                    onValueChange = { input = it },
                    enabled = uid.isNotEmpty() && !uiState.sending,
                    onSend = {
                        val content = input.trim()
                        if (content.isEmpty() || uiState.sending) return@ChatInputBar
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        chatViewModel.send(ChatUiIntent.Send(peerUid, content))
                        input = ""
                    },
                )
            }
        }
    }
}

@Composable
private fun ChatMessageItem(
    message: ImMessage,
    peerName: String,
    peerPortrait: String,
    richContent: ImRichContent?,
    filtered: Boolean,
) {
    val isMine = message.isMine
    var reveal by remember(message.uid, message.msgId, filtered) { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isMine && peerPortrait.isNotEmpty()) {
            AsyncImage(
                imageUri = getAvatarUrl(peerPortrait),
                contentDescription = peerName,
                modifier = Modifier
                    .padding(end = 8.dp)
                    .size(32.dp)
                    .clip(CircleShape),
            )
        }
        if (filtered && !reveal) {
            TextButton(onClick = { reveal = true }) {
                Text(stringResource(R.string.chat_reveal_filtered_message))
            }
            return@Row
        }
        val maxBubbleWidth = if (LocalWindowSizeClass.current.widthSizeClass == WindowWidthSizeClass.Compact) {
            260.dp
        } else {
            360.dp
        }
        val bubbleModifier = Modifier
                .widthIn(max = maxBubbleWidth)
                .clip(
                    RoundedCornerShape(
                        topStart = if (isMine) 16.dp else 4.dp,
                        topEnd = 16.dp,
                        bottomStart = 16.dp,
                        bottomEnd = if (isMine) 4.dp else 16.dp,
                    )
                )
                .background(if (isMine) ExtendedTheme.colors.primary else ExtendedTheme.colors.chip)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        val textColor = if (isMine) ExtendedTheme.colors.onPrimary else ExtendedTheme.colors.text
        if (richContent == null) {
            Text(message.content, fontSize = 15.sp, lineHeight = 21.sp, modifier = bubbleModifier, color = textColor)
        } else {
            ChatRichBubble(richContent, textColor, bubbleModifier)
        }
    }
}

@Composable
private fun ChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    onSend: () -> Unit,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val mainBottom = LocalMainBottomInsets.current
    val effectiveBottomPadding = maxOf(navBottom, mainBottom)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = effectiveBottomPadding)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .weight(1f)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown &&
                        event.isCtrlPressed &&
                        (event.key == Key.Enter || event.key == Key.NumPadEnter) &&
                        enabled &&
                        value.isNotBlank()
                    ) {
                        onSend()
                        true
                    } else {
                        false
                    }
                }
                .clip(RoundedCornerShape(20.dp))
                .background(ExtendedTheme.colors.chip)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            textStyle = TextStyle(
                fontSize = 15.sp,
                color = ExtendedTheme.colors.text,
            ),
            cursorBrush = SolidColor(ExtendedTheme.colors.primary),
            maxLines = 4,
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.chat_input_hint),
                            fontSize = 15.sp,
                            color = ExtendedTheme.colors.textSecondary,
                        )
                    }
                    innerTextField()
                }
            },
        )
        IconButton(onClick = onSend, enabled = enabled) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(id = R.string.chat_btn_send_desc),
                tint = if (value.isBlank()) {
                    ExtendedTheme.colors.textDisabled
                } else {
                    ExtendedTheme.colors.primary
                },
            )
        }
    }
}
