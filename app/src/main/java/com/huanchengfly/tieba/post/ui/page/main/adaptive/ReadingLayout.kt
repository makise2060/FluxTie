package com.huanchengfly.tieba.post.ui.page.main.adaptive

enum class ReadingShape { Narrow, Portrait, ShortLandscape, Wide, Book, Tabletop }

data class ReadingFold(val start: Float, val end: Float, val horizontal: Boolean = false)

data class ReadingLayout(
    val shape: ReadingShape,
    val listWidth: Float,
    val detailWidth: Float = 0f,
    val gap: Float = 0f,
    val leadingSpace: Float = 0f,
    val minListWidth: Float = DEFAULT_MIN_LIST_WIDTH,
    val maxListWidth: Float = DEFAULT_MAX_LIST_WIDTH,
    val isFoldAligned: Boolean = false,
) {
    val split: Boolean get() = detailWidth > 0f
}

internal const val DEFAULT_LIST_WIDTH = 380f
internal const val DEFAULT_MIN_LIST_WIDTH = 320f
internal const val DEFAULT_MAX_LIST_WIDTH = 520f
internal const val DEFAULT_MIN_DETAIL_WIDTH = 400f
internal const val COLLAPSE_LIST_BELOW_DP = 200f
internal const val SPLIT_DIVIDER_GAP_DP = 1f

/**
 * 主从双栏布局纯函数计算：
 * - 优先识别折叠屏 Tabletop（水平折痕单栏）与 Book（垂直折痕沿物理铰链分栏）；
 * - 矮窗（height < 480dp，典型手机横屏）永不分栏，防压缩内容；
 * - 常规宽屏：可用宽 >= minSplitWidth（默认 740dp，确保 840dp 展开窗口扣除 88dp 悬浮 Rail 后仍可流畅分栏）时分栏；
 * - 支持用户拖拽记忆的 preferredListWidth，且动态保障右栏至少拥有 DEFAULT_MIN_DETAIL_WIDTH。
 */
internal fun readingLayout(
    width: Float,
    height: Float,
    fold: ReadingFold? = null,
    preferredListWidth: Float = 0f,
    allowSplit: Boolean = true,
    minSplitWidth: Float = 740f,
    minSplitHeight: Float = 480f,
    gapDp: Float = 12f,
): ReadingLayout {
    val available = width.takeIf { it.isFinite() && it > 0f } ?: 0f
    if (!allowSplit) return ReadingLayout(ReadingShape.Portrait, available)
    if (fold?.horizontal == true) return ReadingLayout(ReadingShape.Tabletop, available)
    if (fold != null && fold.start in 0f..available && fold.end in fold.start..available) {
        val left = fold.start
        val right = available - fold.end
        if (left >= 300f && right >= 350f && height >= 380f) {
            return ReadingLayout(
                shape = ReadingShape.Book,
                listWidth = left,
                detailWidth = right,
                gap = fold.end - fold.start,
                minListWidth = left,
                maxListWidth = left,
                isFoldAligned = true,
            )
        }
        return if (left >= right) ReadingLayout(ReadingShape.Book, left)
        else ReadingLayout(ReadingShape.Book, right, leadingSpace = fold.end)
    }
    if (available < 480f) return ReadingLayout(ReadingShape.Narrow, available)
    if (height < minSplitHeight && available > height) return ReadingLayout(ReadingShape.ShortLandscape, available)
    if (available < minSplitWidth) return ReadingLayout(ReadingShape.Portrait, available)

    val safeGap = gapDp.coerceAtLeast(1f)
    val dynamicMaxList = (available - safeGap - DEFAULT_MIN_DETAIL_WIDTH)
        .coerceIn(DEFAULT_MIN_LIST_WIDTH, DEFAULT_MAX_LIST_WIDTH)
    val baseListWidth = if (preferredListWidth > 0f) {
        preferredListWidth
    } else {
        (available * 0.38f).coerceIn(340f, DEFAULT_LIST_WIDTH.coerceAtLeast(420f))
    }
    val listWidth = baseListWidth.coerceIn(DEFAULT_MIN_LIST_WIDTH, dynamicMaxList)
    val detailWidth = (available - listWidth - safeGap).coerceAtLeast(0f)
    return ReadingLayout(
        shape = ReadingShape.Wide,
        listWidth = listWidth,
        detailWidth = detailWidth,
        gap = safeGap,
        minListWidth = DEFAULT_MIN_LIST_WIDTH,
        maxListWidth = dynamicMaxList,
        isFoldAligned = false,
    )
}
