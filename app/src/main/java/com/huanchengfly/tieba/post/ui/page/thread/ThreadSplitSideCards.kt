package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import com.github.panpf.sketch.compose.AsyncImage
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.models.PicItem
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.photoview.PhotoViewActivity
import com.huanchengfly.tieba.post.utils.ImageUtil
import kotlinx.collections.immutable.toImmutableList

private data class AlbumPreviewItem(
    val url: String,
    val postId: Long,
    val floor: Int,
)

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
    val cardColor = if (colors.card == colors.background) colors.floorCard else colors.card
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
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(cardColor)
            .border(0.5.dp, colors.divider.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .padding(14.dp),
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
                modifier = Modifier
                    .clip(RoundedCornerShape(100))
                    .clickable { openGallery(0) }
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.adaptive_thread_album_more),
                    color = colors.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(14.dp),
                )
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
    val cardColor = if (colors.card == colors.background) colors.floorCard else colors.card

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(cardColor)
            .border(0.5.dp, colors.divider.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .padding(14.dp),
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
