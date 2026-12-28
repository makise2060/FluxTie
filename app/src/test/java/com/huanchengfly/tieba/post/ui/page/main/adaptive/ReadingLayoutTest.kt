package com.huanchengfly.tieba.post.ui.page.main.adaptive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingLayoutTest {
    @Test
    fun keepsNarrowAndShortWindowsSingleAndSplitsWideWindows() {
        assertEquals(ReadingShape.Narrow, readingLayout(479f, 900f).shape)
        assertEquals(ReadingShape.Portrait, readingLayout(720f, 900f).shape)
        assertEquals(ReadingShape.ShortLandscape, readingLayout(900f, 379f).shape)
        val wide = readingLayout(840f, 600f)
        assertEquals(ReadingShape.Wide, wide.shape)
        assertTrue(wide.split)
        assertEquals(840f, wide.listWidth + wide.gap + wide.detailWidth, 0.01f)
    }

    @Test
    fun separatesBookPanesAtHingeAndKeepsOnlyRoomierPaneWhenNeeded() {
        val book = readingLayout(800f, 720f, ReadingFold(365f, 395f))
        assertEquals(ReadingShape.Book, book.shape)
        assertEquals(365f, book.listWidth, 0f)
        assertEquals(30f, book.gap, 0f)
        assertEquals(405f, book.detailWidth, 0f)
        val constrained = readingLayout(720f, 720f, ReadingFold(220f, 250f))
        assertFalse(constrained.split)
        assertEquals(250f, constrained.leadingSpace, 0f)
        assertEquals(470f, constrained.listWidth, 0f)
        val tabletop = readingLayout(920f, 720f, ReadingFold(330f, 350f, horizontal = true))
        assertEquals(ReadingShape.Tabletop, tabletop.shape)
        assertFalse(tabletop.split)
    }
}
