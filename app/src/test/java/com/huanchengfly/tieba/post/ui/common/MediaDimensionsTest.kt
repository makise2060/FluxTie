package com.huanchengfly.tieba.post.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaDimensionsTest {
    @Test
    fun serverDimensionsTakePrecedenceWhenComplete() {
        assertEquals(MediaDimensions(640, 480), postImageDimensions(640, 480, "12,9"))
        assertEquals(MediaDimensions(12, 9), postImageDimensions(640, 0, "12,9"))
    }

    @Test
    fun malformedAndExtremeDimensionsCannotBreakLayout() {
        listOf("", "12", "3,0", "invalid,30", "-1,20").forEach { size ->
            assertEquals(16f / 9f, postImageDimensions(0, 0, size).aspectRatio, 0.001f)
        }
        assertTrue(MediaDimensions(1, Int.MAX_VALUE).aspectRatio > 0f)
    }
}
