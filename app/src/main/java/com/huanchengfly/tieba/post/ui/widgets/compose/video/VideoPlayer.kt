package com.huanchengfly.tieba.post.ui.widgets.compose.video

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.material.AlertDialog
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.github.panpf.sketch.compose.AsyncImage
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.widgets.compose.video.util.getDurationString
import com.huanchengfly.tieba.post.utils.VideoSaveFailure
import com.huanchengfly.tieba.post.utils.VideoSavePolicy

internal val LocalVideoPlayerController =
    compositionLocalOf<DefaultVideoPlayerController> { error("VideoPlayerController is not initialized") }

@Composable
fun rememberVideoPlayerController(
    source: VideoPlayerSource? = null,
    thumbnailUrl: String? = null,
    fullScreenModeChangedListener: OnFullScreenModeChangedListener? = null,
    playWhenReady: Boolean = false,
): VideoPlayerController {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    return rememberSaveable(
        context, coroutineScope,
        saver = object : Saver<DefaultVideoPlayerController, VideoPlayerState> {
            override fun restore(value: VideoPlayerState): DefaultVideoPlayerController {
                return DefaultVideoPlayerController(
                    context = context,
                    initialState = value.copy(isPlaying = playWhenReady),
                    coroutineScope = coroutineScope,
                    fullScreenModeChangedListener = fullScreenModeChangedListener
                ).apply {
                    source?.let { setSource(it) }
                }
            }

            override fun SaverScope.save(value: DefaultVideoPlayerController): VideoPlayerState {
                return value.currentState { it }
            }
        },
        init = {
            DefaultVideoPlayerController(
                context = context,
                initialState = VideoPlayerState(
                    thumbnailUrl = thumbnailUrl,
                    isPlaying = playWhenReady
                ),
                coroutineScope = coroutineScope,
                fullScreenModeChangedListener = fullScreenModeChangedListener
            ).apply {
                source?.let { setSource(it) }
            }
        }
    )
}

