package com.huanchengfly.tieba.post.ui.page.photoview

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import androidx.activity.compose.BackHandler
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import com.github.panpf.sketch.compose.rememberAsyncImageState
import com.github.panpf.sketch.request.DisplayResult
import com.github.panpf.sketch.request.LoadState
import com.github.panpf.zoomimage.SketchZoomAsyncImage
import com.github.panpf.zoomimage.compose.rememberZoomState
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.arch.BaseComposeActivityWithParcelable
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEventSuspend
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.repository.MemeRepository
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.ImageRequestWarmup
import com.huanchengfly.tieba.post.ui.common.ZoomEdgeSwipe
import com.huanchengfly.tieba.post.ui.common.imageRequestWindow
import com.huanchengfly.tieba.post.ui.common.normalizedTiebaImageUri
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideContentColor
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.download
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.abs

@Composable
private fun ViewPhoto(
    imageUri: String,
    thumbnailUri: String?,
    launchBitmap: ImageBitmap?,
    modifier: Modifier = Modifier,
    onEdgeSwipe: (Int) -> Unit,
    onReady: () -> Unit,
    onZoomChanged: (Boolean) -> Unit,
    onTap: (offset: Offset) -> Unit = {},
) {
    val zoom = rememberZoomState()
    val density = LocalDensity.current
    val edgeSwipe by rememberUpdatedState(onEdgeSwipe)
    val zoomChanged by rememberUpdatedState(onZoomChanged)
    LaunchedEffect(zoom) {
        snapshotFlow { zoom.zoomable.userTransform.scaleX > 1.01f }.collect { zoomChanged(it) }
    }
    // 宽屏横屏查看长竖图（高宽比 >= 2.0）时，自动缩放到居中 680dp 阅读列并定位在顶部
    var appliedReadingColumnKey by remember(imageUri) { mutableStateOf<String?>(null) }
    LaunchedEffect(zoom, imageUri, density) {
        snapshotFlow {
            Triple(
                zoom.zoomable.containerSize,
                zoom.zoomable.contentSize,
                zoom.zoomable.baseTransform.scaleX,
            )
        }.collect { (containerSize, contentSize, baseScale) ->
            val cw = containerSize.width
            val ch = containerSize.height
            val iw = contentSize.width
            val ih = contentSize.height
            if (cw <= 0 || ch <= 0 || iw <= 0 || ih <= 0 || baseScale <= 0f) return@collect
            val key = "${cw}x${ch}_${iw}x${ih}"
            if (appliedReadingColumnKey == key) return@collect
            val minWidePx = with(density) { 720.dp.toPx() }
            val isWideLandscape = cw > ch && cw >= minWidePx
            val isLongVertical = ih.toFloat() / iw.toFloat() >= 2.0f
            if (!isWideLandscape || !isLongVertical) return@collect
            val readingColPx = minOf(with(density) { ContentWidth.Reading.toPx() }, cw * 0.72f)
            val targetScale = (readingColPx / iw.toFloat())
                .coerceIn(zoom.zoomable.minScale, zoom.zoomable.maxScale)
            if (targetScale > baseScale * 1.15f) {
                appliedReadingColumnKey = key
                zoom.zoomable.locate(
                    contentPoint = IntOffset(iw / 2, 0),
                    targetScale = targetScale,
                    animated = false,
                )
            }
        }
    }
    Box(
        modifier = modifier.pointerInput(zoom) {
            val threshold = 60.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Final)
                if (zoom.zoomable.userTransform.scaleX <= 1.01f) return@awaitEachGesture
                val swipe = ZoomEdgeSwipe(threshold)
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Final)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                    if (event.changes.any { it.id != down.id && (it.pressed || it.previousPressed) }) swipe.cancel()
                    if (!change.pressed) {
                        if (change.previousPressed) swipe.pageDelta().takeIf { it != 0 }?.let(edgeSwipe)
                        break
                    }
                    val delta = change.position - change.previousPosition
                    if (delta.x == 0f && delta.y == 0f) continue
                    val direction = if (delta.x < 0f) 1 else -1
                    swipe.add(delta.x, delta.y, !zoom.zoomable.canScroll(true, direction))
                }
            }
        },
        contentAlignment = Alignment.Center
    ) {
        val state = rememberAsyncImageState()
        val result = state.result
        LaunchedEffect(result, launchBitmap) {
            if (launchBitmap != null || result is DisplayResult.Success || result is DisplayResult.Error) onReady()
        }
        if (result !is DisplayResult.Success) {
            if (launchBitmap != null) {
                Image(launchBitmap, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            } else if (!thumbnailUri.isNullOrBlank()) {
                PhotoTransitionThumbnail(thumbnailUri, Modifier.fillMaxSize())
            }
        }
        val progress by remember {
            derivedStateOf {
                (state.progress?.completedLength?.toFloat() ?: 0f) / (state.progress?.totalLength
                    ?: 1)
            }
        }
        val showProgress by remember {
            derivedStateOf {
                state.loadState is LoadState.Started
            }
        }
        SketchZoomAsyncImage(
            imageUri = remember(imageUri) { normalizedTiebaImageUri(imageUri) },
            contentDescription = stringResource(id = R.string.desc_image),
            modifier = Modifier.fillMaxSize(),
            onTap = onTap,
            imageState = state,
            state = zoom,
        )
        if (showProgress) {
            Box(
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    progress = progress,
                    color = ExtendedTheme.colors.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "${(progress * 100).roundToInt()}%",
                    color = ExtendedTheme.colors.accent,
                    fontSize = 12.sp
                )
            }
        }
    }
}

