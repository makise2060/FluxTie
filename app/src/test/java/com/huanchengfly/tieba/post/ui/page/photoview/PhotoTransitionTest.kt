package com.huanchengfly.tieba.post.ui.page.photoview

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.IntSize
import com.huanchengfly.tieba.post.models.LoadPicPageData
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.models.PicItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PhotoTransitionTest {
    @Test
    fun usesThePaintedThumbnailBoundsUntilFullScreenFit() {
        val source = PhotoOpenSource.capture(
            "https://imgsrc.baidu.com/photo.jpg", Rect(20f, 60f, 220f, 260f),
            IntSize(200, 200), IntSize(400, 800), ratio = 2f, crop = false,
        )
        assertNotNull(source)
        val layout = requireNotNull(source)
        assertEquals(Rect(70f, 60f, 170f, 260f), layout.frame(0f, 400, 800))
        assertEquals(Rect(0f, 0f, 400f, 800f), layout.frame(1f, 400, 800))
        assertFalse(layout.matchesViewport(800, 400))
    }

    @Test
    fun avoidsFlyingFromAClippedListItem() {
        assertNull(PhotoOpenSource.capture(
            "https://imgsrc.baidu.com/photo.jpg", Rect(0f, 0f, 200f, 40f),
            IntSize(200, 100), IntSize(400, 800), ratio = 2f, crop = true,
        ))
    }

    @Test
    fun coverThumbnailKeepsTheVisibleCropAtTheStart() {
        val bounds = Rect(20f, 60f, 220f, 260f)
        val source = requireNotNull(PhotoOpenSource.capture(
            "preview", bounds, IntSize(200, 200), IntSize(400, 800), ratio = 0.5f, crop = true,
        ))
        assertEquals(Rect(-80f, 60f, 320f, 260f), source.frame(0f, 400, 800))
        assertEquals(bounds, source.clipFrame(0f, 400, 800))
        assertEquals(source.frame(1f, 400, 800), source.clipFrame(1f, 400, 800))
    }

    @Test
    fun keepsFloorNavigationWhenTheGalleryRequestFails() {
        val origin = LoadPicPageData(1L, "测试吧", false, "pb", "image", 1, 21L, 123L, null)
        val item = PicItem("image", 1, "preview", "original", false, 0, postId = 123L, floor = 7)
        val data = PhotoViewData(origin, listOf(item), 0)
        val state = PhotoViewPartialChange.Init.Failure(data, IllegalStateException()).reduce(PhotoViewUiState())
        assertEquals(origin, state.loadPicPageData)
        assertEquals(123L, state.data.single().postId)
        assertEquals(7, state.data.single().floor)
        assertFalse(state.hasNext)
        assertFalse(state.hasPrev)
    }
}
