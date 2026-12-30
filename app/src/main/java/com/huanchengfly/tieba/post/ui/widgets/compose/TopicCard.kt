package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalFeedCardGridMode
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString

private val RankBadgeShape = RoundedCornerShape(8.dp)

/**
 * 名次徽章（热榜/话题榜统一口径）：
 * No.1 强调色实心，No.2/3 用 MaterialKolor 容器色对，4+ 柔和中性底。
 */
@Composable
fun RankBadge(
    rank: Int,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val (bg, fg) = when (rank) {
        1 -> (colors.accent takeUnlessSpecified colors.primary) to
            (colors.onAccent takeUnlessSpecified colors.onPrimary)

        2 -> (colors.primaryContainer takeUnlessSpecified colors.chip) to
            (colors.onPrimaryContainer takeUnlessSpecified colors.onChip)

        3 -> (colors.secondaryContainer takeUnlessSpecified colors.chip) to
            (colors.onSecondaryContainer takeUnlessSpecified colors.onChip)

        else -> colors.floorCard to colors.textSecondary
    }
    Text(
        text = rank.toString(),
        style = MaterialTheme.typography.caption.copy(fontFeatureSettings = "tnum"),
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        color = fg,
        textAlign = TextAlign.Center,
        modifier = modifier
            .widthIn(min = 24.dp)
            .clip(RankBadgeShape)
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/** 容器色在旧动态色板管线下可能未指定，退回中性 chip 色对。 */
private infix fun Color.takeUnlessSpecified(fallback: Color): Color =
    takeIf { it.isSpecified } ?: fallback

private val Color.isSpecified: Boolean
    get() = this != Color.Unspecified

/**
 * 话题榜卡片（单列）：名次独立成列 + 标题/简介/热度。
 * 容器复用 FeedCard 口径：圆角 20dp / hairline 描边 / 左右 8dp，紧凑模式 16dp/6dp。
 */
@Composable
fun TopicCard(
    rank: Int,
    title: String,
    intro: String,
    discussNum: Long,
    tag: Int,
    imageUrl: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val compact = LocalContext.current.appPreferences.compactFeedCard
    val inGrid = LocalFeedCardGridMode.current
    val corner = if (compact) 14.dp else 16.dp
    val outerPadding = when {
        inGrid -> 0.dp
        compact -> 10.dp
        else -> 12.dp
    }
    val rowSpacing = if (compact) 8.dp else 10.dp
    val cardBg = if (colors.card == colors.background) colors.floorCard else colors.card

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(rowSpacing),
        modifier = modifier
            .then(if (inGrid) Modifier.fillMaxWidth().heightIn(min = 104.dp) else Modifier)
            .padding(horizontal = outerPadding)
            .clip(RoundedCornerShape(corner))
            .background(cardBg)
            .border(
                width = 0.5.dp,
                color = colors.divider.copy(alpha = if (colors.isNightMode) 0.35f else 0.4f),
                shape = RoundedCornerShape(corner)
            )
            .debounceClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier.widthIn(min = 28.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            RankBadge(rank = rank)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.subtitle1,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TopicTagChip(tag = tag)
            }
            if (intro.isNotBlank()) {
                Text(
                    text = intro,
                    style = MaterialTheme.typography.body2,
                    color = ExtendedTheme.colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            TopicHeatRow(discussNum = discussNum)
        }
        // 话题头图：64dp 尾图保留视觉辨识；无图降级为容器色渐变
        TopicThumb(imageUrl = imageUrl)
    }
}

/** 话题头图缩略块。 */
@Composable
private fun TopicThumb(imageUrl: String, modifier: Modifier = Modifier) {
    val colors = ExtendedTheme.colors
    Box(
        modifier = modifier
            .size(64.dp)
            .clip(RoundedCornerShape(10.dp))
    ) {
        if (imageUrl.isNotBlank()) {
            NetworkImage(
                imageUri = imageUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                colors.primaryContainer takeUnlessSpecified colors.chip,
                                colors.secondaryContainer takeUnlessSpecified colors.chip
                            )
                        )
                    )
            )
        }
    }
}

/** 热/新 标签小 chip，语义色保留，形状与卡片同圆角口径。 */
@Composable
fun TopicTagChip(tag: Int, modifier: Modifier = Modifier) {
    val colors = ExtendedTheme.colors
    when (tag) {
        2 -> TopicTagChipImpl(
            text = stringResource(id = R.string.topic_tag_hot),
            color = colors.accent takeUnlessSpecified colors.chip,
            onColor = colors.onAccent takeUnlessSpecified colors.onChip,
            modifier = modifier
        )

        1 -> TopicTagChipImpl(
            text = stringResource(id = R.string.topic_tag_new),
            color = colors.primaryContainer takeUnlessSpecified colors.chip,
            onColor = colors.onPrimaryContainer takeUnlessSpecified colors.onChip,
            modifier = modifier
        )
    }
}

@Composable
private fun TopicTagChipImpl(
    text: String,
    color: Color,
    onColor: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        fontSize = 10.sp,
        color = onColor,
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color)
            .padding(horizontal = 5.dp, vertical = 2.dp)
    )
}

/** 热度行：火苗图标 + 短数字。 */
@Composable
fun TopicHeatRow(
    discussNum: Long,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
    ) {
        Icon(
            imageVector = Icons.Rounded.Whatshot,
            contentDescription = null,
            tint = ExtendedTheme.colors.textSecondary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = stringResource(id = R.string.hot_num, discussNum.getShortNumString()),
            style = MaterialTheme.typography.caption,
            color = ExtendedTheme.colors.textSecondary
        )
    }
}

/**
 * 话题横排卡片（热榜首页前三）：话题图打底（16:9）+ 名次徽章 + 名称 + 热度。
 * 固定宽度横向滚动展示；无图时降级为容器色渐变打底。
 */
@Composable
fun TopicHorizontalCard(
    rank: Int,
    title: String,
    imageUrl: String,
    discussNum: Long,
    tag: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val cardBg = if (colors.card == colors.background) colors.floorCard else colors.card
    Column(
        modifier = modifier
            .width(146.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(
                width = 0.5.dp,
                color = colors.divider.copy(alpha = if (colors.isNightMode) 0.35f else 0.4f),
                shape = RoundedCornerShape(14.dp)
            )
            .debounceClickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            if (imageUrl.isNotBlank()) {
                NetworkImage(
                    imageUri = imageUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                // 无图降级：容器色渐变打底，排版不变
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    colors.primaryContainer takeUnlessSpecified colors.chip,
                                    colors.secondaryContainer takeUnlessSpecified colors.chip
                                )
                            )
                        )
                )
            }
            RankBadge(
                rank = rank,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
            )
        }
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.subtitle2,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TopicTagChip(tag = tag)
            }
            TopicHeatRow(discussNum = discussNum)
        }
    }
}
