package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.ui.widgets.compose.EnhancedForumBlockedScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.isEnhancedForumBlocked
import com.huanchengfly.tieba.post.utils.forumNameForBlock
import android.content.Intent
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.ModalBottomSheetLayout
import androidx.compose.material.ModalBottomSheetValue
import androidx.compose.material.ProvideTextStyle
import androidx.compose.material.SnackbarDuration
import androidx.compose.material.SnackbarResult
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AlignVerticalTop
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material.rememberModalBottomSheetState
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.booleanToString
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.SubPostList
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.bawuType
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.emitGlobalEventSuspend
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.rememberPreferenceAsState
import com.huanchengfly.tieba.post.models.ThreadHistoryInfoBean
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.toJson
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.PbContentRender
import com.huanchengfly.tieba.post.ui.common.PicContentRender
import com.huanchengfly.tieba.post.ui.common.PbContentText
import com.huanchengfly.tieba.post.ui.common.PicWaterfallContentRender
import com.huanchengfly.tieba.post.ui.utils.withPostGallery
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.LocalContentFilters
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.loadMoreIndicator
import com.huanchengfly.tieba.post.ui.common.theme.compose.loadMoreIndicatorContent
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.common.theme.compose.threadBottomBar
import com.huanchengfly.tieba.post.ui.feedback.RegisterFeedbackBottomClearance
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.CopyTextDialogPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ReplyPageDestination
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.window.layout.FoldingFeature
import com.huanchengfly.tieba.post.LocalDevicePosture
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalRootWindowSizeClass
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.destinations.SubPostsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SubPostsSheetPageDestination
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalFeedCardGridMode
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalInSplitDetailPane
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalSplitSubPostsOpener
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ReadingFold
import com.huanchengfly.tieba.post.ui.page.main.adaptive.adaptiveThreadSplitLayout
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberAdaptiveThreadReplySingleColumn
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberAdaptiveThreadSplitMode
import com.huanchengfly.tieba.post.ui.utils.DevicePosture
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.reply.MentionCandidate
import com.huanchengfly.tieba.post.ui.page.reply.ThreadParticipantsCache
import com.huanchengfly.tieba.post.ui.widgets.compose.AgreeHeart
import com.huanchengfly.tieba.post.ui.widgets.compose.DefaultIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.RollingCount
import com.huanchengfly.tieba.post.ui.widgets.compose.dockShell
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.Card
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.edgeSwipeBack
import com.huanchengfly.tieba.post.ui.widgets.compose.HorizontalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MyBackHandler
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.OriginThreadCard
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TipScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.buildChipInlineContent
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.PostSkeletonCard
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.states.ThreadPageSkeleton
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.DateTimeUtils.getRelativeTimeString
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.ThreadReadMark
import com.huanchengfly.tieba.post.utils.ThreadReadMarks
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.Util.getIconColorByLevel
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlin.concurrent.thread
import kotlin.math.max
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

private fun getDescText(
    time: Long?,
    floor: Int,
    ipAddress: String?
): String {
    val texts = listOfNotNull(
        time?.let { getRelativeTimeString(App.INSTANCE, it) },
        if (floor > 1) App.INSTANCE.getString(R.string.tip_post_floor, floor) else null,
        if (ipAddress.isNullOrEmpty()) null else App.INSTANCE.getString(
            R.string.text_ip_location,
            ipAddress
        )
    )
    if (texts.isEmpty()) {
        return ""
    }
    return texts.joinToString(" · ")
}

@Composable
fun PostAgreeBtn(
    hasAgreed: Boolean,
    agreeNum: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticFeedback = LocalHapticFeedback.current
    val animatedColor by animateColorAsState(
        targetValue = if (hasAgreed) ExtendedTheme.colors.accent else ExtendedTheme.colors.textSecondary,
        label = "postAgreeBtnColor"
    )
    val interactionSource = remember { MutableInteractionSource() }
    Button(
        onClick = {
            if (!hasAgreed) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            } else {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        },
        shape = RoundedCornerShape(100),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        colors = ButtonDefaults.buttonColors(
            // 透明背景：按钮出现在楼中楼扁平行 / 主楼卡片（换色主题下为 tint 色）等多种容器上，
            // 固定底色（页面底色）会与容器色不符形成突兀色块
            backgroundColor = Color.Transparent,
            contentColor = animatedColor
        ),
        interactionSource = interactionSource,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AgreeHeart(
                hasAgree = hasAgreed,
                tint = animatedColor,
                iconSize = 16.dp,
                interactionSource = interactionSource
            )
            if (agreeNum > 0) {
                RollingCount(
                    text = agreeNum.getShortNumString(),
                    color = animatedColor,
                    style = MaterialTheme.typography.caption.copy(textAlign = TextAlign.Center)
                )
            }
        }
    }
}

@Composable
private fun BottomBarAgreeBtn(
    hasAgreed: Boolean,
    agreeNum: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hapticFeedback = LocalHapticFeedback.current
    val color = if (hasAgreed) ExtendedTheme.colors.accent else ExtendedTheme.colors.textSecondary
    val animatedColor by animateColorAsState(color, label = "agreeBtnColor")
    val interactionSource = remember { MutableInteractionSource() }

    Button(
        onClick = {
            if (!hasAgreed) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            } else {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        },
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 6.dp),
        colors = ButtonDefaults.buttonColors(
            backgroundColor = ExtendedTheme.colors.bottomBar,
            contentColor = animatedColor
        ),
        interactionSource = interactionSource,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterVertically),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AgreeHeart(
                hasAgree = hasAgreed,
                tint = animatedColor,
                interactionSource = interactionSource
            )
            if (agreeNum > 0) {
                RollingCount(
                    text = agreeNum.getShortNumString(),
                    color = animatedColor,
                    style = MaterialTheme.typography.caption.copy(fontSize = 12.sp)
                )
            }
        }
    }
}

@Composable
private fun BottomBarPlaceholder() {
    Row(
        modifier = Modifier
            .height(IntrinsicSize.Min)
            .background(ExtendedTheme.colors.bottomBar)
            // 拦截点击事件
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(vertical = 8.dp)
                .weight(1f)
                .clip(RoundedCornerShape(6.dp))
                .background(ExtendedTheme.colors.bottomBarSurface)
                .padding(8.dp),
        ) {
            Text(
                text = stringResource(id = R.string.tip_reply_thread),
                style = MaterialTheme.typography.caption,
                color = ExtendedTheme.colors.onBottomBarSurface,
            )
        }

        BottomBarAgreeBtn(
            hasAgreed = false,
            agreeNum = 1,
            onClick = {},
            modifier = Modifier.fillMaxHeight()
        )

        Box(
            modifier = Modifier.fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = stringResource(id = R.string.btn_more),
                tint = ExtendedTheme.colors.textSecondary,
            )
        }
    }
}


object ThreadPageFrom {
    const val FROM_FORUM = "forum"

    // 收藏
    const val FROM_STORE = "store_thread"
    const val FROM_PERSONALIZED = "personalized"
    const val FROM_HISTORY = "history"
}

@Serializable
sealed interface ThreadPageExtra

@Serializable
data object ThreadPageNoExtra : ThreadPageExtra

@Serializable
data class ThreadPageFromStoreExtra(
    val maxPid: Long,
    val maxFloor: Int,
) : ThreadPageExtra

@Composable
private fun ThreadLoadMoreIndicator(
    isLoading: Boolean,
    loadMoreEnd: Boolean,
    willLoad: Boolean,
    hasMore: Boolean,
) {
    DefaultIndicator(
        isLoading = isLoading,
        loadEnd = loadMoreEnd,
        willLoad = willLoad,
        pullToLoadText = stringResource(
            id = if (hasMore) R.string.pull_to_load else R.string.pull_to_load_latest_posts
        ),
        releaseToLoadText = stringResource(
            id = if (hasMore) R.string.release_to_load else R.string.release_to_load_latest_posts
        ),
    )
}

