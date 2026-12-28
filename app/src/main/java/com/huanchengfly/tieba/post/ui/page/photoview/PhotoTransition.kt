package com.huanchengfly.tieba.post.ui.page.photoview

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.util.lerp
import com.github.panpf.sketch.compose.AsyncImage
import com.github.panpf.sketch.compose.rememberAsyncImageState
import com.github.panpf.sketch.request.Depth
import com.github.panpf.sketch.request.DisplayRequest
import com.github.panpf.sketch.request.DisplayResult
import com.huanchengfly.tieba.post.models.PhotoViewData
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal data class PhotoOpenSource(
    val uri: String,
    private val image: Rect,
    private val clip: Rect,
    private val windowWidth: Int,
    private val windowHeight: Int,
    private val heightOverWidth: Float,
) {
    fun matchesViewport(width: Int, height: Int): Boolean =
        abs(windowWidth - width) <= 2 && abs(windowHeight - height) <= 2

    fun frame(progress: Float, width: Int, height: Int): Rect {
        return image.interpolate(target(width, height), progress.coerceIn(0f, 1f))
    }

    fun clipFrame(progress: Float, width: Int, height: Int): Rect {
        return clip.interpolate(target(width, height), progress.coerceIn(0f, 1f))
    }

    private fun target(width: Int, height: Int): Rect {
        val targetWidth = min(width.toFloat(), height / heightOverWidth)
        val targetHeight = targetWidth * heightOverWidth
        val targetLeft = (width - targetWidth) / 2f
        val targetTop = (height - targetHeight) / 2f
        return Rect(targetLeft, targetTop, targetLeft + targetWidth, targetTop + targetHeight)
    }

    private fun Rect.interpolate(target: Rect, progress: Float): Rect = Rect(
        lerp(left, target.left, progress), lerp(top, target.top, progress),
        lerp(right, target.right, progress), lerp(bottom, target.bottom, progress),
    )

    companion object {
        fun capture(uri: String, bounds: Rect, size: IntSize, viewport: IntSize, ratio: Float, crop: Boolean): PhotoOpenSource? {
            if (uri.isBlank() || !ratio.isFinite() || ratio <= 0f || bounds.width <= 0f || bounds.height <= 0f ||
                abs(size.width - bounds.width) > 2f || abs(size.height - bounds.height) > 2f ||
                bounds.left < 0f || bounds.top < 0f || bounds.right > viewport.width || bounds.bottom > viewport.height
            ) return null
            val width = if (crop) max(bounds.width, bounds.height / ratio) else min(bounds.width, bounds.height / ratio)
            val height = width * ratio
            val image = Rect(bounds.center.x - width / 2f, bounds.center.y - height / 2f,
                bounds.center.x + width / 2f, bounds.center.y + height / 2f,
            )
            return PhotoOpenSource(uri, image, if (crop) bounds else image, viewport.width, viewport.height, ratio)
        }
    }
}

internal class PhotoAnchor {
    var source: PhotoOpenSource? = null
}

internal data class PhotoLaunchFrame(val source: PhotoOpenSource, val anchor: PhotoAnchor, val bitmap: Bitmap)

private const val EXTRA_PHOTO_TRANSITION_ID = "photo_transition_id"
internal const val EXTRA_PHOTO_NO_WINDOW_ANIMATION = "photo_no_window_animation"

private object PhotoLaunchFrames {
    private var nextId = 0L
    private var pending: Pair<Long, PhotoLaunchFrame>? = null

    @Synchronized
    fun put(frame: PhotoLaunchFrame): Long = (++nextId).also { pending = it to frame }

    @Synchronized
    fun take(id: Long): PhotoLaunchFrame? {
        val frame = pending?.takeIf { it.first == id }?.second ?: return null
        pending = null
        return frame
    }
}

internal fun Intent.takePhotoLaunchFrame(): PhotoLaunchFrame? = PhotoLaunchFrames.take(getLongExtra(EXTRA_PHOTO_TRANSITION_ID, 0L))

internal fun Context.openPhotoViewer(data: PhotoViewData, anchor: PhotoAnchor, bitmap: Bitmap?, reducedMotion: Boolean) {
    val frame = anchor.source?.let { source ->
        bitmap?.takeUnless { reducedMotion || it.isRecycled }?.let { PhotoLaunchFrame(source, anchor, it) }
    }
    val noWindowAnimation = frame != null || reducedMotion
    val intent = Intent(this, PhotoViewActivity::class.java)
        .putExtra(PhotoViewActivity.EXTRA_PHOTO_VIEW_DATA, data)
        .putExtra(EXTRA_PHOTO_NO_WINDOW_ANIMATION, noWindowAnimation)
    if (frame != null) intent.putExtra(EXTRA_PHOTO_TRANSITION_ID, PhotoLaunchFrames.put(frame))
    val options = if (noWindowAnimation) ActivityOptions.makeCustomAnimation(this, 0, 0).toBundle() else null
    try {
        startActivity(intent, options)
    } catch (error: RuntimeException) {
        intent.takePhotoLaunchFrame()
        throw error
    }
}

@Composable
internal fun PhotoTransitionThumbnail(
    uri: String,
    modifier: Modifier = Modifier,
    crop: Boolean = false,
    onAvailability: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val request = remember(context, uri, crop) {
        DisplayRequest(context, uri) {
            depth(Depth.LOCAL)
            if (crop) resizeSize(480, 480)
        }
    }
    val state = rememberAsyncImageState()
    LaunchedEffect(state.result) {
        when (state.result) {
            is DisplayResult.Success -> onAvailability(true)
            is DisplayResult.Error -> onAvailability(false)
            else -> Unit
        }
    }
    AsyncImage(
        request = request, contentDescription = null, modifier = modifier.clipToBounds(),
        contentScale = if (crop) ContentScale.Crop else ContentScale.Fit, state = state,
    )
}

@Composable
internal fun PhotoFlight(bitmap: ImageBitmap, source: PhotoOpenSource, progress: () -> Float, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val fraction = progress()
        val width = size.width.roundToInt()
        val height = size.height.roundToInt()
        val frame = source.frame(fraction, width, height)
        val clip = source.clipFrame(fraction, width, height)
        clipRect(clip.left, clip.top, clip.right, clip.bottom) {
            drawImage(
                image = bitmap,
                dstOffset = IntOffset(frame.left.roundToInt(), frame.top.roundToInt()),
                dstSize = IntSize(frame.width.roundToInt().coerceAtLeast(1), frame.height.roundToInt().coerceAtLeast(1)),
            )
        }
    }
}
