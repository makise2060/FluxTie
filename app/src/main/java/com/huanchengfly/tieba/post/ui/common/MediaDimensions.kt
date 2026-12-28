package com.huanchengfly.tieba.post.ui.common

internal data class MediaDimensions(val width: Int, val height: Int) {
    val aspectRatio: Float
        get() = if (width > 0 && height > 0) (width.toFloat() / height).coerceIn(0.06f, 16f) else 16f / 9f
}

internal fun postImageDimensions(width: Int, height: Int, legacySize: String): MediaDimensions {
    if (width > 0 && height > 0) return MediaDimensions(width, height)
    val dimensions = legacySize.split(',', limit = 3)
    val legacyWidth = dimensions.getOrNull(0)?.trim()?.toIntOrNull() ?: 0
    val legacyHeight = dimensions.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
    return if (legacyWidth > 0 && legacyHeight > 0) MediaDimensions(legacyWidth, legacyHeight) else MediaDimensions(0, 0)
}