@Destination(
    deepLinks = [
        DeepLink(uriPattern = "tblite://thread/{threadId}"),
    ]
)
@Composable
fun ThreadPage(
    threadId: Long,
    navigator: DestinationsNavigator,
    forumId: Long? = null,
    postId: Long = 0,
    seeLz: Boolean = false,
    sortType: Int = 0,
    from: String = "",
    extra: ThreadPageExtra? = null,
    threadInfo: ThreadInfo? = null,
    scrollToReply: Boolean = false,
    viewModel: ThreadViewModel = pageViewModel(),
) {
    ThreadPageBody(
        threadId = threadId,
        navigator = navigator,
        forumId = forumId,
        postId = postId,
        seeLz = seeLz,
        sortType = sortType,
        from = from,
        extra = extra,
        threadInfo = threadInfo,
        scrollToReply = scrollToReply,
        viewModel = viewModel,
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
@Composable
private fun ThreadPageBody(
    threadId: Long,
    navigator: DestinationsNavigator,
    forumId: Long?,
    postId: Long,
    seeLz: Boolean,
    sortType: Int,
    from: String,
    extra: ThreadPageExtra?,
    threadInfo: ThreadInfo?,
    scrollToReply: Boolean,
    viewModel: ThreadViewModel,
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(
            ThreadUiIntent.Init(
                threadId,
                forumId,
                postId,
                threadInfo,
                seeLz,
                sortType
            )
        )
        viewModel.send(
            ThreadUiIntent.Load(
                threadId,
                page = 0,
                postId = postId,
                forumId = forumId,
                seeLz = seeLz,
                sortType = sortType,
                from = from
            )
        )
        viewModel.initialized = true
    }
    val scaffoldState = rememberScaffoldState()
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::data,
        initial = persistentListOf()
    )
    val author by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::author,
        initial = null
    )
    val thread by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::threadInfo,
        initial = null
    )
    val firstPost by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::firstPost,
        initial = null
    )
    val forum by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::forum,
        initial = null
    )
    val blockingForum = forum?.get { name }.orEmpty().ifBlank {
        thread?.get { forumNameForBlock() } ?: threadInfo?.forumNameForBlock().orEmpty()
    }
    if (isEnhancedForumBlocked(blockingForum)) {
        EnhancedForumBlockedScreen(blockingForum, navigator)
        return
    }
    val user by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::user,
        initial = wrapImmutable(User())
    )
    val anti by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::anti,
        initial = null
    )
    val firstPostContentRenders by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::firstPostContentRenders,
        initial = persistentListOf()
    )
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::isRefreshing,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::isLoadingMore,
        initial = false
    )
    val isError by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::isError,
        initial = false
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::error,
        initial = null
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::hasMore,
        initial = true
    )
    val nextPagePostId by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::nextPagePostId,
        initial = 0L
    )
    val hasPrevious by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::hasPrevious,
        initial = true
    )
    val currentPageMax by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::currentPageMax,
        initial = 0
    )
    val totalPage by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::totalPage,
        initial = 0
    )
    val isSeeLz by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::seeLz,
        initial = seeLz
    )
    val curSortType by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::sortType,
        initial = sortType
    )
    val isImmersiveMode by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::isImmersiveMode,
        initial = false
    )
    val latestPosts by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::latestPosts,
        initial = persistentListOf()
    )
    val poll by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::poll,
        initial = null
    )
    val isPollVoting by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadUiState::isPollVoting,
        initial = false
    )

    val isEmpty by remember {
        derivedStateOf { data.isEmpty() && firstPost == null }
    }
    val entryPreview = remember(threadId, threadInfo) { threadInfo?.entryPreview(threadId) }
    val enablePullRefresh by remember {
        derivedStateOf {
            hasPrevious || curSortType == ThreadSortType.SORT_TYPE_DESC
        }
    }
    val loadMoreEnd by remember {
        derivedStateOf {
            !hasMore && curSortType == ThreadSortType.SORT_TYPE_DESC
        }
    }
    val loadMorePreloadCount by remember {
        derivedStateOf {
            if (hasMore) {
                3
            } else {
                0
            }
        }
    }
    val isCollected = remember(thread) {
        thread?.get { collectStatus != 0 } == true
    }
    val hasThreadAgreed = remember(thread) {
        thread?.get { agree?.hasAgree == 1 } == true
    }
    val threadAgreeNum = remember(thread) {
        thread?.get { agree?.diffAgreeNum } ?: 0L
    }
    val threadTitle = remember(thread) {
        thread?.get { title } ?: ""
    }
    val curForumId = remember(forumId, forum) {
        forumId ?: forum?.get { id }
    }
    val curForumName = remember(forum) { forum?.get { name } }
    val curForumAvatar = remember(forum) { forum?.get { avatar }.orEmpty() }
    val curTbs = remember(anti) { anti?.get { tbs } }
    val threadToolDocument = remember(
        threadId,
        threadTitle,
        curForumName,
        curForumAvatar,
        author,
        firstPost,
        data,
        latestPosts,
        isSeeLz,
    ) {
        buildThreadToolDocument(
            threadId = threadId,
            title = threadTitle.ifBlank { firstPost?.get { title }.orEmpty() },
            forumName = curForumName,
            threadAuthor = author?.get(),
            firstPost = firstPost?.get(),
            posts = data.map { it.post.get() },
            latestPosts = latestPosts.map { it.post.get() },
            seeLz = isSeeLz,
            forumAvatar = curForumAvatar,
        )
    }
    LaunchedEffect(threadId, firstPost, data) {
        val seen = LinkedHashSet<Long>()
        val participants = buildList {
            fun addAuthor(u: User?) {
                if (u == null || u.id <= 0L || !seen.add(u.id)) return
                val rawName = u.name.ifBlank { u.nameShow }
                val show = u.nameShow.ifBlank { u.name }
                if (rawName.isBlank() && show.isBlank()) return
                add(
                    MentionCandidate(
                        uid = u.id,
                        name = rawName,
                        showName = show,
                        portrait = u.portrait,
                    )
                )
            }
            addAuthor(firstPost?.get { this.author } ?: author?.get())
            data.forEach { addAuthor(it.post.get { this.author }) }
        }.take(24)
        ThreadParticipantsCache.put(threadId, participants)
    }
    var waitLoadSuccessAndScrollToFirstReply by remember { mutableStateOf(scrollToReply) }

    val lazyListState = rememberLazyListState()
    val staggeredReplyState = rememberLazyStaggeredGridState()
    var showFloorDock by rememberSaveable(threadId) { mutableStateOf(false) }
    var showAuthorReader by rememberSaveable(threadId) { mutableStateOf(false) }
    val floorBackdropColor = ExtendedTheme.colors.background
    val floorDockBackdrop = rememberLayerBackdrop {
        drawRect(floorBackdropColor)
        drawContent()
    }
    val reducedMotion = LocalReducedMotion.current
    val localCtx = LocalContext.current
    val floatingBottomNav by localCtx.dataStore.collectPreferenceAsState(
        key = booleanPreferencesKey("floatingBottomNav"),
        defaultValue = true,
        initial = remember(localCtx) { localCtx.appPreferences.floatingBottomNav },
    )
    var sortMenuOpen by remember { mutableStateOf(false) }
    var shareMenuOpen by remember { mutableStateOf(false) }
    var hamburgerMenuExpanded by remember { mutableStateOf(false) }
    val replyHeaderPassed by remember { derivedStateOf { lazyListState.firstVisibleItemIndex > 1 } }
    val bottomSheetState = rememberModalBottomSheetState(
        initialValue = ModalBottomSheetValue.Hidden,
        skipHalfExpanded = true
    )
    val chrome = rememberThreadChrome(lazyListState, pinned = sortMenuOpen || shareMenuOpen || bottomSheetState.isVisible)
    val inSplitDetailPane = LocalInSplitDetailPane.current
    val threadSplitMode = rememberAdaptiveThreadSplitMode()
    val replySingleColumn = rememberAdaptiveThreadReplySingleColumn()
    val devicePosture by LocalDevicePosture.current
    val isCompactRoot = LocalRootWindowSizeClass.current.widthSizeClass == WindowWidthSizeClass.Compact
    val splitLeftListState = rememberLazyListState()
    var activeSplitReplyColumns by remember { mutableIntStateOf(1) }
    var isIndependentSplitActive by remember { mutableStateOf(false) }
    val splitLeftChrome = rememberScrollChrome(
        canScrollBackward = { splitLeftListState.canScrollBackward },
        pinned = bottomSheetState.isVisible,
    )
    val splitRightChrome = rememberScrollChrome(
        canScrollBackward = {
            if (isIndependentSplitActive && activeSplitReplyColumns > 1) {
                staggeredReplyState.canScrollBackward
            } else {
                lazyListState.canScrollBackward
            }
        },
        pinned = sortMenuOpen || shareMenuOpen || bottomSheetState.isVisible,
        onHide = { hamburgerMenuExpanded = false },
    )
    val lastVisibilityPost by remember {
        derivedStateOf {
            val lastPostKey = if (isIndependentSplitActive && activeSplitReplyColumns > 1) {
                staggeredReplyState.layoutInfo.visibleItemsInfo.lastOrNull { info ->
                    info.key is String && (info.key as String).startsWith("Post_")
                }?.key as String?
            } else {
                lazyListState.layoutInfo.visibleItemsInfo.lastOrNull { info ->
                    info.key is String && (info.key as String).startsWith("Post_")
                }?.key as String?
            }
            data.firstOrNull { (post) ->
                lastPostKey?.endsWith(post.get { id }.toString()) == true
            }?.post ?: firstPost
        }
    }
    val lastVisibilityPostId by remember {
        derivedStateOf { lastVisibilityPost?.get { id } ?: 0L }
    }
    // 续看记录：停留 800ms 才落盘（快速滚动去抖），重开帖子时供「续看」跳转
    LaunchedEffect(lastVisibilityPostId, curSortType, threadId) {
        if (threadId != 0L && lastVisibilityPostId != 0L) {
            delay(800)
            val markFloor = data
                .firstOrNull { it.post.get { id } == lastVisibilityPostId }
                ?.post?.get { floor } ?: 0
            if (markFloor > 0) {
                ThreadReadMarks.put(
                    threadId,
                    ThreadReadMark(
                        postId = lastVisibilityPostId,
                        floor = markFloor,
                        isDesc = curSortType == ThreadSortType.SORT_TYPE_DESC,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }
        }
    }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val openBottomSheet = {
        coroutineScope.launch {
            bottomSheetState.show()
        }
    }
    val closeBottomSheet = {
        coroutineScope.launch {
            bottomSheetState.hide()
        }
    }

    MyBackHandler(
        enabled = bottomSheetState.isVisible,
        currentScreen = ThreadPageDestination
    ) {
        closeBottomSheet()
    }

    fun scrollReplyContainer(index: Int, animate: Boolean = true) {
        val safeIndex = index.coerceAtLeast(0)
        coroutineScope.launch {
            if (isIndependentSplitActive && activeSplitReplyColumns > 1) {
                if (animate && !reducedMotion) {
                    staggeredReplyState.animateScrollToItem(safeIndex)
                } else {
                    staggeredReplyState.scrollToItem(safeIndex)
                }
            } else {
                if (animate && !reducedMotion) {
                    lazyListState.animateScrollToItem(safeIndex)
                } else {
                    lazyListState.scrollToItem(safeIndex)
                }
            }
        }
    }

    fun postListIndex(targetId: Long): Int? {
        if (firstPost?.get { id } == targetId) return 0
        val desc = curSortType == ThreadSortType.SORT_TYPE_DESC
        val headerOffset = if (isIndependentSplitActive) 1 else 2
        val latestIndex = latestPosts.indexOfFirst { it.post.get { id } == targetId }
        if (desc && latestIndex >= 0) return headerOffset + latestIndex
        val beforePosts = headerOffset + 1 + if (desc && latestPosts.isNotEmpty()) latestPosts.size + 1 else 0
        val index = data.indexOfFirst { it.post.get { id } == targetId }
        if (index >= 0) return beforePosts + index
        return if (!desc && latestIndex >= 0) {
            beforePosts + data.size + 1 + latestIndex
        } else null
    }

    fun loadedListIndex(location: ThreadToolLocation): Int? {
        if (location.isFirstPost) return 0
        if (location.postId != 0L) {
            postListIndex(location.postId)?.let { return it }
        }
        if (location.floor <= 0) return null
        val desc = curSortType == ThreadSortType.SORT_TYPE_DESC
        val headerOffset = if (isIndependentSplitActive) 1 else 2
        val latestIndex = latestPosts.indexOfFirst { it.post.get { floor } == location.floor }
        if (desc && latestIndex >= 0) return headerOffset + latestIndex
        val beforePosts = headerOffset + 1 + if (desc && latestPosts.isNotEmpty()) latestPosts.size + 1 else 0
        val dataIndex = data.indexOfFirst { it.post.get { floor } == location.floor }
        if (dataIndex >= 0) return beforePosts + dataIndex
        return if (!desc && latestIndex >= 0) {
            beforePosts + data.size + 1 + latestIndex
        } else null
    }

    var levelFilterTarget by rememberSaveable(threadId, postId) { mutableStateOf(postId) }
    val splitSubPostsOpener = LocalSplitSubPostsOpener.current

    fun locateThreadLocation(location: ThreadToolLocation) {
        val index = loadedListIndex(location)
        if (index == null) {
            coroutineScope.launch {
                scaffoldState.snackbarHostState.showSnackbar(
                    context.getString(R.string.thread_tools_locate_stale)
                )
            }
        } else {
            levelFilterTarget = location.postId
            scrollReplyContainer(index, animate = true)
            if (location.subPostId != null && curForumId != null) {
                val splitSubPosts = splitSubPostsOpener
                if (splitSubPosts != null) {
                    splitSubPosts(threadId, curForumId, location.postId, location.subPostId, true)
                } else {
                    navigator.navigate(SubPostsSheetPageDestination(
                        forumId = curForumId, threadId = threadId, postId = location.postId,
                        subPostId = location.subPostId, loadFromSubPost = true,
                    ))
                }
            }
        }
    }

    if (showAuthorReader) ThreadAuthorReader(threadToolDocument, onClose = { showAuthorReader = false })

    val threadSearchDialogState = rememberDialogState()
    val threadFloorDialogState = rememberDialogState()
    val threadShareDialogState = rememberDialogState()
    val threadExportDialogState = rememberDialogState()
    val threadStatsDialogState = rememberDialogState()
    val offlineSaveDialogState = rememberDialogState()
    if (offlineSaveDialogState.show) OfflineThreadSaveDialog(offlineSaveDialogState, threadToolDocument)
    var pendingExportMarkdown by remember { mutableStateOf<String?>(null) }
    val exportMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        val markdown = pendingExportMarkdown
        pendingExportMarkdown = null
        if (uri != null && markdown != null) {
            coroutineScope.launch {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val output = context.contentResolver.openOutputStream(uri)
                            ?: error("无法打开导出文件")
                        output.use { stream ->
                            stream.write(markdown.toByteArray(Charsets.UTF_8))
                        }
                    }
                }
                if (result.isSuccess) {
                    context.toastShort(R.string.thread_tools_export_success)
                } else {
                    context.toastShort(
                        R.string.thread_tools_export_failed,
                        result.exceptionOrNull()?.message
                            ?: context.getString(R.string.thread_tools_export_unknown_error)
                    )
                }
            }
        }
    }

    fun exportThread(scope: ThreadExportScope) {
        if (threadToolDocument.exportSelection(scope).isEmpty) {
            context.toastShort(R.string.thread_tools_export_no_content)
            return
        }
        pendingExportMarkdown = threadToolDocument.buildMarkdown(scope)
        val safeTitle = threadTitle
            .ifBlank { "thread-$threadId" }
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .take(32)
            .ifBlank { "thread-$threadId" }
        val fileName = context.getString(
            if (scope == ThreadExportScope.ALL_LOADED) {
                R.string.thread_tools_export_file_all
            } else {
                R.string.thread_tools_export_file_author
            },
            safeTitle
        )
        exportMarkdownLauncher.launch(fileName)
    }

    ThreadSearchDialog(
        dialogState = threadSearchDialogState,
        document = threadToolDocument,
        onLocate = { hit ->
            locateThreadLocation(
                ThreadToolLocation(
                    postId = hit.postId,
                    floor = hit.floor,
                    isFirstPost = hit.isFirstPost,
                    subPostId = hit.subPostId,
                )
            )
        }
    )
    ThreadFloorPicker(
        dialogState = threadFloorDialogState,
        document = threadToolDocument,
        currentFloor = lastVisibilityPost?.get { floor }?.coerceAtLeast(1) ?: 1,
        reportedFloorCount = thread?.get { replyNum } ?: 1,
        loadedOnly = isSeeLz || curSortType == ThreadSortType.SORT_TYPE_HOT,
        onJump = { target ->
            val loaded = (target as? ThreadFloorTarget.Numbered)?.let { threadToolDocument.findFloor(it.floor) }
            if (loaded != null) {
                locateThreadLocation(loaded)
            } else {
                viewModel.send(
                    ThreadUiIntent.Load(
                        threadId = threadId,
                        page = 0,
                        forumId = curForumId,
                        seeLz = isSeeLz,
                        sortType = curSortType,
                        floorTarget = target,
                        knownPageCount = totalPage,
                    )
                )
            }
        },
    )
    if (threadShareDialogState.show) {
        ThreadShareDialog(
            document = threadToolDocument,
            onDismiss = { threadShareDialogState.show = false },
            onShare = { intent ->
                context.startActivity(Intent.createChooser(intent, context.getString(R.string.title_share_pic)))
            },
        )
    }
    ThreadExportDialog(
        dialogState = threadExportDialogState,
        document = threadToolDocument,
        onExport = { scope -> exportThread(scope) }
    )
    ThreadStatsDialog(
        dialogState = threadStatsDialogState,
        document = threadToolDocument,
        onFloorClick = { floor ->
            threadToolDocument.findFloor(floor)?.let { location ->
                locateThreadLocation(location)
            }
        }
    )
    var waitScrollToPostId by rememberSaveable(threadId, postId) { mutableStateOf(postId) }
    viewModel.onEvent<ThreadUiEvent.ScrollToFirstReply> {
        if (waitScrollToPostId == 0L) scrollReplyContainer(if (isIndependentSplitActive) 0 else 1)
    }
    viewModel.onEvent<ThreadUiEvent.ScrollToLatestReply> {
        if (curSortType != ThreadSortType.SORT_TYPE_DESC) {
            scrollReplyContainer(2 + data.size)
        } else {
            scrollReplyContainer(if (isIndependentSplitActive) 0 else 1)
        }
    }
    // 续看入口只在首屏加载后提供一次；指定楼层跳转/回复定位场景不打扰
    var readMarkConsumed by remember { mutableStateOf(false) }
    var reachedFloorPostId by remember(threadId) { mutableStateOf<Long?>(null) }
    LaunchedEffect(reachedFloorPostId, data, latestPosts) {
        val targetId = reachedFloorPostId ?: return@LaunchedEffect
        val index = postListIndex(targetId) ?: return@LaunchedEffect
        levelFilterTarget = targetId
        scrollReplyContainer(index, animate = false)
        reachedFloorPostId = null
    }
    viewModel.onEvent<ThreadUiEvent.LoadSuccess> {
        if (it.jumpedToPostId != null) {
            waitScrollToPostId = 0L
            waitLoadSuccessAndScrollToFirstReply = false
            readMarkConsumed = true
            reachedFloorPostId = it.jumpedToPostId
            return@onEvent
        }
        if (!readMarkConsumed && !waitLoadSuccessAndScrollToFirstReply && waitScrollToPostId == 0L && !scrollToReply) {
            readMarkConsumed = true
            val mark = ThreadReadMarks.get(threadId)
            if (mark != null && mark.floor >= 2 && mark.isDesc == (curSortType == ThreadSortType.SORT_TYPE_DESC)) {
                coroutineScope.launch {
                    val result = scaffoldState.snackbarHostState.showSnackbar(
                        message = context.getString(R.string.tip_read_resume, mark.floor),
                        actionLabel = context.getString(R.string.button_read_resume),
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        // 复用「查看楼层」同款链路：已加载直接滚，未加载先定位页再滚
                        emitGlobalEventSuspend(
                            GlobalEvent.ScrollToPost(threadId = threadId, postId = mark.postId)
                        )
                    }
                }
            }
        }
        if (waitScrollToPostId != 0L) {
            // 「查看楼层」按 postId 定位页加载完成：滚到目标楼层（issue #17）
            val targetPostId = waitScrollToPostId
            waitScrollToPostId = 0L
            scrollReplyContainer(postListIndex(targetPostId) ?: if (isIndependentSplitActive) 0 else 1, animate = false)
        } else if (it.page > 1 || waitLoadSuccessAndScrollToFirstReply) {
            waitLoadSuccessAndScrollToFirstReply = false
            scrollReplyContainer(if (isIndependentSplitActive) 0 else 1, animate = true)
        }
    }
    viewModel.onEvent<ThreadUiEvent.AddFavoriteSuccess> {
        scaffoldState.snackbarHostState.showSnackbar(
            context.getString(R.string.message_add_favorite_success, it.floor)
        )
    }
    viewModel.onEvent<ThreadUiEvent.RemoveFavoriteSuccess> {
        scaffoldState.snackbarHostState.showSnackbar(
            context.getString(R.string.message_remove_favorite_success)
        )
    }

    onGlobalEvent<GlobalEvent.ReplySuccess>(
        filter = { it.threadId == threadId && it.postId == null }
    ) { event ->
        viewModel.send(
            ThreadUiIntent.LoadMyLatestReply(
                threadId = threadId,
                postId = event.newPostId,
                forumId = curForumId,
                isDesc = curSortType == ThreadSortType.SORT_TYPE_DESC,
                curLatestPostFloor = if (curSortType == ThreadSortType.SORT_TYPE_DESC) {
                    data.firstOrNull()?.post?.get { floor } ?: 1
                } else {
                    data.lastOrNull()?.post?.get { floor } ?: 1
                },
                curPostIds = data.map { it.post.get { id } },
            )
        )
    }

    // 图片查看器「查看楼层」跳转（issue #17）
    onGlobalEvent<GlobalEvent.ScrollToPost>(
        filter = { it.threadId == threadId }
    ) { event ->
        levelFilterTarget = event.postId
        val index = postListIndex(event.postId)
        if (index != null) {
            scrollReplyContainer(index, animate = true)
        } else {
            waitScrollToPostId = event.postId
            viewModel.send(
                ThreadUiIntent.Load(
                    threadId = threadId,
                    page = 0,
                    postId = event.postId,
                    forumId = forum?.get { id } ?: forumId,
                    seeLz = isSeeLz,
                    sortType = curSortType
                )
            )
        }
    }

    val updateCollectMarkDialogState = rememberDialogState()
    var collectPromptHandled by remember { mutableStateOf(false) }
    var readFloorBeforeBack by remember {
        mutableIntStateOf(1)
    }
    ConfirmDialog(
        dialogState = updateCollectMarkDialogState,
        onConfirm = {
            collectPromptHandled = true
            coroutineScope.launch {
                navigator.navigateUp()
                if (lastVisibilityPostId != 0L) {
                    TiebaApi.getInstance()
                        .addStoreFlow(threadId, lastVisibilityPostId)
                        .catch {
                            context.toastShort(
                                R.string.message_update_collect_mark_failed,
                                it.getErrorMessage()
                            )
                        }
                        .collect {
                            context.toastShort(R.string.message_update_collect_mark_success)
                        }
                }
            }
        },
        onCancel = {
            collectPromptHandled = true
            navigator.navigateUp()
        },
        onDismiss = {
            if (!collectPromptHandled) {
                collectPromptHandled = true
                navigator.navigateUp()
            }
        }
    ) {
        Text(text = stringResource(R.string.message_update_collect_mark, readFloorBeforeBack))
    }
    MyBackHandler(
        enabled = isCollected && !bottomSheetState.isVisible && !updateCollectMarkDialogState.show,
        currentScreen = ThreadPageDestination
    ) {
        readFloorBeforeBack = lastVisibilityPost?.get { floor } ?: 0
        if (readFloorBeforeBack != 0) {
            updateCollectMarkDialogState.show()
        } else {
            navigator.navigateUp()
        }
    }

    val confirmDeleteDialogState = rememberDialogState()
    var deletePost by remember { mutableStateOf<ImmutableHolder<Post>?>(null) }
    ConfirmDialog(
        dialogState = confirmDeleteDialogState,
        onConfirm = {
            curForumId ?: return@ConfirmDialog
            if (deletePost == null) {
                val isSelfThread = author?.get { id } == user.get { id }
                viewModel.send(
                    ThreadUiIntent.DeleteThread(
                        forumId = curForumId,
                        forumName = curForumName.orEmpty(),
                        threadId = threadId,
                        deleteMyThread = isSelfThread,
                        tbs = curTbs
                    )
                )
            } else {
                val isSelfPost = deletePost!!.get { author_id } == user.get { id }
                viewModel.send(
                    ThreadUiIntent.DeletePost(
                        forumId = curForumId,
                        forumName = curForumName.orEmpty(),
                        threadId = threadId,
                        postId = deletePost!!.get { id },
                        deleteMyPost = isSelfPost,
                        tbs = curTbs
                    )
                )
            }
        }
    ) {
        Text(
            text = stringResource(
                id = R.string.message_confirm_delete,
                if (deletePost == null) stringResource(id = R.string.this_thread)
                else stringResource(id = R.string.tip_post_floor, deletePost!!.get { floor })
            )
        )
    }


    LaunchedEffect(Unit) {
        if (from == ThreadPageFrom.FROM_STORE && extra is ThreadPageFromStoreExtra && extra.maxPid != postId) {
            val result = scaffoldState.snackbarHostState.showSnackbar(
                context.getString(R.string.message_store_thread_update, extra.maxFloor),
                context.getString(R.string.button_load_new),
                SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.send(
                    ThreadUiIntent.Load(
                        threadId,
                        page = 0,
                        postId = extra.maxPid,
                        forumId = forumId,
                        seeLz = seeLz,
                        sortType = sortType
                    )
                )
            }
        }
    }

    var savedHistory by remember { mutableStateOf(false) }
    LaunchedEffect(threadId, threadTitle, author, lastVisibilityPostId) {
        if ((!savedHistory || lastVisibilityPostId != 0L) && !context.appPreferences.incognitoMode) {
            runCatching {
                if (threadTitle.isNotBlank()) {
                    HistoryUtil.saveHistory(
                        History(
                            title = threadTitle,
                            data = threadId.toString(),
                            type = HistoryUtil.TYPE_THREAD,
                            extras = ThreadHistoryInfoBean(
                                isSeeLz = isSeeLz,
                                pid = lastVisibilityPostId.toString(),
                                forumName = forum?.get { name },
                                forumAvatar = forum?.get { avatar }?.takeIf(String::isNotBlank),
                                floor = lastVisibilityPost?.get { floor }?.toString()
                            ).toJson(),
                            avatar = StringUtil.getAvatarUrl(author?.get { portrait }),
                            username = author?.get { nameShow }
                        )
                    )
                    savedHistory = true
                    Log.i("ThreadPage", "saveHistory $lastVisibilityPostId")
                }
            }
        }
    }

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isRefreshing,
        onRefresh = onRefresh@{
            if (isRefreshing) return@onRefresh
            viewModel.send(
                ThreadUiIntent.LoadFirstPage(
                    threadId,
                    forumId,
                    isSeeLz,
                    curSortType
                )
            )
        }
    )

    @Composable
    fun GalleryContent(post: Post, content: ImmutableList<PbContentRender>): ImmutableList<PbContentRender> =
        remember(post.id, post.floor, content, threadId, curForumId, curForumName, isSeeLz) {
            content.withPostGallery(post.id, post.floor, threadId, curForumId ?: 0L, curForumName.orEmpty(), isSeeLz)
        }

    val showHotReplyBadge by rememberPreferenceAsState(
        key = booleanPreferencesKey("show_hot_reply_badge"),
        defaultValue = LocalContext.current.appPreferences.showHotReplyBadge,
    )

    val resolvedThreadAuthorId = remember(author, firstPost, thread) {
        author?.get { id }?.takeIf { it > 0L }
            ?: firstPost?.get { this.author?.id?.takeIf { id -> id > 0L } ?: author_id }?.takeIf { it > 0L }
            ?: thread?.get { this.author?.id?.takeIf { id -> id > 0L } ?: authorId }?.takeIf { it > 0L }
            ?: 0L
    }

    @Composable
    fun PostCard(
        item: ImmutableHolder<Post>,
        contentRenders: ImmutableList<PbContentRender>,
        subPosts: ImmutableList<SubPostItemData>,
        blocked: Boolean,
        compactCard: Boolean = false,
    ) {
        PostCard(
            postHolder = item,
            contentRenders = GalleryContent(item.get(), contentRenders),
            subPosts = subPosts,
            threadAuthorId = resolvedThreadAuthorId,
            levelFilterEnabled = true,
            levelFilterTarget = levelFilterTarget,
            showHotReplyBadge = showHotReplyBadge,
            blocked = blocked,
            compactCard = compactCard,
            canDelete = { it.author_id == user.get { id } },
            immersiveMode = isImmersiveMode,
            isCollected = { it.id == thread?.get { collectMarkPid.toLongOrNull() } },
            onUserClick = {
                navigator.navigate(UserProfilePageDestination(it.id))
            },
            onAgree = {
                val postHasAgreed =
                    item.get { agree?.hasAgree == 1 }
                viewModel.send(
                    ThreadUiIntent.AgreePost(
                        threadId = threadId,
                        postId = item.get { id },
                        agree = !postHasAgreed
                    )
                )
            },
            onReplyClick = {
                navigator.navigate(
                    ReplyPageDestination(
                        forumId = curForumId ?: 0,
                        forumName = forum?.get { name } ?: "",
                        threadId = threadId,
                        postId = it.id,
                        replyUserId = it.author?.id ?: it.author_id,
                        replyUserName = it.author?.nameShow.takeIf { name -> !name.isNullOrEmpty() }
                            ?: it.author?.name,
                        replyUserPortrait = it.author?.portrait,
                        replyFloor = it.floor,
                    )
                )
            },
            onSubPostReplyClick = { post, subPost ->
                navigator.navigate(
                    ReplyPageDestination(
                        forumId = curForumId ?: 0,
                        forumName = forum?.get { name } ?: "",
                        threadId = threadId,
                        postId = post.id,
                        subPostId = subPost.id,
                        replyUserId = subPost.author?.id ?: subPost.author_id,
                        replyUserName = subPost.author?.nameShow.takeIf { name -> !name.isNullOrEmpty() }
                            ?: subPost.author?.name,
                        replyUserPortrait = subPost.author?.portrait,
                        replyFloor = post.floor,
                    )
                )
            },
            onOpenSubPosts = {
                if (curForumId != null) {
                    val splitSubPosts = splitSubPostsOpener
                    if (splitSubPosts != null) {
                        splitSubPosts(threadId, curForumId, item.get { id }, it, false)
                    } else if (isIndependentSplitActive) {
                        navigator.navigate(
                            SubPostsPageDestination(
                                forumId = curForumId,
                                threadId = threadId,
                                postId = item.get { id },
                                subPostId = it,
                                loadFromSubPost = false
                            )
                        )
                    } else {
                        navigator.navigate(
                            SubPostsSheetPageDestination(
                                forumId = curForumId,
                                threadId = threadId,
                                postId = item.get { id },
                                subPostId = it,
                                loadFromSubPost = false
                            )
                        )
                    }
                }
            },
            onMenuCopyClick = {
                navigator.navigate(
                    CopyTextDialogPageDestination(it)
                )
            },
            onMenuFavoriteClick = {
                val isPostCollected =
                    it.id == thread?.get { collectMarkPid.toLongOrNull() }
                val fid = forum?.get { id } ?: forumId
                val tbs = anti?.get { tbs }
                if (fid != null) {
                    if (isPostCollected) {
                        viewModel.send(
                            ThreadUiIntent.RemoveFavorite(
                                threadId = threadId,
                                forumId = fid,
                                tbs = tbs
                            )
                        )
                    } else {
                        viewModel.send(
                            ThreadUiIntent.AddFavorite(
                                threadId = threadId,
                                postId = it.id,
                                floor = it.floor
                            )
                        )
                    }
                }
            },
            onMenuDeleteClick = {
                deletePost = it.wrapImmutable()
                confirmDeleteDialogState.show()
            },
        )
    }

    fun LazyListScope.latestPosts(desc: Boolean) {
        if (latestPosts.isNotEmpty()) {
            if (!desc) {
                item("LatestPostsTip") {
                    Container {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerticalDivider(modifier = Modifier.weight(1f))
                            Text(
                                text = stringResource(id = R.string.below_is_latest_post),
                                color = ExtendedTheme.colors.textSecondary,
                                style = MaterialTheme.typography.caption,
                            )
                            VerticalDivider(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            items(
                items = latestPosts,
                key = { (item) -> "LatestPost_${item.get { id }}" }
            ) { (item, blocked, renders, subPosts) ->
                Container {
                    PostCard(
                        item,
                        renders,
                        subPosts,
                        blocked
                    )
                }
            }
            if (desc) {
                item("LatestPostsTip") {
                    Container {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerticalDivider(modifier = Modifier.weight(1f))
                            Text(
                                text = stringResource(id = R.string.above_is_latest_post),
                                color = ExtendedTheme.colors.textSecondary,
                                style = MaterialTheme.typography.caption,
                            )
                            VerticalDivider(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    var filterAnchor by remember { mutableStateOf<FilterAnchor?>(null) }
    val changeFilter: (Int, Boolean) -> Unit = { sort, onlyAuthor ->
        if (!isRefreshing && (sort != curSortType || onlyAuthor != isSeeLz)) {
            val visiblePost = lazyListState.layoutInfo.visibleItemsInfo.firstNotNullOfOrNull { item ->
                val key = item.key as? String ?: return@firstNotNullOfOrNull null
                if (!key.startsWith("Post_") && !key.startsWith("LatestPost_")) return@firstNotNullOfOrNull null
                val id = key.substringAfter('_').toLongOrNull() ?: return@firstNotNullOfOrNull null
                val floor = (data + latestPosts).firstOrNull { it.post.get { id } == id }?.post?.get { floor }
                    ?: return@firstNotNullOfOrNull null
                FilterAnchor(sort, onlyAuthor, id, floor, (-item.offset).coerceAtLeast(0))
            }
            filterAnchor = visiblePost
            viewModel.send(ThreadUiIntent.LoadFirstPage(threadId, forumId, onlyAuthor, sort))
        }
    }
    LaunchedEffect(curSortType, isSeeLz, isRefreshing, isError) {
        val anchor = filterAnchor ?: return@LaunchedEffect
        if (isRefreshing) return@LaunchedEffect
        if (isError) {
            filterAnchor = null
        } else if (curSortType == anchor.sort && isSeeLz == anchor.onlyAuthor) {
            filterAnchor = null
            val exact = postListIndex(anchor.postId)
            if (exact != null) {
                lazyListState.requestScrollToItem(exact, anchor.offset)
            } else {
                val nearest = data.minByOrNull { kotlin.math.abs(it.post.get { floor } - anchor.floor) }
                    ?.post?.get { id }?.let(::postListIndex)
                lazyListState.requestScrollToItem(nearest ?: 1)
                scaffoldState.snackbarHostState.showSnackbar(context.getString(R.string.thread_filter_anchor_missing))
            }
        }
    }

    ProvideNavigator(navigator = navigator) {
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isEmpty = isEmpty,
            isError = isError,
            isLoading = isRefreshing,
            loadingScreen = {
                if (entryPreview == null) ThreadLoadingSkeletonScreen(
                    onBack = { navigator.navigateUp() },
                ) else ThreadEntryPreviewContent(
                    preview = entryPreview,
                    onBack = { navigator.navigateUp() },
                )
            },
            errorScreen = {
                error?.let {
                    val (e) = it
                    ErrorScreen(error = e)
                }
            },
            onReload = {
                viewModel.send(
                    ThreadUiIntent.Load(
                        threadId,
                        page = 0,
                        postId = postId,
                        forumId = forumId,
                        seeLz = seeLz,
                        sortType = sortType
                    )
                )
            }
        ) {
            var threadWindowLeft by remember { mutableStateOf<Float?>(null) }
            val densityValue = LocalDensity.current.density
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { threadWindowLeft = it.positionInWindow().x }
            ) {
                val origin = threadWindowLeft
                val fold = if (origin == null) null else when (val pos = devicePosture) {
                    is DevicePosture.BookPosture -> ReadingFold(
                        (pos.hingePosition.left - origin) / densityValue,
                        (pos.hingePosition.right - origin) / densityValue,
                    )
                    is DevicePosture.Separating -> ReadingFold(
                        (pos.hingePosition.left - origin) / densityValue,
                        (pos.hingePosition.right - origin) / densityValue,
                        horizontal = pos.orientation == FoldingFeature.Orientation.HORIZONTAL,
                    )
                    DevicePosture.NormalPosture -> null
                }
                val threadSplitPlan = adaptiveThreadSplitLayout(
                    availableWidthDp = maxWidth.value,
                    availableHeightDp = maxHeight.value,
                    fold = fold,
                    mode = threadSplitMode,
                    replySingleColumn = replySingleColumn,
                    inSplitDetailPane = inSplitDetailPane,
                )
                isIndependentSplitActive = threadSplitPlan.split
                activeSplitReplyColumns = if (threadSplitPlan.split) threadSplitPlan.replyColumns else 1
                val splitFeedbackClearance = when {
                    threadSplitPlan.split && floatingBottomNav -> 88.dp
                    threadSplitPlan.split -> 16.dp
                    else -> 0.dp
                }
                RegisterFeedbackBottomClearance(splitFeedbackClearance)

                fun performThreadAction(action: ThreadAction) {
                    when (action) {
                        ThreadAction.FLOOR -> threadFloorDialogState.show()
                        ThreadAction.SEARCH -> threadSearchDialogState.show()
                        ThreadAction.SHARE_IMAGE -> threadShareDialogState.show()
                        ThreadAction.COLLECT -> {
                            if (isCollected) {
                                val fid = forum?.get { id } ?: forumId
                                if (fid != null) {
                                    viewModel.send(ThreadUiIntent.RemoveFavorite(threadId, fid, anti?.get { tbs }))
                                }
                            } else {
                                (lastVisibilityPost ?: firstPost)?.let { post ->
                                    viewModel.send(ThreadUiIntent.AddFavorite(threadId, post.get { id }, post.get { floor }))
                                }
                            }
                        }
                        ThreadAction.ONLY_AUTHOR -> viewModel.send(
                            ThreadUiIntent.LoadFirstPage(threadId, forumId, !isSeeLz, curSortType)
                        )
                        ThreadAction.DESCENDING -> viewModel.send(
                            ThreadUiIntent.LoadFirstPage(
                                threadId, forumId, isSeeLz,
                                if (curSortType == ThreadSortType.SORT_TYPE_DESC) ThreadSortType.SORT_TYPE_DEFAULT
                                else ThreadSortType.SORT_TYPE_DESC,
                            )
                        )
                        ThreadAction.IMMERSIVE -> {
                            if (!isImmersiveMode && !isSeeLz) {
                                viewModel.send(ThreadUiIntent.LoadFirstPage(threadId, forumId, true, curSortType))
                            }
                            viewModel.send(ThreadUiIntent.ToggleImmersiveMode(!isImmersiveMode))
                        }
                        ThreadAction.AUTHOR_READER -> showAuthorReader = true
                        ThreadAction.FLOOR_DOCK -> showFloorDock = !showFloorDock
                        ThreadAction.SHARE_LINK -> TiebaUtil.shareText(context, threadShareUrl(threadId), threadTitle)
                        ThreadAction.COPY_LINK -> TiebaUtil.copyText(context, threadShareUrl(threadId) + "?see_lz=" + isSeeLz.booleanToString())
                        ThreadAction.SAVE_OFFLINE -> offlineSaveDialogState.show()
                        ThreadAction.EXPORT_MARKDOWN -> threadExportDialogState.show()
                        ThreadAction.STATS -> threadStatsDialogState.show()
                        ThreadAction.REPORT -> {
                            val firstPostId = thread?.get { firstPostId }?.takeIf { it > 0L } ?: firstPost?.get { id } ?: 0L
                            coroutineScope.launch {
                                TiebaUtil.reportPost(context, navigator, firstPostId.toString())
                            }
                        }
                        ThreadAction.DELETE -> {
                            deletePost = null
                            confirmDeleteDialogState.show()
                        }
                    }
                }

            MyScaffold(
                scaffoldState = scaffoldState,
                snackbarBottomPadding = splitFeedbackClearance,
                modifier = Modifier
                    .fillMaxSize()
                    .edgeSwipeBack {
                        when {
                            bottomSheetState.isVisible -> closeBottomSheet()
                            isCollected && !updateCollectMarkDialogState.show -> {
                                readFloorBeforeBack = lastVisibilityPost?.get { floor } ?: 0
                                if (readFloorBeforeBack != 0) {
                                    updateCollectMarkDialogState.show()
                                } else {
                                    navigator.navigateUp()
                                }
                            }

                            else -> navigator.navigateUp()
                        }
                    },
                topBar = {
                    if (!threadSplitPlan.split) {
                        CollapsibleThreadToolbar(chrome.visible) {
                            val fallbackForumName = entryPreview?.forum?.takeIf { it.isNotBlank() }
                            val fallbackForumAvatar = entryPreview?.forumAvatar?.takeIf { it.isNotBlank() }
                            val displayForumName = forum?.get { name }?.takeIf { it.isNotBlank() } ?: fallbackForumName
                            val displayForumAvatar = forum?.get { avatar }?.takeIf { it.isNotBlank() } ?: fallbackForumAvatar
                            TopBar(
                                forumName = displayForumName,
                                forumAvatar = displayForumAvatar,
                                onBack = { navigator.navigateUp() },
                                onForumClick = { displayForumName?.let { navigator.navigate(ForumPageDestination(it)) } },
                                actions = {
                                    if (replyHeaderPassed) ThreadReplyControls(
                                        curSortType, isSeeLz, !isRefreshing, sortMenuOpen,
                                        { sortMenuOpen = it }, changeFilter,
                                    )
                                },
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!threadSplitPlan.split) {
                        BottomBar(
                            user = user,
                            onClickReply = {
                                navigator.navigate(
                                    ReplyPageDestination(
                                        forumId = curForumId ?: 0,
                                        forumName = forum?.get { name }.orEmpty(),
                                        threadId = threadId,
                                    )
                                )
                            },
                            onAgree = {
                                val firstPostId =
                                    thread?.get { firstPostId }.takeIf { it != 0L }
                                        ?: firstPost?.get { id }
                                        ?: 0L
                                if (firstPostId != 0L) viewModel.send(
                                    ThreadUiIntent.AgreeThread(
                                        threadId,
                                        firstPostId,
                                        !hasThreadAgreed
                                    )
                                )
                            },
                            onClickMore = {
                                if (bottomSheetState.isVisible) {
                                    closeBottomSheet()
                                } else {
                                    openBottomSheet()
                                }
                            },
                            hasAgreed = hasThreadAgreed,
                            agreeNum = threadAgreeNum,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                )
                        )
                    }
                },
            ) { paddingValues ->
                ModalBottomSheetLayout(
                    sheetState = bottomSheetState,
                    sheetShape = if (isCompactRoot) {
                        RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
                    } else {
                        RoundedCornerShape(0.dp)
                    },
                    sheetBackgroundColor = if (isCompactRoot) {
                        ExtendedTheme.colors.windowBackground
                    } else {
                        Color.Transparent
                    },
                    sheetElevation = if (isCompactRoot) 16.dp else 0.dp,
                    sheetContent = {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = if (isCompactRoot) Alignment.BottomCenter else Alignment.BottomEnd,
                        ) {
                            Surface(
                                modifier = if (isCompactRoot) {
                                    Modifier.fillMaxWidth()
                                } else {
                                    Modifier
                                        .padding(end = 24.dp)
                                        .widthIn(max = ContentWidth.OverlayMenu)
                                        .fillMaxWidth()
                                },
                                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                                color = ExtendedTheme.colors.windowBackground,
                                elevation = if (isCompactRoot) 0.dp else 8.dp,
                            ) {
                        ThreadActionsSheet(
                            isSeeLz = isSeeLz,
                            isCollected = isCollected,
                            isImmersiveMode = isImmersiveMode,
                            isDesc = curSortType == ThreadSortType.SORT_TYPE_DESC,
                            floorDockEnabled = showFloorDock,
                            signedIn = LocalAccount.current != null,
                            canDelete = user.get { id } > 0L && author?.get { id } == user.get { id },
                            threadReady = !isRefreshing && (firstPost != null || data.isNotEmpty()),
                            onAction = { action ->
                                coroutineScope.launch {
                                    if (!bottomSheetState.isVisible || bottomSheetState.targetValue == ModalBottomSheetValue.Hidden) return@launch
                                    bottomSheetState.hide()
                                    performThreadAction(action)
                                }
                            },
                        )
                            }
                        }
                    },
                    scrimColor = Color.Black.copy(alpha = 0.26f),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    val isPollLoggedIn = LocalAccount.current != null
                    val twoColumnReplies = threadSplitPlan.split && threadSplitPlan.replyColumns == 2
                    LaunchedEffect(twoColumnReplies) {
                        if (twoColumnReplies) {
                            val anchor = lazyListState.firstVisibleItemIndex.coerceAtLeast(0)
                            if (anchor > 0) staggeredReplyState.scrollToItem(anchor)
                        } else {
                            val anchor = staggeredReplyState.firstVisibleItemIndex.coerceAtLeast(0)
                            if (anchor > 0) lazyListState.scrollToItem(anchor)
                        }
                    }
                    val splitCardSurfaceColor = ExtendedTheme.colors.let { c ->
                        if (c.card == c.background) c.floorCard else c.card
                    }
                    val needLayerBackdrop = showFloorDock || (threadSplitPlan.split && floatingBottomNav)
                    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                    val splitTopPadding = statusBarTop + 60.dp
                    Box(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (needLayerBackdrop) Modifier.layerBackdrop(floorDockBackdrop) else Modifier)
                    ) {
                        if (threadSplitPlan.split) {
                            val threadReady = !isRefreshing && (firstPost != null || data.isNotEmpty())
                            MyLazyColumn(
                                state = splitLeftListState,
                                modifier = Modifier
                                    .width(threadSplitPlan.leftWidthDp.dp)
                                    .fillMaxHeight()
                                    .nestedScroll(splitLeftChrome.scroll),
                                contentPadding = PaddingValues(top = splitTopPadding, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                item(key = "SplitFirstPost") {
                                    if (firstPost != null) {
                                        androidx.compose.runtime.CompositionLocalProvider(LocalFeedCardGridMode provides true) {
                                            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                                                ThreadFirstPostSection(
                                                    fluid = true,
                                                    compactCard = true,
                                                    firstPost = firstPost!!,
                                                    contentRenders = GalleryContent(firstPost!!.get(), firstPostContentRenders),
                                                    user = user,
                                                    thread = thread,
                                                    poll = poll,
                                                    isImmersiveMode = isImmersiveMode,
                                                    isPollLoggedIn = isPollLoggedIn,
                                                    isPollVoting = isPollVoting,
                                                    onUserClick = { navigator.navigate(UserProfilePageDestination(it.id)) },
                                                    onReplyClick = {
                                                        navigator.navigate(
                                                            ReplyPageDestination(
                                                                forumId = curForumId ?: 0,
                                                                forumName = forum?.get { name }.orEmpty(),
                                                                threadId = threadId,
                                                            )
                                                        )
                                                    },
                                                    onMenuCopyClick = { navigator.navigate(CopyTextDialogPageDestination(it)) },
                                                    onMenuFavoriteClick = { viewModel.send(ThreadUiIntent.AddFavorite(threadId, it.id, it.floor)) },
                                                    onMenuDeleteClick = {
                                                        deletePost = null
                                                        confirmDeleteDialogState.show()
                                                    },
                                                    onOriginThreadClick = { tid, fid ->
                                                        navigator.navigate(ThreadPageDestination(threadId = tid, forumId = fid))
                                                    },
                                                    onPollSubmit = { threadPoll, selectedIds ->
                                                        viewModel.send(
                                                            ThreadUiIntent.PollThread(
                                                                forumId = threadPoll.target.forumId,
                                                                threadId = threadPoll.target.threadId,
                                                                options = selectedIds.sorted().joinToString(separator = ","),
                                                                selectedIds = selectedIds,
                                                            )
                                                        )
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                                item(key = "SplitAlbum") {
                                    ThreadSplitAlbumCard(document = threadToolDocument)
                                }
                                item(key = "SplitTools") {
                                    ThreadSplitToolsCard(
                                        isSeeLz = isSeeLz,
                                        isImmersiveMode = isImmersiveMode,
                                        isDesc = curSortType == ThreadSortType.SORT_TYPE_DESC,
                                        floorDockEnabled = showFloorDock,
                                        signedIn = LocalAccount.current != null,
                                        canDelete = user.get { id } > 0L && author?.get { id } == user.get { id },
                                        threadReady = threadReady,
                                        onAction = ::performThreadAction,
                                    )
                                }
                                item(key = "SplitStats") {
                                    ThreadSplitStatsCard(
                                        document = threadToolDocument,
                                        onLocate = ::locateThreadLocation,
                                        onOpenFullStats = { threadStatsDialogState.show() },
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .then(
                                    if (threadSplitPlan.split) {
                                        Modifier.padding(start = 4.dp)
                                    } else Modifier
                                )
                                .pullRefresh(state = pullRefreshState, enabled = enablePullRefresh)
                        ) {
                            LoadMoreLayout(
                                isLoading = isLoadingMore,
                                onLoadMore = onLoadMore@{
                                    if (isRefreshing) return@onLoadMore
                                    if (hasMore) {
                                        viewModel.send(
                                            ThreadUiIntent.LoadMore(
                                                threadId = threadId,
                                                page = if (curSortType == ThreadSortType.SORT_TYPE_DESC) totalPage - currentPageMax
                                                else currentPageMax + 1,
                                                forumId = forumId,
                                                postId = if (curSortType == ThreadSortType.SORT_TYPE_HOT) 0L else nextPagePostId,
                                                seeLz = isSeeLz,
                                                sortType = curSortType,
                                                postIds = data.map { it.post.get { id } }
                                            )
                                        )
                                    } else if (data.isNotEmpty() && curSortType == ThreadSortType.SORT_TYPE_DEFAULT) {
                                        viewModel.send(
                                            ThreadUiIntent.LoadLatestPosts(
                                                threadId = threadId,
                                                curLatestPostId = data.last().post.get { id },
                                                forumId = curForumId,
                                                seeLz = isSeeLz,
                                                sortType = curSortType
                                            )
                                        )
                                    }
                                },
                                loadEnd = loadMoreEnd,
                                indicator = { isLoading, loadMoreEnd, willLoad ->
                                    ThreadLoadMoreIndicator(
                                        isLoading,
                                        loadMoreEnd,
                                        willLoad,
                                        hasMore
                                    )
                                },
                                lazyListState = if (twoColumnReplies) null else lazyListState,
                                staggeredGridState = if (twoColumnReplies) staggeredReplyState else null,
                                isEmpty = data.isEmpty(),
                                preloadCount = loadMorePreloadCount,
                                indicatorBottomInset = if (threadSplitPlan.split) 84.dp else 8.dp,
                            ) {
                                AnimatedContent(
                                    targetState = twoColumnReplies,
                                    transitionSpec = {
                                        if (reducedMotion) {
                                            EnterTransition.None togetherWith ExitTransition.None
                                        } else {
                                            fadeIn(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingEnter)) togetherWith
                                                fadeOut(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit))
                                        }
                                    },
                                    label = "threadReplyLayoutMode",
                                    modifier = Modifier.fillMaxSize(),
                                ) { useStaggered ->
                                if (useStaggered) {
                                    fun LazyStaggeredGridScope.staggeredLatestPosts(desc: Boolean) {
                                        if (latestPosts.isNotEmpty()) {
                                            if (!desc) {
                                                item(key = "LatestPostsTip", span = StaggeredGridItemSpan.FullLine) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        VerticalDivider(modifier = Modifier.weight(1f))
                                                        Text(
                                                            text = stringResource(id = R.string.below_is_latest_post),
                                                            color = ExtendedTheme.colors.textSecondary,
                                                            style = MaterialTheme.typography.caption,
                                                        )
                                                        VerticalDivider(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                            staggeredItems(
                                                items = latestPosts,
                                                key = { (item) -> "LatestPost_${item.get { id }}" }
                                            ) { (item, blocked, renders, subPosts) ->
                                                androidx.compose.runtime.CompositionLocalProvider(LocalFeedCardGridMode provides true) {
                                                    PostCard(item, renders, subPosts, blocked, compactCard = true)
                                                }
                                            }
                                            if (desc) {
                                                item(key = "LatestPostsTip", span = StaggeredGridItemSpan.FullLine) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        VerticalDivider(modifier = Modifier.weight(1f))
                                                        Text(
                                                            text = stringResource(id = R.string.above_is_latest_post),
                                                            color = ExtendedTheme.colors.textSecondary,
                                                            style = MaterialTheme.typography.caption,
                                                        )
                                                        VerticalDivider(modifier = Modifier.weight(1f))
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    LazyVerticalStaggeredGrid(
                                        columns = StaggeredGridCells.Fixed(2),
                                        state = staggeredReplyState,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalItemSpacing = 12.dp,
                                        contentPadding = PaddingValues(
                                            start = 4.dp,
                                            end = 16.dp,
                                            top = splitTopPadding,
                                            bottom = if (showFloorDock) 116.dp else if (floatingBottomNav) 96.dp else 72.dp,
                                        ),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .nestedScroll(splitRightChrome.scroll),
                                    ) {
                                        if (curSortType == ThreadSortType.SORT_TYPE_DESC) {
                                            staggeredLatestPosts(true)
                                        }
                                        if (hasPrevious) {
                                            item(key = "LoadPreviousBtn", span = StaggeredGridItemSpan.FullLine) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(splitCardSurfaceColor)
                                                        .debounceClickable(onClick = {
                                                            viewModel.send(
                                                                ThreadUiIntent.LoadPrevious(
                                                                    threadId,
                                                                    max(currentPageMax - 1, 1),
                                                                    forumId,
                                                                    postId = data.first().post.get { id },
                                                                    seeLz = isSeeLz,
                                                                    sortType = curSortType,
                                                                    postIds = data.map { it.post.get { id } }
                                                                )
                                                            )
                                                        })
                                                        .padding(10.dp),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.AlignVerticalTop,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Text(
                                                        text = stringResource(id = R.string.btn_load_previous),
                                                        color = ExtendedTheme.colors.text,
                                                        fontSize = 13.5.sp
                                                    )
                                                }
                                            }
                                        }
                                        if (isRefreshing && data.isEmpty()) {
                                            items(count = 4, key = { "FloorSkeleton_$it" }) {
                                                androidx.compose.runtime.CompositionLocalProvider(LocalFeedCardGridMode provides true) {
                                                    PostSkeletonCard()
                                                }
                                            }
                                        } else if (!isRefreshing && data.isEmpty()) {
                                            item(key = "EmptyTip", span = StaggeredGridItemSpan.FullLine) {
                                                EmptyState(
                                                    title = stringResource(id = R.string.title_empty),
                                                    illustration = EmptyIllustration.Box,
                                                    actions = {
                                                        if (canReload) {
                                                            Button(onClick = { reload() }) {
                                                                Text(text = stringResource(id = R.string.btn_refresh))
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                                                    scrollable = false
                                                )
                                            }
                                        } else {
                                            staggeredItems(
                                                items = data,
                                                key = { (item) -> "Post_${item.get { id }}" }
                                            ) { (item, blocked, renders, subPosts) ->
                                                androidx.compose.runtime.CompositionLocalProvider(LocalFeedCardGridMode provides true) {
                                                    PostCard(item, renders, subPosts, blocked, compactCard = true)
                                                }
                                            }
                                        }
                                        if (curSortType == ThreadSortType.SORT_TYPE_DEFAULT) {
                                            staggeredLatestPosts(false)
                                        }
                                    }
                                } else {
                                MyLazyColumn(
                                    state = lazyListState,
                                    contentPadding = PaddingValues(
                                        top = if (threadSplitPlan.split) splitTopPadding else 0.dp,
                                        bottom = when {
                                            threadSplitPlan.split && showFloorDock -> 116.dp
                                            threadSplitPlan.split -> 96.dp
                                            showFloorDock -> 64.dp
                                            else -> 12.dp
                                        },
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .nestedScroll(if (threadSplitPlan.split) splitRightChrome.scroll else chrome.scroll),
                                ) {
                                    if (!threadSplitPlan.split) {
                                        item(key = "FirstPost") {
                                            if (firstPost != null) {
                                                ThreadFirstPostSection(
                                                    fluid = false,
                                                    firstPost = firstPost!!,
                                                    contentRenders = GalleryContent(firstPost!!.get(), firstPostContentRenders),
                                                    user = user,
                                                    thread = thread,
                                                    poll = poll,
                                                    isImmersiveMode = isImmersiveMode,
                                                    isPollLoggedIn = isPollLoggedIn,
                                                    isPollVoting = isPollVoting,
                                                    onUserClick = { navigator.navigate(UserProfilePageDestination(it.id)) },
                                                    onReplyClick = {
                                                        navigator.navigate(
                                                            ReplyPageDestination(
                                                                forumId = curForumId ?: 0,
                                                                forumName = forum?.get { name }.orEmpty(),
                                                                threadId = threadId,
                                                            )
                                                        )
                                                    },
                                                    onMenuCopyClick = { navigator.navigate(CopyTextDialogPageDestination(it)) },
                                                    onMenuFavoriteClick = { viewModel.send(ThreadUiIntent.AddFavorite(threadId, it.id, it.floor)) },
                                                    onMenuDeleteClick = {
                                                        deletePost = null
                                                        confirmDeleteDialogState.show()
                                                    },
                                                    onOriginThreadClick = { tid, fid ->
                                                        navigator.navigate(ThreadPageDestination(threadId = tid, forumId = fid))
                                                    },
                                                    onPollSubmit = { threadPoll, selectedIds ->
                                                        viewModel.send(
                                                            ThreadUiIntent.PollThread(
                                                                forumId = threadPoll.target.forumId,
                                                                threadId = threadPoll.target.threadId,
                                                                options = selectedIds.sorted().joinToString(separator = ","),
                                                                selectedIds = selectedIds,
                                                            )
                                                        )
                                                    },
                                                )
                                            }
                                        }
                                    }
                                    if (!threadSplitPlan.split) {
                                        item(key = "ThreadHeader") {
                                            Container(fluid = twoColumnReplies) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Text(
                                                        text = stringResource(
                                                            R.string.title_thread_header,
                                                            "${(thread?.get { replyNum - 1 } ?: 0).coerceAtLeast(0)}",
                                                        ),
                                                        modifier = Modifier.weight(1f).padding(start = 8.dp),
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = ExtendedTheme.colors.text,
                                                    )
                                                    if (!replyHeaderPassed) {
                                                        ThreadReplyControls(
                                                            curSortType, isSeeLz, !isRefreshing, sortMenuOpen,
                                                            { sortMenuOpen = it }, changeFilter,
                                                        )
                                                    } else {
                                                        Spacer(Modifier.height(40.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (curSortType == ThreadSortType.SORT_TYPE_DESC) {
                                        latestPosts(true)
                                    }
                                    item(key = "LoadPreviousBtn") {
                                        if (hasPrevious) {
                                            Container(fluid = twoColumnReplies) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .debounceClickable(onClick = {
                                                            viewModel.send(
                                                                ThreadUiIntent.LoadPrevious(
                                                                    threadId,
                                                                    max(currentPageMax - 1, 1),
                                                                    forumId,
                                                                    postId = data
                                                                        .first()
                                                                        .post
                                                                        .get { id },
                                                                    seeLz = isSeeLz,
                                                                    sortType = curSortType,
                                                                    postIds = data.map { it.post.get { id } }
                                                                )
                                                            )
                                                        })
                                                        .padding(8.dp),
                                                    horizontalArrangement = Arrangement.Center,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.AlignVerticalTop,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(16.dp))
                                                    Text(
                                                        text = stringResource(id = R.string.btn_load_previous),
                                                        color = ExtendedTheme.colors.text,
                                                        fontSize = 14.sp
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (isRefreshing && data.isEmpty()) {
                                        item(key = "FloorSkeletons") {
                                            Container(fluid = twoColumnReplies) {
                                                Column(
                                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    repeat(3) {
                                                        PostSkeletonCard()
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (!isRefreshing && data.isEmpty()) {
                                        item(key = "EmptyTip") {
                                            Container(fluid = twoColumnReplies) {
                                                EmptyState(
                                                    title = stringResource(id = R.string.title_empty),
                                                    illustration = EmptyIllustration.Box,
                                                    actions = {
                                                        if (canReload) {
                                                            Button(onClick = { reload() }) {
                                                                Text(text = stringResource(id = R.string.btn_refresh))
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.fillMaxSize(),
                                                    scrollable = false
                                                )
                                            }
                                        }
                                    } else {
                                        items(
                                            items = data,
                                            key = { (item) -> "Post_${item.get { id }}" }
                                        ) { (item, blocked, renders, subPosts) ->
                                            if (threadSplitPlan.split) {
                                                androidx.compose.runtime.CompositionLocalProvider(LocalFeedCardGridMode provides true) {
                                                    Box(modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp)) {
                                                        PostCard(item, renders, subPosts, blocked, compactCard = true)
                                                    }
                                                }
                                            } else {
                                                Container {
                                                    PostCard(
                                                        item,
                                                        renders,
                                                        subPosts,
                                                        blocked
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (curSortType == ThreadSortType.SORT_TYPE_DEFAULT) {
                                        latestPosts(false)
                                    }
                                }
                                }
                                }
                            }

                            if (showFloorDock) {
                                ThreadFloorNavigator(
                                    listState = lazyListState,
                                    document = threadToolDocument,
                                    backdrop = floorDockBackdrop,
                                    onLocate = ::locateThreadLocation,
                                    onOpenPicker = { threadFloorDialogState.show() },
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(
                                        end = 16.dp,
                                        bottom = if (threadSplitPlan.split) 86.dp else 16.dp,
                                    ),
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

                    // 分栏模式沉浸式悬浮双岛顶栏：左侧返回+吧头像吧名，右侧计数+排序+只看楼主+分享，中间透明通透不挡信息流
                    if (threadSplitPlan.split) {
                        val fallbackForumName = entryPreview?.forum?.takeIf { it.isNotBlank() }
                        val fallbackForumAvatar = entryPreview?.forumAvatar?.takeIf { it.isNotBlank() }
                        val displayForumName = forum?.get { name }?.takeIf { it.isNotBlank() } ?: fallbackForumName
                        val displayForumAvatar = forum?.get { avatar }?.takeIf { it.isNotBlank() } ?: fallbackForumAvatar
                        val threadReady = !isRefreshing && (firstPost != null || data.isNotEmpty())
                        val replyCount = (thread?.get { replyNum - 1 } ?: 0).coerceAtLeast(0)
                        val colors = ExtendedTheme.colors
                        val topIsBlur = floatingBottomNav && isRuntimeShaderSupported()
                        val islandBg = colors.card.copy(alpha = if (colors.isNightMode) 0.90f else 0.94f)
                        val islandBorder = colors.divider.copy(alpha = if (colors.isNightMode) 0.45f else 0.65f)

                        // 状态栏极淡顶部渐隐，防止滚动正文与状态栏图标打架，同时不遮挡信息流
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(statusBarTop + 14.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            colors.background.copy(alpha = 0.78f),
                                            Color.Transparent,
                                        )
                                    )
                                )
                        )

                        val topEnter: EnterTransition = if (reducedMotion) {
                            EnterTransition.None
                        } else {
                            slideInVertically(
                                animationSpec = tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingEnter),
                                initialOffsetY = { -it },
                            ) + fadeIn(tween(MotionTokens.DurationFast, easing = MotionTokens.EasingEnter))
                        }
                        val topExit: ExitTransition = if (reducedMotion) {
                            ExitTransition.None
                        } else {
                            slideOutVertically(
                                animationSpec = tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit),
                                targetOffsetY = { -it },
                            ) + fadeOut(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit))
                        }

                        @Composable
                        fun Modifier.topIslandShell(): Modifier {
                            val ambient = Color.Black.copy(alpha = if (colors.isNightMode) 0.34f else 0.14f)
                            val spot = Color.Black.copy(alpha = if (colors.isNightMode) 0.46f else 0.22f)
                            return if (topIsBlur) {
                                this
                                    .shadow(elevation = 8.dp, shape = CircleShape, ambientColor = ambient, spotColor = spot)
                                    .dockShell(
                                        backdrop = floorDockBackdrop,
                                        themeColors = colors,
                                        isBlurEnabled = true,
                                        shape = CircleShape,
                                    )
                                    .clip(CircleShape)
                            } else {
                                this
                                    .shadow(elevation = 8.dp, shape = CircleShape, ambientColor = ambient, spotColor = spot)
                                    .clip(CircleShape)
                                    .background(islandBg)
                                    .border(0.5.dp, islandBorder, CircleShape)
                            }
                        }

                        // 左上悬浮功能岛：返回 + 吧头像 + 吧名（随左侧滚动自动隐藏/重现）
                        AnimatedVisibility(
                            visible = splitLeftChrome.visible,
                            enter = topEnter,
                            exit = topExit,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .statusBarsPadding(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 10.dp)
                                    .height(44.dp)
                                    .topIslandShell()
                                    .padding(start = 4.dp, end = if (displayForumName != null) 14.dp else 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                IconButton(
                                    onClick = { navigator.navigateUp() },
                                    modifier = Modifier.size(36.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = stringResource(id = R.string.button_back),
                                        tint = colors.text,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                if (displayForumName != null) {
                                    Row(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .debounceClickable(onClick = {
                                                navigator.navigate(ForumPageDestination(displayForumName))
                                            })
                                            .padding(horizontal = 4.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        if (!displayForumAvatar.isNullOrBlank()) {
                                            Avatar(
                                                data = displayForumAvatar,
                                                size = 24.dp,
                                                contentDescription = displayForumName,
                                            )
                                        }
                                        Text(
                                            text = stringResource(id = R.string.title_forum, displayForumName),
                                            color = colors.text,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        // 右上悬浮功能岛：回复数 + 排序 + 只看楼主 + 分享（随右侧滚动自动隐藏/重现）
                        AnimatedVisibility(
                            visible = splitRightChrome.visible,
                            enter = topEnter,
                            exit = topExit,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .statusBarsPadding(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(start = 12.dp, top = 8.dp, end = 16.dp, bottom = 10.dp)
                                    .height(44.dp)
                                    .topIslandShell()
                                    .padding(start = 12.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.adaptive_thread_reply_count, replyCount),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(end = 4.dp),
                                )
                                ThreadReplyControls(
                                    curSortType, isSeeLz, !isRefreshing, sortMenuOpen,
                                    { sortMenuOpen = it }, changeFilter,
                                )
                                Box {
                                    IconButton(
                                        onClick = { shareMenuOpen = true },
                                        modifier = Modifier.size(38.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Share,
                                            contentDescription = stringResource(R.string.thread_actions_share_link),
                                            tint = colors.text,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = shareMenuOpen,
                                        onDismissRequest = { shareMenuOpen = false },
                                        shape = RoundedCornerShape(16.dp),
                                        containerColor = colors.card,
                                    ) {
                                        DropdownMenuItem(
                                            onClick = {
                                                shareMenuOpen = false
                                                performThreadAction(ThreadAction.SHARE_LINK)
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Share,
                                                contentDescription = null,
                                                tint = colors.text,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = stringResource(R.string.thread_actions_share_link),
                                                color = colors.text,
                                            )
                                        }
                                        DropdownMenuItem(
                                            enabled = threadReady,
                                            onClick = {
                                                shareMenuOpen = false
                                                performThreadAction(ThreadAction.SHARE_IMAGE)
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Image,
                                                contentDescription = null,
                                                tint = if (threadReady) colors.primary else colors.textDisabled,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = stringResource(R.string.title_share_pic),
                                                color = if (threadReady) colors.text else colors.textDisabled,
                                            )
                                        }
                                        DropdownMenuItem(
                                            onClick = {
                                                shareMenuOpen = false
                                                performThreadAction(ThreadAction.COPY_LINK)
                                            }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.ContentCopy,
                                                contentDescription = null,
                                                tint = colors.text,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                text = stringResource(R.string.title_copy_link),
                                                color = colors.text,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (threadSplitPlan.split) {
                        val onSplitAgree = {
                            val firstPostId =
                                thread?.get { firstPostId }.takeIf { it != 0L }
                                    ?: firstPost?.get { id }
                                    ?: 0L
                            if (firstPostId != 0L) viewModel.send(
                                ThreadUiIntent.AgreeThread(
                                    threadId,
                                    firstPostId,
                                    !hasThreadAgreed
                                )
                            )
                        }
                        val onSplitCollect: () -> Unit = {
                            if (isCollected) {
                                val fid = forum?.get { id } ?: forumId
                                if (fid != null) {
                                    viewModel.send(ThreadUiIntent.RemoveFavorite(threadId, fid, anti?.get { tbs }))
                                }
                            } else {
                                (lastVisibilityPost ?: firstPost)?.let { post ->
                                    viewModel.send(ThreadUiIntent.AddFavorite(threadId, post.get { id }, post.get { floor }))
                                }
                            }
                            Unit
                        }
                        val onSplitReply = {
                            navigator.navigate(
                                ReplyPageDestination(
                                    forumId = curForumId ?: 0,
                                    forumName = forum?.get { name }.orEmpty(),
                                    threadId = threadId,
                                )
                            )
                        }
                        val bottomEnter: EnterTransition = if (reducedMotion) {
                            EnterTransition.None
                        } else {
                            slideInVertically(
                                animationSpec = tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingEnter),
                                initialOffsetY = { it },
                            ) + fadeIn(tween(MotionTokens.DurationFast, easing = MotionTokens.EasingEnter))
                        }
                        val bottomExit: ExitTransition = if (reducedMotion) {
                            ExitTransition.None
                        } else {
                            slideOutVertically(
                                animationSpec = tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit),
                                targetOffsetY = { it },
                            ) + fadeOut(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit))
                        }
                        if (floatingBottomNav) {
                            AnimatedVisibility(
                                visible = splitRightChrome.visible,
                                enter = bottomEnter,
                                exit = bottomExit,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding(),
                            ) {
                                FloatingThreadBottomBar(
                                    user = user,
                                    hasAgreed = hasThreadAgreed,
                                    agreeNum = threadAgreeNum,
                                    isCollected = isCollected,
                                    backdrop = floorDockBackdrop,
                                    onAgree = onSplitAgree,
                                    onCollect = onSplitCollect,
                                    onClickReply = onSplitReply,
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp),
                                )
                            }
                        } else {
                            FloatingThreadHamburgerMenu(
                                user = user,
                                visible = splitRightChrome.visible,
                                expanded = hamburgerMenuExpanded,
                                onExpandedChange = { hamburgerMenuExpanded = it },
                                hasAgreed = hasThreadAgreed,
                                agreeNum = threadAgreeNum,
                                isCollected = isCollected,
                                onAgree = onSplitAgree,
                                onCollect = onSplitCollect,
                                onClickReply = onSplitReply,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun ThreadFirstPostSection(
    fluid: Boolean,
    firstPost: ImmutableHolder<Post>,
    contentRenders: ImmutableList<PbContentRender>,
    user: ImmutableHolder<User>,
    thread: ImmutableHolder<ThreadInfo>?,
    poll: ThreadPoll?,
    isImmersiveMode: Boolean,
    isPollLoggedIn: Boolean,
    isPollVoting: Boolean,
    onUserClick: (User) -> Unit,
    onReplyClick: (Post) -> Unit,
    onMenuCopyClick: (String) -> Unit,
    onMenuFavoriteClick: (Post) -> Unit,
    onMenuDeleteClick: (Post) -> Unit,
    onOriginThreadClick: (Long, Long) -> Unit,
    onPollSubmit: (ThreadPoll, Set<Int>) -> Unit,
    compactCard: Boolean = false,
) {
    val context = LocalContext.current
    val firstPostAuthorId = firstPost.get { author?.id?.takeIf { it > 0L } ?: author_id }
        .takeIf { it > 0L }
        ?: thread?.get { author?.id?.takeIf { it > 0L } ?: authorId }
        ?: 0L
    Container(fluid = fluid) {
        Column {
            PostCard(
                postHolder = firstPost,
                contentRenders = contentRenders,
                threadAuthorId = firstPostAuthorId,
                compactCard = compactCard,
                canDelete = { it.author_id == user.get { id } },
                immersiveMode = isImmersiveMode,
                isCollected = {
                    it.id == thread?.get { collectMarkPid }?.toLongOrNull()
                },
                showSubPosts = false,
                onUserClick = onUserClick,
                onReplyClick = onReplyClick,
                onMenuCopyClick = onMenuCopyClick,
                onMenuFavoriteClick = onMenuFavoriteClick,
                onMenuDeleteClick = onMenuDeleteClick,
            )

            thread?.getNullableImmutable { origin_thread_info }
                .takeIf { thread?.get { is_share_thread } == 1 }
                ?.let {
                    OriginThreadCard(
                        originThreadInfo = it,
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 16.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(ExtendedTheme.colors.floorCard)
                            .debounceClickable(onClick = {
                                onOriginThreadClick(it.get { tid.toLong() }, it.get { fid })
                            })
                            .padding(12.dp)
                    )
                }

            poll?.let { threadPoll ->
                PollWidget(
                    poll = threadPoll,
                    isVoting = isPollVoting,
                    onPollSubmit = { selectedIds ->
                        val state = threadPoll.displayState(
                            currentTimeSeconds = (System.currentTimeMillis() / 1000).toInt(),
                            isLoggedIn = isPollLoggedIn,
                            isVoting = isPollVoting,
                        )
                        when (state) {
                            ThreadPollDisplayState.NEED_LOGIN ->
                                context.toastShort(R.string.thread_poll_login_required)

                            ThreadPollDisplayState.EXPIRED ->
                                context.toastShort(R.string.thread_poll_expired)

                            ThreadPollDisplayState.CLOSED ->
                                context.toastShort(R.string.thread_poll_closed)

                            ThreadPollDisplayState.VOTED ->
                                context.toastShort(R.string.thread_poll_voted)

                            ThreadPollDisplayState.READY -> if (selectedIds.isNotEmpty()) {
                                onPollSubmit(threadPoll, selectedIds)
                            }

                            else -> Unit
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun PollWidget(
    poll: ThreadPoll,
    isVoting: Boolean,
    onPollSubmit: (selectedIds: Set<Int>) -> Unit,
    modifier: Modifier = Modifier
) {
    val optionIds = poll.optionIds
    var selectedIds by remember(poll.hostThreadId, poll.target, poll.isPolled, optionIds) {
        mutableStateOf(setOf<Int>())
    }
    val activeSelectedIds = selectedIds.intersect(optionIds)

    val currentTime = (System.currentTimeMillis() / 1000).toInt()
    val displayState = poll.displayState(
        currentTimeSeconds = currentTime,
        isLoggedIn = LocalAccount.current != null,
        isVoting = isVoting,
    )
    val showResult = when (displayState) {
        ThreadPollDisplayState.VOTED,
        ThreadPollDisplayState.EXPIRED,
        ThreadPollDisplayState.CLOSED,
        ThreadPollDisplayState.NEED_LOGIN -> true

        else -> false
    }
    val canSelect = displayState == ThreadPollDisplayState.READY
    val defaultTitle = stringResource(R.string.thread_poll_default_title)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(
                color = MaterialTheme.colors.onSurface.copy(alpha = 0.05f),
                shape = RoundedCornerShape(12.dp)
            )
            .border(
                width = 1.dp,
                color = MaterialTheme.colors.onSurface.copy(alpha = 0.1f),
                shape = RoundedCornerShape(12.dp)
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = poll.title.ifEmpty { defaultTitle },
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colors.onSurface,
                modifier = Modifier.weight(1f)
            )

            Text(
                text = stringResource(
                    if (poll.isMulti) R.string.thread_poll_multi else R.string.thread_poll_single
                ),
                fontSize = 11.sp,
                color = MaterialTheme.colors.primary,
                modifier = Modifier
                    .background(
                        MaterialTheme.colors.primary.copy(alpha = 0.1f),
                        RoundedCornerShape(4.dp)
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }

        if (poll.tips.isNotEmpty()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = poll.tips,
                fontSize = 12.sp,
                color = MaterialTheme.colors.onSurface.copy(alpha = 0.7f)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        poll.options.forEach { option ->
            val ratio = poll.ratioOf(option)
            val animatedProgress by animateFloatAsState(
                targetValue = if (showResult) ratio else 0f,
                animationSpec = tween(durationMillis = 500),
                label = "pollRatioAnim"
            )

            val isUserVotedOption = option.id in poll.selectedOptionIds
            val isHighlighted =
                activeSelectedIds.contains(option.id) || (poll.isPolled && isUserVotedOption)
            val itemBackground =
                if (isHighlighted) MaterialTheme.colors.primary.copy(alpha = 0.08f) else MaterialTheme.colors.surface
            val itemBorderColor =
                if (isHighlighted) MaterialTheme.colors.primary.copy(alpha = 0.7f) else MaterialTheme.colors.surface.copy(
                    alpha = 0.15f
                )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(itemBackground)
                    .border(1.dp, itemBorderColor, RoundedCornerShape(8.dp))
                    .clickable(enabled = canSelect) {
                        selectedIds = poll.toggleSelection(activeSelectedIds, option.id)
                    }
            ) {
                if (showResult) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress)
                            .background(MaterialTheme.colors.primary.copy(alpha = 0.15f))
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = option.text,
                        fontSize = 14.sp,
                        color = if (isHighlighted) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface,
                        fontWeight = if (isHighlighted) FontWeight.Medium else FontWeight.Normal,
                        modifier = Modifier.weight(1f)
                    )

                    if (showResult) {
                        Text(
                            text = stringResource(
                                R.string.thread_poll_option_result,
                                option.num,
                                poll.percentOf(option)
                            ),
                            fontSize = 12.sp,
                            color = MaterialTheme.colors.onSurface,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.thread_poll_participants, poll.totalNum),
                fontSize = 12.sp,
                color = MaterialTheme.colors.onSurface
            )

            when (displayState) {
                ThreadPollDisplayState.READY, ThreadPollDisplayState.VOTING -> {
                    val canSubmit =
                        displayState == ThreadPollDisplayState.READY && activeSelectedIds.isNotEmpty()
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                if (canSubmit) MaterialTheme.colors.primary
                                else MaterialTheme.colors.primary.copy(alpha = 0.4f)
                            )
                            .debounceClickable(
                                enabled = canSubmit,
                                onClick = { onPollSubmit(activeSelectedIds) }
                            )
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (displayState == ThreadPollDisplayState.VOTING) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colors.onPrimary
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.thread_poll_voting),
                                color = MaterialTheme.colors.onPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.thread_poll_submit),
                                color = MaterialTheme.colors.onPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                else -> {
                    val statusTextRes = when (displayState) {
                        ThreadPollDisplayState.VOTED -> R.string.thread_poll_voted
                        ThreadPollDisplayState.EXPIRED -> R.string.thread_poll_expired
                        ThreadPollDisplayState.CLOSED -> R.string.thread_poll_closed
                        ThreadPollDisplayState.NEED_LOGIN -> R.string.thread_poll_login_required
                        else -> R.string.thread_poll_voted
                    }
                    Text(
                        text = stringResource(statusTextRes),
                        fontSize = 12.sp,
                        color = when (displayState) {
                            ThreadPollDisplayState.EXPIRED,
                            ThreadPollDisplayState.CLOSED -> MaterialTheme.colors.error
                            ThreadPollDisplayState.NEED_LOGIN -> MaterialTheme.colors.onSurface.copy(alpha = 0.7f)
                            else -> MaterialTheme.colors.primary
                        },
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

private data class FilterAnchor(val sort: Int, val onlyAuthor: Boolean, val postId: Long, val floor: Int, val offset: Int)

@Composable
private fun TopBar(
    forumName: String?,
    forumAvatar: String?,
    onBack: () -> Unit,
    onForumClick: () -> Unit,
    actions: @Composable () -> Unit,
) {
    ThreadTopBarRow(
        forumName = forumName,
        forumAvatar = forumAvatar,
        onBack = onBack,
        onForumClick = onForumClick,
        actions = actions,
    )
}

@Composable
private fun BottomBar(
    user: ImmutableHolder<User>,
    onClickReply: () -> Unit,
    onAgree: () -> Unit,
    onClickMore: () -> Unit,
    modifier: Modifier = Modifier,
    hasAgreed: Boolean = false,
    agreeNum: Long = 0,
    leadingSpacerWidth: Dp = 0.dp,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ExtendedTheme.colors.threadBottomBar),
    ) {
        if (leadingSpacerWidth > 0.dp) {
            Spacer(Modifier.width(leadingSpacerWidth))
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = ContentWidth.Reading)
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .then(modifier)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
            if (user.get { is_login } == 1 && !LocalContext.current.appPreferences.hideReply) {
                Avatar(
                    data = StringUtil.getAvatarUrl(user.get { portrait }),
                    size = Sizes.Tiny,
                    contentDescription = user.get { name },
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                )

                Row(
                    modifier = Modifier
                        .padding(vertical = 8.dp)
                        .weight(1f)
                        .clip(RoundedCornerShape(100))
                        .background(ExtendedTheme.colors.bottomBarSurface)
                        .debounceClickable(onClick = onClickReply)
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.tip_reply_thread),
                        style = MaterialTheme.typography.caption,
                        color = ExtendedTheme.colors.onBottomBarSurface,
                    )
                }
            } else {
                Spacer(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                )
            }

            BottomBarAgreeBtn(
                hasAgreed = hasAgreed,
                agreeNum = agreeNum,
                onClick = onAgree,
                modifier = Modifier.fillMaxHeight()
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .debounceClickable(onClick = onClickMore)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(id = R.string.btn_more),
                    tint = ExtendedTheme.colors.textSecondary,
                )
            }
        }

        Box(
            modifier = Modifier
                .requiredHeightIn(min = if (LocalContext.current.appPreferences.liftUpBottomBar) 16.dp else 0.dp)
        ) {
            Spacer(
                modifier = Modifier
                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
            )
        }
        }
    }
}

/**
 * 横屏分栏看帖时的底部居中悬浮回复胶囊岛（开启悬浮底栏时复用外层信息流同款液态玻璃材质）：
 * 原「…」二级菜单已融进左侧「本帖工具」，此处仅留点赞、收藏、回复三段黄金排布。
 */
@Composable
private fun FloatingThreadBottomBar(
    user: ImmutableHolder<User>,
    hasAgreed: Boolean,
    agreeNum: Long,
    isCollected: Boolean,
    backdrop: Backdrop,
    onAgree: () -> Unit,
    onCollect: () -> Unit,
    onClickReply: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isBlurEnabled = isRuntimeShaderSupported()
    val shellBorder = if (!isBlurEnabled) {
        Modifier.border(
            width = 0.5.dp,
            color = colors.divider.copy(alpha = if (colors.isNightMode) 0.7f else 0.85f),
            shape = CircleShape,
        )
    } else Modifier
    val canReply = user.get { is_login } == 1 && !context.appPreferences.hideReply
    val replyPillBg = if (isBlurEnabled) {
        if (colors.isNightMode) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)
    } else {
        colors.chip.copy(alpha = 0.85f)
    }

    Row(
        modifier = modifier
            .widthIn(min = 320.dp, max = 460.dp)
            .fillMaxWidth()
            .height(58.dp)
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = if (colors.isNightMode) 0.36f else 0.14f),
                spotColor = Color.Black.copy(alpha = if (colors.isNightMode) 0.48f else 0.22f),
            )
            .dockShell(
                backdrop = backdrop,
                themeColors = colors,
                isBlurEnabled = isBlurEnabled,
                shape = CircleShape,
            )
            .then(shellBorder)
            .clip(CircleShape)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .height(38.dp)
                .clip(CircleShape)
                .debounceClickable(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAgree()
                })
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            AgreeHeart(
                hasAgree = hasAgreed,
                tint = if (hasAgreed) colors.primary else colors.text,
                iconSize = 20.dp,
            )
            if (agreeNum > 0L) {
                Text(
                    text = agreeNum.getShortNumString(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (hasAgreed) colors.primary else colors.text,
                    maxLines = 1,
                )
            }
        }
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .debounceClickable(onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCollect()
                }),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isCollected) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = stringResource(id = if (isCollected) R.string.title_collected else R.string.title_uncollected),
                tint = if (isCollected) colors.primary else colors.text,
                modifier = Modifier.size(20.dp),
            )
        }
        if (canReply) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(replyPillBg)
                    .debounceClickable(onClick = onClickReply)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.tip_reply_thread),
                    style = MaterialTheme.typography.caption,
                    fontSize = 13.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

/**
 * 未开启悬浮底栏时：右下角带清晰立体阴影的悬浮汉堡菜单按钮，
 * 点击带交错弹性缩放/位移动画与图标旋转，展开「点赞、收藏、回复」三个操作胶囊。
 */
@Composable
private fun FloatingThreadHamburgerMenu(
    user: ImmutableHolder<User>,
    visible: Boolean,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    hasAgreed: Boolean,
    agreeNum: Long,
    isCollected: Boolean,
    onAgree: () -> Unit,
    onCollect: () -> Unit,
    onClickReply: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val canReply = user.get { is_login } == 1 && !context.appPreferences.hideReply
    val isExpanded = visible && expanded

    val fabBg by animateColorAsState(
        targetValue = if (isExpanded) colors.primary else colors.card,
        animationSpec = tween(MotionTokens.DurationFast),
        label = "HamburgerFabBg",
    )
    val fabFg by animateColorAsState(
        targetValue = if (isExpanded) colors.onPrimary else colors.text,
        animationSpec = tween(MotionTokens.DurationFast),
        label = "HamburgerFabFg",
    )
    val iconRotation by animateFloatAsState(
        targetValue = if (isExpanded) 90f else 0f,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "HamburgerIconRotation",
    )

    fun enterSpec(delayMs: Int): EnterTransition = if (reducedMotion) {
        EnterTransition.None
    } else {
        fadeIn(tween(180, delayMillis = delayMs)) +
            scaleIn(
                initialScale = 0.72f,
                transformOrigin = TransformOrigin(1f, 1f),
                animationSpec = tween(220, delayMillis = delayMs),
            ) +
            slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = tween(220, delayMillis = delayMs),
            )
    }

    fun exitSpec(delayMs: Int): ExitTransition = if (reducedMotion) {
        ExitTransition.None
    } else {
        fadeOut(tween(140, delayMillis = delayMs)) +
            scaleOut(
                targetScale = 0.75f,
                transformOrigin = TransformOrigin(1f, 1f),
                animationSpec = tween(150, delayMillis = delayMs),
            ) +
            slideOutVertically(
                targetOffsetY = { it / 2 },
                animationSpec = tween(150, delayMillis = delayMs),
            )
    }

    val fabEnter: EnterTransition = if (reducedMotion) {
        EnterTransition.None
    } else {
        fadeIn(tween(MotionTokens.DurationFast, easing = MotionTokens.EasingEnter)) +
            scaleIn(
                initialScale = 0.84f,
                animationSpec = tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingEnter),
            ) +
            slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingEnter),
            )
    }
    val fabExit: ExitTransition = if (reducedMotion) {
        ExitTransition.None
    } else {
        fadeOut(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)) +
            scaleOut(
                targetScale = 0.84f,
                animationSpec = tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit),
            ) +
            slideOutVertically(
                targetOffsetY = { it / 2 },
                animationSpec = tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit),
            )
    }

    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = isExpanded,
            enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(180)),
            exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(150)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (colors.isNightMode) 0.24f else 0.10f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onExpandedChange(false) },
                    )
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AnimatedVisibility(
                visible = isExpanded,
                enter = enterSpec(70),
                exit = exitSpec(0),
            ) {
                HamburgerActionPill(
                    label = if (agreeNum > 0L) agreeNum.getShortNumString() else stringResource(R.string.title_agree),
                    highlighted = hasAgreed,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAgree()
                    },
                    icon = {
                        AgreeHeart(
                            hasAgree = hasAgreed,
                            tint = if (hasAgreed) colors.primary else colors.text,
                            iconSize = 18.dp,
                        )
                    },
                )
            }
            AnimatedVisibility(
                visible = isExpanded,
                enter = enterSpec(35),
                exit = exitSpec(25),
            ) {
                HamburgerActionPill(
                    label = stringResource(if (isCollected) R.string.title_collected else R.string.thread_actions_collect),
                    highlighted = isCollected,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCollect()
                    },
                    icon = {
                        Icon(
                            imageVector = if (isCollected) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = null,
                            tint = if (isCollected) colors.primary else colors.text,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                )
            }
            if (canReply) {
                AnimatedVisibility(
                    visible = isExpanded,
                    enter = enterSpec(0),
                    exit = exitSpec(50),
                ) {
                    HamburgerActionPill(
                        label = stringResource(R.string.btn_reply),
                        primaryFilled = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onExpandedChange(false)
                            onClickReply()
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }

            AnimatedVisibility(
                visible = visible,
                enter = fabEnter,
                exit = fabExit,
            ) {
                Box(modifier = Modifier.padding(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .shadow(
                                elevation = if (isExpanded) 14.dp else 10.dp,
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(alpha = if (colors.isNightMode) 0.42f else 0.22f),
                                spotColor = Color.Black.copy(alpha = if (colors.isNightMode) 0.54f else 0.30f),
                            )
                            .clip(CircleShape)
                            .background(fabBg)
                            .border(
                                width = 0.5.dp,
                                color = if (isExpanded) Color.Transparent else colors.divider.copy(alpha = 0.65f),
                                shape = CircleShape,
                            )
                            .debounceClickable(onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onExpandedChange(!expanded)
                            }),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(
                            targetState = isExpanded,
                            transitionSpec = {
                                if (reducedMotion) EnterTransition.None togetherWith ExitTransition.None
                                else (fadeIn(tween(150)) + scaleIn(initialScale = 0.7f)) togetherWith
                                    (fadeOut(tween(120)) + scaleOut(targetScale = 0.7f))
                            },
                            label = "HamburgerIconSwap",
                        ) { isOpen ->
                            Icon(
                                imageVector = if (isOpen) Icons.Rounded.Close else Icons.Rounded.Menu,
                                contentDescription = stringResource(
                                    if (isOpen) R.string.adaptive_thread_menu_close else R.string.adaptive_thread_menu_open
                                ),
                                tint = fabFg,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { rotationZ = iconRotation },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HamburgerActionPill(
    label: String,
    highlighted: Boolean = false,
    primaryFilled: Boolean = false,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    val colors = ExtendedTheme.colors
    val bgColor = if (primaryFilled) colors.primary else colors.card
    val textColor = when {
        primaryFilled -> colors.onPrimary
        highlighted -> colors.primary
        else -> colors.text
    }
    Row(
        modifier = Modifier
            .shadow(
                elevation = 10.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.22f),
                spotColor = Color.Black.copy(alpha = 0.28f),
            )
            .clip(CircleShape)
            .background(bgColor)
            .border(
                width = 0.5.dp,
                color = if (primaryFilled) Color.Transparent else colors.divider.copy(alpha = 0.65f),
                shape = CircleShape,
            )
            .debounceClickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        icon()
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun PostCard(
    postHolder: ImmutableHolder<Post>,
    contentRenders: ImmutableList<PbContentRender>,
    subPosts: ImmutableList<SubPostItemData> = persistentListOf(),
    threadAuthorId: Long = 0L,
    blocked: Boolean = false,
    canDelete: (Post) -> Boolean = { false },
    immersiveMode: Boolean = false,
    isCollected: (Post) -> Boolean = { false },
    showSubPosts: Boolean = true,
    showHotReplyBadge: Boolean = true,
    levelFilterEnabled: Boolean = false,
    levelFilterTarget: Long = 0L,
    compactCard: Boolean = false,
    onUserClick: (User) -> Unit = {},
    onAgree: () -> Unit = {},
    onReplyClick: (Post) -> Unit = {},
    onSubPostReplyClick: ((Post, SubPostList) -> Unit)? = null,
    onOpenSubPosts: (subPostId: Long) -> Unit = {},
    onMenuCopyClick: ((String) -> Unit)? = null,
    onMenuFavoriteClick: ((Post) -> Unit)? = null,
    onMenuDeleteClick: ((Post) -> Unit)? = null,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val account = LocalAccount.current
    val coroutineScope = rememberCoroutineScope()
    val post = remember(postHolder) { postHolder.get() }
    val filters = LocalContentFilters.current
    val selfId = account?.uid?.toLongOrNull()
    val foldByLevel = levelFilterEnabled && filters.foldsReply(post, threadAuthorId, selfId, levelFilterTarget)
    val hasPadding = remember(key1 = postHolder, key2 = immersiveMode, key3 = compactCard) {
        postHolder.get { floor > 1 } && !immersiveMode && !compactCard
    }
    val paddingModifier = Modifier.padding(start = if (hasPadding) Sizes.Small + 8.dp else 0.dp)
    val author = postHolder.get { author!! }
    val showTitle = remember(postHolder) {
        post.title.isNotBlank() && post.floor <= 1 && post.is_ntitle != 1
    }
    val hasAgreed = remember(postHolder) {
        post.agree?.hasAgree == 1
    }
    val agreeNum = remember(postHolder) {
        post.agree?.diffAgreeNum ?: 0L
    }
    val menuState = rememberMenuState()
    BlockableContent(
        blocked = blocked || foldByLevel,
        expandable = foldByLevel && !blocked,
        blockedTip = {
            if (foldByLevel && !blocked) {
                Text(stringResource(R.string.filter_reply_level_hit, filters.minReplyLevel))
            } else BlockTip {
                Text(
                    text = stringResource(id = R.string.tip_blocked_post, postHolder.get { floor }),
                )
            }
        },
        hideBlockedContent = blocked && (context.appPreferences.hideBlockedContent || immersiveMode),
        modifier = if (compactCard) {
            Modifier.fillMaxWidth()
        } else {
            Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp, horizontal = 16.dp)
        }
    ) {
        LongClickMenu(
            menuState = menuState,
            indication = null,
            onClick = {
                onReplyClick(post)
            }.takeIf { !context.appPreferences.hideReply && account != null },
            menuContent = {
                val imageUrls = contentRenders.filterIsInstance<PicContentRender>().map { it.originUrl.ifBlank { it.picUrl } }
                if (imageUrls.isNotEmpty()) {
                    DropdownMenuItem(onClick = {
                        menuState.dismiss()
                        ImageUtil.downloadAll(context, imageUrls)
                    }) { Text(stringResource(R.string.media_save_floor_images)) }
                }
                if (onMenuCopyClick != null) {
                    DropdownMenuItem(
                        onClick = {
                            val copyText =
                                if (post.floor == 1) post.title + "\n" + post.content.plainText else post.content.plainText
                            onMenuCopyClick(copyText)
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = R.string.menu_copy))
                    }
                }
                if (account != null) {
                    if (!context.appPreferences.hideReply) {
                        DropdownMenuItem(
                            onClick = {
                                onReplyClick(post)
                                menuState.expanded = false
                            }
                        ) {
                            Text(text = stringResource(id = R.string.btn_reply))
                        }
                    }
                    DropdownMenuItem(
                        onClick = {
                            coroutineScope.launch {
                                TiebaUtil.reportPost(context, navigator, post.id.toString())
                            }
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = R.string.title_report))
                    }
                    if (onMenuFavoriteClick != null) {
                        DropdownMenuItem(
                            onClick = {
                                onMenuFavoriteClick(post)
                                menuState.expanded = false
                            }
                        ) {
                            if (isCollected(post)) {
                                Text(text = stringResource(id = R.string.title_collect_on))
                            } else {
                                Text(text = stringResource(id = R.string.title_collect_floor))
                            }
                        }
                    }
                    if ((canDelete(post) || threadAuthorId == account.uid.toLong()) && onMenuDeleteClick != null) {
                        DropdownMenuItem(
                            onClick = {
                                onMenuDeleteClick(post)
                                menuState.expanded = false
                            }
                        ) {
                            Text(text = stringResource(id = R.string.title_delete))
                        }
                    }
                }
            }
        ) {
            Card(
                header = {
                    if (!immersiveMode) {
                        UserHeader(
                            avatar = {
                                Avatar(
                                    data = StringUtil.getAvatarUrl(author.portrait),
                                    size = Sizes.Small,
                                    contentDescription = stringResource(id = R.string.user_portrait)
                                )
                            },
                            name = {
                                UserNameText(
                                    userName = StringUtil.getUsernameAnnotatedString(
                                        LocalContext.current,
                                        author.name,
                                        author.nameShow
                                    ),
                                    userLevel = author.level_id,
                                    isLz = post.floor == 1 || (threadAuthorId > 0L && (author.id.takeIf { it > 0L } ?: post.author_id) == threadAuthorId),
                                    bawuType = author.bawuType,
                                )
                            },
                            desc = {
                                val desc = getDescText(post.time.toLong(), post.floor, author.ip_address)
                                val badge = replyBadgeLabel(post, showHotReplyBadge = showHotReplyBadge)
                                if (badge == null) {
                                    Text(desc)
                                } else {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = desc,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        Text(
                                            text = stringResource(badge),
                                            color = ExtendedTheme.colors.accent,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onUserClick(author)
                            }
                        ) {
                            if (post.floor != 1) {
                                PostAgreeBtn(
                                    hasAgreed = hasAgreed,
                                    agreeNum = agreeNum,
                                    onClick = onAgree
                                )
                            }
                        }
                    }
                },
                content = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = paddingModifier
                            .fillMaxWidth()
                    ) {
                        if (showTitle) {
                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.subtitle1,
                                fontSize = 15.sp
                            )
                        }

                        if (isCollected(post)) {
                            Chip(
                                text = stringResource(id = R.string.title_collected_floor),
                                invertColor = true,
                                prefixIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }

                        var waterfallImages: MutableList<PicContentRender>? = null

                        contentRenders.forEach { render ->
                            if (render is PicContentRender) {
                                if (waterfallImages == null) waterfallImages = mutableListOf()
                                waterfallImages!!.add(render)
                            } else {
                                waterfallImages?.let { PicWaterfallContentRender(it) }
                                waterfallImages = null
                                render.Render()
                            }
                        }
                        waterfallImages?.let { PicWaterfallContentRender(it) }
                    }

                    if (showSubPosts && post.sub_post_number > 0 && subPosts.isNotEmpty() && !immersiveMode) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(paddingModifier)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ExtendedTheme.colors.floorCard)
                                .padding(vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            subPosts.fastForEach { item ->
                                val foldSubPost = levelFilterEnabled && item.subPost.get {
                                    filters.foldsReply(this, threadAuthorId, selfId)
                                }
                                BlockableContent(
                                    blocked = item.blocked || foldSubPost,
                                    hideBlockedContent = item.blocked && context.appPreferences.hideBlockedContent,
                                    expandable = foldSubPost && !item.blocked,
                                    blockedTip = {
                                        Text(
                                            text = if (foldSubPost && !item.blocked) {
                                                stringResource(R.string.filter_reply_level_hit, filters.minReplyLevel)
                                            } else stringResource(R.string.tip_blocked_sub_post),
                                            style = MaterialTheme.typography.body2.copy(
                                                color = ExtendedTheme.colors.textDisabled,
                                                fontSize = 13.sp
                                            ),
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        )
                                    },
                                ) {
                                    SubPostItem(
                                        subPostList = item.subPost,
                                        subPostContent = item.subPostContent,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp),
                                        onReplyClick = {
                                            onSubPostReplyClick?.invoke(post, it)
                                        },
                                        onOpenSubPosts = onOpenSubPosts,
                                        onMenuCopyClick = {
                                            onMenuCopyClick?.invoke(it.content.plainText)
                                        }
                                    )
                                }
                            }

                            if (post.sub_post_number > subPosts.size) {
                                Text(
                                    text = stringResource(
                                        id = R.string.open_all_sub_posts,
                                        post.sub_post_number
                                    ),
                                    style = MaterialTheme.typography.caption,
                                    fontSize = 13.sp,
                                    color = ExtendedTheme.colors.accent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp)
                                        .debounceClickable(onClick = { onOpenSubPosts(0) })
                                        .padding(horizontal = 12.dp)
                                )
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun SubPostItem(
    subPostList: ImmutableHolder<SubPostList>,
    subPostContent: AnnotatedString,
    modifier: Modifier = Modifier,
    onReplyClick: ((SubPostList) -> Unit)?,
    onOpenSubPosts: (Long) -> Unit,
    onMenuCopyClick: ((SubPostList) -> Unit)?,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val coroutineScope = rememberCoroutineScope()
    val menuState = rememberMenuState()
    LongClickMenu(
        menuState = menuState,
        menuContent = {
            val imageUrls = parseThreadRichContent(subPostList.get { content.filter { it.type == 3 } })
                .images.map { it.url }
            if (imageUrls.isNotEmpty()) {
                DropdownMenuItem(onClick = {
                    menuState.dismiss()
                    ImageUtil.downloadAll(context, imageUrls)
                }) { Text(stringResource(R.string.media_save_floor_images)) }
            }
            if (onMenuCopyClick != null) {
                DropdownMenuItem(
                    onClick = {
                        onMenuCopyClick(subPostList.get())
                        menuState.expanded = false
                    }
                ) {
                    Text(text = stringResource(id = R.string.menu_copy))
                }
            }
            if (LocalAccount.current != null) {
                if (!context.appPreferences.hideReply) {
                    DropdownMenuItem(
                        onClick = {
                            onReplyClick?.invoke(subPostList.get())
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = R.string.title_reply))
                    }
                }
                DropdownMenuItem(
                    onClick = {
                        coroutineScope.launch {
                            TiebaUtil.reportPost(
                                context,
                                navigator,
                                subPostList.get { id }.toString()
                            )
                        }
                        menuState.expanded = false
                    }
                ) {
                    Text(text = stringResource(id = R.string.title_report))
                }
            }
        },
        shape = RoundedCornerShape(0),
        onClick = {
            onOpenSubPosts(subPostList.get { id })
        }
    ) {
        ProvideTextStyle(value = MaterialTheme.typography.body2.copy(color = ExtendedTheme.colors.text)) {
            PbContentText(
                text = subPostContent,
                modifier = modifier,
                fontSize = 13.sp,
                emoticonSize = 0.9f,
                overflow = TextOverflow.Ellipsis,
                maxLines = 4,
                lineSpacing = 0.4.sp,
                inlineContent = mapOf(
                    "Lz" to buildChipInlineContent(
                        stringResource(id = R.string.tip_lz),
                        backgroundColor = ExtendedTheme.colors.textSecondary.copy(alpha = 0.1f),
                        color = ExtendedTheme.colors.textSecondary
                    ),
                )
            )
        }
    }
}

@Composable
fun UserNameText(
    userName: AnnotatedString,
    userLevel: Int,
    modifier: Modifier = Modifier,
    isLz: Boolean = false,
    bawuType: String? = null,
) {
    val text = buildAnnotatedString {
        append(userName)
        append(" ")
        if (userLevel > 0) appendInlineContent("Level", alternateText = "$userLevel")
        if (!bawuType.isNullOrBlank()) {
            append(" ")
            appendInlineContent("Bawu", alternateText = bawuType)
        }
        if (isLz) {
            append(" ")
            appendInlineContent("Lz")
        }
    }
    Text(
        text = text,
        inlineContent = mapOf(
            "Level" to buildChipInlineContent(
                "18",
                color = Color(getIconColorByLevel("$userLevel")),
                backgroundColor = Color(getIconColorByLevel("$userLevel")).copy(alpha = 0.25f)
            ),
            "Bawu" to buildChipInlineContent(
                bawuType ?: "",
                color = ExtendedTheme.colors.primary,
                backgroundColor = ExtendedTheme.colors.primary.copy(alpha = 0.1f)
            ),
            "Lz" to buildChipInlineContent(
                stringResource(id = R.string.tip_lz),
                color = ExtendedTheme.colors.onPrimaryContainer,
                backgroundColor = ExtendedTheme.colors.primaryContainer,
            ),
        ),
        modifier = modifier
    )
}
