package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * 页面级边缘侧滑返回：
 * - 三键/两键导航下直接兜底系统返回手势缺失；
 * - 系统手势导航下，系统接管边缘手势时会取消当前触摸序列（Compose 指针协程被取消），
 *   不会与本手势叠加触发双次弹栈。
 */
@Composable
fun Modifier.edgeSwipeBack(
    enabled: Boolean = true,
    edgeWidth: Dp = 24.dp,
    threshold: Dp = 72.dp,
    onBack: () -> Unit,
): Modifier {
    val density = LocalDensity.current
    val edgePx = with(density) { edgeWidth.toPx() }
    val thresholdPx = with(density) { threshold.toPx() }
    val currentOnBack by rememberUpdatedState(onBack)
    return this.then(
        Modifier.pointerInput(enabled, edgePx, thresholdPx) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val startX = down.position.x
                val fromLeft = startX <= edgePx
                val fromRight = startX >= size.width - edgePx
                if (!fromLeft && !fromRight) return@awaitEachGesture

                val pointerId = down.id
                var totalDx = 0f
                var totalDy = 0f
                var triggered = false
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == pointerId }
                    if (change == null || !change.pressed) {
                        if (!triggered &&
                            ((fromLeft && totalDx >= thresholdPx) ||
                                    (fromRight && totalDx <= -thresholdPx))
                        ) {
                            triggered = true
                            currentOnBack()
                        }
                        break
                    }
                    val delta = change.positionChange()
                    totalDx += delta.x
                    totalDy += delta.y
                    // 纵向拖动优先让给列表滚动，避免影响上下滑
                    if (abs(totalDy) > abs(totalDx) && abs(totalDy) > viewConfiguration.touchSlop) {
                        break
                    }
                    if (abs(totalDx) > viewConfiguration.touchSlop) {
                        change.consume()
                    }
                }
            }
        }
    )
}
