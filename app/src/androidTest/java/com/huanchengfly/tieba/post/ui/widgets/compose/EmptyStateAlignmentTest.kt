package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowSizeClass
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EmptyStateAlignmentTest {
    @get:Rule val compose = createComposeRule()

    @Test fun compactEmptyStateStaysOnItsParentCenterLine() {
        assertCentered(windowWidth = 360, scrollable = false)
    }

    @Test fun wideEmptyStateKeepsItsNarrowContentCentered() {
        assertCentered(windowWidth = 800, scrollable = false)
    }

    @Test fun scrollableEmptyStateUsesTheSameCenterLine() {
        assertCentered(windowWidth = 360, scrollable = true)
    }

    private fun assertCentered(windowWidth: Int, scrollable: Boolean) {
        compose.setContent {
            TiebaLiteTheme {
                CompositionLocalProvider(LocalWindowSizeClass provides WindowSizeClass.calculateFromSize(DpSize(windowWidth.dp, 800.dp))) {
                    Column(Modifier.fillMaxWidth().testTag("empty-host")) {
                        TipScreen(
                            modifier = Modifier.testTag("empty-container"),
                            scrollable = scrollable,
                            image = { Box(Modifier.width(120.dp).height(60.dp).testTag("empty-image")) },
                            title = { Text("登录后同步账号内容", Modifier.testTag("empty-title")) },
                            message = { Text("设置和屏蔽规则无需登录，账号内容登录后同步。", Modifier.testTag("empty-message")) },
                            actions = { Button(onClick = {}, modifier = Modifier.testTag("empty-action")) { Text("前往登录") } },
                        )
                    }
                }
            }
        }
        val host = compose.onNodeWithTag("empty-host").fetchSemanticsNode().boundsInRoot
        val container = compose.onNodeWithTag("empty-container").fetchSemanticsNode().boundsInRoot
        assertTrue("空态外层不能缩窄后靠左", abs(host.width - container.width) <= 1f)
        for (tag in listOf("empty-image", "empty-title", "empty-message", "empty-action")) {
            val item = compose.onNodeWithTag(tag, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("$tag 必须与页面中线对齐：host=$host, item=$item", abs(host.center.x - item.center.x) <= 1f)
        }
    }
}
