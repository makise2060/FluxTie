package com.huanchengfly.tieba.post.ui.page.reply

import android.net.Uri
import android.util.Log
import android.view.View
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Checkbox
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Tab
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onVisibilityChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.core.widget.addTextChangedListener
import com.github.panpf.sketch.compose.AsyncImage
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.models.database.Draft
import com.huanchengfly.tieba.post.models.database.MemeEmoticon
import com.huanchengfly.tieba.post.pxToDpFloat
import com.huanchengfly.tieba.post.repository.MemeRepository
import com.huanchengfly.tieba.post.toMD5
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.page.settings.meme.LocalStickerGrid
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.ReplyPageDestination
import com.huanchengfly.tieba.post.ui.page.reply.ReplyPanelType.EMOJI
import com.huanchengfly.tieba.post.ui.page.reply.ReplyPanelType.IMAGE
import com.huanchengfly.tieba.post.ui.page.reply.ReplyPanelType.NONE
import com.huanchengfly.tieba.post.ui.utils.imeNestedScroll
import com.huanchengfly.tieba.post.ui.widgets.compose.BaseDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyBackHandler
import com.huanchengfly.tieba.post.ui.widgets.compose.PagerTabIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.TabRow
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.edittext.widget.UndoableEditText
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import com.huanchengfly.tieba.post.utils.Emoticon
import com.huanchengfly.tieba.post.utils.EmoticonManager
import com.huanchengfly.tieba.post.utils.PickMediasRequest
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.hideKeyboard
import com.huanchengfly.tieba.post.utils.showKeyboard
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.ramcosta.composedestinations.spec.DestinationStyleBottomSheet
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.max

import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalRootWindowSizeClass
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.MemeEmoticonPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.page.main.adaptive.resolveAdaptiveSpec
import com.huanchengfly.tieba.post.ui.page.settings.search.SettingsDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.dialogs.DirectionState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding

data class ReplyArgs(
    val forumId: Long,
    val forumName: String,
    val threadId: Long,
    val postId: Long? = null,
    val subPostId: Long? = null,
    val replyUserId: Long? = null,
    val replyUserName: String? = null,
    val replyUserPortrait: String? = null,
    val tbs: String? = null,
    val replyFloor: Int = 0,
)

@Composable
fun ReplyDialog(
    args: ReplyArgs,
    state: DialogState = rememberDialogState(),
) {
    val rootSizeClass = LocalRootWindowSizeClass.current
    val adaptiveSpec = remember(rootSizeClass) { resolveAdaptiveSpec(rootSizeClass) }
    val isCompact = rootSizeClass.widthSizeClass == WindowWidthSizeClass.Compact
    val useFormSheet = adaptiveSpec.allowFormSheet
    val navigator = LocalNavigator.current
    BaseDialog(
        dialogState = state,
        direction = if (useFormSheet) DirectionState.CENTER else DirectionState.BOTTOM,
        imePadding = useFormSheet,
    ) {
        Surface(
            modifier = Modifier
                .then(
                    if (isCompact) {
                        Modifier.fillMaxWidth()
                    } else {
                        Modifier
                            .padding(horizontal = 24.dp, vertical = if (useFormSheet) 20.dp else 0.dp)
                            .widthIn(max = 640.dp)
                            .fillMaxWidth()
                    }
                ),
            shape = if (useFormSheet) {
                RoundedCornerShape(28.dp)
            } else {
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            },
            color = ExtendedTheme.colors.card,
            elevation = if (useFormSheet) 8.dp else 0.dp,
        ) {
            ReplyPageContent(
                viewModel = pageViewModel(
                    key = "reply_dialog_${args.threadId}_${args.postId ?: 0L}_${args.subPostId ?: 0L}"
                ),
                onBack = { dismiss() },
                onOpenEmoticonSettings = {
                    dismiss()
                    if (adaptiveSpec.allowSplitPane) {
                        navigator.navigate(SettingsPageDestination(initialDest = SettingsDestination.MEME.name))
                    } else {
                        navigator.navigate(MemeEmoticonPageDestination)
                    }
                },
                forumId = args.forumId,
                forumName = args.forumName,
                threadId = args.threadId,
                postId = args.postId,
                subPostId = args.subPostId,
                replyUserId = args.replyUserId,
                replyUserName = args.replyUserName,
                replyUserPortrait = args.replyUserPortrait,
                tbs = args.tbs,
                replyFloor = args.replyFloor,
                isDialog = true
            )
        }
    }
}

