package com.huanchengfly.tieba.post.ui.widgets.compose

import android.content.Context
import android.graphics.Color
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import com.github.panpf.sketch.compose.AsyncImage
import com.github.panpf.sketch.compose.rememberAsyncImageState
import com.github.panpf.sketch.request.Depth
import com.github.panpf.sketch.request.DisplayRequest
import com.github.panpf.sketch.request.DisplayResult
import com.github.panpf.sketch.request.pauseLoadWhenScrolling
import com.github.panpf.sketch.stateimage.ThumbnailMemoryCacheStateImage
import com.github.panpf.sketch.transform.MaskTransformation
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.normalizedTiebaImageUri
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.photoview.PhotoOpenSource
import com.huanchengfly.tieba.post.ui.page.photoview.PhotoAnchor
import com.huanchengfly.tieba.post.ui.page.photoview.openPhotoViewer
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.utils.NetworkUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import kotlin.math.min

fun shouldLoadImage(context: Context, skipNetworkCheck: Boolean): Boolean {
    val imageLoadSettings =
        context.appPreferences.imageLoadType?.toIntOrNull() ?: ImageUtil.SETTINGS_SMART_ORIGIN
    return skipNetworkCheck
            || imageLoadSettings == ImageUtil.SETTINGS_SMART_ORIGIN
            || imageLoadSettings == ImageUtil.SETTINGS_ALL_ORIGIN
            || (imageLoadSettings == ImageUtil.SETTINGS_SMART_LOAD && NetworkUtil.isWifiConnected(
        context
    ))
}

