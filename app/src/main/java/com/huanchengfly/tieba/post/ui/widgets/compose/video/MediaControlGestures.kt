package com.huanchengfly.tieba.post.ui.widgets.compose.video

import android.os.Parcelable
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.ui.widgets.compose.video.util.getDurationString
import kotlinx.parcelize.Parcelize
import java.util.Objects
import kotlin.math.abs

/**
 * 统一视频手势底幕（单击显隐控制栏、双击左右快退/快进或中间播停、水平滑动调节进度）。
 *
 * 位于控制按钮之下、始终挂载（不随 controlsVisible 销毁），且水平拖动期间不调用 pause()，
 * 避免此前「一滑就暂停 → 弹控制栏 → 手势层被卸载」的自毁链路（issue #55）。
 */
@Composable
fun MediaControlGestures(
    modifier: Modifier = Modifier
) {
    val controller = LocalVideoPlayerController.current
    val controlsEnabled by controller.collect { controlsEnabled }
    val gesturesEnabled by controller.collect { gesturesEnabled }

    if (controlsEnabled && gesturesEnabled) {
        GestureBox(modifier = modifier)
    }
}

/**
 * 手势视觉浮层（水平拖动进度预览胶囊 + 双击快进/快退反馈图标），
 * 作为正规 Composable 叠在控制栏之上，不拦截触摸事件。
 */
