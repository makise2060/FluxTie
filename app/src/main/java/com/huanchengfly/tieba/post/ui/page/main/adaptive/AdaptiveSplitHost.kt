package com.huanchengfly.tieba.post.ui.page.main.adaptive

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.window.layout.FoldingFeature
import com.huanchengfly.tieba.post.LocalDestination
import com.huanchengfly.tieba.post.LocalDevicePosture
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalRootWindowSizeClass
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowHeightSizeClass
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowSizeClass
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.chat.ChatPage
import com.huanchengfly.tieba.post.ui.page.destinations.ChatPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SubPostsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.subposts.SubPostsPage
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPage
import com.huanchengfly.tieba.post.ui.utils.DevicePosture
import com.huanchengfly.tieba.post.ui.widgets.compose.MyBackHandler
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.ramcosta.composedestinations.spec.DestinationSpec
import kotlin.math.roundToInt

/** 标识当前内容是否正运行在主从双栏的右侧详情窗格内（用于抑制嵌套二次分栏与引导楼中楼升格） */
internal val LocalInSplitDetailPane = staticCompositionLocalOf { false }

/** 双栏模式下的楼中楼升格回调（在右栏内直接替换展示楼中楼，按返回回原帖） */
internal typealias OpenSplitSubPosts = (threadId: Long, forumId: Long, postId: Long, subPostId: Long, loadFromSubPost: Boolean) -> Unit

internal val LocalSplitSubPostsOpener = staticCompositionLocalOf<OpenSplitSubPosts?> { null }

/** 双栏模式下的私信会话打开回调 */
internal typealias OpenSplitChat = (peerUid: Long, peerName: String, peerPortrait: String) -> Unit

internal val LocalSplitChatOpener = staticCompositionLocalOf<OpenSplitChat?> { null }

/** 双栏模式下的扩展帖子打开回调（支持指定楼层 postId / 只看楼主 / 排序 / 跳转回复） */
internal data class SplitThreadRequest(
    val threadId: Long,
    val forumId: Long? = null,
    val postId: Long = 0L,
    val seeLz: Boolean = false,
    val sortType: Int = 0,
    val threadInfo: ThreadInfo? = null,
    val scrollToReply: Boolean = false,
)

internal val LocalSplitThreadRequestOpener = staticCompositionLocalOf<((SplitThreadRequest) -> Unit)?> { null }

@Composable
internal fun rememberOpenSplitSubPosts(navigator: DestinationsNavigator): OpenSplitSubPosts {
    val split = LocalSplitSubPostsOpener.current
    return remember(split, navigator) {
        split ?: { threadId, forumId, postId, subPostId, loadFromSubPost ->
            navigator.navigate(
                SubPostsPageDestination(
                    threadId = threadId,
                    forumId = forumId,
                    postId = postId,
                    subPostId = subPostId,
                    loadFromSubPost = loadFromSubPost,
                )
            )
        }
    }
}

@Composable
internal fun rememberOpenSplitChat(navigator: DestinationsNavigator): OpenSplitChat {
    val split = LocalSplitChatOpener.current
    return remember(split, navigator) {
        split ?: { peerUid, peerName, peerPortrait ->
            navigator.navigate(
                ChatPageDestination(
                    peerUid = peerUid,
                    peerName = peerName,
                    peerPortrait = peerPortrait,
                )
            )
        }
    }
}

/**
 * 通用主从双栏容器（融合 Oolong ListDetailScene 交互细节 + FluxTie 真折叠屏铰链避让）：
 * - 可拖拽调节左栏宽度（320~520dp），松手持久化，双击分割线恢复默认；
 * - 向左拖过 200dp 阈值（带触感）折叠左栏，左栏位移滑出零文字重排，左边缘保留拖回热区 + 展开按钮；
 * - 折叠屏 Book 姿态时自动沿物理铰链分栏；
 * - 精准重写左右窗格 LocalWindowSizeClass，并自动处理缩窄转单栏与返回键拦截。
 */
