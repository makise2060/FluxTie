package com.huanchengfly.tieba.post.ui.page.settings.custom

import kotlin.math.roundToInt

internal object FontScalePolicy {
    const val MIN_SCALE = 0.8f
    const val MAX_SCALE = 1.3f
    const val STEP = 0.05f
    const val LAST_POSITION = 10
    const val DEFAULT_POSITION = 4

    fun position(scale: Float): Int = if (scale.isFinite()) ((scale - MIN_SCALE) / STEP).roundToInt().coerceIn(0, LAST_POSITION) else DEFAULT_POSITION
    fun scale(position: Int): Float = MIN_SCALE + position.coerceIn(0, LAST_POSITION) * STEP
}
