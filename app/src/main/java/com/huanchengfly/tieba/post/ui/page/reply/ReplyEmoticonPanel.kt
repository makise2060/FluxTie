package com.huanchengfly.tieba.post.ui.page.reply

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.ScrollableTabRow
import androidx.compose.material.Surface
import androidx.compose.material.Tab
import androidx.compose.material.TabRowDefaults
import androidx.compose.material.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.github.panpf.sketch.compose.AsyncImage
import com.google.accompanist.drawablepainter.rememberDrawablePainter
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.MemeShopPackage
import com.huanchengfly.tieba.post.api.models.MemeShopPic
import com.huanchengfly.tieba.post.models.database.MemeEmoticon
import com.huanchengfly.tieba.post.repository.MemeRepository
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.settings.meme.LocalStickerGrid
import com.huanchengfly.tieba.post.ui.page.settings.sync.WebDavProfiles
import com.huanchengfly.tieba.post.ui.page.settings.sync.WebDavStatus
import com.huanchengfly.tieba.post.ui.page.settings.sync.WebDavSyncCoordinator
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.Emoticon
import com.huanchengfly.tieba.post.utils.EmoticonManager
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

private data class UrlPreviewState(
    val url: String,
    val pressPosition: IntOffset,
)

private data class ClassicPreviewState(
    val emoticon: Emoticon,
    val pressPosition: IntOffset,
)

