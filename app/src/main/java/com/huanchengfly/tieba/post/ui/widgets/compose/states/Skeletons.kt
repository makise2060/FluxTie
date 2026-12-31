package com.huanchengfly.tieba.post.ui.widgets.compose.states

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eygraber.compose.placeholder.PlaceholderHighlight
import com.eygraber.compose.placeholder.material.placeholder
import com.eygraber.compose.placeholder.material.shimmer
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalFeedCardGridMode
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalInSplitDetailPane
import com.huanchengfly.tieba.post.ui.page.main.adaptive.adaptiveFeedColumns
import com.huanchengfly.tieba.post.ui.page.main.adaptive.adaptiveThreadSplitLayout
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberAdaptiveFeedDensity
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberAdaptiveThreadReplySingleColumn
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberAdaptiveThreadSplitMode
import com.huanchengfly.tieba.post.ui.widgets.compose.AvatarPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.Card
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCardPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeaderPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.feedCardListSpacing

@Composable
private fun Modifier.skeleton() = this.then(
    Modifier.placeholder(
        visible = true,
        color = MaterialTheme.colors.onSurface.copy(alpha = 0.08f),
        highlight = PlaceholderHighlight.shimmer(),
    )
)

@Composable
private fun PlaceholderLine(
    widthFraction: Float,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth(widthFraction)
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .skeleton()
    )
}

/**
 * 通用楼层骨架卡:头像 + 名字 + 若干正文行 + 可选图片块。
 * 逐块模拟真实楼层内容,供详情页首屏/回复区分阶段骨架使用。
 */
@Composable
fun PostSkeletonCard(
    textLines: Int = 2,
    withImage: Boolean = false,
    imageHeight: Dp = 160.dp,
    modifier: Modifier = Modifier,
) {
    val lineWeights = listOf(0.95f, 1f, 0.88f, 0.6f)
    Card(
        modifier = modifier,
        header = { UserHeaderPlaceholder(avatarSize = Sizes.Small) },
        content = {
            repeat(textLines) { i ->
                PlaceholderLine(
                    widthFraction = lineWeights[i % lineWeights.size],
                    height = 14.dp
                )
            }
            if (withImage) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(imageHeight)
                        .clip(RoundedCornerShape(12.dp))
                        .skeleton()
                )
            }
        }
    )
}

/**
 * 全站自适应信息流骨架屏：
 * 竖屏呈现单列 FeedCardPlaceholder；平板/折叠屏横屏按当前密度设置呈现 2~4 列错落瀑布流骨架，
 * 与真实信息流排版 1:1 对齐，消除加载完成时的布局跳变。
 */
@Composable
fun AdaptiveFeedSkeleton(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
) {
    val density = rememberAdaptiveFeedDensity()
    val config = LocalConfiguration.current
    val windowWidthDp = config.screenWidthDp.toFloat()
    val windowHeightDp = config.screenHeightDp.toFloat()
    val isWindowLandscape = windowWidthDp > windowHeightDp && windowHeightDp >= 480f

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val columns = if (!isWindowLandscape) {
            1
        } else {
            val effectiveHeightDp = if (maxWidth.value >= 600f) {
                minOf(windowHeightDp, maxWidth.value - 1f).coerceAtLeast(480f)
            } else {
                windowHeightDp
            }
            adaptiveFeedColumns(
                availableWidthDp = maxWidth.value,
                availableHeightDp = effectiveHeightDp,
                densityPref = density,
            )
        }
        if (columns <= 1) {
            Column(
                verticalArrangement = Arrangement.spacedBy(feedCardListSpacing()),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
            ) {
                repeat(4) { FeedCardPlaceholder() }
            }
        } else {
            CompositionLocalProvider(LocalFeedCardGridMode provides true) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(contentPadding),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    for (col in 0 until columns) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            // 错落高度组合，精准还原真实瀑布流图文节奏
                            val firstHasImage = col % 2 == 0
                            PostSkeletonCard(
                                textLines = if (firstHasImage) 2 else 3,
                                withImage = firstHasImage,
                                imageHeight = if (col == 0) 148.dp else 120.dp,
                            )
                            PostSkeletonCard(
                                textLines = if (firstHasImage) 3 else 2,
                                withImage = !firstHasImage,
                                imageHeight = 132.dp,
                            )
                            PostSkeletonCard(textLines = 2, withImage = false)
                        }
                    }
                }
            }
        }
    }
}

/**
 * 帖子详情页加载骨架：
 * 横屏分栏下 1:1 还原左栏（主楼 + 辅助卡）+ 右栏（1 或 2 列错落回复卡）；竖屏保持单列主楼 + 楼层。
 */
