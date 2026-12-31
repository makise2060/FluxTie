package com.huanchengfly.tieba.post.ui.page.main

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Badge
import androidx.compose.material.BadgedBox
import androidx.compose.material.BottomNavigation
import androidx.compose.material.BottomNavigationItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.NavigationRail
import androidx.compose.material.NavigationRailItem
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.util.lerp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedColors
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.utils.MainNavigationContentPosition
import com.huanchengfly.tieba.post.ui.widgets.compose.AccountNavIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.dock.DampedDragAnimation
import com.huanchengfly.tieba.post.ui.widgets.compose.dock.InnerShadow
import com.huanchengfly.tieba.post.ui.widgets.compose.dock.InteractiveHighlight
import com.huanchengfly.tieba.post.ui.widgets.compose.dock.innerShadow
import com.huanchengfly.tieba.post.ui.widgets.compose.dock.lens
import com.huanchengfly.tieba.post.ui.widgets.compose.dock.rememberCombinedBackdrop
import com.huanchengfly.tieba.post.ui.widgets.compose.dock.vibrancy
import com.huanchengfly.tieba.post.ui.widgets.compose.dockShell
import com.huanchengfly.tieba.post.ui.widgets.compose.dockShellColor
import com.huanchengfly.tieba.post.ui.widgets.compose.indicatorSpecular
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGravityRotatedHighlight
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

enum class LayoutType {
    HEADER, CONTENT
}

/**
 * 真悬浮底栏模式下,内容列表需要预留的底部呼吸位:
 * 胶囊高 64dp + 底边距 12dp + 呼吸 8dp = 84dp。
 * 系统导航栏避让不在此常量内,由 MainPage 统一加进 [LocalMainBottomInsets]。
 * 经典贴底模式 / Rail 抽屉模式为 0.dp(沿用 Scaffold paddingValues 避让)。
 */
val MainBottomBreathing = 84.dp

/**
 * 真悬浮底栏模式下,页面底部需要避让的总高度(呼吸位 + 系统导航栏):
 * 列表 contentPadding 与底部悬浮提示(加载提示胶囊等)共用,保证二者停在同一呼吸线上;
 * 经典贴底 / Rail 抽屉模式为 0.dp。
 */
val LocalMainBottomInsets = staticCompositionLocalOf { 0.dp }

@Composable
fun PermanentNavigationDrawer(
    drawerContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Row(modifier.fillMaxSize()) {
        drawerContent()
        Box(modifier = Modifier.weight(1f)) {
            content()
        }
    }
}