class PhotoViewActivity : BaseComposeActivityWithParcelable<PhotoViewData>() {
    private val viewModel: PhotoViewViewModel by viewModels()
    private var launchFrame: PhotoLaunchFrame? = null

    override val dataExtraKey: String = EXTRA_PHOTO_VIEW_DATA
    override val useImmersiveSystemBars: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {
        launchFrame = intent.takePhotoLaunchFrame().takeIf { savedInstanceState == null }
        super.onCreate(savedInstanceState)
    }

    @Suppress("DEPRECATION")
    override fun finish() {
        super.finish()
        if (intent.getBooleanExtra(EXTRA_PHOTO_NO_WINDOW_ANIMATION, false)) overridePendingTransition(0, 0)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            androidx.core.view.WindowInsetsControllerCompat(window, window.decorView).apply {
                systemBarsBehavior =
                    androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = false
            }
        }
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Composable
    override fun Content(data: PhotoViewData) {
        LazyLoad(loaded = viewModel.initialized) {
            viewModel.send(PhotoViewUiIntent.Init(data))
            viewModel.initialized = true
        }
        val uiState by viewModel.uiState.collectAsState()
        val localState = remember(data) { data.localGalleryState() }
        val gallery = uiState.takeIf { it.data.isNotEmpty() } ?: localState
        val items = gallery.data
        val initialIndex = gallery.initialIndex
        val totalAmount = gallery.totalAmount
        val hasPrev by remember { derivedStateOf { uiState.hasPrev } }
        val hasNext by remember { derivedStateOf { uiState.hasNext } }
        val loadPicPageData = gallery.loadPicPageData
        val reducedMotion = LocalReducedMotion.current
        val source = launchFrame?.source
        val launchBitmap = remember(launchFrame) { launchFrame?.bitmap?.asImageBitmap() }
        val entry = data.picItems.getOrNull(data.index)
        val entryThumbnail = source?.uri ?: entry?.url?.takeIf { it.isNotBlank() }?.let(::normalizedTiebaImageUri)
        var zoomed by remember { mutableStateOf(false) }
        var onOpeningPhoto by remember { mutableStateOf(true) }
        var firstPhotoReady by remember { mutableStateOf(false) }
        var closingSource by remember { mutableStateOf<PhotoOpenSource?>(null) }

        // 记录隐藏系统栏前的导航栏高度，隐藏后底栏保持相同间距，避免操作条下移
        val navigationBarsHeight = remember { mutableIntStateOf(0) }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val viewportWidth = constraints.maxWidth
            val viewportHeight = constraints.maxHeight
            val openingSource = source?.takeIf { !reducedMotion && it.matchesViewport(viewportWidth, viewportHeight) }
            val flight = remember(openingSource) { Animatable(if (openingSource == null) 1f else 0f) }
            val moving by remember(flight) { derivedStateOf { flight.value < 1f } }
            val flightSource = closingSource ?: openingSource
            val inFlight = flightSource != null && (closingSource != null || moving || !firstPhotoReady)
            val closeViewer: () -> Unit = {
                if (closingSource == null) {
                    val target = launchFrame?.anchor?.source?.takeIf {
                        openingSource != null && onOpeningPhoto && !zoomed &&
                            it.uri == openingSource.uri && it.matchesViewport(viewportWidth, viewportHeight)
                    }
                    if (target != null) closingSource = target else finish()
                }
            }
            BackHandler(onBack = closeViewer)
            LaunchedEffect(openingSource, closingSource) {
                if (closingSource != null) {
                    if (openingSource != null) flight.animateTo(0f, tween(MotionTokens.DurationHandover, easing = MotionTokens.EasingStandard))
                    finish()
                } else if (openingSource != null) {
                    flight.animateTo(1f, tween(MotionTokens.DurationHandover, easing = MotionTokens.EasingStandard))
                }
            }
            LaunchedEffect(inFlight) {
                if (!inFlight) {
                    navigationBarsHeight.intValue = ViewCompat.getRootWindowInsets(window.decorView)
                        ?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
                    WindowInsetsControllerCompat(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
                }
            }
            Box(Modifier.matchParentSize().drawBehind { drawRect(Color.Black.copy(alpha = flight.value)) })
            if (items.isNotEmpty()) {
                val pageCount = items.size

                val pagerState = rememberPagerState(initialPage = initialIndex) { pageCount }
                val gestureScope = rememberCoroutineScope()
                val context = LocalContext.current
                LaunchedEffect(pagerState.settledPage, items) {
                    onOpeningPhoto = entry?.picId == items.getOrNull(pagerState.settledPage)?.picId
                }
                LaunchedEffect(pagerState.settledPage, items) {
                    val position = pagerState.settledPage
                    val neighbors = imageRequestWindow((position - 1).coerceAtLeast(0), position, items.size, lookAhead = 2)
                        .filter { it != position }.map { items[it].originUrl }
                    ImageRequestWarmup.submit(context, neighbors)
                }

                LaunchedEffect(initialIndex) {
                    if (onOpeningPhoto && initialIndex in items.indices && pagerState.currentPage != initialIndex) {
                        pagerState.scrollToPage(initialIndex)
                    }
                }

                LaunchedEffect(pagerState.currentPage, pageCount, loadPicPageData) {
                    loadPicPageData?.let {
                        val item = items.getOrNull(pagerState.currentPage) ?: return@let
                        if (pagerState.currentPage == 0 && hasPrev) {
                            viewModel.send(
                                PhotoViewUiIntent.LoadPrev(
                                    item.picId,
                                    item.overallIndex,
                                    it
                                )
                            )
                        } else if (pagerState.currentPage == pageCount - 1 && hasNext) {
                            viewModel.send(
                                PhotoViewUiIntent.LoadMore(
                                    item.picId,
                                    item.overallIndex,
                                    it
                                )
                            )
                        }
                    }
                }
                Box(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = if (inFlight) 0f else 1f }) {
                    HorizontalPager(
                        state = pagerState,
                        userScrollEnabled = !inFlight,
                        key = { "${items[it].overallIndex}_${items[it].picId}_${items[it].postId}" }
                    ) { index ->
                        val item = items[index]
                        ViewPhoto(
                            imageUri = item.originUrl,
                            thumbnailUri = if (item.picId == entry?.picId) entryThumbnail else item.url?.let(::normalizedTiebaImageUri),
                            launchBitmap = launchBitmap.takeIf { item.picId == entry?.picId },
                            modifier = Modifier.fillMaxSize(),
                            onReady = { if (index == pagerState.currentPage) firstPhotoReady = true },
                            onZoomChanged = { if (item.picId == entry?.picId) zoomed = it },
                            onEdgeSwipe = { direction ->
                                val destination = index + direction
                                if (destination in items.indices && pagerState.currentPage == index &&
                                    !pagerState.isScrollInProgress && abs(pagerState.currentPageOffsetFraction) < 0.02f
                                ) gestureScope.launch {
                                    if (reducedMotion) pagerState.scrollToPage(destination)
                                    else pagerState.animateScrollToPage(destination)
                                }
                            },
                            onTap = { closeViewer() },
                        )
                    }
                    if (!inFlight) Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                    ) {
                        ProvideContentColor(color = Color.White) {
                            val density = LocalDensity.current
                            val fixedNavBarsPadding = navigationBarsHeight.intValue
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.0f),
                                                Color.Black.copy(alpha = 0.55f)
                                            )
                                        )
                                    )
                                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                                    .then(
                                        if (fixedNavBarsPadding > 0) {
                                            // 系统栏隐藏后 inset 会变为 0，改用隐藏前记录的固定高度
                                            Modifier.padding(
                                                bottom = with(density) { fixedNavBarsPadding.toDp() }
                                            )
                                        } else {
                                            Modifier.navigationBarsPadding()
                                        }
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                            Row(
                                modifier = Modifier
                                    .widthIn(max = ContentWidth.Reading)
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val index = pagerState.currentPage.coerceIn(items.indices)
                                val currentItem = items[index]
                                // 查看楼层（issue #17）：仅帖子详情内打开的图片可跳回所在楼层
                                if (loadPicPageData?.objType == "pb" &&
                                    currentItem.postId != null && currentItem.postId != 0L
                                ) {
                                    IconButton(onClick = {
                                        val threadId = loadPicPageData?.threadId ?: return@IconButton
                                        val postId = currentItem.postId
                                        lifecycleScope.launch {
                                            emitGlobalEventSuspend(
                                                GlobalEvent.ScrollToPost(
                                                    threadId = threadId,
                                                    postId = postId
                                                )
                                            )
                                            finish()
                                        }
                                    }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Layers,
                                            contentDescription = stringResource(id = R.string.title_view_floor)
                                        )
                                    }
                                    if (currentItem.floor > 0) {
                                        Text(stringResource(R.string.tip_post_floor, currentItem.floor), modifier = Modifier.padding(end = 8.dp))
                                    }
                                }
                                if (totalAmount > 1) {
                                    val picIndex = items[index].overallIndex
                                    Text(
                                        text = "$picIndex / $totalAmount",
                                        modifier = Modifier.weight(1f)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                                IconButton(onClick = {
                                    val uid = AccountUtil.getUid()
                                    if (uid == null) {
                                        toastShort(R.string.tip_login_first)
                                    } else {
                                        val item = items[index]
                                        lifecycleScope.launch {
                                            MemeRepository.addMeme(
                                                uid = uid,
                                                picUrl = item.originUrl,
                                                thumbnail = null,
                                                width = item.width,
                                                height = item.height,
                                            ).onSuccess {
                                                toastShort(R.string.toast_add_meme_success)
                                            }.onFailure {
                                                toastShort(
                                                    getString(
                                                        R.string.toast_add_meme_failed,
                                                        it.getErrorMessage()
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }) {
                                    Icon(
                                        imageVector = Icons.Outlined.EmojiEmotions,
                                        contentDescription = stringResource(id = R.string.title_add_to_meme)
                                    )
                                }
                                IconButton(onClick = {
                                    toastShort(R.string.toast_preparing_share_pic)
                                    ImageUtil.download(
                                        this@PhotoViewActivity,
                                        items[index].originUrl,
                                        true
                                    ) { uri: Uri ->
                                        val chooser = Intent(Intent.ACTION_SEND).apply {
                                            type = Intent.normalizeMimeType("image/jpeg")
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            } else {
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                            }
                                        }.let {
                                            Intent.createChooser(
                                                it,
                                                getString(R.string.title_share_pic)
                                            )
                                        }
                                        runCatching {
                                            startActivity(chooser)
                                        }
                                    }
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = stringResource(id = R.string.title_share_pic)
                                    )
                                }
                                // 保存全部（issue #6）：批量保存当前可见的全部原图（去重）
                                IconButton(onClick = {
                                    ImageUtil.downloadAll(
                                        this@PhotoViewActivity,
                                        items.map { it.originUrl }
                                    )
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.SaveAlt,
                                        contentDescription = stringResource(id = R.string.title_save_all_pics)
                                    )
                                }
                                IconButton(onClick = {
                                    ImageUtil.download(
                                        this@PhotoViewActivity,
                                        items[index].originUrl
                                    )
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Download,
                                        contentDescription = stringResource(id = R.string.desc_download_pic)
                                    )
                                }
                            }
                            }
                        }
                    }
                }
            } else if (!inFlight) {
                if (entryThumbnail != null) PhotoTransitionThumbnail(entryThumbnail, Modifier.fillMaxSize())
                else CircularProgressIndicator(modifier = Modifier.align(Alignment.Center), color = ExtendedTheme.colors.accent)
            }
            if (inFlight && flightSource != null && launchBitmap != null) {
                PhotoFlight(launchBitmap, flightSource, progress = { flight.value }, modifier = Modifier.matchParentSize())
            }
        }
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        return try {
            super.dispatchTouchEvent(ev)
        } catch (e: RuntimeException) {
            e.printStackTrace()
            true
        }
    }

    companion object {
        const val EXTRA_PHOTO_VIEW_DATA = "photo_view_data"
    }
}