/** 官方贴吧客户端包名（普通版 / 极速版），「使用官方客户端回贴」跳转时优先匹配。 */

@OptIn(
    ExperimentalLayoutApi::class,
    FlowPreview::class
)
@Composable
internal fun ReplyPageContent(
    viewModel: ReplyViewModel,
    onBack: () -> Unit,
    onOpenEmoticonSettings: () -> Unit = {},
    forumId: Long,
    forumName: String,
    threadId: Long,
    postId: Long? = null,
    subPostId: Long? = null,
    replyUserId: Long? = null,
    replyUserName: String? = null,
    replyUserPortrait: String? = null,
    tbs: String? = null,
    replyFloor: Int = 0,
    isDialog: Boolean = false,
) {
    val hash = remember(forumId, threadId, postId, subPostId) {
        "${threadId}_${postId}_${subPostId}".toMD5()
    }
    val titleDraftHash = remember(hash, forumId, AccountUtil.LocalAccount.current?.uid) {
        "${hash}:title:${forumId}:${AccountUtil.currentAccount?.uid.orEmpty()}"
    }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val curTbs = remember(tbs) { tbs ?: AccountUtil.getAccountInfo { this.tbs }.orEmpty() }
    val composerColors = ExtendedTheme.colors

    val isUploading by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::isUploading,
        initial = false
    )
    val isSending by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::isSending,
        initial = false
    )
    val isReplying by remember { derivedStateOf { isUploading || isSending } }
    val replySuccess by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::replySuccess,
        initial = false
    )
    val curKeyboardType by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::replyPanelType,
        initial = NONE
    )
    val selectedImageList by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::selectedImageList,
        initial = persistentListOf()
    )
    val isOriginImage by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::isOriginImage,
        initial = false
    )

    val replyType by viewModel.uiState.collectPartialAsState(
        prop1 = ReplyUiState::replyType,
        initial = NONE
    )
    val isTopicThread = forumId != 0L && threadId == 0L
    LaunchedEffect(forumId, threadId) {
        if (isTopicThread) viewModel.send(ReplyUiIntent.SwitchReplyType(ReplyType.TOPIC_THREAD))
    }
    val keyboardController = LocalSoftwareKeyboardController.current
    var initialText by remember { mutableStateOf("") }
    var threadTitle by rememberSaveable(hash) { mutableStateOf("") }
    var draftsLoaded by remember(hash) { mutableStateOf(false) }
    var waitEditTextToSet by remember { mutableStateOf(false) }
    var editTextView by remember { mutableStateOf<UndoableEditText?>(null) }
    fun getText(): String {
        return editTextView?.text?.toString().orEmpty()
    }

    fun setText(text: String) {
        if (editTextView != null) {
            editTextView?.setText(StringUtil.getEmoticonContent(editTextView!!, text))
            editTextView?.setSelection(text.length)
        } else {
            initialText = text
            waitEditTextToSet = true
        }
    }

    fun insertEmoticon(text: String) {
        editTextView?.apply {
            val start = selectionStart
            this.text?.insert(start, text)
            this.setText(StringUtil.getEmoticonContent(this, this.text))
            setSelection(start + text.length)
        }
    }

    val curTextFlow = remember(hash) { MutableStateFlow("") }
    val curText by curTextFlow.collectAsState()
    LaunchedEffect(hash) {
        val draft = DatabaseUtil.getDraft(hash)
        setText(draft?.content.orEmpty())
        threadTitle = DatabaseUtil.getDraft(titleDraftHash)?.content.orEmpty()
        draftsLoaded = true
        curTextFlow
            .sample(500)
            .distinctUntilChanged()
            .collect {
                if (!replySuccess) {
                    DatabaseUtil.saveDraft(hash, it)
                }
            }
    }
    val textLength by remember { derivedStateOf { curText.length } }
    val isTextEmpty by remember { derivedStateOf { curText.isEmpty() } }
    LaunchedEffect(draftsLoaded, threadTitle, replySuccess) {
        if (draftsLoaded && isTopicThread && !replySuccess) {
            kotlinx.coroutines.delay(500)
            DatabaseUtil.saveDraft(titleDraftHash, threadTitle)
        }
    }
    val validPostId = postId?.takeIf { it > 0L }
    val validSubPostId = subPostId?.takeIf { it > 0L }
    val cleanReplyUser = replyUserName?.trim()?.takeIf { it.isNotEmpty() }
    val composerHint = when {
        isTopicThread || replyType == ReplyType.TOPIC_THREAD -> context.getString(R.string.tip_thread_content)
        validSubPostId != null && cleanReplyUser != null ->
            context.getString(R.string.hint_reply, cleanReplyUser)
        validPostId != null && replyFloor > 0 && cleanReplyUser != null ->
            context.getString(R.string.composer_reply_floor_hint, replyFloor, cleanReplyUser)
        validPostId != null && cleanReplyUser != null ->
            context.getString(R.string.hint_reply, cleanReplyUser)
        validPostId != null && replyFloor > 0 ->
            context.getString(R.string.tip_reply_floor_bar, replyFloor)
        validPostId != null ->
            context.getString(R.string.composer_reply_current_floor)
        else -> context.getString(R.string.tip_reply)
    }
    val composerHeaderTitle = when {
        isTopicThread -> stringResource(R.string.composer_new_thread)
        validSubPostId != null && cleanReplyUser != null ->
            stringResource(R.string.hint_reply, cleanReplyUser)
        validPostId != null && replyFloor > 0 ->
            stringResource(R.string.composer_reply_floor_title, replyFloor)
        validPostId != null && cleanReplyUser != null ->
            stringResource(R.string.hint_reply, cleanReplyUser)
        validPostId != null ->
            stringResource(R.string.composer_reply_current_floor)
        else -> stringResource(R.string.composer_reply_thread)
    }
    val composerTargetLabel = when {
        isTopicThread -> stringResource(R.string.composer_destination, forumName)
        validSubPostId != null && cleanReplyUser != null -> {
            if (replyFloor > 0) {
                "${stringResource(R.string.tip_post_floor, replyFloor)} · ${stringResource(R.string.composer_reply_subpost_target, cleanReplyUser)}"
            } else {
                stringResource(R.string.composer_reply_subpost_target, cleanReplyUser)
            }
        }
        validPostId != null && replyFloor > 0 && cleanReplyUser != null ->
            stringResource(R.string.composer_reply_floor_target, replyFloor, cleanReplyUser)
        validPostId != null && cleanReplyUser != null ->
            stringResource(R.string.composer_reply_subpost_target, cleanReplyUser)
        validPostId != null && replyFloor > 0 ->
            stringResource(R.string.tip_post_floor, replyFloor)
        validPostId != null ->
            stringResource(R.string.composer_reply_current_floor)
        else -> stringResource(R.string.composer_destination, forumName)
    }
    LaunchedEffect(composerHint, editTextView) {
        editTextView?.hint = composerHint
    }
    viewModel.onEvent<ReplyUiEvent.ReplySuccess> {
        if (it.expInc.isEmpty()) {
            context.toastShort(R.string.toast_add_thread_success_default)
        } else {
            context.toastShort(R.string.toast_reply_success, it.expInc)
        }
        coroutineScope.launch {
            DatabaseUtil.deleteDraft(hash)
            DatabaseUtil.deleteDraft(titleDraftHash)
            onBack()
        }
    }

    var waitUploadSuccessToSend by remember { mutableStateOf(false) }
    viewModel.onEvent<ReplyUiEvent.UploadSuccess> {
        if (waitUploadSuccessToSend) {
            waitUploadSuccessToSend = false
            val imageContent = it.resultList
                .joinToString("\n") { image ->
                    "#(pic,${image.picId ?: 0},${image.picInfo?.originPic?.width ?: 0},${image.picInfo?.originPic?.height ?: 0})"
                }
            viewModel.send(
                ReplyUiIntent.Send(
                    "${getText()}\n$imageContent",
                    forumId,
                    forumName,
                    threadId,
                    curTbs,
                    title = threadTitle.takeIf { isTopicThread },
                    postId,
                    subPostId,
                    replyUserId,
                )
            )
        }
    }

    var closingPanel by remember { mutableStateOf(false) }
    var startClosingAnimation by remember { mutableStateOf(false) }

    fun showKeyboard() {
        editTextView?.post {
            editTextView?.requestFocus()
            showKeyboard(context, editTextView!!)
        }
        keyboardController?.show()
    }

    fun hideKeyboard() {
        editTextView?.apply {
            hideKeyboard(context, this)
            clearFocus()
        }
        keyboardController?.hide()
    }

    fun switchToPanel(type: ReplyPanelType) {
        if (curKeyboardType == type || type == NONE) {
            if (curKeyboardType != NONE) {
                showKeyboard()
                closingPanel = true
                startClosingAnimation = false
            }
            viewModel.send(ReplyUiIntent.SwitchPanel(NONE))
        } else {
            hideKeyboard()
            viewModel.send(ReplyUiIntent.SwitchPanel(type))
        }
    }


    MyBackHandler(
        enabled = curKeyboardType != NONE,
        currentScreen = ReplyPageDestination.takeUnless { isDialog }
    ) {
        switchToPanel(NONE)
    }

    val density = LocalDensity.current
    val imeInset = WindowInsets.ime
    val imeAnimationTargetInset = WindowInsets.imeAnimationTarget

    val imeCurrentHeight by produceState(initialValue = 0, imeInset, density) {
        snapshotFlow { imeInset.getBottom(density) }
            .distinctUntilChanged()
            .collect { value = it }
    }
    val imeAnimationTargetHeight by produceState(
        initialValue = 0,
        imeAnimationTargetInset,
        density
    ) {
        snapshotFlow { imeAnimationTargetInset.getBottom(density) }
            .distinctUntilChanged()
            .collect { value = it }
    }
    val imeAnimationEnd by remember { derivedStateOf { imeCurrentHeight == imeAnimationTargetHeight } }
    val imeVisibleHeightPx by produceState(
        initialValue = remember { context.appPreferences.imeHeight },
        imeAnimationTargetInset,
        density
    ) {
        snapshotFlow { imeAnimationTargetInset.getBottom(density) }
            .filter { it > 0 }
            .distinctUntilChanged()
            .collect {
                context.appPreferences.imeHeight = it
                value = it
            }
    }

    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val panelHeight by remember(screenHeightDp) {
        derivedStateOf {
            val imeDp = max(imeVisibleHeightPx.pxToDpFloat(), 220f)
            val maxAllowed = (screenHeightDp * 0.46f).coerceIn(200f, 340f)
            imeDp.coerceAtMost(maxAllowed).dp
        }
    }

    LaunchedEffect(closingPanel, imeAnimationEnd) {
        if (closingPanel) {
            if (!startClosingAnimation && !imeAnimationEnd) {
                startClosingAnimation = true
            } else if (startClosingAnimation && imeAnimationEnd) {
                closingPanel = false
                startClosingAnimation = false
            }
        }
    }

    val canSend by remember { derivedStateOf { curText.isNotBlank() || selectedImageList.isNotEmpty() } }

    val textFieldScrollState = rememberScrollState()

    val parentModifier = if (curKeyboardType == NONE && !closingPanel) {
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .consumeWindowInsets(WindowInsets.ime)
    } else {
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .consumeWindowInsets(WindowInsets.ime)
    }

    val submitReply = {
        val replyContent = if (subPostId == null || subPostId == 0L) {
            getText()
        } else {
            "回复 #(reply, ${replyUserPortrait}, ${replyUserName}) :${getText()}"
        }
        if (selectedImageList.isEmpty()) {
            viewModel.send(
                ReplyUiIntent.Send(
                    content = replyContent,
                    forumId = forumId,
                    forumName = forumName,
                    threadId = threadId,
                    tbs = curTbs,
                    title = threadTitle.takeIf { isTopicThread },
                    postId = postId,
                    subPostId = subPostId,
                    replyUserId = replyUserId
                )
            )
        } else {
            waitUploadSuccessToSend = true
            viewModel.send(
                ReplyUiIntent.UploadImages(
                    forumName,
                    selectedImageList,
                    isOriginImage
                )
            )
        }
    }

    Column(
        modifier = parentModifier
//            .onFirstVisible() {
//                if (editTextView != null) {
//                    showKeyboard()
//                }
//            }
            .onVisibilityChanged { visibility ->
                if (imeAnimationEnd && (visibility && imeAnimationTargetHeight == 0)) {
                    showKeyboard()
                }
                if (imeAnimationEnd && (!visibility && imeAnimationTargetHeight > 10)) {
                    hideKeyboard()
                }
            }
            .padding(bottom = with(density) {
                imeAnimationTargetHeight.toDp()
            }),
        verticalArrangement = Arrangement.Bottom
    ) {
        val keyboardHeight = with(density) { imeAnimationTargetHeight.toDp() }
        val occupiedPanel = if (curKeyboardType != NONE || closingPanel) panelHeight else 0.dp
        PostComposer(
            isTopicThread = isTopicThread,
            forumName = forumName,
            title = threadTitle,
            onTitleChange = { threadTitle = it },
            textLength = textLength,
            images = selectedImageList,
            panel = curKeyboardType,
            isUploading = isUploading,
            isSending = isSending,
            canSend = canSend,
            maxHeight = maxOf(180.dp, LocalConfiguration.current.screenHeightDp.dp - keyboardHeight - occupiedPanel - 64.dp),
            onClose = {
                coroutineScope.launch {
                    DatabaseUtil.saveDraft(hash, getText())
                    if (isTopicThread) DatabaseUtil.saveDraft(titleDraftHash, threadTitle)
                    onBack()
                }
            },
            onClear = {
                editTextView?.setText("")
                threadTitle = ""
                selectedImageList.indices.reversed().forEach { viewModel.send(ReplyUiIntent.RemoveImage(it)) }
                coroutineScope.launch {
                    DatabaseUtil.deleteDraft(hash)
                    DatabaseUtil.deleteDraft(titleDraftHash)
                }
            },
            onPanel = ::switchToPanel,
            onRemoveImage = { viewModel.send(ReplyUiIntent.RemoveImage(it)) },
            onSend = submitReply,
            headerTitle = composerHeaderTitle,
            targetLabel = composerTargetLabel,
        ) {
            Box(
                Modifier.fillMaxWidth().padding(top = 8.dp)
                    .requiredHeightIn(min = if (isTopicThread) 128.dp else 72.dp, max = if (isTopicThread) 240.dp else 160.dp)
                    .imeNestedScroll(textFieldScrollState).verticalScroll(textFieldScrollState),
            ) {
        AndroidView(
            factory = { ctx ->
                (View.inflate(
                    ctx,
                    R.layout.layout_reply_edit_text,
                    null
                ) as UndoableEditText).apply {
                    editTextView = this
                    textSize = 16f
                    setLineSpacing(0f, 1.2f)
                    hint = composerHint
                    setOnFocusChangeListener { _, hasFocus ->
                        if (hasFocus) {
                            switchToPanel(NONE)
                        }
                    }
                    setOnKeyListener { _, keyCode, event ->
                        if (event?.action == android.view.KeyEvent.ACTION_DOWN &&
                            event.isCtrlPressed &&
                            (keyCode == android.view.KeyEvent.KEYCODE_ENTER || keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER) &&
                            canSend &&
                            !isReplying
                        ) {
                            submitReply()
                            true
                        } else {
                            false
                        }
                    }
                    addTextChangedListener(
                        afterTextChanged = {
                            coroutineScope.launch {
                                curTextFlow.emit(it?.toString() ?: "")
                            }
                        }
                    )
                    if (waitEditTextToSet) {
                        waitEditTextToSet = false
                        this.setText(StringUtil.getEmoticonContent(this, initialText))
                        this.setSelection(initialText.length)
                    }
                }
            },
            update = { field ->
                field.isEnabled = !isReplying
                field.setTextColor(composerColors.text.toArgb())
                field.setHintTextColor(composerColors.textSecondary.toArgb())
            },
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight(align = Alignment.Top)
        )

            }
        }
        if (curKeyboardType != NONE) {
            Column(modifier = Modifier.height(panelHeight)) {
                when (curKeyboardType) {
                    EMOJI -> {
                        EnhancedEmoticonPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            onEmoticonClick = { emoticon ->
                                insertEmoticon("#(${emoticon.name})")
                            },
                            onSharpTextClick = { sharpText, _ ->
                                insertEmoticon(sharpText)
                            },
                            onLocalStickerClick = { uri ->
                                if (selectedImageList.size < 9 && uri.toString() !in selectedImageList) {
                                    viewModel.send(ReplyUiIntent.AddImage(listOf(uri.toString())))
                                    switchToPanel(IMAGE)
                                }
                            },
                            onOpenSettings = {
                                coroutineScope.launch {
                                    DatabaseUtil.saveDraft(hash, getText())
                                    if (isTopicThread) DatabaseUtil.saveDraft(titleDraftHash, threadTitle)
                                    onOpenEmoticonSettings()
                                }
                            },
                        )
                    }

                    ReplyPanelType.MENTION -> {
                        MentionSearchPanel(
                            threadId = threadId,
                            replyUserName = replyUserName,
                            replyUserPortrait = replyUserPortrait,
                            onSelect = { candidate ->
                                insertEmoticon("@${candidate.insertName} ")
                                switchToPanel(NONE)
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    IMAGE -> {
                        ImagePanel(
                            selectedImages = selectedImageList,
                            onNewImageSelected = { uris ->
                                viewModel.send(ReplyUiIntent.AddImage(uris.map { it.toString() }))
                            },
                            onRemoveImage = {
                                viewModel.send(ReplyUiIntent.RemoveImage(it))
                            },
                            isOriginImage = isOriginImage,
                            onIsOriginImageChange = {
                                viewModel.send(ReplyUiIntent.ToggleIsOriginImage(it))
                            },
                            modifier = Modifier
                                .padding(16.dp, 8.dp)
                                .fillMaxSize(),
                        )
                    }

                    else -> {}
                }
            }
        } else if (closingPanel) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(panelHeight)
            )
        }
    }

