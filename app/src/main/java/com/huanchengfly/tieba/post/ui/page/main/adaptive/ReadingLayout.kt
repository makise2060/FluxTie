package com.huanchengfly.tieba.post.ui.page.main.adaptive

internal enum class ReadingShape { Narrow, Portrait, ShortLandscape, Wide, Book, Tabletop }

internal data class ReadingFold(val start: Float, val end: Float, val horizontal: Boolean = false)

internal data class ReadingLayout(
    val shape: ReadingShape,
    val listWidth: Float,
    val detailWidth: Float = 0f,
    val gap: Float = 0f,
    val leadingSpace: Float = 0f,
) {
    val split: Boolean get() = detailWidth > 0f
}

internal fun readingLayout(width: Float, height: Float, fold: ReadingFold? = null): ReadingLayout {
    val available = width.takeIf { it.isFinite() && it > 0f } ?: 0f
    if (fold?.horizontal == true) return ReadingLayout(ReadingShape.Tabletop, available)
    if (fold != null && fold.start in 0f..available && fold.end in fold.start..available) {
        val left = fold.start
        val right = available - fold.end
        if (left >= 300f && right >= 350f && height >= 380f) {
            return ReadingLayout(ReadingShape.Book, left, right, gap = fold.end - fold.start)
        }
        return if (left >= right) ReadingLayout(ReadingShape.Book, left)
        else ReadingLayout(ReadingShape.Book, right, leadingSpace = fold.end)
    }
    if (available < 480f) return ReadingLayout(ReadingShape.Narrow, available)
    if (height < 380f && available > height) return ReadingLayout(ReadingShape.ShortLandscape, available)
    if (available < 840f) return ReadingLayout(ReadingShape.Portrait, available)

    val listWidth = (available * 0.42f).coerceIn(340f, 500f)
    return ReadingLayout(ReadingShape.Wide, listWidth, available - listWidth - 12f, gap = 12f)
}