@Composable
fun ThreadPageSkeleton(
    modifier: Modifier = Modifier,
    topPadding: Dp = 8.dp,
) {
    val threadSplitMode = rememberAdaptiveThreadSplitMode()
    val replySingleColumn = rememberAdaptiveThreadReplySingleColumn()
    val inSplitDetailPane = LocalInSplitDetailPane.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val plan = adaptiveThreadSplitLayout(
            availableWidthDp = maxWidth.value,
            availableHeightDp = maxHeight.value,
            fold = null,
            mode = threadSplitMode,
            replySingleColumn = replySingleColumn,
            inSplitDetailPane = inSplitDetailPane,
        )
        if (plan.split) {
            CompositionLocalProvider(LocalFeedCardGridMode provides true) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topPadding),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    // 左侧主楼 + 辅助卡骨架
                    Column(
                        modifier = Modifier
                            .width(plan.leftWidthDp.dp)
                            .fillMaxHeight()
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        PostSkeletonCard(textLines = 4, withImage = true, imageHeight = 156.dp)
                        Card(
                            content = {
                                PlaceholderLine(widthFraction = 0.42f, height = 14.dp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    repeat(3) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .skeleton()
                                        )
                                    }
                                }
                            }
                        )
                    }
                    // 右侧回复区骨架（1 或 2 列）
                    if (plan.replyColumns >= 2) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(start = 4.dp, end = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                PostSkeletonCard(textLines = 3, withImage = false)
                                PostSkeletonCard(textLines = 2, withImage = true, imageHeight = 132.dp)
                                PostSkeletonCard(textLines = 2, withImage = false)
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                PostSkeletonCard(textLines = 2, withImage = true, imageHeight = 120.dp)
                                PostSkeletonCard(textLines = 3, withImage = false)
                                PostSkeletonCard(textLines = 2, withImage = false)
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(start = 4.dp, end = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            PostSkeletonCard(textLines = 3, withImage = false)
                            PostSkeletonCard(textLines = 2, withImage = true, imageHeight = 140.dp)
                            PostSkeletonCard(textLines = 2, withImage = false)
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = topPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Card(
                    header = { UserHeaderPlaceholder(avatarSize = Sizes.Small) },
                    content = {
                        PlaceholderLine(widthFraction = 0.55f, height = 16.dp)
                        PlaceholderLine(widthFraction = 1f, height = 14.dp)
                        PlaceholderLine(widthFraction = 0.92f, height = 14.dp)
                        PlaceholderLine(widthFraction = 0.68f, height = 14.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .skeleton()
                        )
                    }
                )
                repeat(2) {
                    PostSkeletonCard()
                }
            }
        }
    }
}

/**
 * 话题详情页骨架屏：
 * 横屏 1:1 对齐「左话题头图/简介/关联吧卡 + 右 2 列瀑布流」；竖屏保持顶部头图 + 单列卡片。
 */
@Composable
fun TopicDetailSkeleton(modifier: Modifier = Modifier) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useSplitLayout = maxWidth >= 840.dp && maxHeight >= 480.dp && maxWidth > maxHeight
        if (useSplitLayout) {
            val leftPaneWidth = (maxWidth.value * 0.34f).coerceIn(320f, 420f).dp
            val topPad = statusBarTop + 60.dp
            CompositionLocalProvider(LocalFeedCardGridMode provides true) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topPad),
                ) {
                    Column(
                        modifier = Modifier
                            .width(leftPaneWidth)
                            .fillMaxHeight()
                            .padding(start = 14.dp, end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Card(
                            content = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .skeleton()
                                )
                                PlaceholderLine(widthFraction = 0.72f, height = 18.dp)
                                PlaceholderLine(widthFraction = 1f, height = 13.dp)
                                PlaceholderLine(widthFraction = 0.85f, height = 13.dp)
                            }
                        )
                        Card(
                            content = {
                                PlaceholderLine(widthFraction = 0.32f, height = 14.dp)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Box(Modifier.width(86.dp).height(28.dp).clip(RoundedCornerShape(14.dp)).skeleton())
                                    Box(Modifier.width(74.dp).height(28.dp).clip(RoundedCornerShape(14.dp)).skeleton())
                                }
                            }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(start = 6.dp, end = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PostSkeletonCard(textLines = 3, withImage = true, imageHeight = 140.dp)
                            PostSkeletonCard(textLines = 2, withImage = false)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PostSkeletonCard(textLines = 2, withImage = false)
                            PostSkeletonCard(textLines = 3, withImage = true, imageHeight = 130.dp)
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp + statusBarTop)
                        .background(ExtendedTheme.colors.chip)
                        .skeleton()
                )
                repeat(3) { FeedCardPlaceholder() }
            }
        }
    }
}

/** 楼中楼(更多回复)加载骨架：横屏分栏对齐左父楼层 + 右 2 列卡片，竖屏保持单列扁平回复行 */
@Composable
fun SubPostsSkeleton(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useSplitLayout = maxWidth >= 840.dp && maxHeight >= 480.dp && maxWidth > maxHeight
        if (useSplitLayout) {
            val leftPaneWidth = (maxWidth.value * 0.36f).coerceIn(330f, 440f).dp
            CompositionLocalProvider(LocalFeedCardGridMode provides true) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 8.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .width(leftPaneWidth)
                            .fillMaxHeight()
                            .padding(start = 12.dp, end = 8.dp),
                    ) {
                        PostSkeletonCard(textLines = 4, withImage = true, imageHeight = 150.dp)
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(start = 8.dp, end = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PostSkeletonCard(textLines = 2)
                            PostSkeletonCard(textLines = 3)
                            PostSkeletonCard(textLines = 2)
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PostSkeletonCard(textLines = 3)
                            PostSkeletonCard(textLines = 2)
                            PostSkeletonCard(textLines = 2)
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Card(
                    header = { UserHeaderPlaceholder(avatarSize = Sizes.Small) },
                    content = {
                        PlaceholderLine(widthFraction = 1f, height = 14.dp)
                        PlaceholderLine(widthFraction = 0.72f, height = 14.dp)
                    }
                )
                repeat(5) { index ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        AvatarPlaceholder(size = Sizes.Small)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PlaceholderLine(widthFraction = 0.35f, height = 13.dp)
                            PlaceholderLine(
                                widthFraction = if (index % 2 == 0) 0.95f else 0.62f,
                                height = 13.dp
                            )
                        }
                    }
                    if (index < 4) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                                .height(0.5.dp)
                                .skeleton()
                        )
                    }
                }
            }
        }
    }
}
