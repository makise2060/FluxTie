package com.huanchengfly.tieba.post.ui.page.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import com.huanchengfly.tieba.post.LocalDevicePosture
import com.huanchengfly.tieba.post.LocalMainTabRequest
import com.huanchengfly.tieba.post.LocalNotificationCountFlow
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.rememberPreferenceAsState
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.anim.ReducedMotionPolicy
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowHeightSizeClass
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.MainPageDestination
import com.huanchengfly.tieba.post.ui.feedback.RegisterFeedbackBottomClearance
import com.huanchengfly.tieba.post.ui.page.destinations.SearchPageDestination
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberAdaptiveLargeScreenNav
import com.huanchengfly.tieba.post.ui.page.main.adaptive.resolveAdaptiveSpec
import com.huanchengfly.tieba.post.ui.page.main.explore.ExplorePage
import com.huanchengfly.tieba.post.ui.page.main.home.HomePage
import com.huanchengfly.tieba.post.ui.page.main.home.HomeViewModel
import com.huanchengfly.tieba.post.ui.page.main.notifications.NotificationsPage
import com.huanchengfly.tieba.post.ui.page.main.user.UserPage
import com.huanchengfly.tieba.post.ui.utils.DevicePosture
import com.huanchengfly.tieba.post.ui.utils.MainNavigationContentPosition
import com.huanchengfly.tieba.post.ui.utils.MainNavigationType
import com.huanchengfly.tieba.post.ui.widgets.compose.DockAutoHideTranslate
import com.huanchengfly.tieba.post.ui.widgets.compose.DockBottomMargin
import com.huanchengfly.tieba.post.ui.widgets.compose.FloatingDock
import com.huanchengfly.tieba.post.ui.widgets.compose.FloatingDockSearchButton
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.StartupMetrics
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.annotation.RootNavGraph
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlin.math.roundToInt
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

/** 底栏「消息」tab 的 id：外部入口（通知、快捷方式）按 id 定位，避免 hideExplore 造成的索引漂移。 */
const val MAIN_TAB_ID_NOTIFICATION = "notification"

internal val LocalShowMainPageSearch = compositionLocalOf { false }

/** 标识主页当前是否采用左侧边栏导航（为 false 时主页面需自行在顶栏保留账号头像切号入口）。 */
internal val LocalUsesNavigationRail = compositionLocalOf { false }