@Composable
private fun PreviewImage(
    imageUri: String,
    show: Boolean,
    layoutSizeProvider: () -> IntSize,
    layoutOffsetProvider: () -> Offset,
    imageAspectRatioProvider: () -> Float,
    imageAspectRatioHint: Float? = null,
    originImageUri: String? = null,
    onDismiss: () -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = LocalReducedMotion.current

    var showFullScreenLayout by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }

    LaunchedEffect(show) {
        if (show) {
            showFullScreenLayout = true
            showPreview = true
        } else {
            showPreview = false
        }
    }

    val windowWidthSizeClass = LocalWindowSizeClass.current.widthSizeClass
    val widthFraction = remember(windowWidthSizeClass) {
        when (windowWidthSizeClass) {
            WindowWidthSizeClass.Compact -> 0.8f
            WindowWidthSizeClass.Medium -> 0.6f
            else -> 0.4f
        }
    }
    val layoutSize = layoutSizeProvider()
    val fallbackAspectRatio = remember(layoutSize) {
        if (layoutSize.width > 0 && layoutSize.height > 0) {
            layoutSize.height.toFloat() / layoutSize.width
        } else {
            1f
        }
    }
    val imageAspectRatio = imageAspectRatioProvider().takeIf { it > 0f }
        ?: imageAspectRatioHint?.takeIf { it > 0f }
        ?: fallbackAspectRatio
    val screenWidth = App.ScreenInfo.EXACT_SCREEN_WIDTH
    val screenHeight = App.ScreenInfo.EXACT_SCREEN_HEIGHT
    val screenCenterX = screenWidth / 2
    val screenCenterY = screenHeight / 2
    val statusBarHeight = WindowInsets.statusBars.getTop(density)
    val navigationBarHeight = WindowInsets.navigationBars.getBottom(density)
    val previewImageWidthPx = remember(widthFraction, screenWidth) {
        (screenWidth * widthFraction).toInt()
    }
    val maxPreviewHeightPx = remember(screenHeight, statusBarHeight, navigationBarHeight, density) {
        (screenHeight - statusBarHeight - navigationBarHeight - with(density) { 24.dp.toPx() })
            .toInt()
            .coerceAtLeast((screenHeight * 0.5f).toInt())
    }
    // 完整图片内容高度；超过屏幕可用高度时视口封顶并改为内部纵向滚动，
    // 避免长图按原比例把浮层撑出屏幕、居中裁掉首尾且瞬间闪过（#59）
    val fullContentHeightPx = (previewImageWidthPx * imageAspectRatio)
        .toInt()
        .coerceAtLeast(1)
    val previewImageHeightPx = min(fullContentHeightPx, maxPreviewHeightPx)
    val isScrollable = fullContentHeightPx > previewImageHeightPx
    val previewImageWidthDp = remember(previewImageWidthPx, density) {
        with(density) { previewImageWidthPx.toDp() }
    }
    val previewImageHeightDp = remember(previewImageHeightPx, density) {
        with(density) { previewImageHeightPx.toDp() }
    }
    val fullContentHeightDp = remember(fullContentHeightPx, density) {
        with(density) { fullContentHeightPx.toDp() }
    }

    if (showFullScreenLayout) {
        val animProgress = remember { Animatable(0f) }
        val scrollState = rememberScrollState()

        LaunchedEffect(showPreview, reducedMotion) {
            if (showPreview) {
                scrollState.scrollTo(0)
            }
            val target = if (showPreview) 1f else 0f
            if (reducedMotion) animProgress.snapTo(target) else animProgress.animateTo(target, tween(
                durationMillis = if (showPreview) MotionTokens.DurationHandover else MotionTokens.DurationExit,
                easing = if (showPreview) MotionTokens.EasingEnter else MotionTokens.EasingExit,
            ))
            if (!showPreview) {
                showFullScreenLayout = false
            }
        }

        FullScreen {
            BackHandler(enabled = showFullScreenLayout) {
                onDismiss()
            }

            val (layoutWidthPx, layoutHeightPx) = layoutSizeProvider()
            val layoutWidthDp = remember(layoutWidthPx, density) {
                with(density) { layoutWidthPx.toDp() }
            }
            val layoutHeightDp = remember(layoutHeightPx, density) {
                with(density) { layoutHeightPx.toDp() }
            }

            val request = remember(imageUri) {
                DisplayRequest(context, imageUri)
            }

            val originRequest = remember(imageUri, originImageUri) {
                DisplayRequest(context, originImageUri ?: imageUri) {
                    placeholder(ThumbnailMemoryCacheStateImage(imageUri))
                    crossfade(fadeStart = false)
                }
            }
            val contentScale = if (isScrollable) ContentScale.FillWidth else ContentScale.Fit

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ComposeColor.Black.copy(alpha = 0.55f * animProgress.value))
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var moved = false
                            var released = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    released = true
                                    break
                                }
                                if ((change.position - down.position).getDistance() >
                                    viewConfiguration.touchSlop
                                ) {
                                    moved = true
                                }
                            }
                            // 只有真正点击（未发生拖动）才退出浮层，长图内滑动不会误关
                            if (released && !moved) {
                                onDismiss()
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(
                            lerp(layoutWidthDp, previewImageWidthDp, animProgress.value)
                        )
                        .height(
                            lerp(layoutHeightDp, previewImageHeightDp, animProgress.value)
                        )
                        .absoluteOffset {
                            val layoutOffset = layoutOffsetProvider()
                            val currentLayoutWidthPx = lerp(
                                layoutWidthPx.toFloat(),
                                previewImageWidthPx.toFloat(),
                                animProgress.value
                            )
                            val currentLayoutHeightPx = lerp(
                                layoutHeightPx.toFloat(),
                                previewImageHeightPx.toFloat(),
                                animProgress.value
                            )
                            IntOffset(
                                lerp(
                                    layoutOffset.x - (screenCenterX - currentLayoutWidthPx / 2),
                                    0f,
                                    animProgress.value
                                ).toInt(),
                                lerp(
                                    layoutOffset.y - (screenCenterY - currentLayoutHeightPx / 2 + statusBarHeight / 2),
                                    0f,
                                    animProgress.value
                                ).toInt()
                            )
                        }
                        .clip(RoundedCornerShape(6.dp))
                ) {
                    if (isScrollable) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(scrollState)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(fullContentHeightDp)
                            ) {
                                AsyncImage(
                                    request = request,
                                    contentDescription = null,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = contentScale
                                )

                                if (originImageUri != null && animProgress.value >= 1f) {
                                    AsyncImage(
                                        request = originRequest,
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = contentScale
                                    )
                                }
                            }
                        }
                    } else {
                        AsyncImage(
                            request = request,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = contentScale
                        )

                        if (originImageUri != null && animProgress.value >= 1f) {
                            AsyncImage(
                                request = originRequest,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = contentScale
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NetworkImage(
    imageUri: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    photoViewData: PhotoViewData? = null,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.Center,
    skipNetworkCheck: Boolean = false,
    enablePreview: Boolean = false,
    aspectRatioHint: Float? = null,
    isAnimated: Boolean = false,
) {
    val context = LocalContext.current
    val sharedUri = remember(imageUri) { normalizedTiebaImageUri(imageUri) }

    var shouldLoad by remember { mutableStateOf(shouldLoadImage(context, skipNetworkCheck)) }
    val enableClick = remember(photoViewData, shouldLoad, enablePreview) {
        photoViewData != null || !shouldLoad || enablePreview
    }

    val colorMask =
        if (ExtendedTheme.colors.isNightMode && context.appPreferences.imageDarkenWhenNightMode) {
            MaskTransformation(Color.parseColor("#99000000"))
        } else null

    var layoutSize by remember { mutableStateOf(IntSize.Zero) }

    var layoutOffset by remember { mutableStateOf(Offset.Zero) }
    var windowBounds by remember { mutableStateOf(Rect.Zero) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }

    val request = remember(sharedUri, shouldLoad, colorMask) {
        DisplayRequest(context, sharedUri) {
            placeholder(ThumbnailMemoryCacheStateImage())
            crossfade(fadeStart = false)
            pauseLoadWhenScrolling()
            if (!shouldLoad) {
                depth(Depth.LOCAL)
            }
            if (colorMask != null) {
                transformations(colorMask)
            }
        }
    }

    val state = rememberAsyncImageState()
    val showImagePlaceholder by remember {
        derivedStateOf { state.result !is DisplayResult.Success }
    }
    val imageAspectRatio by remember {
        derivedStateOf {
            with(state.result) {
                if (this is DisplayResult.Success) imageInfo.height.toFloat() / imageInfo.width
                else 0f
            }
        }
    }

    var previewVisible by remember { mutableStateOf(false) }
    val reducedMotion = LocalReducedMotion.current
    val photoAnchor = remember(sharedUri, contentScale) { PhotoAnchor() }
    androidx.compose.runtime.DisposableEffect(photoAnchor) {
        onDispose { photoAnchor.source = null }
    }
    val sourceBitmap = (state.result as? DisplayResult.Success)?.drawable
        ?.let { it as? android.graphics.drawable.BitmapDrawable }?.bitmap
    if (photoViewData != null) androidx.compose.runtime.SideEffect {
        photoAnchor.source = if (sourceBitmap != null && !reducedMotion &&
            (contentScale == ContentScale.Crop || contentScale == ContentScale.Fit)
        ) PhotoOpenSource.capture(sharedUri, windowBounds, layoutSize, rootSize,
            sourceBitmap.height.toFloat() / sourceBitmap.width, contentScale == ContentScale.Crop,
        ) else null
    }
    val openGallery by rememberUpdatedState(newValue = {
        photoViewData?.let { gallery ->
            context.openPhotoViewer(gallery, photoAnchor, sourceBitmap, reducedMotion)
        }
    })

    if (enablePreview) {
        PreviewImage(
            imageUri = sharedUri,
            show = previewVisible,
            layoutSizeProvider = { layoutSize },
            layoutOffsetProvider = { layoutOffset },
            imageAspectRatioProvider = { imageAspectRatio },
            imageAspectRatioHint = aspectRatioHint,
            originImageUri = photoViewData?.data?.originUrl?.let(::normalizedTiebaImageUri),
            onDismiss = { previewVisible = false }
        )
    }

    Box(
        modifier = Modifier
            .pointerInput(enableClick, shouldLoad, photoViewData != null) {
                if (enableClick) {
                    detectTapGestures(
                        onLongPress = {
                            if (enablePreview) {
                                previewVisible = true
                            }
                        },
                        onTap = {
                            if (!shouldLoad) {
                                shouldLoad = true
                            } else if (photoViewData != null) {
                                openGallery()
                            } else if (enablePreview) {
                                previewVisible = true
                            }
                        }
                    )
                }
            }
            .then(modifier)
    ) {
        if (showImagePlaceholder) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colors.onSurface.copy(alpha = 0.06f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.result is DisplayResult.Error) {
                        Icons.Rounded.BrokenImage
                    } else {
                        Icons.Rounded.Image
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colors.onSurface.copy(alpha = 0.24f),
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        AsyncImage(
            request = request,
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged {
                    layoutSize = it
                }
                .onGloballyPositioned {
                    layoutOffset = it.positionInWindow()
                    windowBounds = it.boundsInWindow()
                    rootSize = it.findRootCoordinates().size
                },
            contentDescription = contentDescription,
            contentScale = contentScale,
            alignment = alignment,
            state = state,
        )
        val animated = when (val result = state.result) {
            is DisplayResult.Success -> result.drawable is android.graphics.drawable.Animatable
            is DisplayResult.Error -> false
            else -> isAnimated
        }
        if (animated) {
            Text(
                stringResource(R.string.media_animated_label),
                modifier = Modifier.align(Alignment.TopEnd).padding(5.dp)
                    .background(ComposeColor.Black.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                style = MaterialTheme.typography.caption,
                color = ComposeColor.White,
            )
        }
    }
}

@Composable
fun NetworkImage(
    imageUriProvider: () -> String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    photoViewDataProvider: (() -> PhotoViewData)? = null,
    contentScale: ContentScale = ContentScale.Fit,
    skipNetworkCheck: Boolean = false,
    enablePreview: Boolean = false,
) {
    val imageUri by rememberUpdatedState(newValue = imageUriProvider())
    val photoViewData by rememberUpdatedState(newValue = photoViewDataProvider?.invoke())

    NetworkImage(
        imageUri = imageUri,
        contentDescription = contentDescription,
        modifier = modifier,
        photoViewData = photoViewData,
        contentScale = contentScale,
        skipNetworkCheck = skipNetworkCheck,
        enablePreview = enablePreview
    )
}
