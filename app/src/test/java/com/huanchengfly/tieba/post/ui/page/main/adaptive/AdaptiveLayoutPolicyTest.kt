package com.huanchengfly.tieba.post.ui.page.main.adaptive

import android.graphics.Rect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowSizeClass
import com.huanchengfly.tieba.post.ui.utils.DevicePosture
import com.huanchengfly.tieba.post.ui.utils.MainNavigationType
import com.huanchengfly.tieba.post.utils.FEED_DENSITY_AUTO
import com.huanchengfly.tieba.post.utils.FEED_DENSITY_GRID
import com.huanchengfly.tieba.post.utils.FEED_DENSITY_SINGLE
import com.huanchengfly.tieba.post.utils.THREAD_SPLIT_MODE_READING_COLUMN
import com.huanchengfly.tieba.post.utils.THREAD_SPLIT_MODE_SPLIT
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptiveLayoutPolicyTest {

    @Test
    fun resolvesPhonePortraitAndLandscapeWithoutPermanentDrawer() {
        val phonePortrait = resolveAdaptiveSpec(WindowSizeClass.forContent(DpSize(412.dp, 915.dp)))
        assertEquals(AdaptiveViewport.CompactPortrait, phonePortrait.viewport)
        assertEquals(MainNavigationType.BOTTOM_NAVIGATION, phonePortrait.navigationType)
        assertFalse(phonePortrait.allowSplitPane)
        assertFalse(phonePortrait.allowFormSheet)

        // 20:9 手机横屏（915x412dp）绝不切永久抽屉，也不触发双栏
        val phoneLandscape = resolveAdaptiveSpec(WindowSizeClass.forContent(DpSize(915.dp, 412.dp)))
        assertEquals(AdaptiveViewport.CompactLandscape, phoneLandscape.viewport)
        assertEquals(MainNavigationType.NAVIGATION_RAIL, phoneLandscape.navigationType)
        assertTrue(phoneLandscape.compactRail)
        assertFalse(phoneLandscape.allowSplitPane)
        assertFalse(phoneLandscape.allowFormSheet)
    }

    @Test
    fun resolvesTabletPortraitLandscapeAndFoldableBook() {
        val tabletPortrait = resolveAdaptiveSpec(WindowSizeClass.forContent(DpSize(720.dp, 1080.dp)))
        assertEquals(AdaptiveViewport.MediumTablet, tabletPortrait.viewport)
        assertEquals(MainNavigationType.NAVIGATION_RAIL, tabletPortrait.navigationType)
        assertFalse(tabletPortrait.compactRail)
        assertFalse(tabletPortrait.allowSplitPane)
        assertTrue(tabletPortrait.allowFormSheet)

        val tabletLandscape = resolveAdaptiveSpec(WindowSizeClass.forContent(DpSize(1080.dp, 720.dp)))
        assertEquals(AdaptiveViewport.ExpandedTablet, tabletLandscape.viewport)
        assertEquals(MainNavigationType.NAVIGATION_RAIL, tabletLandscape.navigationType)
        assertFalse(tabletLandscape.compactRail)
        assertTrue(tabletLandscape.allowSplitPane)
        assertTrue(tabletLandscape.allowFormSheet)

        val foldableBook = resolveAdaptiveSpec(
            WindowSizeClass.forContent(DpSize(840.dp, 720.dp)),
            DevicePosture.BookPosture(Rect(410, 0, 430, 720)),
        )
        assertEquals(AdaptiveViewport.FoldableBook, foldableBook.viewport)
        assertTrue(foldableBook.allowSplitPane)
    }

    @Test
    fun splits840dpWindowAfterRailDeductionAndRespectsPreferredListWidth() {
        // 840dp 展开窗口扣除 88dp 悬浮 Rail 后剩余 752dp，仍应顺利分栏
        val unfolded = readingLayout(752f, 700f)
        assertEquals(ReadingShape.Wide, unfolded.shape)
        assertTrue(unfolded.split)
        assertTrue(unfolded.listWidth >= DEFAULT_MIN_LIST_WIDTH)
        assertTrue(unfolded.detailWidth >= DEFAULT_MIN_DETAIL_WIDTH)

        // 自定义偏好宽度应被夹取在合法范围内并保持右栏保底宽
        val dragged = readingLayout(1000f, 720f, preferredListWidth = 460f, gapDp = 1f)
        assertEquals(460f, dragged.listWidth, 0.01f)
        assertEquals(539f, dragged.detailWidth, 0.01f)

        val clamped = readingLayout(760f, 720f, preferredListWidth = 520f, gapDp = 1f)
        assertEquals(359f, clamped.listWidth, 0.01f)
        assertEquals(400f, clamped.detailWidth, 0.01f)
    }

    @Test
    fun computesFeedAndForumColumnsWithNarrowAndSplitGuards() {
        assertEquals(1, adaptiveFeedColumns(412f, isHeightCompact = false))
        assertEquals(1, adaptiveFeedColumns(900f, isHeightCompact = true))
        assertEquals(1, adaptiveFeedColumns(750f, isHeightCompact = false, inSplitPane = true))
        assertEquals(2, adaptiveFeedColumns(720f, isHeightCompact = false, densityPref = FEED_DENSITY_AUTO))
        assertEquals(3, adaptiveFeedColumns(1080f, isHeightCompact = false, densityPref = FEED_DENSITY_AUTO))
        assertEquals(1, adaptiveFeedColumns(1080f, isHeightCompact = false, densityPref = FEED_DENSITY_SINGLE))
        assertEquals(2, adaptiveFeedColumns(960f, isHeightCompact = false, densityPref = FEED_DENSITY_GRID))
        assertEquals(3, adaptiveFeedColumns(1100f, isHeightCompact = false, densityPref = FEED_DENSITY_GRID))

        assertEquals(1, adaptiveForumGridColumns(412f, largeText = true))
        assertEquals(2, adaptiveForumGridColumns(380f, largeText = false))
        assertEquals(4, adaptiveForumGridColumns(720f, largeText = false))
    }

    @Test
    fun computesIndependentThreadSplitPlan() {
        assertFalse(adaptiveThreadSplitLayout(720f, 1080f).split)
        assertFalse(adaptiveThreadSplitLayout(900f, 412f).split)
        assertFalse(adaptiveThreadSplitLayout(1200f, 800f, mode = THREAD_SPLIT_MODE_READING_COLUMN).split)
        assertFalse(adaptiveThreadSplitLayout(1200f, 800f, inSplitDetailPane = true).split)

        val tabletDefault = adaptiveThreadSplitLayout(1200f, 800f, mode = THREAD_SPLIT_MODE_SPLIT, replySingleColumn = false)
        assertTrue(tabletDefault.split)
        assertEquals(2, tabletDefault.replyColumns)
        assertTrue(tabletDefault.leftWidthDp in 340f..440f)

        val tabletSingle = adaptiveThreadSplitLayout(1200f, 800f, mode = THREAD_SPLIT_MODE_SPLIT, replySingleColumn = true)
        assertTrue(tabletSingle.split)
        assertEquals(1, tabletSingle.replyColumns)
        assertTrue(tabletSingle.leftWidthDp >= 480f)
    }
}