private val ActiveIndicatorHeight = 56.dp
private val ActiveIndicatorWidth = 240.dp

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun NavigationDrawerItem(
    label: @Composable () -> Unit,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    badge: (@Composable () -> Unit)? = null,
    shape: Shape = MaterialTheme.shapes.medium,
    backgroundColor: Color = Color.Transparent,
    selectedBackgroundColor: Color = MaterialTheme.colors.primary.copy(0.25f),
    itemColor: Color = MaterialTheme.colors.onSurface,
    selectedItemColor: Color = MaterialTheme.colors.primary,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier
            .height(ActiveIndicatorHeight)
            .fillMaxWidth(),
        shape = shape,
        color = if (selected) selectedBackgroundColor else backgroundColor,
        interactionSource = interactionSource,
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                val iconColor = if (selected) selectedItemColor else itemColor
                CompositionLocalProvider(LocalContentColor provides iconColor, content = icon)
                Spacer(Modifier.width(12.dp))
            }
            Box(Modifier.weight(1f)) {
                val labelColor = if (selected) selectedItemColor else itemColor
                CompositionLocalProvider(LocalContentColor provides labelColor, content = label)
            }
            if (badge != null) {
                Spacer(Modifier.width(12.dp))
                val badgeColor = if (selected) selectedItemColor else itemColor
                CompositionLocalProvider(LocalContentColor provides badgeColor, content = badge)
            }
        }
    }
}

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
fun NavigationDrawerContent(
    currentPosition: Int,
    onChangePosition: (position: Int) -> Unit,
    onReselected: (position: Int) -> Unit,
    navigationItems: ImmutableList<NavigationItem>,
    navigationContentPosition: MainNavigationContentPosition,
    onSearchClick: () -> Unit,
) {
    PositionLayout(
        modifier = Modifier
            .width(ActiveIndicatorWidth)
            .background(ExtendedTheme.colors.bottomBar)
            .padding(16.dp),
        content = {
            Column(
                modifier = Modifier
                    .layoutId(LayoutType.HEADER)
                    .statusBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp) // NavigationRailVerticalPadding
            ) {
                val account = LocalAccount.current
                if (account != null) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        AccountNavIcon(spacer = false, size = Sizes.Large)
                        Text(
                            text = account.nameShow ?: account.name,
                            style = MaterialTheme.typography.subtitle1,
                            color = ExtendedTheme.colors.text
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Avatar(
                            data = R.drawable.ic_launcher_new_round,
                            size = Sizes.Small,
                            contentDescription = stringResource(id = R.string.app_name)
                        )
                        Text(
                            text = stringResource(id = R.string.app_name).uppercase(),
                            style = MaterialTheme.typography.h6,
                            color = ExtendedTheme.colors.primary
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .layoutId(LayoutType.CONTENT)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                navigationItems.fastForEachIndexed { index, navigationItem ->
                    NavigationDrawerItem(
                        selected = index == currentPosition,
                        onClick = {
                            if (index == currentPosition) {
                                onReselected(index)
                            } else {
                                onChangePosition(index)
                            }
                        },
                        label = { Text(text = navigationItem.title(index == currentPosition)) },
                        icon = {
                            Box {
                                NavigationItemIcon(
                                    item = navigationItem,
                                    selected = index == currentPosition,
                                    contentDescription = navigationItem.title(index == currentPosition),
                                    modifier = Modifier.size(24.dp),
                                )
                                if (navigationItem.badge) {
                                    Text(
                                        textAlign = TextAlign.Center,
                                        fontSize = 10.sp,
                                        color = ExtendedTheme.colors.onPrimary,
                                        text = navigationItem.badgeText ?: "",
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .align(Alignment.TopEnd)
                                            .background(
                                                color = ExtendedTheme.colors.primary,
                                                shape = CircleShape
                                            ),
                                    )
                                }
                            }
                        }
                    )
                }
                NavigationDrawerItem(
                    selected = false,
                    onClick = onSearchClick,
                    label = { Text(stringResource(R.string.title_search)) },
                    icon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                )
            }
        },
        navigationContentPosition = navigationContentPosition
    )
}

@Composable
private fun PositionLayout(
    navigationContentPosition: MainNavigationContentPosition,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = content,
        measurePolicy = { measurables, constraints ->
            lateinit var headerMeasurable: Measurable
            lateinit var contentMeasurable: Measurable
            measurables.forEach {
                when (it.layoutId) {
                    LayoutType.HEADER -> headerMeasurable = it
                    LayoutType.CONTENT -> contentMeasurable = it
                    else -> error("Unknown layoutId encountered!")
                }
            }

            val headerPlaceable = headerMeasurable.measure(constraints)
            val contentPlaceable = contentMeasurable.measure(
                constraints.offset(vertical = -headerPlaceable.height)
            )
            layout(constraints.maxWidth, constraints.maxHeight) {
                // Place the header, this goes at the top
                headerPlaceable.placeRelative(0, 0)

                // Determine how much space is not taken up by the content
                val nonContentVerticalSpace = constraints.maxHeight - contentPlaceable.height

                val contentPlaceableY = when (navigationContentPosition) {
                    // Figure out the place we want to place the content, with respect to the
                    // parent (ignoring the header for now)
                    MainNavigationContentPosition.TOP -> 0
                    MainNavigationContentPosition.CENTER -> nonContentVerticalSpace / 2
                }
                    // And finally, make sure we don't overlap with the header.
                    .coerceAtLeast(headerPlaceable.height)

                contentPlaceable.placeRelative(0, contentPlaceableY)
            }
        }
    )
}