//    DisposableEffect(Unit) {
//        if (editTextView != null) {
//            showKeyboard()
//        }
//
//        onDispose {
//            if (editTextView != null) {
//                hideKeyboard()
//            }
//        }
//    }

}

// TODO: 将软键盘状态相关逻辑抽离出来
@Destination(style = DestinationStyleBottomSheet::class)
@Composable
fun ReplyPage(
    navigator: DestinationsNavigator,
    forumId: Long,
    forumName: String,
    threadId: Long,
    postId: Long? = null,
    subPostId: Long? = null,
    replyUserId: Long? = null,
    replyUserName: String? = null,
    replyUserPortrait: String? = null,
    tbs: String? = null,
    replyFloor: Int = 0,
    viewModel: ReplyViewModel = pageViewModel(),
) {
    val rootSizeClass = LocalRootWindowSizeClass.current
    val adaptiveSpec = remember(rootSizeClass) { resolveAdaptiveSpec(rootSizeClass) }
    val isCompact = rootSizeClass.widthSizeClass == WindowWidthSizeClass.Compact
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = if (isCompact) {
                Modifier.fillMaxWidth()
            } else {
                Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
            },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = ExtendedTheme.colors.card,
            elevation = if (isCompact) 0.dp else 8.dp,
        ) {
            ReplyPageContent(
                viewModel = viewModel,
                onBack = { navigator.navigateUp() },
                onOpenEmoticonSettings = {
                    navigator.navigateUp()
                    if (adaptiveSpec.allowSplitPane) {
                        navigator.navigate(SettingsPageDestination(initialDest = SettingsDestination.MEME.name))
                    } else {
                        navigator.navigate(MemeEmoticonPageDestination)
                    }
                },
                forumId = forumId,
                forumName = forumName,
                threadId = threadId,
                postId = postId,
                subPostId = subPostId,
                replyUserId = replyUserId,
                replyUserName = replyUserName,
                replyUserPortrait = replyUserPortrait,
                tbs = tbs,
                replyFloor = replyFloor,
            )
        }
    }
}