@Composable
internal fun AdaptiveSplitHost(
    hasDetail: Boolean,
    isActiveRoute: Boolean,
    currentRoute: DestinationSpec<*>,
    onCloseDetail: () -> Unit,
    onCollapseToSinglePane: () -> Unit,
    @StringRes emptyPromptRes: Int = R.string.adaptive_reader_prompt,
    detailKey: Any = Unit,
    expandListWhenNoDetail: Boolean = false,
    listContent: @Composable (isSplit: Boolean) -> Unit,
    detailContent: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val posture by LocalDevicePosture.current
    val rootSizeClass = LocalRootWindowSizeClass.current
    val splitEnabled = rememberAdaptiveSplitEnabled()
    val persistedListWidth = rememberAdaptiveListPaneWidth()
    val rootAllowSplit = remember(rootSizeClass, posture) {
        resolveAdaptiveSpec(rootSizeClass, posture).allowSplitPane
    }

    var windowLeft by remember { mutableStateOf<Float?>(null) }
    var listCollapsed by rememberSaveable { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var dragWidthDp by remember { mutableFloatStateOf(0f) }
    var crossedCollapseThreshold by remember { mutableStateOf(false) }

    // 没有打开详情时自动展开左栏，避免白屏死锁
    LaunchedEffect(hasDetail) {
        if (!hasDetail) listCollapsed = false
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { windowLeft = it.positionInWindow().x }
    ) {
        val viewportWidth = maxWidth.value
        val viewportHeight = maxHeight
        val origin = windowLeft
        val fold = if (origin == null) null else when (val position = posture) {
            is DevicePosture.BookPosture -> ReadingFold(
                (position.hingePosition.left - origin) / density,
                (position.hingePosition.right - origin) / density,
            )
            is DevicePosture.Separating -> ReadingFold(
                (position.hingePosition.left - origin) / density,
                (position.hingePosition.right - origin) / density,
                horizontal = position.orientation == FoldingFeature.Orientation.HORIZONTAL,
            )
            DevicePosture.NormalPosture -> null
        }

        val effectiveAllowSplit = splitEnabled && (rootAllowSplit || fold != null)
        val plan = readingLayout(
            width = viewportWidth,
            height = viewportHeight.value,
            fold = fold,
            preferredListWidth = persistedListWidth,
            allowSplit = effectiveAllowSplit,
            gapDp = if (fold != null) 12f else SPLIT_DIVIDER_GAP_DP,
        )

        LaunchedEffect(plan.split, origin != null, isActiveRoute, hasDetail) {
            if (!plan.split && origin != null && isActiveRoute && hasDetail) {
                listCollapsed = false
                onCollapseToSinglePane()
            }
        }

        MyBackHandler(
            enabled = plan.split && hasDetail,
            currentScreen = currentRoute,
            onBack = onCloseDetail,
        )

        val listExpandedFull = plan.split && expandListWhenNoDetail && !hasDetail
        val fullAvailableWidth = (viewportWidth - plan.leadingSpace).coerceAtLeast(1f)
        val targetShownListWidth = when {
            !plan.split -> plan.listWidth
            listExpandedFull -> fullAvailableWidth
            isDragging -> dragWidthDp.coerceIn(0f, plan.maxListWidth)
            listCollapsed && hasDetail -> 0f
            else -> plan.listWidth
        }
        val animatedShownListWidth by animateDpAsState(
            targetValue = targetShownListWidth.dp,
            animationSpec = if (isDragging || reducedMotion) {
                snap()
            } else {
                spring(
                    dampingRatio = 0.88f,
                    stiffness = 380f,
                )
            },
            label = "splitListWidth",
        )

        val stableListWidthDp = plan.listWidth.coerceAtLeast(1f)
        val shownListWidthFloat = animatedShownListWidth.value
        val showDetailPane = plan.split && (!expandListWhenNoDetail || hasDetail)
        val activeGapDp = if (!showDetailPane) 0f else if (shownListWidthFloat <= 1f || shownListWidthFloat >= fullAvailableWidth - 1f) 0f else plan.gap
        val detailWidthFloat = (viewportWidth - plan.leadingSpace - shownListWidthFloat - activeGapDp)
            .coerceAtLeast(0f)
        val listActivelySplitNarrow = plan.split && (!expandListWhenNoDetail || hasDetail)

        Box(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (plan.leadingSpace > 0f) {
                    Spacer(Modifier.width(plan.leadingSpace.dp))
                }

                // 左侧列表窗格：
                // - 未选帖且允许满宽时，跟随槽位动态舒展以支持横屏多列瀑布流；
                // - 展开双栏后左滑折叠时，保持稳定内容宽仅做位移滑出，杜绝文字重排抖动。
                if (!plan.split || shownListWidthFloat > 0.5f) {
                    val slotWidth = if (plan.split) animatedShownListWidth else plan.listWidth.dp
                    val isCollapsingSlide = plan.split && hasDetail && shownListWidthFloat < stableListWidthDp
                    val contentWidthDp = when {
                        !plan.split -> plan.listWidth
                        isCollapsingSlide -> stableListWidthDp
                        else -> shownListWidthFloat.coerceAtLeast(stableListWidthDp)
                    }
                    Box(
                        modifier = Modifier
                            .width(slotWidth)
                            .fillMaxHeight()
                            .clipToBounds()
                    ) {
                        val slideOffsetPx = if (isCollapsingSlide) {
                            ((shownListWidthFloat - stableListWidthDp) * density).roundToInt()
                        } else 0
                        Box(
                            modifier = Modifier
                                .width(contentWidthDp.dp)
                                .fillMaxHeight()
                                .offset { IntOffset(slideOffsetPx, 0) }
                        ) {
                            CompositionLocalProvider(
                                LocalWindowSizeClass provides WindowSizeClass.forContent(
                                    DpSize(contentWidthDp.dp, viewportHeight)
                                ),
                                LocalAdaptiveSplitListActive provides listActivelySplitNarrow,
                            ) {
                                listContent(plan.split)
                            }
                        }
                    }
                }

                if (plan.split && detailWidthFloat > 1f) {
                    if (activeGapDp > 0f) {
                        if (plan.isFoldAligned) {
                            Spacer(Modifier.width(activeGapDp.dp))
                        } else {
                            // 静止态零硬竖线，仅拖拽调整分栏宽度时浮现主题色细腻指示线
                            Box(
                                modifier = Modifier
                                    .width(activeGapDp.dp)
                                    .fillMaxHeight()
                                    .then(
                                        if (isDragging) {
                                            Modifier.background(ExtendedTheme.colors.primary.copy(alpha = 0.35f))
                                        } else {
                                            Modifier
                                        }
                                    )
                            )
                        }
                    }

                    // 右侧详情窗格：打开/关闭详情时优雅淡入滑出
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        color = ExtendedTheme.colors.background,
                    ) {
                        val effectiveDetailWidth = detailWidthFloat.coerceAtLeast(1f).dp
                        val inSideBySidePane = shownListWidthFloat > 1f
                        if (!hasDetail && !expandListWhenNoDetail) {
                            SplitEmptyDetailPlaceholder(promptRes = emptyPromptRes)
                        } else {
                            AnimatedVisibility(
                                visible = hasDetail,
                                enter = if (reducedMotion) {
                                    EnterTransition.None
                                } else {
                                    fadeIn(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingEnter)) +
                                        slideInHorizontally(
                                            animationSpec = tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard),
                                            initialOffsetX = { it / 10 },
                                        )
                                },
                                exit = if (reducedMotion) {
                                    ExitTransition.None
                                } else {
                                    fadeOut(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)) +
                                        slideOutHorizontally(
                                            animationSpec = tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit),
                                            targetOffsetX = { it / 12 },
                                        )
                                },
                            ) {
                                AnimatedContent(
                                    targetState = detailKey,
                                    transitionSpec = {
                                        if (reducedMotion) {
                                            EnterTransition.None togetherWith ExitTransition.None
                                        } else {
                                            fadeIn(tween(MotionTokens.DurationFast, easing = MotionTokens.EasingEnter)) togetherWith
                                                fadeOut(tween(MotionTokens.DurationFast, easing = MotionTokens.EasingExit))
                                        }
                                    },
                                    label = "splitDetailContent",
                                ) { _ ->
                                    CompositionLocalProvider(
                                        LocalWindowSizeClass provides WindowSizeClass.forContent(
                                            DpSize(effectiveDetailWidth, viewportHeight)
                                        ),
                                        LocalInSplitDetailPane provides inSideBySidePane,
                                    ) {
                                        detailContent()
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 可拖拽 / 可折叠 / 双击复位的分割线交互热区（折叠屏物理铰链对齐或满宽瀑布流态时隐藏）
            if (showDetailPane && !plan.isFoldAligned) {
                val dividerTouchWidth = 16.dp
                val dividerX = (plan.leadingSpace + shownListWidthFloat - dividerTouchWidth.value / 2f)
                    .coerceAtLeast(0f)
                val dividerDesc = stringResource(R.string.adaptive_divider_desc)
                val colors = ExtendedTheme.colors

                Box(
                    modifier = Modifier
                        .offset(x = dividerX.dp)
                        .width(dividerTouchWidth)
                        .fillMaxHeight()
                        .semantics { contentDescription = dividerDesc }
                        .pointerInput(plan.minListWidth, plan.maxListWidth, hasDetail) {
                            detectTapGestures(
                                onDoubleTap = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    listCollapsed = false
                                    context.appPreferences.adaptiveListPaneWidth = 0f
                                }
                            )
                        }
                        .pointerInput(plan.minListWidth, plan.maxListWidth, hasDetail, stableListWidthDp, listCollapsed) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    isDragging = true
                                    dragWidthDp = if (listCollapsed) 0f else stableListWidthDp
                                    crossedCollapseThreshold = dragWidthDp < COLLAPSE_LIST_BELOW_DP
                                },
                                onDragEnd = {
                                    isDragging = false
                                    if (hasDetail && dragWidthDp < COLLAPSE_LIST_BELOW_DP) {
                                        listCollapsed = true
                                    } else {
                                        listCollapsed = false
                                        val clamped = dragWidthDp.coerceIn(plan.minListWidth, plan.maxListWidth)
                                        context.appPreferences.adaptiveListPaneWidth = clamped
                                    }
                                },
                                onDragCancel = {
                                    isDragging = false
                                },
                                onHorizontalDrag = { change, dragAmountPx ->
                                    change.consume()
                                    val deltaDp = dragAmountPx / density
                                    val next = (dragWidthDp + deltaDp).coerceIn(0f, plan.maxListWidth)
                                    val nowBelow = hasDetail && next < COLLAPSE_LIST_BELOW_DP
                                    if (nowBelow != crossedCollapseThreshold) {
                                        crossedCollapseThreshold = nowBelow
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    dragWidthDp = next
                                }
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // 静止态保持纯粹无杂线视觉，仅在拖拽分栏时显露胶囊手柄反馈
                    if (isDragging) {
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height(44.dp)
                                .clip(CircleShape)
                                .background(colors.primary.copy(alpha = 0.85f))
                        )
                    }
                }

                // 左栏折叠态时在左上侧边提供轻巧一键展开按钮（无需记忆边缘手势）
                if (listCollapsed && hasDetail && !isDragging) {
                    val expandDesc = stringResource(R.string.adaptive_expand_list)
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .statusBarsPadding()
                            .padding(start = 6.dp)
                            .size(width = 28.dp, height = 52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.card.copy(alpha = 0.92f))
                            .border(0.5.dp, colors.divider.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                listCollapsed = false
                            }
                            .semantics {
                                role = Role.Button
                                contentDescription = expandDesc
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = expandDesc,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun SplitEmptyDetailPlaceholder(@StringRes promptRes: Int) {
    val colors = ExtendedTheme.colors
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(32.dp),
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_new_round),
                contentDescription = null,
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .alpha(if (colors.isNightMode) 0.16f else 0.24f),
            )
            Text(
                text = stringResource(id = promptRes),
                color = colors.textSecondary.copy(alpha = 0.75f),
                fontSize = 14.sp,
            )
        }
    }
}

/**
 * 隔离 ViewModelStore + NavHost 的内嵌详情宿主：
 * 支持在同一右栏内从帖子详情升格打开楼中楼，按返回先退楼中楼、再关闭右栏。
 */
@Composable
internal fun SplitThreadDetailPane(
    request: SplitThreadRequest,
    outerNavigator: DestinationsNavigator,
    onClose: () -> Unit,
) {
    val currentDestination = LocalDestination.current
    var promotedSubPosts by remember(request.threadId, request.postId) {
        mutableStateOf<PromotedSubPostsArgs?>(null)
    }
    val openSubPosts: OpenSplitSubPosts = remember {
        { threadId, forumId, postId, subPostId, loadFromSubPost ->
            promotedSubPosts = PromotedSubPostsArgs(
                threadId = threadId,
                forumId = forumId,
                postId = postId,
                subPostId = subPostId,
                loadFromSubPost = loadFromSubPost,
            )
        }
    }
    val latestClose by rememberUpdatedState(onClose)

    val subPosts = promotedSubPosts
    if (subPosts != null) {
        val subStoreOwner = remember(subPosts) {
            object : ViewModelStoreOwner {
                override val viewModelStore = ViewModelStore()
            }
        }
        DisposableEffect(subStoreOwner) { onDispose { subStoreOwner.viewModelStore.clear() } }
        val subNavigator = remember(outerNavigator) {
            object : DestinationsNavigator by outerNavigator {
                override fun navigateUp(): Boolean {
                    promotedSubPosts = null
                    return true
                }
            }
        }
        CompositionLocalProvider(
            LocalViewModelStoreOwner provides subStoreOwner,
            LocalDestination provides SubPostsPageDestination,
        ) {
            val controller = rememberNavController()
            NavHost(
                navController = controller,
                startDestination = "split_subposts",
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
            ) {
                composable("split_subposts") {
                    SubPostsPage(
                        navigator = subNavigator,
                        threadId = subPosts.threadId,
                        forumId = subPosts.forumId,
                        postId = subPosts.postId,
                        subPostId = subPosts.subPostId,
                        loadFromSubPost = subPosts.loadFromSubPost,
                    )
                }
            }
        }
        return
    }

    val storeOwner = remember(request.threadId, request.postId, request.seeLz, request.scrollToReply) {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(storeOwner) { onDispose { storeOwner.viewModelStore.clear() } }
    val detailNavigator = remember(outerNavigator) {
        object : DestinationsNavigator by outerNavigator {
            override fun navigateUp(): Boolean {
                latestClose()
                return true
            }
        }
    }
    CompositionLocalProvider(
        LocalViewModelStoreOwner provides storeOwner,
        LocalSplitSubPostsOpener provides openSubPosts,
        LocalDestination provides (currentDestination ?: ThreadPageDestination),
    ) {
        val controller = rememberNavController()
        NavHost(
            navController = controller,
            startDestination = "reading_detail",
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
        ) {
            composable("reading_detail") {
                ThreadPage(
                    threadId = request.threadId,
                    navigator = detailNavigator,
                    forumId = request.forumId,
                    postId = request.postId,
                    seeLz = request.seeLz,
                    sortType = request.sortType,
                    threadInfo = request.threadInfo,
                    scrollToReply = request.scrollToReply,
                )
            }
        }
    }
}

internal data class PromotedSubPostsArgs(
    val threadId: Long,
    val forumId: Long,
    val postId: Long,
    val subPostId: Long,
    val loadFromSubPost: Boolean,
)

/**
 * 隔离 ViewModelStore 的内嵌私信聊天宿主（用于消息页双栏右侧）。
 */
@Composable
internal fun SplitChatDetailPane(
    peerUid: Long,
    peerName: String,
    peerPortrait: String,
    outerNavigator: DestinationsNavigator,
    onClose: () -> Unit,
) {
    val latestClose by rememberUpdatedState(onClose)
    val storeOwner = remember(peerUid) {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(storeOwner) { onDispose { storeOwner.viewModelStore.clear() } }
    val detailNavigator = remember(outerNavigator) {
        object : DestinationsNavigator by outerNavigator {
            override fun navigateUp(): Boolean {
                latestClose()
                return true
            }
        }
    }
    CompositionLocalProvider(
        LocalViewModelStoreOwner provides storeOwner,
        LocalDestination provides ChatPageDestination,
    ) {
        val controller = rememberNavController()
        NavHost(
            navController = controller,
            startDestination = "split_chat",
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
        ) {
            composable("split_chat") {
                ChatPage(
                    peerUid = peerUid,
                    peerName = peerName,
                    peerPortrait = peerPortrait,
                    navigator = detailNavigator,
                )
            }
        }
    }
}

/**
 * 通用「列表 + 帖子详情」双栏包装器：
 * 一次接入即可让发现、吧页、搜索、收藏、历史等任意帖子列表页获得完整可拖拽/折叠/铰链双栏体验。
 */
@Composable
internal fun AdaptiveThreadSplitHost(
    navigator: DestinationsNavigator,
    currentRoute: DestinationSpec<*>,
    @StringRes emptyPromptRes: Int = R.string.adaptive_reader_prompt,
    content: @Composable () -> Unit,
) {
    val uid = LocalAccount.current?.uid.orEmpty()
    val currentDestination = LocalDestination.current
    val isActive = currentDestination?.baseRoute == currentRoute.baseRoute

    var selectedThread by rememberSaveable(uid, currentRoute.baseRoute) { mutableLongStateOf(0L) }
    var selectedForum by rememberSaveable(uid, currentRoute.baseRoute) { mutableStateOf<Long?>(null) }
    var selectedPostId by rememberSaveable(uid, currentRoute.baseRoute) { mutableLongStateOf(0L) }
    var selectedSeeLz by rememberSaveable(uid, currentRoute.baseRoute) { mutableStateOf(false) }
    var selectedSortType by rememberSaveable(uid, currentRoute.baseRoute) { mutableStateOf(0) }
    var selectedAccount by rememberSaveable(uid, currentRoute.baseRoute) { mutableStateOf<String?>(null) }
    var replyTarget by rememberSaveable(uid, currentRoute.baseRoute) { mutableStateOf(false) }
    var threadSnapshot by remember(uid, currentRoute.baseRoute) { mutableStateOf<ThreadInfo?>(null) }

    val close = {
        selectedThread = 0L
        selectedPostId = 0L
        selectedAccount = null
        threadSnapshot = null
    }
    val detailId = selectedThread.takeIf { it > 0L && selectedAccount == uid }
    val activeRequest = detailId?.let {
        SplitThreadRequest(
            threadId = it,
            forumId = selectedForum,
            postId = selectedPostId,
            seeLz = selectedSeeLz,
            sortType = selectedSortType,
            threadInfo = threadSnapshot,
            scrollToReply = replyTarget,
        )
    }

    AdaptiveSplitHost(
        hasDetail = activeRequest != null,
        isActiveRoute = isActive,
        currentRoute = currentRoute,
        onCloseDetail = close,
        onCollapseToSinglePane = {
            activeRequest?.let { req ->
                close()
                navigator.navigate(
                    ThreadPageDestination(
                        threadId = req.threadId,
                        forumId = req.forumId,
                        postId = req.postId,
                        seeLz = req.seeLz,
                        sortType = req.sortType,
                        threadInfo = req.threadInfo,
                        scrollToReply = req.scrollToReply,
                    )
                )
            }
        },
        emptyPromptRes = emptyPromptRes,
        detailKey = "${uid}_${detailId}_${selectedPostId}_${replyTarget}",
        expandListWhenNoDetail = true,
        listContent = { isSplit ->
            val openSimple: OpenFeedThread? = if (isSplit) {
                { threadId, forumId, snapshot, reply ->
                    if (threadId > 0L) {
                        selectedThread = threadId
                        selectedForum = forumId
                        selectedPostId = 0L
                        selectedSeeLz = false
                        selectedSortType = 0
                        selectedAccount = uid
                        replyTarget = reply
                        threadSnapshot = snapshot
                    }
                }
            } else null
            val openFull: ((SplitThreadRequest) -> Unit)? = if (isSplit) {
                { req ->
                    if (req.threadId > 0L) {
                        selectedThread = req.threadId
                        selectedForum = req.forumId
                        selectedPostId = req.postId
                        selectedSeeLz = req.seeLz
                        selectedSortType = req.sortType
                        selectedAccount = uid
                        replyTarget = req.scrollToReply
                        threadSnapshot = req.threadInfo
                    }
                }
            } else null
            CompositionLocalProvider(
                LocalSplitThreadOpener provides openSimple,
                LocalSplitThreadRequestOpener provides openFull,
                content = content,
            )
        },
        detailContent = {
            activeRequest?.let { req ->
                key(uid, req.threadId, req.postId, req.scrollToReply) {
                    SplitThreadDetailPane(
                        request = req,
                        outerNavigator = navigator,
                        onClose = close,
                    )
                }
            }
        },
    )
}

/**
 * 仅用于「私信」Tab 的双栏宿主（左会话列表 + 右聊天窗口）；
 * 回复我 / @我的 / 赞我的通知走满宽多列瀑布流，点开直接整页进入独立双栏看帖/楼中楼。
 */
@Composable
internal fun AdaptiveChatSplitHost(
    navigator: DestinationsNavigator,
    currentRoute: DestinationSpec<*>,
    content: @Composable () -> Unit,
) {
    val uid = LocalAccount.current?.uid.orEmpty()
    val currentDestination = LocalDestination.current
    val isActive = currentDestination?.baseRoute == currentRoute.baseRoute

    var chatPeerUid by rememberSaveable(uid) { mutableLongStateOf(0L) }
    var chatPeerName by rememberSaveable(uid) { mutableStateOf("") }
    var chatPeerPortrait by rememberSaveable(uid) { mutableStateOf("") }

    val close = { chatPeerUid = 0L }
    val hasChat = chatPeerUid > 0L

    AdaptiveSplitHost(
        hasDetail = hasChat,
        isActiveRoute = isActive,
        currentRoute = currentRoute,
        onCloseDetail = close,
        onCollapseToSinglePane = {
            if (hasChat) {
                val u = chatPeerUid
                val n = chatPeerName
                val p = chatPeerPortrait
                close()
                navigator.navigate(ChatPageDestination(peerUid = u, peerName = n, peerPortrait = p))
            }
        },
        emptyPromptRes = R.string.adaptive_chat_prompt,
        detailKey = if (hasChat) "chat_$chatPeerUid" else "empty",
        listContent = { isSplit ->
            val openChat: OpenSplitChat? = if (isSplit) {
                { peerUid, peerName, peerPortrait ->
                    chatPeerUid = peerUid
                    chatPeerName = peerName
                    chatPeerPortrait = peerPortrait
                }
            } else null
            CompositionLocalProvider(
                LocalSplitChatOpener provides openChat,
                content = content,
            )
        },
        detailContent = {
            if (hasChat) {
                key(uid, chatPeerUid) {
                    SplitChatDetailPane(
                        peerUid = chatPeerUid,
                        peerName = chatPeerName,
                        peerPortrait = chatPeerPortrait,
                        outerNavigator = navigator,
                        onClose = close,
                    )
                }
            }
        },
    )
}

/**
 * 消息与私信双栏包装器：
 * 右侧支持同时承接「私信会话 ChatPage」、「目标帖子 ThreadPage」与「楼中楼 SubPostsPage」。
 */
@Composable
internal fun AdaptiveNotificationsSplitHost(
    navigator: DestinationsNavigator,
    currentRoute: DestinationSpec<*>,
    content: @Composable () -> Unit,
) {
    val uid = LocalAccount.current?.uid.orEmpty()
    val currentDestination = LocalDestination.current
    val isActive = currentDestination?.baseRoute == currentRoute.baseRoute

    var chatPeerUid by rememberSaveable(uid) { mutableLongStateOf(0L) }
    var chatPeerName by rememberSaveable(uid) { mutableStateOf("") }
    var chatPeerPortrait by rememberSaveable(uid) { mutableStateOf("") }
    var threadId by rememberSaveable(uid) { mutableLongStateOf(0L) }
    var threadPostId by rememberSaveable(uid) { mutableLongStateOf(0L) }
    var subPostArgs by remember(uid) { mutableStateOf<PromotedSubPostsArgs?>(null) }

    val close = {
        chatPeerUid = 0L
        threadId = 0L
        threadPostId = 0L
        subPostArgs = null
    }
    val hasChat = chatPeerUid > 0L
    val hasThread = !hasChat && threadId > 0L
    val hasSubPost = !hasChat && !hasThread && subPostArgs != null
    val hasDetail = hasChat || hasThread || hasSubPost

    AdaptiveSplitHost(
        hasDetail = hasDetail,
        isActiveRoute = isActive,
        currentRoute = currentRoute,
        onCloseDetail = close,
        onCollapseToSinglePane = {
            when {
                hasChat -> {
                    val u = chatPeerUid
                    val n = chatPeerName
                    val p = chatPeerPortrait
                    close()
                    navigator.navigate(ChatPageDestination(peerUid = u, peerName = n, peerPortrait = p))
                }
                hasThread -> {
                    val tid = threadId
                    val pid = threadPostId
                    close()
                    navigator.navigate(ThreadPageDestination(threadId = tid, postId = pid))
                }
                hasSubPost -> {
                    val args = subPostArgs
                    close()
                    if (args != null) {
                        navigator.navigate(
                            SubPostsPageDestination(
                                threadId = args.threadId,
                                forumId = args.forumId,
                                postId = args.postId,
                                subPostId = args.subPostId,
                                loadFromSubPost = args.loadFromSubPost,
                            )
                        )
                    }
                }
            }
        },
        emptyPromptRes = R.string.adaptive_chat_prompt,
        detailKey = when {
            hasChat -> "chat_$chatPeerUid"
            hasThread -> "thread_${threadId}_$threadPostId"
            hasSubPost -> "sub_${subPostArgs?.threadId}_${subPostArgs?.subPostId}"
            else -> "empty"
        },
        listContent = { isSplit ->
            val openChat: OpenSplitChat? = if (isSplit) {
                { peerUid, peerName, peerPortrait ->
                    threadId = 0L
                    subPostArgs = null
                    chatPeerUid = peerUid
                    chatPeerName = peerName
                    chatPeerPortrait = peerPortrait
                }
            } else null
            val openThreadReq: ((SplitThreadRequest) -> Unit)? = if (isSplit) {
                { req ->
                    chatPeerUid = 0L
                    subPostArgs = null
                    threadId = req.threadId
                    threadPostId = req.postId
                }
            } else null
            val openSubPosts: OpenSplitSubPosts? = if (isSplit) {
                { tid, fid, pid, spid, fromSub ->
                    chatPeerUid = 0L
                    threadId = 0L
                    subPostArgs = PromotedSubPostsArgs(tid, fid, pid, spid, fromSub)
                }
            } else null
            CompositionLocalProvider(
                LocalSplitChatOpener provides openChat,
                LocalSplitThreadRequestOpener provides openThreadReq,
                LocalSplitSubPostsOpener provides openSubPosts,
                content = content,
            )
        },
        detailContent = {
            when {
                hasChat -> key(uid, chatPeerUid) {
                    SplitChatDetailPane(
                        peerUid = chatPeerUid,
                        peerName = chatPeerName,
                        peerPortrait = chatPeerPortrait,
                        outerNavigator = navigator,
                        onClose = close,
                    )
                }
                hasThread -> key(uid, threadId, threadPostId) {
                    SplitThreadDetailPane(
                        request = SplitThreadRequest(threadId = threadId, postId = threadPostId),
                        outerNavigator = navigator,
                        onClose = close,
                    )
                }
                hasSubPost -> subPostArgs?.let { args ->
                    key(uid, args.threadId, args.subPostId) {
                        val subStoreOwner = remember(args) {
                            object : ViewModelStoreOwner {
                                override val viewModelStore = ViewModelStore()
                            }
                        }
                        DisposableEffect(subStoreOwner) { onDispose { subStoreOwner.viewModelStore.clear() } }
                        val subNavigator = remember(navigator) {
                            object : DestinationsNavigator by navigator {
                                override fun navigateUp(): Boolean {
                                    close()
                                    return true
                                }
                            }
                        }
                        CompositionLocalProvider(
                            LocalViewModelStoreOwner provides subStoreOwner,
                            LocalDestination provides SubPostsPageDestination,
                        ) {
                            val controller = rememberNavController()
                            NavHost(
                                navController = controller,
                                startDestination = "notif_subposts",
                                enterTransition = { EnterTransition.None },
                                exitTransition = { ExitTransition.None },
                            ) {
                                composable("notif_subposts") {
                                    SubPostsPage(
                                        navigator = subNavigator,
                                        threadId = args.threadId,
                                        forumId = args.forumId,
                                        postId = args.postId,
                                        subPostId = args.subPostId,
                                        loadFromSubPost = args.loadFromSubPost,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
    )
}
