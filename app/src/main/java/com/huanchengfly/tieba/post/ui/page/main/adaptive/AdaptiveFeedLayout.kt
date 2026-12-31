package com.huanchengfly.tieba.post.ui.page.main.adaptive

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens

/**
 * 标识当前列表是否处于双栏主从视图的「左栏已收拢（右侧有详情）」状态：
 * - 为 true 时列表恒走单列，避免在 380dp 窄左窗内硬塞多列；
 * - 为 false（含双栏未选帖时自动铺满、或关闭双栏时）则允许平板/折叠屏横屏启用多列瀑布流。
 */
internal val LocalAdaptiveSplitListActive = staticCompositionLocalOf { false }

/**
 * 标识卡片是否正渲染在多列瀑布流网格中，供 FeedCard 移除外层冗余水平边距、由网格统一控制间距。
 */
val LocalFeedCardGridMode = staticCompositionLocalOf { false }

/**
 * 优雅的信息流单列 ↔ 多列瀑布流自适应容器：
 * - 平板/折叠屏横屏（宽 > 高 && 宽 >= 720dp && 高 >= 480dp）且未收拢为双栏左窗时，按 2~3 列瀑布流铺满展示；
 * - 屏幕旋转为竖屏、收窄为手机/分屏、或点击帖子展开右侧详情收拢左窗时，从容平滑过渡回单列默认模式；
 * - 自动同步 LazyListState 与 LazyStaggeredGridState 的首可见索引，切换过程不跳回顶部。
 */
@Composable
internal fun AdaptiveFeedLayout(
    lazyListState: LazyListState,
    modifier: Modifier = Modifier,
    staggeredGridState: LazyStaggeredGridState = rememberLazyStaggeredGridState(),
    onColumnsChanged: ((Int) -> Unit)? = null,
    singleColumnContent: @Composable (LazyListState) -> Unit,
    staggeredGridContent: @Composable (columns: Int, gridState: LazyStaggeredGridState) -> Unit,
) {
    val densityPref = rememberAdaptiveFeedDensity()
    val inSplitList = LocalAdaptiveSplitListActive.current
    val reducedMotion = LocalReducedMotion.current
    val config = LocalConfiguration.current
    val windowWidthDp = config.screenWidthDp.toFloat()
    val windowHeightDp = config.screenHeightDp.toFloat()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        // 用根窗口宽高判定「是否横屏 / 是否手机矮窗」，避免吧头、搜索栏等顶部折叠区压低局部 maxHeight 误触发单列回落；
        // 用当前容器 maxWidth 决定实际可容纳的瀑布流列数。
        val isWindowLandscapeAndTall = windowWidthDp > windowHeightDp && windowHeightDp >= 480f
        val columns = if (!isWindowLandscapeAndTall) {
            1
        } else {
            // 根窗口已确认横屏且高度 >= 480dp；在分栏右栏（如个人主页右栏 640~720dp）中，
            // 避免拿局部容器宽度与全屏高度比较而误判为竖屏单列。
            val effectiveHeightDp = if (maxWidth.value >= 600f) {
                minOf(windowHeightDp, maxWidth.value - 1f).coerceAtLeast(480f)
            } else {
                windowHeightDp.coerceAtLeast(maxHeight.value)
            }
            adaptiveFeedColumns(
                availableWidthDp = maxWidth.value,
                availableHeightDp = effectiveHeightDp,
                densityPref = densityPref,
                inSplitPane = inSplitList,
            )
        }
        var lastColumns by remember { mutableIntStateOf(columns) }

        LaunchedEffect(columns) {
            onColumnsChanged?.invoke(columns)
            if (lastColumns != columns) {
                if (lastColumns == 1 && columns > 1) {
                    val anchor = lazyListState.firstVisibleItemIndex.coerceAtLeast(0)
                    if (anchor > 0) {
                        staggeredGridState.scrollToItem(anchor)
                    }
                } else if (lastColumns > 1 && columns == 1) {
                    val anchor = staggeredGridState.firstVisibleItemIndex.coerceAtLeast(0)
                    if (anchor > 0) {
                        lazyListState.scrollToItem(anchor)
                    }
                }
                lastColumns = columns
            }
        }

        AnimatedContent(
            targetState = columns,
            transitionSpec = {
                if (reducedMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (fadeIn(
                        animationSpec = tween(
                            durationMillis = MotionTokens.DurationNormal,
                            easing = MotionTokens.EasingEnter,
                        )
                    ) + scaleIn(
                        initialScale = 0.985f,
                        animationSpec = tween(
                            durationMillis = MotionTokens.DurationNormal,
                            easing = MotionTokens.EasingStandard,
                        ),
                    )) togetherWith (fadeOut(
                        animationSpec = tween(
                            durationMillis = MotionTokens.DurationExit,
                            easing = MotionTokens.EasingExit,
                        )
                    ) + scaleOut(
                        targetScale = 0.99f,
                        animationSpec = tween(
                            durationMillis = MotionTokens.DurationExit,
                            easing = MotionTokens.EasingExit,
                        ),
                    ))
                }
            },
            label = "adaptiveFeedColumns",
            modifier = Modifier.fillMaxSize(),
        ) { activeColumns ->
            if (activeColumns <= 1) {
                CompositionLocalProvider(LocalFeedCardGridMode provides false) {
                    singleColumnContent(lazyListState)
                }
            } else {
                CompositionLocalProvider(LocalFeedCardGridMode provides true) {
                    staggeredGridContent(activeColumns, staggeredGridState)
                }
            }
        }
    }
}
