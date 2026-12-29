package com.huanchengfly.tieba.post.ui

import android.net.Uri
import android.graphics.Bitmap
import android.util.Base64
import androidx.compose.foundation.layout.size
import androidx.compose.material.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.github.panpf.sketch.fetch.newResourceUri
import com.github.panpf.sketch.request.DisplayRequest
import com.github.panpf.sketch.request.DisplayResult
import com.github.panpf.sketch.request.execute
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.page.main.home.HomeAutoSignCapsule
import com.huanchengfly.tieba.post.ui.page.reply.PostComposer
import com.huanchengfly.tieba.post.ui.page.reply.ReplyPanelType
import com.huanchengfly.tieba.post.ui.page.reply.ReplyUiState
import com.huanchengfly.tieba.post.ui.page.reply.ReplyPartialChange
import com.huanchengfly.tieba.post.ui.page.settings.oksign.AutoSignEnableDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.NetworkImage
import com.huanchengfly.tieba.post.utils.AutoSignPhase
import com.huanchengfly.tieba.post.utils.AutoSignSnapshot
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class Release170UiTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun staticDecodedImageSuppressesAnIncorrectAnimationHint() {
        compose.setContent {
            TiebaLiteTheme {
                NetworkImage(newResourceUri(R.drawable.ic_launcher_new_round), "静态测试图", Modifier.size(160.dp), isAnimated = true, skipNetworkCheck = true)
            }
        }
        compose.onNodeWithContentDescription("静态测试图").assertIsDisplayed()
        compose.waitUntil(10_000) { compose.onAllNodes(hasText("动图")).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText("动图").assertDoesNotExist()
    }

    @Test
    fun decodedTwoFrameGifIsRecognizedWithoutAnAnimationHint() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "animated-image-test-" + UUID.randomUUID() + ".gif")
        file.writeBytes(Base64.decode("R0lGODlhAgACAIEAAP8AAAAAAAAAAAAAACH/C05FVFNDQVBFMi4wAwEAAAAh+QQACgAAACwAAAAAAgACAAAIBgABCAQQEAAh+QQBCgABACwAAAAAAgACAIEAAP8AAAAAAAAAAAAIBgABCAQQEAA7", Base64.DEFAULT))
        try {
            compose.setContent { TiebaLiteTheme { NetworkImage(Uri.fromFile(file).toString(), "动图测试图", Modifier.size(160.dp), isAnimated = false, skipNetworkCheck = true) } }
            compose.waitUntil(10_000) { compose.onAllNodes(hasText("动图")).fetchSemanticsNodes().isNotEmpty() }
            compose.onNodeWithText("动图").assertIsDisplayed()
        } finally { file.delete() }
    }

    @Test
    fun aSingleFrameGifDoesNotKeepTheAnimationBadge() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "static-gif-test-" + UUID.randomUUID() + ".gif")
        file.writeBytes(Base64.decode("R0lGODdhAgACAIEAAP8AAAAAAAAAAAAAACwAAAAAAgACAAAIBgABCAQQEAA7", Base64.DEFAULT))
        try {
            val decoded = runBlocking { DisplayRequest(context, Uri.fromFile(file).toString()).execute() }
            assertTrue("单帧 GIF 应正常解码，而不是隐藏错误占位", decoded is DisplayResult.Success)
            assertFalse("单帧 GIF 不应使用动画解码器", (decoded as DisplayResult.Success).drawable is android.graphics.drawable.Animatable)
            compose.setContent { TiebaLiteTheme { NetworkImage(Uri.fromFile(file).toString(), "单帧 GIF 测试图", Modifier.size(160.dp), isAnimated = true, skipNetworkCheck = true) } }
            compose.onNodeWithContentDescription("单帧 GIF 测试图").assertIsDisplayed()
            compose.waitUntil(10_000) { compose.onAllNodes(hasText("动图")).fetchSemanticsNodes().isEmpty() }
            compose.onNodeWithText("动图").assertDoesNotExist()
        } finally { file.delete() }
    }

    @Test
    fun postingRequiresATitleAndKeepsOneClearlyLabelledPrimaryAction() {
        var sent = false
        compose.setContent {
            var title by remember { mutableStateOf("") }
            TiebaLiteTheme {
                PostComposer(
                    isTopicThread = true, forumName = "示例", title = title, onTitleChange = { title = it },
                    textLength = 12, images = persistentListOf(), panel = ReplyPanelType.NONE,
                    isUploading = false, isSending = false, canSend = true, maxHeight = 600.dp,
                    onClose = {}, onClear = {}, onPanel = {}, onRemoveImage = {}, onSend = { sent = true },
                ) { Text("准备发布的正文") }
            }
        }
        compose.onNodeWithText("发布帖子").assertIsDisplayed()
        compose.onNodeWithText("发布到 示例吧").assertIsDisplayed()
        compose.onNodeWithText("发布").assertIsNotEnabled()
        compose.onNode(hasSetTextAction() and hasText("标题")).performTextInput("新版发帖")
        compose.onNodeWithText("发布").assertIsEnabled().performClick()
        compose.runOnIdle { assertTrue(sent) }
    }

    @Test
    fun draftClearingRequiresAnExplicitConfirmation() {
        var cleared = false
        compose.setContent {
            TiebaLiteTheme {
                PostComposer(
                    isTopicThread = true, forumName = "示例", title = "未发布的标题", onTitleChange = {},
                    textLength = 10, images = persistentListOf(), panel = ReplyPanelType.NONE,
                    isUploading = false, isSending = false, canSend = true, maxHeight = 600.dp,
                    onClose = {}, onClear = { cleared = true }, onPanel = {}, onRemoveImage = {}, onSend = {},
                ) { Text("草稿正文") }
            }
        }
        compose.onNodeWithText("清空草稿").performClick()
        compose.onNodeWithText("清空这份草稿？").assertIsDisplayed()
        compose.runOnIdle { assertFalse(cleared) }
        compose.onNode(hasText("清空草稿") and hasAnyAncestor(isDialog())).performClick()
        compose.runOnIdle { assertTrue(cleared) }
    }

    @Test
    fun repeatedPhotosDoNotCrashThePreviewAndRemovalKeepsTheChosenOrder() {
        val first = newResourceUri(R.drawable.ic_launcher_new_round)
        val second = newResourceUri(R.drawable.ic_oksign)
        val state = mutableStateOf(ReplyUiState(selectedImageList = persistentListOf(first, second, first)))
        compose.setContent {
            TiebaLiteTheme {
                PostComposer(
                    isTopicThread = true, forumName = "配图验收", title = "配图顺序", onTitleChange = {},
                    textLength = 5, images = state.value.selectedImageList, panel = ReplyPanelType.NONE,
                    isUploading = false, isSending = false, canSend = true, maxHeight = 650.dp,
                    onClose = {}, onClear = {}, onPanel = {}, onRemoveImage = { index -> state.value = ReplyPartialChange.RemoveImage(index).reduce(state.value) }, onSend = {},
                ) { Text("配图顺序验收") }
            }
        }
        compose.onNodeWithContentDescription("移除第 3 张图片").performClick()
        compose.runOnIdle {
            assertEquals(listOf(first, second), state.value.selectedImageList)
            assertEquals(state.value, ReplyPartialChange.RemoveImage(99).reduce(state.value))
        }
    }

    @Test
    fun dailySignIntroductionKeepsTheOneTimeChoiceSeparate() {
        var enabled = false
        var once = false
        compose.setContent { TiebaLiteTheme { AutoSignEnableDialog(onDismiss = {}, onEnable = { enabled = true }, onOnce = { once = true }) } }
        compose.onNodeWithText("开启每日自动签到？").assertIsDisplayed()
        compose.onNodeWithText("仅这次签到").performClick()
        compose.runOnIdle { assertTrue(once); assertFalse(enabled) }
    }

    @Test
    fun runningSignCapsuleUsesColorBlocksAndWaveAnimationAndOpensDetails() {
        var opened = false
        compose.mainClock.autoAdvance = false
        compose.setContent {
            TiebaLiteTheme {
                CompositionLocalProvider(LocalReducedMotion provides false) {
                    HomeAutoSignCapsule(AutoSignSnapshot(signed = 31, pending = 11, failed = 2, phase = AutoSignPhase.RUNNING), enabled = true) { opened = true }
                }
            }
        }
        compose.mainClock.advanceTimeBy(300)
        val capsule = compose.onNodeWithContentDescription("查看今日签到进度")
        capsule.assertIsDisplayed()
        capsule.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "已签 31 个吧，未签 11 个吧，异常 2 个吧"))
        compose.onNodeWithText("已签 31", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("未签 11", useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithText("异常 2", useUnmergedTree = true).assertDoesNotExist()
        val first = capsule.captureToImage().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
        compose.mainClock.advanceTimeBy(450)
        val second = capsule.captureToImage().asAndroidBitmap()
        assertFalse("执行中波浪进度条应随时间流动", first.sameAs(second))
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(checkNotNull(context.getExternalFilesDir(null)), "fluxtie-170-evidence")
        check(directory.isDirectory || directory.mkdirs())
        File(directory, "sign-capsule.png").outputStream().use { check(first.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        File(directory, "sign-capsule-next.png").outputStream().use { check(second.compress(Bitmap.CompressFormat.PNG, 100, it)) }
        capsule.performClick()
        compose.runOnIdle { assertTrue(opened) }
    }
}
