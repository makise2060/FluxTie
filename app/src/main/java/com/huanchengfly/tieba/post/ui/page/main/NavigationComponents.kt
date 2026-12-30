package com.huanchengfly.tieba.post.ui.page.main

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedColors
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.utils.MainNavigationContentPosition
import com.huanchengfly.tieba.post.ui.widgets.compose.AccountNavIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.dockShell
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import kotlinx.collections.immutable.ImmutableList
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
 * 悬浮液态玻璃侧边导航栏（与手机端 FloatingDock 共用同一液态玻璃管线与降级策略）：
 * - 手机横屏（compact=true，高 <480dp）：无文字紧凑胶囊（宽 ~72dp），防挤占矮屏高度；
 * - 平板 / 大折叠（compact=false，高 >=480dp）：图标+文字垂直居中胶囊（宽 ~92dp），双手横握时左手拇指自然落区即可覆盖全 Tab + 搜索钮；
 * - 自动避让系统状态栏、导航栏与左侧挖孔安全区（displayCutout）。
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
    themeColors: ExtendedColors = ExtendedTheme.colors,
) {
    val isBlurEnabled = isRuntimeShaderSupported()
    val haptic = LocalHapticFeedback.current
    val railBackdropColor = themeColors.windowBackground
    val railBackdrop = rememberLayerBackdrop {
        drawRect(railBackdropColor)
        drawContent()
    }
    val capsuleShape = remember(compact) { RoundedCornerShape(if (compact) 28.dp else 32.dp) }
    val indicatorShape = remember(compact) { RoundedCornerShape(if (compact) 20.dp else 24.dp) }
    val borderColor = if (themeColors.isNightMode) {
        Color.White.copy(alpha = 0.10f)
    } else {
        themeColors.divider.copy(alpha = 0.6f)
    }
    val itemWidth = if (compact) 48.dp else 64.dp
    val itemHeight = if (compact) 44.dp else 54.dp
    val searchSize = if (compact) 48.dp else 56.dp

    Box(
        modifier = modifier
            .fillMaxHeight()
            .windowInsetsPadding(
                WindowInsets.displayCutout.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical)
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        // 独立的背景采样源，供侧栏玻璃壳安全折射采样（不与滚动内容/SurfaceView 冲突）
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(if (isBlurEnabled) Modifier.layerBackdrop(railBackdrop) else Modifier)
        )

        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(
                    start = if (compact) 8.dp else 12.dp,
                    end = if (compact) 6.dp else 8.dp,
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
                            backdrop = railBackdrop,
                            themeColors = themeColors,
                            isBlurEnabled = isBlurEnabled,
                            shape = CircleShape,
                        )
                        .then(
                            if (!isBlurEnabled) Modifier.border(0.5.dp, borderColor, CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    AccountNavIcon(spacer = false, size = Sizes.Small)
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 12.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (compact) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .dockShell(
                                backdrop = railBackdrop,
                                themeColors = themeColors,
                                isBlurEnabled = isBlurEnabled,
                                shape = CircleShape,
                            )
                            .then(
                                if (!isBlurEnabled) Modifier.border(0.5.dp, borderColor, CircleShape)
                                else Modifier
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        AccountNavIcon(spacer = false, size = Sizes.Small)
                    }
                }

                Column(
                    modifier = Modifier
                        .selectableGroup()
                        .dockShell(
                            backdrop = railBackdrop,
                            themeColors = themeColors,
                            isBlurEnabled = isBlurEnabled,
                            shape = capsuleShape,
                        )
                        .then(
                            if (!isBlurEnabled) Modifier.border(0.5.dp, borderColor, capsuleShape)
                            else Modifier
                        )
                        .padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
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
                }

                // 独立圆形液态玻璃搜索按钮，紧贴主导航胶囊下方处于左手拇指自然落区
                Box(
                    modifier = Modifier
                        .size(searchSize)
                        .dockShell(
                            backdrop = railBackdrop,
                            themeColors = themeColors,
                            isBlurEnabled = isBlurEnabled,
                            shape = CircleShape,
                        )
                        .then(
                            if (!isBlurEnabled) Modifier.border(0.5.dp, borderColor, CircleShape)
                            else Modifier
                        )
                        .clip(CircleShape)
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
                        tint = MaterialTheme.colors.onSurface,
                        modifier = Modifier.size(22.dp),
                    )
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