/**
 * 升级版 5 Tab 表情面板（吸收 TiebaPura + 融合 FluxTie 视觉与 WebDAV 同步）：
 * - Tab 0 最近：最近黄豆 + 最近云/商店表情
 * - Tab 1 表情：收藏黄豆置顶 + 全部经典黄豆（支持长按放大预览并收藏/取消收藏）
 * - Tab 2 收藏表情：云端个人收藏 + 自定义 DIY 表情
 * - Tab 3 表情包：贴吧官方商店表情包（已添加置顶 + 5 分钟缓存自动同步）
 * - Tab 4 本地：本地贴纸网格 + WebDAV 自动同步状态条与一键同步
 * - 右侧设置齿轮：一键直达「表情包与同步设置」
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EnhancedEmoticonPanel(
    modifier: Modifier = Modifier,
    onEmoticonClick: (Emoticon) -> Unit,
    onSharpTextClick: (sharpText: String, previewUrl: String) -> Unit,
    onLocalStickerClick: (Uri) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val colors = ExtendedTheme.colors
    val coroutineScope = rememberCoroutineScope()
    val uid = AccountUtil.LocalAccount.current?.uid

    LaunchedEffect(Unit) {
        ReplyEmoticonStore.ensureInit(context)
    }

    val recentClassic by ReplyEmoticonStore.recentClassic.collectAsState()
    val favoriteClassic by ReplyEmoticonStore.favoriteClassic.collectAsState()
    val recentMemes by ReplyEmoticonStore.recentMemes.collectAsState()

    val memes by produceState(initialValue = emptyList<MemeEmoticon>(), uid) {
        if (uid != null) {
            MemeRepository.memeFlow(uid).collect { value = it }
        }
    }
    val collectedPkgIds by MemeRepository.collectedPackageIds.collectAsState()
    var shopPackages by remember { mutableStateOf<List<MemeShopPackage>>(emptyList()) }
    var shopLoading by remember { mutableStateOf(false) }

    // 打开面板时静默并行预取：云端个人表情、商店表情包与 WebDAV 本地表情完全解耦互不阻塞
    LaunchedEffect(uid) {
        if (uid == null) return@LaunchedEffect
        launch {
            MemeRepository.syncCached(uid)
        }
        launch {
            shopLoading = shopPackages.isEmpty()
            MemeRepository.loadShopCached().onSuccess { shopPackages = it }
            shopLoading = false
        }
        launch {
            runCatching {
                val profile = WebDavProfiles.read(context, uid)
                if (profile != null && profile.automatic && profile.syncStickers) {
                    val last = WebDavSyncCoordinator.lastSyncTimes.value[uid] ?: 0L
                    if (System.currentTimeMillis() - last >= 5 * 60 * 1000L) {
                        WebDavSyncCoordinator.sync(context.applicationContext, uid)
                    }
                }
            }
        }
    }

    val collectList = remember(memes) { memes.filter { it.type == MemeEmoticon.TYPE_COLLECT } }
    val diyList = remember(memes) { memes.filter { it.type == MemeEmoticon.TYPE_DIY } }

    val tabTitles = remember(uid) {
        if (uid == null) {
            listOf(R.string.reply_tab_recent, R.string.reply_tab_emoji)
        } else {
            listOf(
                R.string.reply_tab_recent,
                R.string.reply_tab_emoji,
                R.string.reply_tab_favorite_meme,
                R.string.reply_tab_meme_pack,
                R.string.reply_tab_local,
            )
        }
    }
    // 有最近记录默认停在「最近」，否则默认停在「表情」
    val initialPage = remember(recentClassic.isNotEmpty() || recentMemes.isNotEmpty()) {
        if (recentClassic.isNotEmpty() || recentMemes.isNotEmpty()) 0 else 1
    }
    val pagerState = rememberPagerState(initialPage = initialPage) { tabTitles.size }

    Column(modifier = modifier.fillMaxHeight()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScrollableTabRow(
                selectedTabIndex = pagerState.currentPage.coerceIn(0, tabTitles.lastIndex),
                modifier = Modifier.weight(1f),
                edgePadding = 4.dp,
                indicator = { tabPositions ->
                    val current = pagerState.currentPage.coerceIn(0, tabPositions.lastIndex)
                    TabRowDefaults.Indicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[current]),
                        height = 2.5.dp,
                        color = colors.primary,
                    )
                },
                divider = {},
                backgroundColor = Color.Transparent,
                contentColor = colors.primary,
            ) {
                tabTitles.forEachIndexed { index, titleRes ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                        selectedContentColor = colors.primary,
                        unselectedContentColor = colors.textSecondary,
                    ) {
                        Box(
                            modifier = Modifier
                                .height(40.dp)
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(id = titleRes),
                                fontSize = 13.sp,
                                fontWeight = if (pagerState.currentPage == index) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onOpenSettings),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.reply_emoticon_settings_desc),
                    tint = colors.textSecondary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Divider(color = colors.divider.copy(alpha = 0.45f))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
            key = { it },
        ) { page ->
            when (page) {
                0 -> RecentEmoticonTab(
                    recentClassic = recentClassic,
                    recentMemes = recentMemes,
                    onEmoticonClick = { emo ->
                        ReplyEmoticonStore.recordClassic(context, emo.name)
                        onEmoticonClick(emo)
                    },
                    onMemeClick = { entry ->
                        ReplyEmoticonStore.recordMeme(context, entry)
                        onSharpTextClick(entry.sharpText, entry.previewUrl)
                    },
                )

                1 -> ClassicEmoticonTab(
                    favoriteNames = favoriteClassic,
                    onEmoticonClick = { emo ->
                        ReplyEmoticonStore.recordClassic(context, emo.name)
                        onEmoticonClick(emo)
                    },
                    onToggleFavorite = { name ->
                        ReplyEmoticonStore.toggleFavoriteClassic(context, name)
                    },
                )

                2 -> FavoriteMemeTab(
                    collectList = collectList,
                    diyList = diyList,
                    onMemeClick = { meme ->
                        val sharp = MemeRepository.buildSharpText(meme)
                        val url = meme.thumbnail?.takeIf { it.isNotEmpty() } ?: meme.picUrl
                        ReplyEmoticonStore.recordMeme(
                            context,
                            RecentMemeEntry(sharp, url, meme.pkgId, meme.picId, meme.width, meme.height),
                        )
                        onSharpTextClick(sharp, url)
                    },
                )

                3 -> ShopMemePackTab(
                    packages = shopPackages,
                    collectedPackageIds = collectedPkgIds,
                    loading = shopLoading,
                    onRefresh = {
                        coroutineScope.launch {
                            shopLoading = true
                            if (uid != null) MemeRepository.syncCached(uid, force = true)
                            MemeRepository.loadShopCached(force = true).onSuccess { shopPackages = it }
                            shopLoading = false
                        }
                    },
                    onPickPic = { pkgId, pic ->
                        val sharp = MemeRepository.buildShopSharpText(pkgId, pic)
                        val url = pic.thumbnail?.takeIf { it.isNotBlank() } ?: pic.url
                        ReplyEmoticonStore.recordMeme(
                            context,
                            RecentMemeEntry(sharp, url, pkgId, pic.id, pic.width, pic.height),
                        )
                        onSharpTextClick(sharp, url)
                    },
                )

                else -> {
                    if (uid != null) {
                        LocalStickerTab(
                            uid = uid,
                            onLocalStickerClick = onLocalStickerClick,
                            onOpenSettings = onOpenSettings,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentEmoticonTab(
    recentClassic: List<String>,
    recentMemes: List<RecentMemeEntry>,
    onEmoticonClick: (Emoticon) -> Unit,
    onMemeClick: (RecentMemeEntry) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val colors = ExtendedTheme.colors
    val mappingRevision = EmoticonManager.mappingRevision
    val allByName = remember(mappingRevision) {
        EmoticonManager.getAllEmoticon().associateBy { it.name }
    }
    val classicItems = remember(recentClassic, allByName) {
        recentClassic.mapNotNull { allByName[it] }
    }

    if (classicItems.isEmpty() && recentMemes.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.reply_recent_empty),
                style = MaterialTheme.typography.body2,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 24.dp),
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(48.dp),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (classicItems.isNotEmpty()) {
            item(key = "recent_classic_header", span = { GridItemSpan(maxLineSpan) }) {
                PanelSectionTitle(stringResource(R.string.reply_recent_emoji_section))
            }
            items(classicItems, key = { "rc_${it.name}" }) { emo ->
                Image(
                    painter = rememberDrawablePainter(EmoticonManager.getEmoticonDrawable(context, emo.id)),
                    contentDescription = stringResource(R.string.emoticon, emo.name),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onEmoticonClick(emo)
                        }
                        .padding(7.dp),
                )
            }
        }
        if (recentMemes.isNotEmpty()) {
            item(key = "recent_meme_header", span = { GridItemSpan(maxLineSpan) }) {
                PanelSectionTitle(stringResource(R.string.reply_recent_meme_section))
            }
            items(recentMemes, key = { "rm_${it.sharpText}" }) { entry ->
                AsyncImage(
                    imageUri = entry.previewUrl,
                    contentDescription = stringResource(R.string.emoticon, ""),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMemeClick(entry)
                        }
                        .padding(6.dp),
                )
            }
        }
    }
}

@Composable
private fun ClassicEmoticonTab(
    favoriteNames: List<String>,
    onEmoticonClick: (Emoticon) -> Unit,
    onToggleFavorite: (String) -> Boolean,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val mappingRevision = EmoticonManager.mappingRevision
    val emoticons = remember(mappingRevision) {
        EmoticonManager.getAllEmoticon().filter { it.name.isNotEmpty() }
    }
    val favEmoticons = remember(favoriteNames, emoticons) {
        val byName = emoticons.associateBy { it.name }
        favoriteNames.mapNotNull { byName[it] }
    }
    var preview by remember { mutableStateOf<ClassicPreviewState?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(46.dp),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (favEmoticons.isNotEmpty()) {
                item(key = "fav_classic_header", span = { GridItemSpan(maxLineSpan) }) {
                    PanelSectionTitle(stringResource(R.string.reply_favorite_emoji_section))
                }
                items(favEmoticons, key = { "fav_${it.name}" }) { emo ->
                    ClassicEmojiCell(
                        emoticon = emo,
                        onTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onEmoticonClick(emo)
                        },
                        onLongPress = { pos ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            preview = ClassicPreviewState(emo, pos)
                        },
                    )
                }
                item(key = "all_classic_header", span = { GridItemSpan(maxLineSpan) }) {
                    PanelSectionTitle(stringResource(R.string.reply_all_emoji_section))
                }
            }
            items(emoticons, key = { "all_${it.id}_${it.name}" }) { emo ->
                ClassicEmojiCell(
                    emoticon = emo,
                    onTap = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onEmoticonClick(emo)
                    },
                    onLongPress = { pos ->
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        preview = ClassicPreviewState(emo, pos)
                    },
                )
            }
        }

        preview?.let { state ->
            val isFav = state.emoticon.name in favoriteNames
            ClassicEmojiPreviewPopup(
                state = state,
                isFavorite = isFav,
                onToggleFavorite = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleFavorite(state.emoticon.name)
                    preview = null
                },
                onDismiss = { preview = null },
            )
        }
    }
}

@Composable
private fun ClassicEmojiCell(
    emoticon: Emoticon,
    onTap: () -> Unit,
    onLongPress: (IntOffset) -> Unit,
) {
    val context = LocalContext.current
    var positionInWindow by remember { mutableStateOf(IntOffset.Zero) }
    Image(
        painter = rememberDrawablePainter(EmoticonManager.getEmoticonDrawable(context, emoticon.id)),
        contentDescription = stringResource(R.string.emoticon, emoticon.name),
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(10.dp))
            .onGloballyPositioned { coordinates ->
                val p = coordinates.positionInWindow()
                positionInWindow = IntOffset(p.x.toInt(), p.y.toInt())
            }
            .pointerInput(emoticon.name) {
                detectTapGestures(
                    onTap = { onTap() },
                    onLongPress = { offset ->
                        onLongPress(positionInWindow + IntOffset(offset.x.toInt(), offset.y.toInt()))
                    },
                )
            }
            .padding(7.dp),
    )
}

@Composable
private fun ClassicEmojiPreviewPopup(
    state: ClassicPreviewState,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    val gapPx = with(LocalDensity.current) { 12.dp.toPx().toInt() }
    Popup(
        popupPositionProvider = remember(state.pressPosition, gapPx) {
            AnchorAbovePositionProvider(state.pressPosition, gapPx)
        },
        properties = PopupProperties(focusable = true),
        onDismissRequest = onDismiss,
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.card,
            elevation = 8.dp,
            modifier = Modifier.border(0.5.dp, colors.divider.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Image(
                    painter = rememberDrawablePainter(
                        EmoticonManager.getEmoticonDrawable(LocalContext.current, state.emoticon.id)
                    ),
                    contentDescription = state.emoticon.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(56.dp),
                )
                Text(
                    text = state.emoticon.name,
                    color = colors.textSecondary,
                    fontSize = 11.5.sp,
                )
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (isFavorite) colors.primary.copy(alpha = 0.14f) else colors.chip)
                        .clickable(onClick = onToggleFavorite)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = null,
                        tint = if (isFavorite) colors.primary else colors.text,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(if (isFavorite) R.string.reply_emoji_fav_remove else R.string.reply_emoji_fav_add),
                        color = if (isFavorite) colors.primary else colors.text,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoriteMemeTab(
    collectList: List<MemeEmoticon>,
    diyList: List<MemeEmoticon>,
    onMemeClick: (MemeEmoticon) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val colors = ExtendedTheme.colors
    var preview by remember { mutableStateOf<UrlPreviewState?>(null) }

    if (collectList.isEmpty() && diyList.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.tip_meme_empty),
                style = MaterialTheme.typography.body2,
                color = colors.textSecondary,
            )
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(56.dp),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (collectList.isNotEmpty()) {
                item(key = "header_collect", span = { GridItemSpan(maxLineSpan) }) {
                    PanelSectionTitle(stringResource(R.string.reply_meme_collect_section))
                }
                items(collectList, key = { "c_${it.id}" }) { meme ->
                    val url = meme.thumbnail?.takeIf { it.isNotEmpty() } ?: meme.picUrl
                    MemeTileCell(
                        url = url,
                        onTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMemeClick(meme)
                        },
                        onPreviewChange = { pos ->
                            if (pos != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                preview = UrlPreviewState(url, pos)
                            } else {
                                preview = null
                            }
                        },
                    )
                }
            }
            if (diyList.isNotEmpty()) {
                item(key = "header_diy", span = { GridItemSpan(maxLineSpan) }) {
                    PanelSectionTitle(stringResource(R.string.reply_meme_diy_section))
                }
                items(diyList, key = { "d_${it.id}" }) { meme ->
                    val url = meme.thumbnail?.takeIf { it.isNotEmpty() } ?: meme.picUrl
                    MemeTileCell(
                        url = url,
                        onTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onMemeClick(meme)
                        },
                        onPreviewChange = { pos ->
                            if (pos != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                preview = UrlPreviewState(url, pos)
                            } else {
                                preview = null
                            }
                        },
                    )
                }
            }
        }
        preview?.let { state ->
            UrlImagePreviewPopup(state = state, onDismiss = { preview = null })
        }
    }
}

@Composable
private fun ShopMemePackTab(
    packages: List<MemeShopPackage>,
    collectedPackageIds: Set<String>,
    loading: Boolean,
    onRefresh: () -> Unit,
    onPickPic: (pkgId: String, pic: MemeShopPic) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val colors = ExtendedTheme.colors
    var preview by remember { mutableStateOf<UrlPreviewState?>(null) }

    if (loading && packages.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.primary)
                Text(stringResource(R.string.reply_meme_shop_loading), color = colors.textSecondary, fontSize = 13.sp)
            }
        }
        return
    }

    if (packages.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.chip)
                    .clickable(onClick = onRefresh)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Refresh, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.reply_meme_shop_empty), color = colors.textSecondary, fontSize = 13.sp)
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(58.dp),
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            packages.forEach { pkg ->
                item(key = "pkg_header_${pkg.id}", span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 6.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = pkg.name.ifBlank { pkg.id },
                            color = colors.text,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (pkg.id in collectedPackageIds) {
                            Text(
                                text = stringResource(R.string.reply_meme_shop_collected_tag),
                                color = colors.primary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(colors.primary.copy(alpha = 0.12f))
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                items(pkg.pics, key = { "pkg_${pkg.id}_${it.id}" }) { pic ->
                    val url = pic.thumbnail?.takeIf { it.isNotBlank() } ?: pic.url
                    MemeTileCell(
                        url = url,
                        onTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPickPic(pkg.id, pic)
                        },
                        onPreviewChange = { pos ->
                            if (pos != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                preview = UrlPreviewState(url, pos)
                            } else {
                                preview = null
                            }
                        },
                    )
                }
            }
        }
        preview?.let { state ->
            UrlImagePreviewPopup(state = state, onDismiss = { preview = null })
        }
    }
}

@Composable
private fun LocalStickerTab(
    uid: String,
    onLocalStickerClick: (Uri) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val colors = ExtendedTheme.colors
    val coroutineScope = rememberCoroutineScope()
    val syncStatuses by WebDavSyncCoordinator.statuses.collectAsState()
    val isSyncing = syncStatuses[uid] == WebDavStatus.Syncing

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Sync,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = stringResource(if (isSyncing) R.string.reply_local_syncing else R.string.reply_local_sync_tip),
                color = colors.textSecondary,
                fontSize = 12.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.reply_local_sync_now),
                color = colors.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.12f))
                    .clickable(enabled = !isSyncing) {
                        coroutineScope.launch {
                            WebDavSyncCoordinator.sync(context.applicationContext, uid)
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Text(
                text = stringResource(R.string.reply_local_manage),
                color = colors.textSecondary,
                fontSize = 12.sp,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.chip)
                    .clickable(onClick = onOpenSettings)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        LocalStickerGrid(
            uid = uid,
            modifier = Modifier.weight(1f),
            compactEmpty = true,
        ) { _, uri ->
            onLocalStickerClick(uri)
        }
    }
}

@Composable
private fun PanelSectionTitle(text: String) {
    Text(
        text = text,
        color = ExtendedTheme.colors.textSecondary,
        style = MaterialTheme.typography.caption,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 6.dp, top = 6.dp, bottom = 4.dp),
    )
}

@Composable
private fun MemeTileCell(
    url: String,
    onTap: () -> Unit,
    onPreviewChange: (IntOffset?) -> Unit,
) {
    var positionInWindow by remember { mutableStateOf(IntOffset.Zero) }
    AsyncImage(
        imageUri = url,
        contentDescription = stringResource(R.string.emoticon, ""),
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .onGloballyPositioned { coordinates ->
                val p = coordinates.positionInWindow()
                positionInWindow = IntOffset(p.x.toInt(), p.y.toInt())
            }
            .pointerInput(url) {
                detectTapGestures(
                    onTap = { onTap() },
                    onLongPress = { offset ->
                        onPreviewChange(positionInWindow + IntOffset(offset.x.toInt(), offset.y.toInt()))
                    },
                    onPress = {
                        tryAwaitRelease()
                        onPreviewChange(null)
                    },
                )
            }
            .padding(6.dp),
    )
}

@Composable
private fun UrlImagePreviewPopup(
    state: UrlPreviewState,
    onDismiss: () -> Unit,
) {
    val gapPx = with(LocalDensity.current) { 12.dp.toPx().toInt() }
    Popup(
        popupPositionProvider = remember(state.pressPosition, gapPx) {
            AnchorAbovePositionProvider(state.pressPosition, gapPx)
        },
        properties = PopupProperties(focusable = false),
        onDismissRequest = onDismiss,
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ExtendedTheme.colors.windowBackground,
            elevation = 8.dp,
        ) {
            AsyncImage(
                imageUri = state.url,
                contentDescription = stringResource(R.string.emoticon, ""),
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(140.dp)
                    .padding(8.dp),
            )
        }
    }
}

private class AnchorAbovePositionProvider(
    private val pressPosition: IntOffset,
    private val verticalGap: Int,
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val x = (pressPosition.x - popupContentSize.width / 2)
            .coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val y = (pressPosition.y - popupContentSize.height - verticalGap)
            .coerceIn(0, (windowSize.height - popupContentSize.height).coerceAtLeast(0))
        return IntOffset(x, y)
    }
}