@Composable
fun MediaControlGestureOverlays(
    modifier: Modifier = Modifier
) {
    val controller = LocalVideoPlayerController.current
    val quickSeekDirection by controller.collect { quickSeekAction.direction }
    val draggingProgress by controller.collect { draggingProgress }
    val duration by controller.collect { duration }

    Box(modifier = modifier) {
        QuickSeekOverlay(
            quickSeekDirection = quickSeekDirection,
            onAnimationEnd = {
                controller.setQuickSeekAction(QuickSeekAction.none())
            },
        )
        if (draggingProgress != null && duration > 0L) {
            DraggingProgressOverlay(
                draggingProgress = draggingProgress!!,
                duration = duration,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
fun GestureBox(modifier: Modifier = Modifier) {
    val controller = LocalVideoPlayerController.current

    Box(
        modifier = modifier
            .fillMaxSize()
            // 单击 / 双击独立 pointerInput，避免与水平拖拽并发抢占同一 PointerInputScope
            .pointerInput(controller) {
                detectTapGestures(
                    onTap = {
                        if (controller.currentState { it.controlsVisible }) {
                            controller.hideControls()
                        } else {
                            controller.showControls()
                        }
                    },
                    onDoubleTap = { doubleTapPosition ->
                        when {
                            doubleTapPosition.x < size.width * 0.35f -> {
                                controller.quickSeekRewind()
                            }

                            doubleTapPosition.x > size.width * 0.65f -> {
                                controller.quickSeekForward()
                            }

                            else -> {
                                controller.togglePlaying()
                            }
                        }
                    },
                )
            }
            // 水平滑动调节播放进度（常规左右 24dp、横屏全屏左右 40dp 侧边防误触区）
            .pointerInput(controller) {
                val defaultGuardPx = 24.dp.toPx()
                val landscapeFullScreenGuardPx = 40.dp.toPx()
                var dragActive = false
                var startPosition = 0L
                var duration = 0L
                var accumulatedDx = 0f
                var targetTime = 0L

                detectHorizontalDragGestures(
                    onDragStart = { startOffset ->
                        val width = size.width.toFloat()
                        val height = size.height.toFloat()
                        val isLandscapeFullScreen = controller.currentState { it.isFullScreen } && width > height
                        val edgeGuardPx = if (isLandscapeFullScreen) landscapeFullScreenGuardPx else defaultGuardPx
                        val inEdgeZone = startOffset.x < edgeGuardPx || startOffset.x > (width - edgeGuardPx)
                        val curDuration = controller.currentState { it.duration }
                        if (inEdgeZone || curDuration <= 1_000L || width <= 0f) {
                            dragActive = false
                            return@detectHorizontalDragGestures
                        }
                        dragActive = true
                        startPosition = controller.currentState { it.currentPosition }
                        duration = curDuration
                        accumulatedDx = 0f
                        targetTime = startPosition
                        controller.setDraggingProgress(
                            DraggingProgress(
                                finalTime = startPosition.toFloat(),
                                diffTime = 0f,
                            )
                        )
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (!dragActive) return@detectHorizontalDragGestures
                        if (change.positionChange() != androidx.compose.ui.geometry.Offset.Zero) {
                            change.consume()
                        }
                        accumulatedDx += dragAmount
                        val width = size.width.toFloat().coerceAtLeast(1f)
                        // 全宽滑动对应 min(视频总长, 90秒)，短视频精准、长视频高效
                        val spanMs = minOf(duration.toFloat(), 90_000f)
                        val rawTarget = (startPosition + spanMs * accumulatedDx / width)
                            .coerceIn(0f, duration.toFloat())
                        targetTime = rawTarget.toLong()
                        val diff = rawTarget - startPosition
                        controller.setDraggingProgress(
                            DraggingProgress(
                                finalTime = rawTarget,
                                diffTime = diff,
                            )
                        )
                    },
                    onDragEnd = {
                        if (dragActive) {
                            controller.seekTo(targetTime)
                            controller.setDraggingProgress(null)
                        }
                        dragActive = false
                    },
                    onDragCancel = {
                        if (dragActive) {
                            controller.setDraggingProgress(null)
                        }
                        dragActive = false
                    },
                )
            }
    )
}

@Composable
private fun QuickSeekOverlay(
    quickSeekDirection: QuickSeekDirection,
    onAnimationEnd: () -> Unit,
) {
    val alphaRewind = remember { Animatable(0f) }
    val alphaForward = remember { Animatable(0f) }

    LaunchedEffect(quickSeekDirection) {
        when (quickSeekDirection) {
            QuickSeekDirection.Rewind -> alphaRewind
            QuickSeekDirection.Forward -> alphaForward
            else -> null
        }?.let { animatable ->
            animatable.animateTo(1f)
            animatable.animateTo(0f)
            onAnimationEnd()
        }
    }

    Row(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            ShadowedIcon(
                Icons.Filled.FastRewind,
                modifier = Modifier
                    .alpha(alphaRewind.value)
                    .align(Alignment.Center)
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            ShadowedIcon(
                Icons.Filled.FastForward,
                modifier = Modifier
                    .alpha(alphaForward.value)
                    .align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun DraggingProgressOverlay(
    draggingProgress: DraggingProgress,
    duration: Long,
    modifier: Modifier = Modifier,
) {
    val progressRatio = (draggingProgress.finalTime / duration.coerceAtLeast(1L).toFloat())
        .coerceIn(0f, 1f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Text(
            text = "${getDurationString(draggingProgress.finalTime.toLong(), false)} / ${getDurationString(duration, false)}",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
        val sign = if (draggingProgress.diffTime < 0f) "-" else "+"
        val deltaSeconds = (abs(draggingProgress.diffTime) / 1000f).toInt()
        Text(
            text = "$sign${deltaSeconds}s",
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
        LinearProgressIndicator(
            progress = progressRatio,
            color = MaterialTheme.colors.primary,
            backgroundColor = Color.White.copy(alpha = 0.3f),
            modifier = Modifier
                .width(120.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp)),
        )
    }
}

@Parcelize
data class DraggingProgress(
    val finalTime: Float,
    val diffTime: Float
) : Parcelable {
    val progressText: String
        get() = "${getDurationString(finalTime.toLong(), false)} " +
                "[${if (diffTime < 0) "-" else "+"}${
                    getDurationString(
                        abs(diffTime.toLong()),
                        false
                    )
                }]"
}

enum class QuickSeekDirection {
    None,
    Rewind,
    Forward
}

@Parcelize
data class QuickSeekAction(
    val direction: QuickSeekDirection
) : Parcelable {
    // Each action is unique
    override fun equals(other: Any?): Boolean {
        return false
    }

    override fun hashCode(): Int {
        return Objects.hash(direction)
    }

    companion object {
        fun none() = QuickSeekAction(QuickSeekDirection.None)
        fun forward() = QuickSeekAction(QuickSeekDirection.Forward)
        fun rewind() = QuickSeekAction(QuickSeekDirection.Rewind)
    }
}