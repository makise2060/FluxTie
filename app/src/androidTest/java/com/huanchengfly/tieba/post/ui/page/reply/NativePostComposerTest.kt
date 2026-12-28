package com.huanchengfly.tieba.post.ui.page.reply

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.huanchengfly.tieba.post.toMD5
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class NativePostComposerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun nativeEditorAndTitleDraftSurviveClosingTheNewComposer() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val forumId = -170001L
        val hash = "0_null_null".toMD5()
        val titleHash = hash + ":title:" + forumId + ":" + AccountUtil.currentAccount?.uid.orEmpty()
        val originalBody = DatabaseUtil.getDraft(hash)
        val originalTitle = DatabaseUtil.getDraft(titleHash)
        val closed = mutableStateOf(false)
        val viewModel = ReplyViewModel()
        val models = ViewModelStore().apply { put("native-post-test", viewModel) }
        val body = "这是用于界面验收的草稿正文。标题和正文会自动保存在本机，发布前还能添加图片和表情。"
        try {
            DatabaseUtil.saveDraft(hash, body)
            DatabaseUtil.deleteDraft(titleHash)
            compose.setContent {
                TiebaLiteTheme {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                        if (!closed.value) ReplyPageContent(viewModel, onBack = { closed.value = true }, forumId = forumId, forumName = "界面验收", threadId = 0L, tbs = "test-only")
                    }
                }
            }
            compose.onNode(hasSetTextAction() and hasText("标题")).performTextInput("全新发帖编辑器")
            compose.waitUntil(10_000) { runBlocking { DatabaseUtil.getDraft(titleHash)?.content == "全新发帖编辑器" } }
            val directory = File(checkNotNull(context.getExternalFilesDir(null)), "fluxtie-170-evidence")
            check(directory.isDirectory || directory.mkdirs())
            compose.onRoot().captureToImage().asAndroidBitmap().let { bitmap ->
                File(directory, "native-composer.png").outputStream().use { check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)) }
            }
            compose.onNodeWithContentDescription("关闭").performClick()
            compose.waitUntil(10_000) { closed.value }
            assertEquals("全新发帖编辑器", DatabaseUtil.getDraft(titleHash)?.content)
            assertEquals(body, DatabaseUtil.getDraft(hash)?.content)
        } finally {
            closed.value = true
            compose.waitForIdle()
            models.clear()
            if (originalBody == null) DatabaseUtil.deleteDraft(hash) else DatabaseUtil.saveDraft(hash, originalBody.content)
            if (originalTitle == null) DatabaseUtil.deleteDraft(titleHash) else DatabaseUtil.saveDraft(titleHash, originalTitle.content)
        }
    }
}
