package com.huanchengfly.tieba.post.ui.page.thread

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.panpf.sketch.compose.AsyncImage
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.models.PicItem
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.photoview.PhotoViewActivity
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import kotlinx.collections.immutable.toImmutableList

private data class AlbumPreviewItem(
    val url: String,
    val postId: Long,
    val floor: Int,
)

@Composable
private fun splitSideCardModifier(modifier: Modifier = Modifier): Modifier {
    val context = LocalContext.current
    val colors = ExtendedTheme.colors
    val cardColor = if (colors.card == colors.background) colors.floorCard else colors.card
    val corner = if (context.appPreferences.compactFeedCard) 14.dp else 18.dp
    val borderColor = colors.divider.copy(alpha = if (colors.isNightMode) 0.35f else 0.42f)
    return modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp)
        .clip(RoundedCornerShape(corner))
        .background(cardColor)
        .border(0.5.dp, borderColor, RoundedCornerShape(corner))
        .padding(14.dp)
}

/**
 * 独立宽屏分栏看帖时的左侧栏「本帖图集卡」（零额外网络请求，从已加载楼层提取 3×2 缩略墙）：
 */
@Composable
internal fun ThreadSplitAlbumCard(
    document: ThreadToolDocument,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val images = remember(document) {
        val seen = LinkedHashSet<String>()
        buildList {
            document.allLoadedPosts.forEach { post ->
                post.content.images.forEach { img ->
                    val url = img.url.trim()
                    if (url.isNotEmpty() && seen.add(url)) {
                        add(AlbumPreviewItem(url = url, postId = post.postId, floor = post.floor))
                    }
                }
            }
        }
    }
    if (images.isEmpty()) return

    val colors = ExtendedTheme.colors
    val preview = images.take(6)

    fun openGallery(startIndex: Int) {
        val picItems = images.mapIndexed { idx, item ->
            PicItem(
                picId = ImageUtil.getPicId(item.url),
                picIndex = idx,
                url = item.url,
                originUrl = item.url,
                showOriginBtn = false,
                originSize = 0,
                postId = item.postId,
                floor = item.floor,
            )
        }.toImmutableList()
        val data = PhotoViewData(
            picItems = picItems,
            index = startIndex.coerceIn(0, (picItems.size - 1).coerceAtLeast(0)),
        )
        context.startActivity(
            Intent(context, PhotoViewActivity::class.java)
                .putExtra(PhotoViewActivity.EXTRA_PHOTO_VIEW_DATA, data)
        )
    }

    Column(
        modifier = splitSideCardModifier(modifier),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Collections,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.adaptive_thread_album_title, images.size),
                color = colors.text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.adaptive_thread_save_all),
                    color = colors.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(100))
                        .clickable {
                            ImageUtil.downloadAll(context, images.map { it.url })
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100))
                        .clickable { openGallery(0) }
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.adaptive_thread_album_more),
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            preview.chunked(3).forEachIndexed { rowIdx, rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    rowItems.forEachIndexed { colIdx, item ->
                        val flatIndex = rowIdx * 3 + colIdx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.chip)
                                .clickable { openGallery(flatIndex) },
                        ) {
                            AsyncImage(
                                imageUri = item.url,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (flatIndex == 5 && images.size > 6) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(colors.windowBackground.copy(alpha = 0.55f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "+${images.size - 6}",
                                        color = colors.text,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/**
 * 独立宽屏分栏看帖时的左侧栏「本帖工具卡」：
 * 融合原「…」二级菜单的全部阅读、搜索、定位、保存与管理操作，零入口遗漏。
 */
@Composable
internal fun ThreadSplitToolsCard(
    isSeeLz: Boolean,
    isImmersiveMode: Boolean,
    isDesc: Boolean,
    floorDockEnabled: Boolean,
    signedIn: Boolean,
    canDelete: Boolean,
    threadReady: Boolean,
    onAction: (ThreadAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val haptics = LocalHapticFeedback.current

    fun perform(action: ThreadAction) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onAction(action)
    }

    Column(
        modifier = splitSideCardModifier(modifier),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Tune,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.adaptive_thread_tools_title),
                color = colors.text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
        }

        // 高频阅读与定位 3×2 紧凑格
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SplitToolTile(
                    action = ThreadAction.FLOOR,
                    enabled = threadReady,
                    onClick = ::perform,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                SplitToolTile(
                    action = ThreadAction.SEARCH,
                    enabled = threadReady,
                    onClick = ::perform,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                SplitToolTile(
                    action = ThreadAction.ONLY_AUTHOR,
                    checked = isSeeLz,
                    enabled = threadReady,
                    onClick = ::perform,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SplitToolTile(
                    action = ThreadAction.DESCENDING,
                    checked = isDesc,
                    enabled = threadReady,
                    onClick = ::perform,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                SplitToolTile(
                    action = ThreadAction.IMMERSIVE,
                    checked = isImmersiveMode,
                    enabled = threadReady,
                    onClick = ::perform,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
                SplitToolTile(
                    action = ThreadAction.AUTHOR_READER,
                    enabled = threadReady,
                    onClick = ::perform,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }

        Divider(color = colors.divider.copy(alpha = 0.45f))

        // 保存、导出、楼层胶囊与链接操作 2 列紧凑行
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SplitToolChip(
                    action = ThreadAction.SAVE_OFFLINE,
                    enabled = threadReady,
                    onClick = ::perform,
                    modifier = Modifier.weight(1f),
                )
                SplitToolChip(
                    action = ThreadAction.EXPORT_MARKDOWN,
                    enabled = threadReady,
                    onClick = ::perform,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SplitToolChip(
                    action = ThreadAction.FLOOR_DOCK,
                    checked = floorDockEnabled,
                    enabled = threadReady,
                    onClick = ::perform,
                    modifier = Modifier.weight(1f),
                )
                SplitToolChip(
                    action = ThreadAction.COPY_LINK,
                    enabled = true,
                    onClick = ::perform,
                    modifier = Modifier.weight(1f),
                )
            }
            if (signedIn || canDelete) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (signedIn) {
                        SplitToolChip(
                            action = ThreadAction.REPORT,
                            enabled = threadReady,
                            onClick = ::perform,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (canDelete) {
                        SplitToolChip(
                            action = ThreadAction.DELETE,
                            enabled = threadReady,
                            destructive = true,
                            onClick = ::perform,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (signedIn != canDelete) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitToolTile(
    action: ThreadAction,
    checked: Boolean = false,
    enabled: Boolean = true,
    onClick: (ThreadAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val bgColor = if (checked) colors.primary.copy(alpha = 0.14f) else colors.background.copy(alpha = 0.65f)
    val fgColor = if (checked) colors.primary else colors.text
    Column(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(enabled = enabled) { onClick(action) }
            .padding(horizontal = 6.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon(
            imageVector = action.icon(),
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(action.title),
            color = fgColor,
            fontSize = 11.5.sp,
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SplitToolChip(
    action: ThreadAction,
    checked: Boolean = false,
    enabled: Boolean = true,
    destructive: Boolean = false,
    onClick: (ThreadAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val errorColor = MaterialTheme.colors.error
    val bgColor = when {
        destructive -> errorColor.copy(alpha = 0.10f)
        checked -> colors.primary.copy(alpha = 0.14f)
        else -> colors.background.copy(alpha = 0.65f)
    }
    val fgColor = when {
        destructive -> errorColor
        checked -> colors.primary
        else -> colors.text
    }
    Row(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .clickable(enabled = enabled) { onClick(action) }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = action.icon(),
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = stringResource(action.title),
            color = fgColor,
            fontSize = 12.sp,
            fontWeight = if (checked || destructive) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 独立宽屏分栏看帖时的左侧栏「本帖概览与高赞跳楼卡」（复用 ThreadToolDocument 本地统计）：
 */
@Composable
internal fun ThreadSplitStatsCard(
    document: ThreadToolDocument,
    onLocate: (ThreadToolLocation) -> Unit,
    onOpenFullStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stats = remember(document) { document.calculateThreadStats(hotLimit = 3) }
    val loadedFloors = stats.firstPostCount + stats.replyCount
    if (loadedFloors <= 1) return

    val colors = ExtendedTheme.colors

    Column(
        modifier = splitSideCardModifier(modifier),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenFullStats),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.BarChart,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.adaptive_thread_stats_title),
                color = colors.text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        }

        Text(
            text = stringResource(R.string.adaptive_thread_stats_summary, loadedFloors, stats.participantCount),
            color = colors.textSecondary,
            fontSize = 12.sp,
        )

        if (stats.hotFloors.isNotEmpty()) {
            Spacer(Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(R.string.adaptive_thread_stats_hot_floors),
                    color = colors.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                stats.hotFloors.forEach { hot ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.background.copy(alpha = 0.65f))
                            .clickable {
                                onLocate(
                                    ThreadToolLocation(
                                        postId = hot.postId,
                                        floor = hot.floor,
                                        isFirstPost = hot.floor == 1,
                                    )
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.adaptive_thread_stats_floor_item,
                                hot.floor,
                                hot.authorName.ifBlank { "-" },
                                hot.agreeCount,
                            ),
                            color = colors.text,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}