@Composable
fun VideoPlayer(
    videoPlayerController: VideoPlayerController,
    modifier: Modifier = Modifier,
    controlsEnabled: Boolean = true,
    gesturesEnabled: Boolean = true,
    backgroundColor: Color = Color.Black
) {
    require(videoPlayerController is DefaultVideoPlayerController) {
        "Use [rememberVideoPlayerController] to create an instance of [VideoPlayerController]"
    }

    SideEffect {
        videoPlayerController.videoPlayerBackgroundColor = backgroundColor.value.toInt()
        videoPlayerController.enableControls(controlsEnabled)
        videoPlayerController.enableGestures(gesturesEnabled)
    }

//    DisposableEffect(Unit) {
//        videoPlayerController.initialize()
//        onDispose {
//            videoPlayerController.release()
//        }
//    }
    LaunchedEffect(Unit) { videoPlayerController.initialize() }
    CompositionLocalProvider(
        LocalContentColor provides Color.White,
        LocalVideoPlayerController provides videoPlayerController
    ) {
        val startedPlay by videoPlayerController.collect { startedPlay || playbackState != PlaybackState.IDLE }
        val aspectRatio by videoPlayerController.collect { videoSize.first / videoSize.second }
        val supportFullScreen =
            remember(videoPlayerController) { videoPlayerController.supportFullScreen() }

        if (supportFullScreen) {
            val isFullScreen by videoPlayerController.collect { isFullScreen }

            BackHandler(enabled = isFullScreen) {
                Log.i("VideoPlayer", "handleBackPress")
                videoPlayerController.toggleFullScreen()
            }
        }

        Box(
            modifier = Modifier
                .background(color = backgroundColor)
                .fillMaxSize()
                .then(modifier)
        ) {
            if (startedPlay) {
                PlayerSurface(
                    modifier = Modifier
                        .aspectRatio(aspectRatio.takeUnless { it.isNaN() || it == 0f } ?: 2f)
                        .align(Alignment.Center)
                ) {
                    videoPlayerController.playerViewAvailable(it)
                }

                MediaController()
            } else {
                val thumbnailUrl by videoPlayerController.collect { thumbnailUrl }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    if (thumbnailUrl != null) {
                        AsyncImage(
                            imageUri = thumbnailUrl,
                            contentDescription = stringResource(id = R.string.desc_video),
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    IconButton(onClick = { videoPlayerController.play() }) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(id = R.string.btn_play),
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }
            }
            VideoSaveDialogHost(videoPlayerController)
        }
    }
}

@Composable
fun BoxScope.MediaController() {
    val videoPlayerController = LocalVideoPlayerController.current

    // 手势底幕置于最底层：控制栏显隐状态下均可单击切换、双击快进/快退与水平滑动调进度，
    // 顶部按钮与底部 SeekBar 叠在其上方正常拦截各自的点击/拖拽
    MediaControlGestures(modifier = Modifier.matchParentSize())

    MediaControlButtons(
        modifier = Modifier.matchParentSize()
    )

    val controlsVisible by videoPlayerController.collect { controlsVisible }
    val isFullScreen by videoPlayerController.collect { isFullScreen }

    BoxWithConstraints(modifier = Modifier.matchParentSize()) {
        val isLandscapeFullScreen = isFullScreen && maxWidth > maxHeight

        if (controlsVisible) {
            // 横屏全屏：将保存/辅助按钮移至右上角（带挖孔与防误触边距），把底部还给视频画面
            if (isLandscapeFullScreen && videoPlayerController.canSaveVideo()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.End + WindowInsetsSides.Top))
                        .statusBarsPadding()
                        .padding(top = 12.dp, end = 40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SaveVideoButton()
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isLandscapeFullScreen) {
                            Modifier
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                                    )
                                )
                                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                                .padding(horizontal = 40.dp, vertical = 6.dp)
                        } else {
                            Modifier.padding(vertical = 8.dp)
                        }
                    )
                    .align(Alignment.BottomCenter),
            ) {
                if (isFullScreen) {
                    ProgressIndicator(
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!isLandscapeFullScreen) {
                        Spacer(modifier = Modifier.width(16.dp))
                    }
                    PositionAndDuration()
                    Spacer(modifier = Modifier.weight(1f))
                    if (!isLandscapeFullScreen && videoPlayerController.canSaveVideo()) {
                        SaveVideoButton()
                    }
                    if (videoPlayerController.supportFullScreen()) {
                        FullScreenButton()
                    }
                }
            }
        }
        if (!isFullScreen || !controlsVisible) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = 12.dp)
            ) {
                ProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    MediaControlGestureOverlays(modifier = Modifier.matchParentSize())
}

@Composable
fun PositionAndDuration(
    modifier: Modifier = Modifier
) {
    val controller = LocalVideoPlayerController.current

    val positionText by controller.collect {
        getDurationString(draggingProgress?.finalTime?.toLong() ?: currentPosition, false)
    }
    val durationText by controller.collect {
        getDurationString(duration, false)
    }

    Text(
        "$positionText/$durationText",
        style = TextStyle(
            shadow = Shadow(
                blurRadius = 8f,
                offset = Offset(2f, 2f)
            )
        ),
        modifier = modifier
    )
}

@Composable
private fun FullScreenButton() {
    val videoPlayerController = LocalVideoPlayerController.current
    val isFullScreen by videoPlayerController.collect { isFullScreen }
    val icon = if (isFullScreen) {
        Icons.Rounded.FullscreenExit
    } else {
        Icons.Rounded.Fullscreen
    }
    Box(
        modifier = Modifier
            .padding(8.dp)
            .clickable(
                indication = LocalIndication.current,
                interactionSource = remember { MutableInteractionSource() }
            ) {
                videoPlayerController.toggleFullScreen()
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = stringResource(id = R.string.btn_full_screen)
        )
    }
}

@Composable
private fun SaveVideoButton() {
    val controller = LocalVideoPlayerController.current
    val saveState by controller.videoSaveState.collectAsState()
    IconButton(
        onClick = { controller.startVideoSave() },
        enabled = saveState !is VideoSaveState.Downloading,
    ) {
        Icon(
            imageVector = Icons.Rounded.Download,
            contentDescription = stringResource(id = R.string.video_save_action)
        )
    }
}

