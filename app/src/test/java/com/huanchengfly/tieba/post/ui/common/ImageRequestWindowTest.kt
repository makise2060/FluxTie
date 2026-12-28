package com.huanchengfly.tieba.post.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageRequestWindowTest {
    @Test
    fun reusesOnlyKnownUnmodifiedStableImagePaths() {
        val path = "/forum/pic/item/" + "a".repeat(40) + ".jpg"
        assertEquals("https://tiebapic.baidu.com$path", normalizedTiebaImageUri("HTTPS://TIEBAPIC.BAIDU.COM:443$path#top"))
        val sized = "https://tiebapic.baidu.com$path?size=small"
        assertEquals(sized, normalizedTiebaImageUri(sized))
        assertFalse(canWarmImage("https://tiebapic.baidu.com.example.test$path"))
        assertFalse(canWarmImage("https://x@tiebapic.baidu.com$path"))
        assertTrue(canWarmImage(sized))
    }

    @Test
    fun tracksTheVisibleRangeAndAtMostSixLaterEntries() {
        assertEquals(2..11, imageRequestWindow(2, 5, 50))
        assertEquals(2..6, imageRequestWindow(2, 5, 7))
        assertEquals(3..6, imageRequestWindow(3, 5, 7, lookAhead = 1))
        assertTrue(imageRequestWindow(2, 5, 0).isEmpty())
    }

    @Test
    fun waitsForAnActualHorizontalEdgeDragAndIgnoresPinch() {
        val swipe = ZoomEdgeSwipe(60f)
        swipe.add(-90f, 4f, atEdge = false)
        assertEquals(0, swipe.pageDelta())
        swipe.add(-40f, 4f, atEdge = true)
        assertEquals(0, swipe.pageDelta())
        swipe.add(-25f, 3f, atEdge = true)
        assertEquals(1, swipe.pageDelta())
        swipe.cancel()
        assertEquals(0, swipe.pageDelta())
        val vertical = ZoomEdgeSwipe(60f)
        vertical.add(80f, 100f, atEdge = true)
        assertEquals(0, vertical.pageDelta())
    }
}
