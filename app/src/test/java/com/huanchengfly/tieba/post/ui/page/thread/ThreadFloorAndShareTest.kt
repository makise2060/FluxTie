package com.huanchengfly.tieba.post.ui.page.thread

import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.pbPage.PbPageResponse
import com.huanchengfly.tieba.post.api.models.protos.pbPage.PbPageResponseData
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadFloorAndShareTest {
    @Test
    fun timelineMapsBothContinuousAndSparseFloors() {
        val full = ThreadFloorRange(maxFloor = 1876)
        assertEquals(1876, full.floorAt(full.lastIndex))
        assertEquals(299, full.indexOf(300))

        val filtered = ThreadFloorRange(1876, persistentListOf(1, 24, 308))
        assertEquals(308, filtered.floorAt(filtered.lastIndex))
        assertEquals(1, filtered.indexOf(59))
        assertEquals(24, filtered.floorAt(1))
    }

    @Test
    fun jumpRequiresAnExactFloorInTheServerResponse() {
        val firstPost = Post(id = 100L, floor = 1)
        val replies = listOf(Post(id = 230L, floor = 23), Post(id = 250L, floor = 25))
        val response = PbPageResponse(data_ = PbPageResponseData(first_floor_post = firstPost, post_list = replies))
        assertEquals(100L, response.postIdAtFloor(1))
        assertEquals(250L, response.postIdAtFloor(25))
        assertNull(response.postIdAtFloor(24))
    }

    @Test
    fun lastFloorUsesHighestValidReplyInsteadOfReplyCount() {
        val replies = listOf(Post(id = 900L, floor = 90), Post(id = 870L, floor = 87), Post(floor = 91))
        val response = PbPageResponse(data_ = PbPageResponseData(post_list = replies))
        assertEquals(90, response.lastReturnedFloor())
        assertEquals(1, PbPageResponse().lastReturnedFloor())
    }

    @Test
    fun floorPageFallbackUsesReturnedFloorRangesAndSkipsMissingFloor() {
        runBlocking {
            val requestedPages = mutableListOf<Int>()
            fun page(index: Int): PbPageResponse {
                requestedPages += index
                val first = (index - 1) * 15 + 2
                val replies = (first until first + 15).filterNot { it == 84 }
                    .map { Post(id = 1000L + it, floor = it) }
                return PbPageResponse(data_ = PbPageResponseData(post_list = listOf(Post(id = 100L, floor = 1)) + replies))
            }

            assertEquals(1083L, findAscendingFloorPage(83, 32, ::page)?.postIdAtFloor(83))
            assertTrue(requestedPages.size <= 6)
            assertNull(findAscendingFloorPage(84, 32, ::page))
            assertNull(findAscendingFloorPage(1_000, 32, ::page))
        }
    }

    @Test
    fun floorPageFallbackBoundsRequestsWhenServerNeverAdvances() {
        runBlocking {
            var requests = 0
            val response = PbPageResponse(data_ = PbPageResponseData(post_list = listOf(Post(id = 200L, floor = 2))))
            assertNull(findAscendingFloorPage(100_000, 100_000) { requests++; response })
            assertEquals(12, requests)
        }
    }

    @Test
    fun posterQrDecodesToCanonicalPostUrl() {
        val url = threadShareUrl(12345678901L)
        val qr = threadShareQr(url)
        val pixels = IntArray(qr.width * qr.height) { index ->
            if (qr[index % qr.width, index / qr.width]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
        }
        val image = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(qr.width, qr.height, pixels)))
        val decoded = QRCodeReader().decode(image, mapOf(DecodeHintType.PURE_BARCODE to true))
        assertEquals("https://tieba.baidu.com/p/12345678901", decoded.text)
    }
}