/**
 * 悬浮液态玻璃侧边导航栏（与手机/平板底栏 FloatingDock 100% 同源的液态玻璃全特性实现）：
 * - 壳体：采样主内容区实时 Backdrop，vibrancy + 4dp 模糊 + 24dp 边缘折射透镜 + 重力感高光 + 按压微胀；
 * - 选中指示器：竖向 DampedDragAnimation + 隐藏槽位捕获（tabsBackdrop）+ 液态水滴放大镜透镜
 *   （深度折射、0.5 彩虹色散、重力高光、内阴影、竖向速度拉伸挤压形变、橡皮筋垂直跟手、跨槽触感反馈）；
 * - 手机横屏（compact=true，高 <480dp）：无文字紧凑胶囊（宽 56dp）；
 * - 平板 / 大折叠（compact=false，高 >=480dp）：图标+文字垂直居中胶囊（宽 68dp）；
 * - 低版本（Android < 13）自动降级为平滑裁切滑动高亮胶囊，不启用 RuntimeShader。
 */
@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
fun FloatingGlassNavigationRail(
    currentPosition: Int,
    onChangePosition: (position: Int) -> Unit,
    onReselected: (position: Int) -> Unit,
    navigationItems: ImmutableList<NavigationItem>,
    compact: Boolean,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    themeColors: ExtendedColors = ExtendedTheme.colors,
) {
    val isBlurEnabled = isRuntimeShaderSupported()
    val haptic = LocalHapticFeedback.current
    val fallbackBgColor = themeColors.windowBackground
    val fallbackBackdrop = rememberLayerBackdrop {
        drawRect(fallbackBgColor)
        drawContent()
    }
    val effectiveBackdrop = backdrop ?: fallbackBackdrop
    val searchSize = if (compact) 46.dp else 54.dp
    val searchInteraction = remember { MutableInteractionSource() }
    val searchPressed by searchInteraction.collectIsPressedAsState()
    val searchPressProgress by animateFloatAsState(
        targetValue = if (searchPressed) 1f else 0f,
        animationSpec = spring(stiffness = 600f),
        label = "railSearchPress",
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(
                WindowInsets.displayCutout.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        if (backdrop == null && isBlurEnabled) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .layerBackdrop(fallbackBackdrop),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(
                    start = if (compact) 8.dp else 12.dp,
                    end = if (compact) 12.dp else 16.dp,
                    top = if (compact) 8.dp else 12.dp,
                    bottom = if (compact) 8.dp else 12.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!compact) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .dockShell(
                            backdrop = effectiveBackdrop,
                            themeColors = themeColors,
                            isBlurEnabled = isBlurEnabled,
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    AccountNavIcon(spacer = false, size = Sizes.Small)
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (compact) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .dockShell(
                                backdrop = effectiveBackdrop,
                                themeColors = themeColors,
                                isBlurEnabled = isBlurEnabled,
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        AccountNavIcon(spacer = false, size = Sizes.Small)
                    }
                }

                // 条目数或紧凑态变化时整体重建：确保 DampedDragAnimation 手势范围与槽位高度始终精确对齐
                key(navigationItems.size, compact) {
                    FloatingGlassRailCapsule(
                        currentPosition = currentPosition.coerceIn(0, (navigationItems.size - 1).coerceAtLeast(0)),
                        onChangePosition = onChangePosition,
                        onReselected = onReselected,
                        navigationItems = navigationItems,
                        backdrop = effectiveBackdrop,
                        compact = compact,
                        themeColors = themeColors,
                        isBlurEnabled = isBlurEnabled,
                    )
                }

                // 独立圆形液态玻璃搜索按钮，紧贴主导航胶囊下方处于左手拇指自然落区
                Box(
                    modifier = Modifier
                        .size(searchSize)
                        .dockShell(
                            backdrop = effectiveBackdrop,
                            themeColors = themeColors,
                            isBlurEnabled = isBlurEnabled,
                            shape = CircleShape,
                            pressProgress = { searchPressProgress },
                        )
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = searchInteraction,
                            indication = null,
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSearchClick()
                        }
                        .semantics { role = Role.Button },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.title_search),
                        tint = themeColors.text,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
private fun FloatingGlassRailCapsule(
    currentPosition: Int,
    onChangePosition: (Int) -> Unit,
    onReselected: (Int) -> Unit,
    navigationItems: ImmutableList<NavigationItem>,
    backdrop: Backdrop,
    compact: Boolean,
    themeColors: ExtendedColors,
    isBlurEnabled: Boolean,
) {
    val isDark = themeColors.isNightMode
    val pillShape = remember { CircleShape }
    val accentColor = themeColors.primary
    val tabContentColor = themeColors.text
    val containerColor = themeColors.dockShellColor(isBlurEnabled)
    val tabsBackdrop = rememberLayerBackdrop()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val animationScope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    var tabHeightPx by remember { mutableFloatStateOf(0f) }
    var totalHeightPx by remember { mutableFloatStateOf(0f) }
    val offsetAnimation = remember { Animatable(0f) }
    val rubberBandPx = with(density) { 4.dp.toPx() }
    val panelOffset by remember(rubberBandPx) {
        derivedStateOf {
            if (totalHeightPx == 0f) 0f else {
                val fraction = (offsetAnimation.value / totalHeightPx).fastCoerceIn(-1f, 1f)
                rubberBandPx * fraction.sign * EaseOut.transform(abs(fraction))
            }
        }
    }
    var currentIndex by remember { mutableIntStateOf(currentPosition) }
    var lastDragHapticIndex by remember { mutableIntStateOf(currentPosition) }
    val currentPositionUpdated by rememberUpdatedState(currentPosition)
    val onChangePositionUpdated by rememberUpdatedState(onChangePosition)
    val onReselectedUpdated by rememberUpdatedState(onReselected)
    val navigationItemsUpdated by rememberUpdatedState(navigationItems)

    fun select(index: Int) {
        val items = navigationItemsUpdated
        if (items.isEmpty()) return
        val safeIndex = index.coerceIn(0, items.lastIndex)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (safeIndex == currentPositionUpdated) {
            onReselectedUpdated(safeIndex)
        } else {
            onChangePositionUpdated(safeIndex)
        }
        items[safeIndex].onClick?.invoke()
    }

    fun indexAt(positionY: Float): Int {
        if (tabHeightPx == 0f) return currentIndex
        val verticalPaddingPx = with(density) { 4.dp.toPx() }
        return ((positionY - verticalPaddingPx) / tabHeightPx)
            .toInt()
            .coerceIn(0, navigationItems.size - 1)
    }

    val dampedDragAnimation = remember(animationScope, navigationItems.size, density, compact, reducedMotion) {
        DampedDragAnimation(
            animationScope = animationScope,
            initialValue = currentPosition.toFloat(),
            valueRange = 0f..(navigationItems.size - 1).toFloat(),
            visibilityThreshold = 0.001f,
            initialScale = 1f,
            pressedScale = if (compact) 60f / 48f else 72f / 56f,
            reducedMotion = reducedMotion,
            canDrag = { position -> position.y in 0f..totalHeightPx },
            onDragStarted = { position ->
                val hit = indexAt(position.y)
                lastDragHapticIndex = hit
                updateValue(hit.toFloat())
            },
            onDragStopped = {
                val targetIndex = targetValue.roundToInt().coerceIn(0, navigationItems.lastIndex)
                if (currentIndex != targetIndex) {
                    currentIndex = targetIndex
                    select(targetIndex)
                }
                updateValue(targetIndex.toFloat())
                animationScope.launch { offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f)) }
            },
            onDragCancelled = {
                updateValue(currentIndex.toFloat())
                animationScope.launch { offsetAnimation.animateTo(0f, spring(1f, 300f, 0.5f)) }
            },
            onDrag = { _, dragAmount ->
                if (tabHeightPx > 0f && dragAmount.y != 0f) {
                    val nextValue = (targetValue + dragAmount.y / tabHeightPx)
                        .fastCoerceIn(0f, (navigationItems.size - 1).toFloat())
                    val rounded = nextValue.roundToInt().coerceIn(0, navigationItems.lastIndex)
                    if (rounded != lastDragHapticIndex) {
                        lastDragHapticIndex = rounded
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    updateValue(nextValue)
                    animationScope.launch { offsetAnimation.snapTo(offsetAnimation.value + dragAmount.y) }
                }
            },
        )
    }

    LaunchedEffect(currentPosition) {
        if (currentIndex != currentPosition) {
            currentIndex = currentPosition
            lastDragHapticIndex = currentPosition
            dampedDragAnimation.animateToValue(currentPosition.toFloat())
        }
    }

    val interactiveHighlight = remember(animationScope, dampedDragAnimation) {
        InteractiveHighlight(
            animationScope = animationScope,
            position = { size, _ ->
                Offset(
                    x = size.width / 2f,
                    y = (dampedDragAnimation.value + 0.5f) * tabHeightPx + panelOffset,
                )
            },
        )
    }
    val pillHighlight = rememberGravityRotatedHighlight(indicatorSpecular, extraDegrees = 0f)
    val combinedBackdrop = rememberCombinedBackdrop(backdrop, tabsBackdrop)

    val tabContent: @Composable (Int, Boolean) -> Unit = { index, selected ->
        val item = navigationItems[index]
        val icon: @Composable () -> Unit = {
            NavigationItemIcon(
                item = item,
                selected = selected,
                contentDescription = item.title(selected),
                modifier = Modifier.size(22.dp),
            )
        }
        if (item.badge) {
            BadgedBox(badge = {
                Badge(backgroundColor = themeColors.accent, contentColor = themeColors.background) {
                    Text(
                        text = item.badgeText.orEmpty(),
                        style = MaterialTheme.typography.caption,
                    )
                }
            }) { icon() }
        } else {
            icon()
        }
        if (!compact) {
            Text(
                text = item.title(selected),
                fontSize = 11.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    val railShellWidth = if (compact) 56.dp else 68.dp
    val innerPillWidth = railShellWidth - 8.dp
    val preferredTabHeight = if (compact) 46.dp else 56.dp
    val totalShellHeight = preferredTabHeight * navigationItems.size + 8.dp

    Box(
        modifier = Modifier
            .width(railShellWidth)
            .height(totalShellHeight),
        contentAlignment = Alignment.TopCenter,
    ) {
        // 1. 可见壳体：玻璃材质 + 垂直槽位内容 + 按压跟手
        Column(
            modifier = Modifier
                .selectableGroup()
                .onSizeChanged { size ->
                    totalHeightPx = size.height.toFloat()
                    tabHeightPx = ((totalHeightPx - with(density) { 8.dp.toPx() }) / navigationItems.size).coerceAtLeast(0f)
                }
                .graphicsLayer { translationY = panelOffset }
                .dockShell(backdrop, themeColors, isBlurEnabled, shape = pillShape) { dampedDragAnimation.pressProgress }
                .then(
                    if (isBlurEnabled) {
                        interactiveHighlight.modifier.then(interactiveHighlight.gestureModifier)
                    } else {
                        Modifier
                    },
                )
                .then(dampedDragAnimation.modifier)
                .fillMaxSize()
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            navigationItems.forEachIndexed { index, _ ->
                val selected = index == currentPosition
                Column(
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            select(index)
                        }
                        .semantics(mergeDescendants = true) {
                            this.selected = selected
                            role = Role.Tab
                            onClick {
                                select(index)
                                true
                            }
                        }
                        .focusable()
                        .fillMaxWidth()
                        .weight(1f)
                        .graphicsLayer {
                            val value = lerp(1f, 1.16f, dampedDragAnimation.pressProgress)
                            scaleX = value
                            scaleY = value
                        },
                    verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CompositionLocalProvider(LocalContentColor provides if (selected) accentColor else tabContentColor) {
                        tabContent(index, selected)
                    }
                }
            }
        }

        // 2. 隐藏槽位捕获层：与外壳同宽，确保暗色模式下水滴放大边缘始终采样玻璃内部，避免出现左右黑边
        if (isBlurEnabled) {
            Column(
                modifier = Modifier
                    .clearAndSetSemantics {}
                    .alpha(0f)
                    .layerBackdrop(tabsBackdrop)
                    .graphicsLayer { translationY = panelOffset }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { pillShape },
                        effects = {
                            vibrancy()
                            blur(4.dp.toPx(), 4.dp.toPx())
                            lens(refractionHeight = 24.dp.toPx(), refractionAmount = 24.dp.toPx())
                        },
                        onDrawSurface = { drawRect(containerColor) },
                    )
                    .then(interactiveHighlight.modifier)
                    .width(railShellWidth)
                    .height(totalShellHeight)
                    .padding(4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                navigationItems.forEachIndexed { index, _ ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides accentColor) {
                            tabContent(index, true)
                        }
                    }
                }
            }
        }

        // 3. 选中液态水滴透镜胶囊：折射 + 彩虹色散 + 内阴影 + 竖向速度拉伸挤压形变
        if (tabHeightPx > 0f) {
            val tabHeight = with(density) { tabHeightPx.toDp() }
            if (isBlurEnabled) {
                Box(
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .graphicsLayer {
                            translationY = dampedDragAnimation.value * tabHeightPx + panelOffset
                        }
                        .drawBackdrop(
                            backdrop = combinedBackdrop,
                            shape = { pillShape },
                            effects = {
                                val progress = dampedDragAnimation.pressProgress
                                lens(
                                    refractionHeight = 10.dp.toPx() * progress,
                                    refractionAmount = 14.dp.toPx() * progress,
                                    depthEffect = true,
                                    chromaticAberration = 0.5f,
                                )
                            },
                            highlight = { pillHighlight.value.copy(alpha = dampedDragAnimation.pressProgress) },
                            layerBlock = {
                                scaleX = dampedDragAnimation.scaleX
                                scaleY = dampedDragAnimation.scaleY
                                val velocity = dampedDragAnimation.velocity / 10f
                                // 竖向速度形变：垂直滑动时纵向拉长、横向微收
                                scaleY /= 1f - (velocity * 0.75f).fastCoerceIn(-0.2f, 0.2f)
                                scaleX *= 1f - (velocity * 0.25f).fastCoerceIn(-0.2f, 0.2f)
                            },
                            onDrawSurface = {
                                val progress = dampedDragAnimation.pressProgress
                                drawRect(
                                    color = if (!isDark) Color.Black.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.1f),
                                    alpha = 1f - progress,
                                )
                                drawRect(Color.Black.copy(alpha = 0.03f * progress))
                            },
                        )
                        .innerShadow(shape = pillShape) {
                            InnerShadow(
                                radius = 8.dp * dampedDragAnimation.pressProgress,
                                color = Color.Black.copy(alpha = 0.15f),
                                alpha = dampedDragAnimation.pressProgress,
                            )
                        }
                        .width(innerPillWidth)
                        .height(tabHeight),
                )
            } else {
                Box(
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .graphicsLayer {
                            translationY = dampedDragAnimation.value * tabHeightPx + panelOffset
                        }
                        .clip(pillShape)
                        .background(accentColor.copy(alpha = 0.15f), pillShape)
                        .width(innerPillWidth)
                        .height(tabHeight),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier
                            .clearAndSetSemantics {}
                            .wrapContentHeight(align = Alignment.Top, unbounded = true)
                            .requiredHeight(with(density) { (totalHeightPx - 8.dp.toPx()).toDp() })
                            .width(innerPillWidth)
                            .graphicsLayer {
                                translationY = -(dampedDragAnimation.value * tabHeightPx)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        navigationItems.forEachIndexed { index, _ ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CompositionLocalProvider(LocalContentColor provides accentColor) {
                                    tabContent(index, true)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 经典非液态普通侧边导航栏（当用户关闭「悬浮导航栏/液态玻璃」样式时在横屏/大屏启用）：
 * - 贴左缘实心底色 + 细腻右侧 hairline 分割线，不启用模糊/折射着色器；
 * - 同样保持紧凑无字（手机横屏）与带字垂直居中（平板/大折叠）的舒适握持排布与挖孔避让。
 */
@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
fun ClassicNavigationRail(
    currentPosition: Int,
    onChangePosition: (position: Int) -> Unit,
    onReselected: (position: Int) -> Unit,
    navigationItems: ImmutableList<NavigationItem>,
    compact: Boolean,
    onSearchClick: () -> Unit,
    modifier: Modifier = Modifier,
    themeColors: ExtendedColors = ExtendedTheme.colors,
) {
    val haptic = LocalHapticFeedback.current
    val railWidth = if (compact) 64.dp else 80.dp
    val itemWidth = if (compact) 48.dp else 64.dp
    val itemHeight = if (compact) 44.dp else 54.dp
    val indicatorShape = remember(compact) { RoundedCornerShape(if (compact) 16.dp else 18.dp) }
    val searchSize = if (compact) 44.dp else 48.dp

    Row(
        modifier = modifier
            .fillMaxHeight()
            .background(Color.Transparent)
            .windowInsetsPadding(
                WindowInsets.displayCutout.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .width(railWidth)
                .fillMaxHeight()
                .padding(vertical = if (compact) 8.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (!compact) {
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AccountNavIcon(spacer = false, size = Sizes.Small)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (compact) {
                    Box(
                        modifier = Modifier.size(40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AccountNavIcon(spacer = false, size = Sizes.Small)
                    }
                }

                navigationItems.fastForEachIndexed { index, navigationItem ->
                    val selected = index == currentPosition
                    val title = navigationItem.title(selected)
                    val contentColor = if (selected) themeColors.primary else themeColors.unselected
                    val indicatorColor = if (selected) {
                        themeColors.primary.copy(alpha = if (themeColors.isNightMode) 0.22f else 0.14f)
                    } else {
                        Color.Transparent
                    }
                    Box(
                        modifier = Modifier
                            .width(itemWidth)
                            .height(itemHeight)
                            .clip(indicatorShape)
                            .background(indicatorColor)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (selected) {
                                    onReselected(index)
                                } else {
                                    onChangePosition(index)
                                }
                                navigationItem.onClick?.invoke()
                            }
                            .semantics(mergeDescendants = true) {
                                this.selected = selected
                                role = Role.Tab
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        CompositionLocalProvider(LocalContentColor provides contentColor) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                            ) {
                                Box {
                                    NavigationItemIcon(
                                        item = navigationItem,
                                        selected = selected,
                                        contentDescription = title,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    if (navigationItem.badge) {
                                        Text(
                                            textAlign = TextAlign.Center,
                                            fontSize = 9.sp,
                                            color = themeColors.onPrimary,
                                            text = navigationItem.badgeText ?: "",
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .align(Alignment.TopEnd)
                                                .background(
                                                    color = themeColors.primary,
                                                    shape = CircleShape,
                                                ),
                                        )
                                    }
                                }
                                if (!compact) {
                                    Text(
                                        text = title,
                                        fontSize = 11.sp,
                                        lineHeight = 13.sp,
                                        fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(if (compact) 2.dp else 6.dp))

                Box(
                    modifier = Modifier
                        .size(searchSize)
                        .clip(CircleShape)
                        .background(themeColors.chip)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSearchClick()
                        }
                        .semantics { role = Role.Button },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.title_search),
                        tint = themeColors.text,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
fun NavigationRail(
    currentPosition: Int,
    onChangePosition: (position: Int) -> Unit,
    onReselected: (position: Int) -> Unit,
    navigationItems: ImmutableList<NavigationItem>,
    navigationContentPosition: MainNavigationContentPosition,
    onSearchClick: () -> Unit,
    useLiquidGlass: Boolean = true,
) {
    val compact = navigationContentPosition == MainNavigationContentPosition.TOP
    if (useLiquidGlass) {
        FloatingGlassNavigationRail(
            currentPosition = currentPosition,
            onChangePosition = onChangePosition,
            onReselected = onReselected,
            navigationItems = navigationItems,
            compact = compact,
            onSearchClick = onSearchClick,
        )
    } else {
        ClassicNavigationRail(
            currentPosition = currentPosition,
            onChangePosition = onChangePosition,
            onReselected = onReselected,
            navigationItems = navigationItems,
            compact = compact,
            onSearchClick = onSearchClick,
        )
    }
}

@Composable
fun BottomNavigationDivider(
    themeColors: ExtendedColors = ExtendedTheme.colors
) {
    if (!themeColors.isNightMode) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(themeColors.divider)
        )
    }
}

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
fun BottomNavigation(
    currentPosition: Int,
    onChangePosition: (position: Int) -> Unit,
    onReselected: (position: Int) -> Unit,
    navigationItems: ImmutableList<NavigationItem>,
    themeColors: ExtendedColors = ExtendedTheme.colors,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(themeColors.bottomBar)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BottomNavigation(
            backgroundColor = themeColors.bottomBar,
            elevation = 0.dp,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
        ) {
            navigationItems.fastForEachIndexed { index, navigationItem ->
                val selected = index == currentPosition
                BottomNavigationItem(
                    selected = selected,
                    onClick = {
                        if (selected) {
                            onReselected(index)
                        } else {
                            onChangePosition(index)
                        }
                        navigationItem.onClick?.invoke()
                    },
                    icon = {
                        Box {
                            NavigationItemIcon(
                                item = navigationItem,
                                selected = selected,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                            )
                            if (navigationItem.badge) {
                                Text(
                                    textAlign = TextAlign.Center,
                                    fontSize = 10.sp,
                                    color = ExtendedTheme.colors.onPrimary,
                                    text = navigationItem.badgeText ?: "",
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .align(Alignment.TopEnd)
                                        .background(
                                            color = ExtendedTheme.colors.primary,
                                            shape = CircleShape
                                        ),
                                )
                            }
                        }
                    },
                    label = { BottomNavigationLabel(navigationItem.title(selected)) },
                    selectedContentColor = ExtendedTheme.colors.primary,
                    unselectedContentColor = themeColors.unselected,
                )
            }
        }
    }
}

@Composable
private fun BottomNavigationLabel(label: String) {
    Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
}

@Immutable
data class NavigationItem @OptIn(ExperimentalAnimationGraphicsApi::class) constructor(
    val id: String,
    val icon: (@Composable () -> AnimatedImageVector)? = null,
    val title: @Composable (selected: Boolean) -> String,
    val badge: Boolean = false,
    val badgeText: String? = null,
    val onClick: (() -> Unit)? = null,
    val content: @Composable () -> Unit = {},
    val materialIcon: ImageVector? = null,
)

@OptIn(ExperimentalAnimationGraphicsApi::class)
@Composable
internal fun NavigationItemIcon(item: NavigationItem, selected: Boolean, contentDescription: String?, modifier: Modifier = Modifier) {
    val vector = item.materialIcon
    if (vector != null) {
        val reducedMotion = LocalReducedMotion.current
        val scale by animateFloatAsState(if (selected) 1.08f else 1f, animationSpec = if (reducedMotion) snap() else tween(MotionTokens.DurationFast, easing = MotionTokens.EasingStandard), label = "NavigationIconScale")
        Icon(vector, contentDescription, modifier.graphicsLayer { scaleX = scale; scaleY = scale })
    } else {
        Icon(rememberAnimatedVectorPainter(checkNotNull(item.icon).invoke(), selected), contentDescription, modifier)
    }
}