@Composable
private fun ImagePanel(
    selectedImages: ImmutableList<String>,
    onNewImageSelected: (List<Uri>) -> Unit,
    onRemoveImage: (Int) -> Unit,
    isOriginImage: Boolean,
    onIsOriginImageChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val id = remember { UUID.randomUUID().toString() }
    val coroutineScope = rememberCoroutineScope()
    onGlobalEvent<GlobalEvent.SelectedImages>(
        coroutineScope,
        filter = { it.id == id }
    ) {
        onNewImageSelected(it.images)
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Top
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxHeight(0.5f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
//            item {
//                Spacer(modifier = Modifier.width(16.dp))
//            }
            itemsIndexed(selectedImages) { index, imageUri ->
                Box {
                    AsyncImage(
                        imageUri = imageUri,
                        contentDescription = stringResource(id = R.string.desc_image),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f)
                    )
                    IconButton(
                        onClick = { onRemoveImage(index) },
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(id = R.string.desc_remove_image)
                        )
                    }
                }
            }
            if (selectedImages.size < 9) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(1f)
                            .background(ExtendedTheme.colors.chip)
                            .clickable {
                                coroutineScope.emitGlobalEvent(
                                    GlobalEvent.StartSelectImages(
                                        id,
                                        9 - selectedImages.size,
                                        PickMediasRequest.ImageOnly
                                    )
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(id = R.string.desc_add_image),
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier
                .padding(vertical = 16.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    onIsOriginImageChange(!isOriginImage)
                },
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(checked = isOriginImage, onCheckedChange = onIsOriginImageChange)
            Text(text = stringResource(id = R.string.origin_image))
        }
    }
}
