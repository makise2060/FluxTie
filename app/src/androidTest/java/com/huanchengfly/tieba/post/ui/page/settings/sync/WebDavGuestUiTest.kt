package com.huanchengfly.tieba.post.ui.page.settings.sync

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import org.junit.Assert.assertTrue
import kotlin.math.abs
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WebDavGuestUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun localConfigurationDoesNotWaitForBaiduAccountInitialization() {
        compose.setContent {
            TiebaLiteTheme { CompositionLocalProvider(LocalReducedMotion provides true) {
                Column(Modifier.verticalScroll(rememberScrollState())) { WebDavSettingsContent(null, false, {}) }
            } }
        }
        compose.onNodeWithText("HTTPS 目录地址").assertIsDisplayed()
        compose.onNodeWithText("备份到云端").performScrollTo().assertIsEnabled()
        compose.onNodeWithText("从云端恢复").assertIsEnabled()
        compose.onNodeWithText("登录后同步账号内容").assertDoesNotExist()
        compose.onNodeWithText("同时同步本地表情图片").assertDoesNotExist()
    }

    @Test fun onlyAccountContentShowsLoginAndLocalSettingsRemainAccessible() {
        var requestedLogin = false
        compose.setContent {
            TiebaLiteTheme { CompositionLocalProvider(LocalReducedMotion provides true) {
                Column(Modifier.verticalScroll(rememberScrollState())) { WebDavSettingsContent(null, true, { requestedLogin = true }) }
            } }
        }
        compose.onNodeWithText("账号数据").performClick()
        compose.onNodeWithText("登录后同步账号内容").assertIsDisplayed()
        compose.onNodeWithText("前往登录").performClick()
        compose.runOnIdle { assertTrue(requestedLogin) }
        compose.onNodeWithText("本地配置").performClick()
        compose.onNodeWithText("HTTPS 目录地址").assertIsDisplayed()
        compose.onNodeWithText("设置与屏蔽规则备份").performScrollTo().assertIsDisplayed()
    }

    @Test fun legacyAccountBackupsCanBeRestoredWithoutCreatingNewAccountSettingsBackups() {
        compose.setContent { TiebaLiteTheme {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                WebDavSettingsBackupSection("9700170001", { null }, false, legacyAccountBackup = true)
            }
        } }
        compose.onNodeWithText("旧账号设置备份").assertIsDisplayed()
        compose.onNodeWithText("从云端恢复").assertIsEnabled()
        compose.onNodeWithText("备份到云端").assertDoesNotExist()
    }

    @Test fun signedOutAccountTitleAndLoginActionShareThePageCenterLine() {
        compose.setContent {
            TiebaLiteTheme { CompositionLocalProvider(LocalReducedMotion provides true) {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).testTag("webdav-page")) {
                    WebDavSettingsContent(null, true, {})
                }
            } }
        }
        compose.onNodeWithText("账号数据").performClick()
        val page = compose.onNodeWithTag("webdav-page").fetchSemanticsNode().boundsInRoot
        for (text in listOf("登录后同步账号内容", "前往登录")) {
            val item = compose.onNodeWithText(text, useUnmergedTree = true).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
            assertTrue("$text 必须与页签和页面共用中线：page=$page, item=$item", abs(page.center.x - item.center.x) <= 1f)
        }
    }
}
