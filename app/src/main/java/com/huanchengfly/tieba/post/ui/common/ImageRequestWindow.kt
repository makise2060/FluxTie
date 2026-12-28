package com.huanchengfly.tieba.post.ui.common

import java.net.URI
import java.util.Locale

private val stableImagePath = Regex("/forum/pic/item/([0-9a-fA-F]{32,64})[.](jpg|jpeg|png|gif|webp)")
private val imageHosts = setOf("imgsrc.baidu.com", "tiebapic.baidu.com", "imgsa.baidu.com")

internal fun normalizedTiebaImageUri(value: String): String {
    val url = runCatching { URI(value) }.getOrNull() ?: return value
    val host = url.host?.lowercase(Locale.ROOT) ?: return value
    if (host !in imageHosts || !url.scheme.equals("https", true) || url.rawUserInfo != null ||
        (url.port != -1 && url.port != 443) || url.rawQuery != null || !stableImagePath.matches(url.rawPath.orEmpty())
    ) return value
    return "https://$host${url.rawPath}"
}

internal fun canWarmImage(value: String): Boolean {
    val url = runCatching { URI(value) }.getOrNull() ?: return false
    return url.scheme.equals("https", true) && url.host?.lowercase(Locale.ROOT) in imageHosts &&
        url.rawUserInfo == null && (url.port == -1 || url.port == 443)
}

internal fun imageRequestWindow(firstVisible: Int, lastVisible: Int, size: Int, lookAhead: Int = 6): IntRange {
    if (size <= 0 || firstVisible < 0 || lastVisible < firstVisible || firstVisible >= size) return IntRange.EMPTY
    val last = (lastVisible.toLong() + lookAhead.coerceIn(0, 6)).coerceAtMost((size - 1).toLong()).toInt()
    return firstVisible..last
}

internal class ZoomEdgeSwipe(private val threshold: Float) {
    private var horizontal = 0f
    private var vertical = 0f
    private var overscroll = 0f
    private var invalid = false

    fun cancel() { invalid = true }

    fun add(deltaX: Float, deltaY: Float, atEdge: Boolean) {
        horizontal += deltaX
        vertical += deltaY
        if (!atEdge) overscroll = 0f
        else if (overscroll * deltaX < 0f) overscroll = deltaX
        else overscroll += deltaX
    }

    fun pageDelta(): Int {
        if (invalid || kotlin.math.abs(overscroll) < threshold ||
            kotlin.math.abs(horizontal) <= kotlin.math.abs(vertical) * 1.4f || overscroll * horizontal <= 0f
        ) return 0
        return if (overscroll < 0f) 1 else -1
    }
}
