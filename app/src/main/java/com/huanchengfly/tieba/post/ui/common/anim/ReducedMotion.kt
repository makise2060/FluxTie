package com.huanchengfly.tieba.post.ui.common.anim

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlin.math.roundToInt

/** 「减弱动态效果」偏好的 DataStore 显式 key（默认关闭）。 */
const val KEY_REDUCED_MOTION = "reduced_motion"

/**
 * 动效策略：把用户偏好与系统动画开关合并为最终是否减弱动态效果。
 *
 * 用户开启「减弱动态效果」或系统关闭动画（动画时长缩放为 0）时减弱；
 * 否则沿用 [MotionTokens] 的正常动效。系统动画只读，不改写系统设置。
 */
object ReducedMotionPolicy {
    fun shouldReduceMotion(userEnabled: Boolean, systemAnimationsEnabled: Boolean): Boolean =
        userEnabled || !systemAnimationsEnabled

    /**
     * 减弱动效时的过渡时长：压缩到约五分之一（至少 1ms）；
     * 正常模式返回原时长（沿用 MotionTokens 口径）。
     */
    fun reducedDurationMillis(baseMillis: Int, reducedMotion: Boolean): Int =
        if (reducedMotion) maxOf(1, (baseMillis * 0.2f).roundToInt()) else baseMillis
}

/** 当前是否处于「减弱动态效果」状态（用户偏好 或 系统关闭动画）。 */
val LocalReducedMotion = compositionLocalOf { false }

/** 读取系统动画时长缩放是否为 0（只读系统设置）。 */
fun isSystemAnimationsEnabled(context: Context): Boolean {
    val scale = Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    )
    return scale > 0f
}

/** 监听系统动画时长缩放变化，返回系统动画是否启用。 */
@Composable
fun rememberSystemAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember(context) { mutableStateOf(isSystemAnimationsEnabled(context)) }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                enabled = isSystemAnimationsEnabled(context)
            }
        }
        context.contentResolver.registerContentObserver(
            Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
            false,
            observer
        )
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    return enabled
}