@Composable
private fun NavigationWrapper(
    currentPosition: Int,
    onChangePosition: (position: Int) -> Unit,
    onReselected: (position: Int) -> Unit,
    navigationItems: ImmutableList<NavigationItem>,
    navigationType: MainNavigationType,
    compactRail: Boolean,
    useLiquidGlassRail: Boolean,
    onSearchClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val usesRail = navigationType == MainNavigationType.NAVIGATION_RAIL
    val reducedMotion = LocalReducedMotion.current
    val railBackdropColor = ExtendedTheme.colors.background
    val railGlassBackdrop = rememberLayerBackdrop {
        drawRect(railBackdropColor)
        drawContent()
    }
    val railStartPadding by animateDpAsState(
        targetValue = when {
            !usesRail -> 0.dp
            useLiquidGlassRail -> if (compactRail) 68.dp else 84.dp
            else -> if (compactRail) 64.dp else 80.dp
        },
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard)
        },
        label = "railStartPadding",
    )

    // 单树全屏 Box 叠层：切换侧栏/底栏或液态/经典样式绝不重建内容子树，
    // 且液态玻璃侧栏直接采样整屏主内容 Backdrop，按住拖拽时水滴透镜越出侧栏边缘可实时折射相邻内容。
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (usesRail && useLiquidGlassRail) {
                        Modifier.layerBackdrop(railGlassBackdrop)
                    } else Modifier
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
                    )
                    .padding(start = railStartPadding)
            ) {
                content()
            }
        }

        AnimatedVisibility(
            visible = usesRail,
            enter = if (reducedMotion) {
                EnterTransition.None
            } else {
                fadeIn(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard)) +
                    slideInHorizontally(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard)) { -it / 2 }
            },
            exit = if (reducedMotion) {
                ExitTransition.None
            } else {
                fadeOut(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)) +
                    slideOutHorizontally(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)) { -it / 2 }
            },
            modifier = Modifier.align(Alignment.CenterStart),
        ) {
            AnimatedContent(
                targetState = useLiquidGlassRail,
                transitionSpec = {
                    val transform = if (reducedMotion) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else {
                        fadeIn(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard)) togetherWith
                            fadeOut(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit))
                    }
                    transform.using(SizeTransform(clip = false))
                },
                label = "railStyle",
            ) { liquid ->
                if (liquid) {
                    FloatingGlassNavigationRail(
                        currentPosition = currentPosition,
                        onChangePosition = onChangePosition,
                        onReselected = onReselected,
                        navigationItems = navigationItems,
                        compact = compactRail,
                        onSearchClick = onSearchClick,
                        backdrop = railGlassBackdrop,
                    )
                } else {
                    ClassicNavigationRail(
                        currentPosition = currentPosition,
                        onChangePosition = onChangePosition,
                        onReselected = onReselected,
                        navigationItems = navigationItems,
                        compact = compactRail,
                        onSearchClick = onSearchClick,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationGraphicsApi::class)
@RootNavGraph(start = true)
@Destination
@Composable
fun MainPage(
    navigator: DestinationsNavigator,
    viewModel: MainViewModel = pageViewModel<MainUiIntent, MainViewModel>(emptyList()),
) {
    val windowSizeClass = LocalWindowSizeClass.current
    val windowHeightSizeClass by rememberUpdatedState(newValue = windowSizeClass.heightSizeClass)
    val windowWidthSizeClass by rememberUpdatedState(newValue = windowSizeClass.widthSizeClass)
    val foldingDevicePosture by LocalDevicePosture.current

    val messageCount by viewModel.uiState.collectPartialAsState(
        prop1 = MainUiState::messageCount,
        initial = 0
    )

    val notificationCountFlow = LocalNotificationCountFlow.current
    LaunchedEffect(null) {
        notificationCountFlow.collect {
            viewModel.send(MainUiIntent.NewMessage.Receive(it))
        }
    }
    onGlobalEvent<GlobalEvent.AccountSwitched> {
        viewModel.send(MainUiIntent.NewMessage.Clear)
    }

    val hideExplore by rememberPreferenceAsState(
        key = booleanPreferencesKey("hideExplore"),
        defaultValue = LocalContext.current.appPreferences.hideExplore
    )
    val defaultStart by rememberPreferenceAsState(
        key = intPreferencesKey("defaultStart"),
        defaultValue = LocalContext.current.appPreferences.defaultStart
    )
    val pageCount by remember {
        derivedStateOf {
            if (hideExplore) 3 else 4
        }
    }
    var currentPosition by rememberSaveable {
        mutableIntStateOf(if (hideExplore && defaultStart > 0) defaultStart - 1 else defaultStart)
    }

    val onChangePosition: (Int) -> Unit = { currentPosition = it }

    val accountsLoaded by AccountUtil.accountsLoaded.collectAsState()
    LaunchedEffect(accountsLoaded) {
        if (accountsLoaded) {
            StartupMetrics.markOnce("main_interactive")
        }
    }

    LaunchedEffect(hideExplore) {
        if (currentPosition == 3 && hideExplore) {
            currentPosition = 2
        }
    }

    val homeViewModel = pageViewModel<HomeViewModel>()

    val coroutineScope = rememberCoroutineScope()
    val themeColors = ExtendedTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val reducedMotionState = rememberUpdatedState(reducedMotion)
    val navigationItems by remember {
        derivedStateOf {
            listOfNotNull(
                NavigationItem(
                    id = "home",
                    icon = { AnimatedImageVector.animatedVectorResource(id = R.drawable.ic_animated_rounded_home) },
                    title = { stringResource(id = R.string.title_main) },
                    content = {
                        HomePage(
                            viewModel = homeViewModel,
                            canOpenExplore = !hideExplore
                        ) {
                            onChangePosition(1)
                        }
                    }
                ),
                if (hideExplore) null
                else NavigationItem(
                    id = "explore",
                    materialIcon = Icons.Rounded.Explore,
                    title = { stringResource(id = R.string.title_explore) },
                    content = {
                        ExplorePage()
                    }
                ),
                NavigationItem(
                    id = MAIN_TAB_ID_NOTIFICATION,
                    icon = {
                        AnimatedImageVector.animatedVectorResource(id = R.drawable.ic_animated_rounded_notifications)
                    },
                    title = { stringResource(id = R.string.title_notifications) },
                    badge = messageCount > 0,
                    badgeText = "$messageCount",
                    onClick = {
                        viewModel.send(MainUiIntent.NewMessage.Clear)
                    },
                    content = {
                        NotificationsPage()
                    }
                ),
                NavigationItem(
                    id = "user",
                    icon = {
                        AnimatedImageVector.animatedVectorResource(id = R.drawable.ic_animated_rounded_person)
                    },
                    title = { stringResource(id = R.string.title_user) },
                    content = {
                        UserPage()
                    }
                ),
            ).toImmutableList()
        }
    }

    // 通知/快捷方式入口：按 tab id 切换底栏（冷启动时请求已在 StateFlow 中等待首次组合消费）
    val mainTabRequest = LocalMainTabRequest.current
    LaunchedEffect(mainTabRequest) {
        mainTabRequest.tabId.collect { tabId ->
            if (tabId != null) {
                val index = navigationItems.indexOfFirst { it.id == tabId }
                if (index >= 0) {
                    currentPosition = index
                }
                mainTabRequest.consume()
            }
        }
    }

    // hideExplore 变化或进程恢复时 currentPosition 可能短暂越界（如保存了 3 但列表已缩到 3 项），
    // 复位 LaunchedEffect 要到组合之后才跑；所有读取统一走安全夹取，避免绘制期越界闪退（issue #8）
    val safeCurrentPosition = currentPosition.coerceIn(0, navigationItems.lastIndex)
    val largeScreenNav = rememberAdaptiveLargeScreenNav()
    val adaptiveSpec = remember(windowSizeClass, foldingDevicePosture, largeScreenNav) {
        resolveAdaptiveSpec(windowSizeClass, foldingDevicePosture, largeScreenNav)
    }
    val navigationType = adaptiveSpec.navigationType
    val onReselected: (Int) -> Unit = {
        coroutineScope.emitGlobalEvent(
            GlobalEvent.Refresh(key = navigationItems[it.coerceIn(0, navigationItems.lastIndex)].id)
        )
    }
    val floatingBottomNav by rememberPreferenceAsState(
        key = booleanPreferencesKey("floatingBottomNav"),
        defaultValue = LocalContext.current.appPreferences.floatingBottomNav
    )
    // 液态玻璃底栏的采样源:内容层经 layerBackdrop 录制,Dock 从中折射采样
    val glassBackdropBaseColor = ExtendedTheme.colors.background
    val glassBackdrop = rememberLayerBackdrop {
        drawRect(glassBackdropBaseColor)
        drawContent()
    }
    val saveableStateHolder = rememberSaveableStateHolder()
    // 真悬浮布局:胶囊叠于内容之上,内容 edge-to-edge;经典贴底由 BottomNavigation 消化 insets;
    // 侧边栏模式 bottomBar 槽为空,各列表需自行补足 navigationBarsInset 防止手势条/三键压底。
    val usesBottomNavigation = navigationType == MainNavigationType.BOTTOM_NAVIGATION
    val usesRail = navigationType == MainNavigationType.NAVIGATION_RAIL
    val floatingLayout = usesBottomNavigation && floatingBottomNav
    val fixedBottomLayout = usesBottomNavigation && !floatingBottomNav
    // M2 Scaffold 不做系统 insets 避让(contentWindowInsets 传的是全 0),悬浮模式下底部
    // 导航栏区域需在此统一补足:呼吸位 = 胶囊高 + 底边距 + 呼吸(84dp) + 系统导航栏,
    // 列表末项才能完整滚出胶囊,加载提示胶囊也停在这条线上。
    val navigationBarsInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // 滚动自动隐藏悬浮底栏：列表上滑（内容下滚）收起、下滑（回滚）唤出（issue #16）
    val autoHideBottomBar by rememberPreferenceAsState(
        key = booleanPreferencesKey("auto_hide_bottom_bar"),
        defaultValue = LocalContext.current.appPreferences.autoHideBottomBar
    )
    val dockAutoHide = floatingLayout && autoHideBottomBar
    var dockHiddenByScroll by remember { mutableStateOf(false) }
    val dockAutoHideConnection = remember {
        object : NestedScrollConnection {
            // 拖拽相位：拖动方向直接判定（onPostScroll 只收未消费的过滚动量，接不到正常滚动）
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < -3f) dockHiddenByScroll = true
                else if (available.y > 3f) dockHiddenByScroll = false
                return Offset.Zero
            }

            // 甩动相位：惯性速度方向判定（fling 不逐帧走 preScroll）
            override suspend fun onPreFling(available: Velocity): Velocity {
                if (available.y < -100f) dockHiddenByScroll = true
                else if (available.y > 100f) dockHiddenByScroll = false
                return Velocity.Zero
            }
        }
    }
    // 切换底部标签时唤出底栏，避免新列表带着隐藏状态出现
    LaunchedEffect(safeCurrentPosition) {
        dockHiddenByScroll = false
    }
    val density = LocalDensity.current
    val dockHideTranslatePx = with(density) { (DockAutoHideTranslate + navigationBarsInset).toPx() }
    val dockHideProgress by animateFloatAsState(
        targetValue = if (dockHiddenByScroll) 1f else 0f,
        animationSpec = tween(
            durationMillis = ReducedMotionPolicy.reducedDurationMillis(
                baseMillis = 220,
                reducedMotion = reducedMotion
            ),
            easing = EaseOutCubic
        ),
        label = "dockHideProgress"
    )
    ProvideNavigator(navigator = navigator) {
        NavigationWrapper(
            currentPosition = safeCurrentPosition,
            onChangePosition = onChangePosition,
            onReselected = onReselected,
            navigationItems = navigationItems,
            navigationType = navigationType,
            compactRail = adaptiveSpec.compactRail,
            useLiquidGlassRail = floatingBottomNav,
            onSearchClick = { navigator.navigate(SearchPageDestination) },
        ) {
            val mainBottomInsets = when {
                floatingLayout -> MainBottomBreathing + navigationBarsInset
                usesRail -> navigationBarsInset
                else -> 0.dp
            }
            val feedbackBottomClearance = when {
                floatingLayout -> MainBottomBreathing
                usesRail -> navigationBarsInset
                else -> 0.dp
            }
            CompositionLocalProvider(
                LocalShowMainPageSearch provides fixedBottomLayout,
                LocalUsesNavigationRail provides usesRail,
                LocalMainBottomInsets provides mainBottomInsets,
            ) {
                RegisterFeedbackBottomClearance(feedbackBottomClearance)
                MyScaffold(
                    backgroundColor = Color.Transparent,
                    modifier = Modifier.fillMaxSize(),
                    snackbarBottomPadding = feedbackBottomClearance,
                    // 悬浮模式:bottomBar 槽留空,M2 Scaffold 内容自然 edge-to-edge,
                    // 底部由各列表的 LocalMainBottomInsets 呼吸位接管
                    bottomBar = {
                        AnimatedVisibility(
                            visible = fixedBottomLayout,
                            enter = if (reducedMotion) EnterTransition.None else fadeIn(tween(MotionTokens.DurationNormal)),
                            exit = if (reducedMotion) ExitTransition.None else fadeOut(tween(MotionTokens.DurationExit)),
                        ) {
                            BottomNavigation(
                                currentPosition = safeCurrentPosition,
                                onChangePosition = onChangePosition,
                                onReselected = onReselected,
                                navigationItems = navigationItems,
                                themeColors = themeColors,
                            )
                        }
                    }
                ) { paddingValues ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (dockAutoHide) {
                                    Modifier.nestedScroll(dockAutoHideConnection)
                                } else Modifier
                            )
                    ) {
                        AnimatedContent(
                            targetState = navigationItems[safeCurrentPosition],
                            contentKey = { it.id },
                            transitionSpec = {
                                if (reducedMotionState.value) {
                                    EnterTransition.None togetherWith ExitTransition.None
                                } else {
                                    fadeIn(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard)) togetherWith
                                        fadeOut(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard))
                                }
                            },
                            label = "mainPageContent",
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (floatingLayout) {
                                        Modifier.layerBackdrop(glassBackdrop)
                                    } else Modifier
                                ),
                        ) { page ->
                            Box(modifier = Modifier.padding(paddingValues)) {
                                saveableStateHolder.SaveableStateProvider(page.id) {
                                    page.content()
                                }
                            }
                        }
                        if (floatingLayout) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = DockBottomMargin + navigationBarsInset)
                                    .offset {
                                        IntOffset(0, (dockHideTranslatePx * dockHideProgress).roundToInt())
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    FloatingDock(
                                        currentPosition = safeCurrentPosition,
                                        onChangePosition = onChangePosition,
                                        onReselected = onReselected,
                                        navigationItems = navigationItems,
                                        backdrop = glassBackdrop,
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .then(
                                                if (adaptiveSpec.isLargeScreen) {
                                                    Modifier.widthIn(max = 420.dp)
                                                } else Modifier
                                            ),
                                        themeColors = themeColors,
                                        compactTabs = !adaptiveSpec.isLargeScreen,
                                    )
                                    androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
                                    FloatingDockSearchButton(
                                        backdrop = glassBackdrop,
                                        themeColors = themeColors,
                                        onClick = { navigator.navigate(SearchPageDestination) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    BackHandler(enabled = currentPosition != 0) {
        currentPosition = 0
    }
}