@Composable
private fun VideoSaveDialogHost(controller: DefaultVideoPlayerController) {
    val saveState by controller.videoSaveState.collectAsState()
    when (val state = saveState) {
        VideoSaveState.Idle -> Unit
        is VideoSaveState.Downloading -> VideoSaveProgressDialog(
            state = state,
            onCancel = { controller.cancelVideoSave() },
        )

        is VideoSaveState.Failed -> VideoSaveFailedDialog(
            state = state,
            onRetry = { controller.startVideoSave() },
            onDismiss = { controller.dismissVideoSaveResult() },
        )
    }
}

@Composable
private fun VideoSaveProgressDialog(
    state: VideoSaveState.Downloading,
    onCancel: () -> Unit,
) {
    val percent = VideoSavePolicy.progressPercent(state.bytesRead, state.totalBytes)
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(text = stringResource(id = R.string.video_save_saving_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (percent != null) {
                    Text(
                        text = stringResource(id = R.string.video_save_progress_percent, percent),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colors.primary,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = percent / 100f,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            id = R.string.video_save_progress_bytes,
                            VideoSavePolicy.formatByteCount(state.bytesRead),
                            VideoSavePolicy.formatByteCount(state.totalBytes),
                        ),
                        fontSize = 12.sp,
                        color = MaterialTheme.colors.onSurface.copy(alpha = 0.6f),
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(
                            id = R.string.video_save_progress_unknown,
                            VideoSavePolicy.formatByteCount(state.bytesRead),
                        ),
                        fontSize = 12.sp,
                        color = MaterialTheme.colors.onSurface.copy(alpha = 0.6f),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onCancel) {
                Text(text = stringResource(id = R.string.button_cancel))
            }
        },
        properties = DialogProperties(dismissOnClickOutside = false),
    )
}

@Composable
private fun VideoSaveFailedDialog(
    state: VideoSaveState.Failed,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val retryable = VideoSavePolicy.isRetryable(state.reason)
    val dismissButton: (@Composable () -> Unit)? = if (retryable) {
        {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.button_ok))
            }
        }
    } else {
        null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.video_save_failed_title)) },
        text = { Text(text = videoSaveFailureMessage(state)) },
        confirmButton = {
            if (retryable) {
                TextButton(onClick = onRetry) {
                    Text(text = stringResource(id = R.string.button_retry))
                }
            } else {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(id = R.string.button_ok))
                }
            }
        },
        dismissButton = dismissButton,
    )
}

@Composable
private fun videoSaveFailureMessage(state: VideoSaveState.Failed): String {
    return when (state.reason) {
        VideoSaveFailure.UNSUPPORTED_URL -> stringResource(id = R.string.video_save_error_unsupported_url)
        VideoSaveFailure.UNSUPPORTED_STREAM -> stringResource(id = R.string.video_save_error_unsupported_stream)
        VideoSaveFailure.UNSUPPORTED_CONTENT -> stringResource(id = R.string.video_save_error_unsupported_content)
        VideoSaveFailure.PERMISSION_DENIED -> stringResource(id = R.string.video_save_error_permission_denied)
        VideoSaveFailure.NETWORK -> stringResource(id = R.string.video_save_error_network)
        VideoSaveFailure.HTTP -> {
            val code = state.httpCode
            if (code != null) {
                stringResource(id = R.string.video_save_error_http, code)
            } else {
                stringResource(id = R.string.video_save_error_network)
            }
        }

        VideoSaveFailure.EMPTY -> stringResource(id = R.string.video_save_error_empty)
        VideoSaveFailure.INCOMPLETE -> stringResource(id = R.string.video_save_error_incomplete)
        VideoSaveFailure.STORAGE -> stringResource(id = R.string.video_save_error_storage)
        VideoSaveFailure.UNKNOWN -> stringResource(id = R.string.video_save_error_unknown)
    }
}
