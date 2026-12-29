package com.huanchengfly.tieba.post.ui.page.main.explore

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.SearchPageDestination
import com.huanchengfly.tieba.post.ui.page.main.LocalShowMainPageSearch
import com.huanchengfly.tieba.post.ui.page.main.explore.concern.ConcernPage
import com.huanchengfly.tieba.post.ui.page.main.explore.hot.HotPage
import com.huanchengfly.tieba.post.ui.page.main.explore.personalized.PersonalizedPage
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.selectPage
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.compose.calcStatusBarColor
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class ExplorePageItem(
    val id: String,
    val icon: ImageVector,
    val titleRes: Int,
    val content: @Composable () -> Unit,
)

private val ExploreTabBarHeight = 46.dp
private val ExploreTabItemWidth = 92.dp
private val ExploreIndicatorWidth = 26.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExploreTabBar(
    pagerState: PagerState,
    pages: ImmutableList<ExplorePageItem>,
    showSearch: Boolean,
    onSearchClick: () -> Unit,
    onDoubleClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (pages.isEmpty()) return
    val colors = ExtendedTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()

    val lastIndex = (pages.size - 1).coerceAtLeast(0)
    val tabWidthPx = with(density) { ExploreTabItemWidth.toPx() }.coerceAtLeast(1f)
    val indicatorWidthPx = with(density) { ExploreIndicatorWidth.toPx() }
    val totalTabsWidth = ExploreTabItemWidth * pages.size

    var isDragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(pagerState.currentPage.toFloat()) }
    var lastHapticIndex by remember { mutableIntStateOf(pagerState.currentPage) }
    val latestPagerState by rememberUpdatedState(pagerState)

    val indicatorPos = if (isDragging) {
        dragPos
    } else {
        (pagerState.currentPage + pagerState.currentPageOffsetFraction)
            .coerceIn(0f, lastIndex.toFloat())
    }
    val visualActiveIndex = indicatorPos.roundToInt().coerceIn(0, lastIndex)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(ExploreTabBarHeight)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onDoubleClick = onDoubleClick,
                onClick = {},
            ),
    ) {
        // Centered sleek tab strip with live sliding indicator + direct horizontal drag support
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(totalTabsWidth)
                .fillMaxHeight()
                .selectableGroup()
                .pointerInput(pages.size, tabWidthPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val current = (latestPagerState.currentPage + latestPagerState.currentPageOffsetFraction)
                                .coerceIn(0f, lastIndex.toFloat())
                            val hit = (offset.x / tabWidthPx).toInt().coerceIn(0, lastIndex)
                            dragPos = if (abs(hit - current) <= 0.6f) current else hit.toFloat()
                            lastHapticIndex = dragPos.roundToInt().coerceIn(0, lastIndex)
                            isDragging = true
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragPos = (dragPos + dragAmount / tabWidthPx).coerceIn(0f, lastIndex.toFloat())
                            val rounded = dragPos.roundToInt().coerceIn(0, lastIndex)
                            if (rounded != lastHapticIndex) {
                                lastHapticIndex = rounded
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = {
                            val target = dragPos.roundToInt().coerceIn(0, lastIndex)
                            isDragging = false
                            coroutineScope.launch {
                                if (latestPagerState.currentPage != target) {
                                    latestPagerState.selectPage(target, reducedMotion)
                                }
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                        },
                    )
                },
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                pages.fastForEachIndexed { index, item ->
                    val selected = visualActiveIndex == index
                    val textColor by animateColorAsState(
                        targetValue = if (selected) colors.text else colors.textSecondary,
                        animationSpec = if (reducedMotion) snap() else tween(MotionTokens.DurationFast, easing = MotionTokens.EasingStandard),
                        label = "ExploreTabText",
                    )
                    Box(
                        modifier = Modifier
                            .width(ExploreTabItemWidth)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(100))
                            .selectable(
                                selected = pagerState.currentPage == index,
                                role = Role.Tab,
                                onClick = {
                                    coroutineScope.launch {
                                        if (pagerState.currentPage == index) {
                                            emitGlobalEvent(GlobalEvent.Refresh(item.id))
                                        } else {
                                            pagerState.selectPage(index, reducedMotion)
                                        }
                                    }
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(bottom = 3.dp),
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = if (selected) colors.primary else colors.textSecondary.copy(alpha = 0.78f),
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = stringResource(id = item.titleRes),
                                color = textColor,
                                fontSize = if (selected) 15.sp else 14.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Live pill indicator synchronized 1:1 with Pager swipe and drag gesture
            val indicatorOffsetX = (indicatorPos * tabWidthPx + (tabWidthPx - indicatorWidthPx) / 2f).roundToInt()
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset { IntOffset(indicatorOffsetX, 0) }
                    .padding(bottom = 5.dp)
                    .width(ExploreIndicatorWidth)
                    .height(3.dp)
                    .clip(RoundedCornerShape(100))
                    .background(colors.primary),
            )
        }

        // Fixed bottom bar mode retains a compact search action on the trailing edge
        if (showSearch) {
            IconButton(
                onClick = onSearchClick,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .size(40.dp)
                    .clip(CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(id = R.string.title_search),
                    modifier = Modifier.size(20.dp),
                    tint = colors.text.copy(alpha = 0.82f),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExplorePage() {
    val account = LocalAccount.current
    val navigator = LocalNavigator.current
    val colors = ExtendedTheme.colors
    val density = LocalDensity.current
    val loggedIn = remember(account) { account != null }

    val pages = remember(loggedIn) {
        listOfNotNull(
            if (loggedIn) ExplorePageItem(
                id = "concern",
                icon = Icons.Rounded.Favorite,
                titleRes = R.string.title_concern,
                content = { ConcernPage() },
            ) else null,
            ExplorePageItem(
                id = "personalized",
                icon = Icons.Rounded.AutoAwesome,
                titleRes = R.string.title_personalized,
                content = { PersonalizedPage() },
            ),
            ExplorePageItem(
                id = "hot",
                icon = Icons.Rounded.LocalFireDepartment,
                titleRes = R.string.title_hot,
                content = { HotPage() },
            ),
        ).toImmutableList()
    }
    val pagerState = rememberPagerState(initialPage = if (loggedIn) 1 else 0) { pages.size }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(loggedIn) {
        val target = pages.indexOfFirst { it.id == "personalized" }.coerceAtLeast(0)
        if (pagerState.currentPage >= pages.size) {
            pagerState.scrollToPage(target)
        }
    }

    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "explore" }
    ) {
        pages.getOrNull(pagerState.currentPage)?.let { coroutineScope.emitGlobalEvent(GlobalEvent.Refresh(it.id)) }
    }

    // Collapsible tab bar on feed scroll: scrolls away on upward feed drag, smoothly reveals on downward drag
    val tabBarHeightPx = with(density) { ExploreTabBarHeight.toPx() }
    var headerOffsetPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(pagerState.currentPage) {
        if (headerOffsetPx < 0f) {
            animate(
                initialValue = headerOffsetPx,
                targetValue = 0f,
                animationSpec = tween(MotionTokens.DurationFast, easing = MotionTokens.EasingEnter),
            ) { value, _ ->
                headerOffsetPx = value
            }
        }
    }

    val headerNestedScrollConnection = remember(tabBarHeightPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy < 0f && headerOffsetPx > -tabBarHeightPx) {
                    val prev = headerOffsetPx
                    val next = (prev + dy).coerceIn(-tabBarHeightPx, 0f)
                    headerOffsetPx = next
                    val consumedY = next - prev
                    if (consumedY != 0f) return Offset(0f, consumedY)
                } else if (dy > 0f && headerOffsetPx < 0f) {
                    val prev = headerOffsetPx
                    val next = (prev + dy).coerceIn(-tabBarHeightPx, 0f)
                    headerOffsetPx = next
                    val consumedY = next - prev
                    if (consumedY != 0f) return Offset(0f, consumedY)
                }
                return Offset.Zero
            }
        }
    }

    val visibleHeaderHeightPx = (tabBarHeightPx + headerOffsetPx).coerceIn(0f, tabBarHeightPx)
    val visibleFraction = if (tabBarHeightPx > 0f) (visibleHeaderHeightPx / tabBarHeightPx).coerceIn(0f, 1f) else 1f

    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(
            modifier = Modifier
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .fillMaxWidth()
                .background(colors.background.calcStatusBarColor())
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(with(density) { visibleHeaderHeightPx.toDp() })
                .clipToBounds(),
        ) {
            ExploreTabBar(
                pagerState = pagerState,
                pages = pages,
                showSearch = LocalShowMainPageSearch.current,
                onSearchClick = { navigator.navigate(SearchPageDestination) },
                onDoubleClick = { coroutineScope.emitGlobalEvent(GlobalEvent.ScrollToTop) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .graphicsLayer { alpha = visibleFraction },
            )
        }
        LazyLoadHorizontalPager(
            state = pagerState,
            key = { pages[it].id },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .nestedScroll(headerNestedScrollConnection),
            verticalAlignment = Alignment.Top,
            userScrollEnabled = true,
        ) {
            pages[it].content()
        }
    }
}
