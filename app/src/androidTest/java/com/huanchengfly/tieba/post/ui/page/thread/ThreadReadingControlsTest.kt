package com.huanchengfly.tieba.post.ui.page.thread

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.content.IntentCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.github.panpf.sketch.fetch.newResourceUri
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.PbContent
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.PostingRiskNoticeDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThreadReadingControlsTest {
    @get:Rule
    val compose = createComposeRule()

    private val document = buildThreadToolDocument(
        threadId = 12345678901L,
        title = "用一张图片分享帖子",
        forumName = "示例",
        threadAuthor = null,
        firstPost = Post(
            id = 100L,
            floor = 1,
            content = listOf(
                PbContent(text = List(35) { "这是用于验证长图完整性的主楼内容。" }.joinToString("\n")),
                PbContent(type = 3, src = newResourceUri(R.drawable.ic_launcher_new_round)),
            ),
        ),
        posts = listOf(Post(id = 200L, floor = 2), Post(id = 300L, floor = 3)),
    )

    @Test
    fun readingMenuKeepsOneFloorEntryAndASeparateImageAction() {
        val actions = mutableListOf<ThreadAction>()
        compose.setContent {
            TiebaLiteTheme {
                ThreadActionsSheet(false, false, false, false, false, true, false, true, actions::add)
            }
        }
        compose.onNodeWithText("跳页").assertDoesNotExist()
        compose.onNodeWithText("跳楼层").performClick()
        compose.onNodeWithText("分享图片").performClick()
        compose.runOnIdle { assertEquals(listOf(ThreadAction.FLOOR, ThreadAction.SHARE_IMAGE), actions) }
    }

    @Test
    fun floorTimelineCanChooseAnUnloadedFloorWithoutTyping() {
        var target: ThreadFloorTarget? = null
        compose.setContent {
            TiebaLiteTheme {
                val dialog = rememberDialogState()
                LaunchedEffect(Unit) { dialog.show() }
                ThreadFloorPicker(dialog, document, currentFloor = 47, reportedFloorCount = 49, loadedOnly = false) { target = it }
            }
        }
        compose.onNodeWithContentDescription("拖动时间轴选择楼层").assertIsDisplayed()
        compose.onNodeWithText("回帖 ID").assertDoesNotExist()
        compose.onNodeWithContentDescription("下一楼").performClick()
        compose.onNodeWithText("第 48 楼").assertIsDisplayed()
        compose.onNodeWithText("前往此楼").performClick()
        compose.runOnIdle { assertEquals(ThreadFloorTarget.Numbered(48), target) }
    }

    @Test
    fun lastFloorActionDoesNotGuessFromReplyCount() {
        var target: ThreadFloorTarget? = null
        compose.setContent {
            TiebaLiteTheme {
                val dialog = rememberDialogState()
                LaunchedEffect(Unit) { dialog.show() }
                ThreadFloorPicker(dialog, document, currentFloor = 2, reportedFloorCount = 49, loadedOnly = false) { target = it }
            }
        }
        compose.onNodeWithText("末楼").performClick()
        compose.onNodeWithText("最新一楼").assertIsDisplayed()
        compose.onNodeWithText("前往此楼").performClick()
        compose.runOnIdle { assertEquals(ThreadFloorTarget.Last, target) }
    }

    @Test
    fun generatedDarkPosterIncludesQrBelowThePreviewViewport() {
        val shared = AtomicReference<Intent>()
        compose.setContent { TiebaLiteTheme { ThreadShareDialog(document, onDismiss = {}, onShare = shared::set) } }
        compose.onNodeWithText("深色").performClick()
        val shareButton = hasText("分享图片") and hasClickAction()
        compose.waitUntil(10_000) { compose.onAllNodes(shareButton).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("配图加载失败", useUnmergedTree = true).assertDoesNotExist()
        compose.onNode(shareButton).assertIsEnabled().performClick()
        compose.waitUntil(10_000) { shared.get() != null }

        val intent = shared.get()
        val uri = checkNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
        val resolver = InstrumentationRegistry.getInstrumentation().targetContext.contentResolver
        try {
            assertEquals("image/png", intent.type)
            assertNotEquals(0, intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val bitmap = checkNotNull(resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) })
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            val image = BinaryBitmap(HybridBinarizer(RGBLuminanceSource(bitmap.width, bitmap.height, pixels)))
            assertEquals(threadShareUrl(document.threadId), QRCodeReader().decode(image).text)
        } finally {
            resolver.delete(uri, null, null)
        }
    }

    @Test
    fun acknowledgesStartupRiskWithFutureUpdatesSuppressed() {
        var skipUpdates: Boolean? = null
        compose.setContent { TiebaLiteTheme { PostingRiskNoticeDialog(saving = false) { skipUpdates = it } } }
        compose.onNodeWithText("发帖与回帖风险提示").assertIsDisplayed()
        compose.onNodeWithText("以后更新时不再提示").performClick().assertIsOn()
        compose.onNodeWithText("我已知晓").performClick()
        compose.runOnIdle { assertEquals(true, skipUpdates) }
    }
}
