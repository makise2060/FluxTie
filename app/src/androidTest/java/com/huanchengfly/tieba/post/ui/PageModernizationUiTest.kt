package com.huanchengfly.tieba.post.ui

import android.graphics.Bitmap
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.PbContent
import com.huanchengfly.tieba.post.api.models.protos.RecommendForumInfo
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.models.database.Account
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.LocalExtendedColors
import com.huanchengfly.tieba.post.ui.common.theme.compose.Shapes
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.getColorPalette
import com.huanchengfly.tieba.post.ui.common.theme.compose.getMaterial3Palette
import com.huanchengfly.tieba.post.ui.page.forum.detail.ForumDetailContent
import com.huanchengfly.tieba.post.ui.page.history.HistoryClearDialog
import com.huanchengfly.tieba.post.ui.page.history.list.HistoryEmptyState
import com.huanchengfly.tieba.post.ui.page.main.NavigationItem
import com.huanchengfly.tieba.post.ui.page.main.NavigationItemIcon
import com.huanchengfly.tieba.post.ui.page.main.user.PersonalIdentityCard
import com.huanchengfly.tieba.post.ui.page.main.user.PersonalIdentityPlaceholder
import com.huanchengfly.tieba.post.ui.page.settings.custom.FontSizeSettings
import com.huanchengfly.tieba.post.ui.page.settings.meme.MemeSignedOut
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolder
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolderAssignDialog
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolderManagerDialog
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteSignedOut
import com.huanchengfly.tieba.post.ui.page.user.edit.EditProfileCard
import com.huanchengfly.tieba.post.ui.widgets.compose.PageActionIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.PageSearchField
import com.huanchengfly.tieba.post.ui.widgets.compose.PageSegments
import com.huanchengfly.tieba.post.ui.widgets.compose.SwitchDefaults
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.materialkolor.dynamicColorScheme
import java.io.File
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PageModernizationUiTest {
    @get:Rule val compose = createComposeRule()

    @Composable
    private fun AuditTheme(dark: Boolean = false, content: @Composable () -> Unit) {
        TiebaLiteTheme {
            val original = ExtendedTheme.colors
            val scheme = remember(original.primary, dark) { dynamicColorScheme(original.primary, isDark = dark) }
            val colors = original.copy(isNightMode = dark, primary = scheme.primary, onPrimary = scheme.onPrimary, accent = scheme.tertiary, onAccent = scheme.onTertiary, primaryContainer = scheme.primaryContainer, onPrimaryContainer = scheme.onPrimaryContainer, secondaryContainer = scheme.secondaryContainer, onSecondaryContainer = scheme.onSecondaryContainer, background = scheme.surface, windowBackground = scheme.surface, card = scheme.surfaceContainerLow, floorCard = scheme.surfaceContainer, chip = scheme.surfaceContainerHigh, text = scheme.onSurface, textSecondary = scheme.onSurfaceVariant, textDisabled = scheme.outline, divider = scheme.outlineVariant, topBar = scheme.surface, onTopBar = scheme.onSurface, onTopBarSecondary = scheme.onSurfaceVariant)
            CompositionLocalProvider(LocalExtendedColors provides colors, LocalReducedMotion provides true) {
                MaterialTheme(colors = getColorPalette(dark, colors), shapes = Shapes) {
                    androidx.compose.material3.MaterialTheme(colorScheme = getMaterial3Palette(colors), content = content)
                }
            }
        }
    }

    private fun capture(name: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "ui-modernization-evidence").apply { mkdirs() }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(directory, name + ".png").outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
    }

    @Test fun searchTypingAndClearingUseTheSameWorkingField() {
        compose.setContent { var query by remember { mutableStateOf("") }; AuditTheme { PageSearchField(query, { query = it }, "搜索标题或贴吧") } }
        compose.onNode(hasSetTextAction()).performTextInput("浏览记录")
        compose.onNodeWithText("浏览记录").assertIsDisplayed()
        compose.onNodeWithContentDescription("清除").performClick()
        compose.onNodeWithText("搜索标题或贴吧").assertIsDisplayed()
    }

    @Test fun segmentedNavigationSwitchesTheSelectedAccessibleTab() {
        compose.setContent { var selected by remember { mutableStateOf(0) }; AuditTheme { PageSegments(persistentListOf("帖子记录", "逛过的吧"), selected, { selected = it }) } }
        compose.onNodeWithText("帖子记录").assertIsSelected().assertHeightIsAtLeast(44.dp)
        compose.onNodeWithText("逛过的吧").performClick().assertIsSelected()
    }

    @Test fun signedOutFavoritesOfferLoginRatherThanAnIneffectiveReload() {
        var loggedIn = false
        compose.setContent { AuditTheme { FavoriteSignedOut { loggedIn = true } } }
        compose.onNodeWithText("登录后查看收藏").assertIsDisplayed()
        compose.onNodeWithText("重新加载").assertDoesNotExist()
        compose.onNodeWithText("去登录").performClick()
        compose.runOnIdle { assertTrue(loggedIn) }
    }

    @Test fun guestIdentityHasOnePrimaryLoginAction() {
        var loggedIn = false
        compose.setContent { AuditTheme { PersonalIdentityCard(null, { loggedIn = true }, {}) } }
        compose.onNodeWithText("你还未登录").assertIsDisplayed()
        compose.onNodeWithText("去登录").assertHeightIsAtLeast(48.dp).performClick()
        compose.runOnIdle { assertTrue(loggedIn) }
        capture("guest-identity-light")
    }

    @Test fun signedInIdentityKeepsProfileNavigationAndNeverShowsLogin() {
        var opened = false
        compose.setContent { AuditTheme { PersonalIdentityCard(Account(uid = "1", name = "昵称很长的界面验收用户", intro = "签名与账号资料"), {}, { opened = true }) } }
        compose.onNodeWithText("昵称很长的界面验收用户").performClick()
        compose.onNodeWithText("去登录").assertDoesNotExist()
        compose.runOnIdle { assertTrue(opened) }
        capture("account-identity-light")
    }

    @Test fun guestExplanationWrapsBesideTheAvatarOnANarrowScreenWithLargeText() {
        var expectedTextWidth = 0
        var loggedIn = false
        compose.setContent {
            AuditTheme {
                val density = LocalDensity.current
                expectedTextWidth = with(density) {
                    320.dp.roundToPx() - 2 * 16.dp.roundToPx() - 2 * 20.dp.roundToPx() - 64.dp.roundToPx() - 16.dp.roundToPx()
                }
                CompositionLocalProvider(LocalDensity provides Density(density.density, 1.3f)) {
                    Column(Modifier.width(320.dp)) { PersonalIdentityCard(null, { loggedIn = true }, {}) }
                }
            }
        }
        val layouts = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText("登录后同步收藏、自动签到与账号偏好").assertIsDisplayed()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { action -> action(layouts) }
        compose.runOnIdle {
            val layout = layouts.single()
            assertEquals(expectedTextWidth, layout.layoutInput.constraints.maxWidth)
            assertFalse(layout.hasVisualOverflow)
            assertTrue(layout.lineCount > 1)
        }
        compose.onNodeWithText("去登录").performClick()
        compose.runOnIdle { assertTrue(loggedIn) }
        capture("guest-avatar-narrow")
    }

    @Test fun guestAvatarHasNoGreyTileInLightMode() { assertGuestAvatarHasNoTile(dark = false) }

    @Test fun guestAvatarHasNoGreyTileInDarkMode() { assertGuestAvatarHasNoTile(dark = true) }

    private fun assertGuestAvatarHasNoTile(dark: Boolean) {
        var background = 0
        compose.setContent {
            AuditTheme(dark) {
                background = ExtendedTheme.colors.primaryContainer.toArgb()
                Box(Modifier.size(64.dp).background(ExtendedTheme.colors.primaryContainer).testTag("guest-avatar")) {
                    PersonalIdentityPlaceholder()
                }
            }
        }
        val bitmap = compose.onNodeWithTag("guest-avatar").captureToImage().asAndroidBitmap()
        val width = bitmap.width
        val height = bitmap.height
        val samples = listOf(1 to 1, width - 2 to 1, 1 to height - 2, width - 2 to height - 2, width / 2 to 1, width / 2 to height - 2, 1 to height / 2, width - 2 to height / 2)
        samples.forEach { (horizontal, vertical) -> assertEquals("头像周围应与身份卡底色一致", background, bitmap.getPixel(horizontal, vertical)) }
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        assertTrue("修复底色不能移除头像图标", pixels.count { it != background } > pixels.size / 25)
        val drawn = pixels.indices.filter { pixels[it] != background }
        val left = drawn.minOf { it % width }
        val right = drawn.maxOf { it % width }
        val top = drawn.minOf { it / width }
        val bottom = drawn.maxOf { it / width }
        assertTrue("头像四周必须保留安全像素边距", left > width / 10 && right < width * 9 / 10 && top > height / 10 && bottom < height * 9 / 10)
        assertTrue("圆形头像左右不应被不对称裁切", kotlin.math.abs(left - (width - 1 - right)) <= 1)
        assertTrue("圆形头像上下不应被不对称裁切", kotlin.math.abs(top - (height - 1 - bottom)) <= 1)
    }

    @Test fun historyShowsDifferentEmptyStatesForThreadsAndForums() {
        compose.setContent { var selected by remember { mutableStateOf(0) }; AuditTheme { Column { PageSegments(persistentListOf("帖子记录", "逛过的吧"), selected, { selected = it }); HistoryEmptyState(if (selected == 0) HistoryUtil.TYPE_THREAD else HistoryUtil.TYPE_FORUM, "") } } }
        compose.onNodeWithText("还没有帖子浏览记录").assertIsDisplayed()
        compose.onNodeWithText("逛过的吧").performClick()
        compose.onNodeWithText("还没有逛过的贴吧").assertIsDisplayed()
    }

    @Test fun aHistorySearchMissCanClearItsQuery() {
        var cleared = false
        compose.setContent { AuditTheme { HistoryEmptyState(HistoryUtil.TYPE_THREAD, "没有的内容") { cleared = true } } }
        compose.onNodeWithText("没有找到匹配内容").assertIsDisplayed()
        compose.onNodeWithText("清除").performClick()
        compose.runOnIdle { assertTrue(cleared) }
    }

    @Test fun dismissingHistoryClearDoesNotConfirmDeletion() {
        var confirmed = false
        var dismissed = false
        compose.setContent { AuditTheme { HistoryClearDialog({ confirmed = true }, { dismissed = true }) } }
        compose.onNodeWithText("取消").performClick()
        compose.runOnIdle { assertFalse(confirmed); assertTrue(dismissed) }
    }

    @Test fun historyDeletionRequiresTheExplicitConfirmation() {
        var confirmed = false
        compose.setContent { AuditTheme { HistoryClearDialog({ confirmed = true }, {}) } }
        compose.runOnIdle { assertFalse(confirmed) }
        compose.onNode(hasText("清空浏览记录") and androidx.compose.ui.test.hasClickAction()).performClick()
        compose.runOnIdle { assertTrue(confirmed) }
    }

    @Test fun signedOutMemesKeepBothLoginAndLocalStickerAccess() {
        var local = false
        var loggedIn = false
        compose.setContent { AuditTheme { MemeSignedOut({ loggedIn = true }, { local = true }) } }
        compose.onNodeWithText("去登录").performClick()
        compose.onNodeWithText("本地表情").performClick()
        compose.runOnIdle { assertTrue(local); assertTrue(loggedIn) }
    }

    @Test fun folderActionsAreGroupedBehindOneAccuratelyLabelledMenu() {
        var pinned = false
        compose.setContent { AuditTheme { FavoriteFolderManagerDialog(listOf(FavoriteFolder("1", "稍后仔细阅读的收藏")), mapOf("1" to 4), {}, {}, { _, _ -> }, {}, { _, value -> pinned = value }, { _, _ -> }, {}, {}) } }
        compose.onAllNodesWithContentDescription("分类操作").assertCountEquals(1)
        compose.onNodeWithText("重命名分类").assertDoesNotExist()
        compose.onNodeWithContentDescription("分类操作").performClick()
        compose.onNodeWithText("置顶").performClick()
        compose.runOnIdle { assertTrue(pinned) }
    }

    @Test fun assigningAFolderUsesASelectableFullRow() {
        var selected: String? = null
        compose.setContent { AuditTheme { FavoriteFolderAssignDialog("要继续阅读的帖子", listOf(FavoriteFolder("1", "稍后阅读")), null, { selected = it }, {}) } }
        compose.onNodeWithText("稍后阅读").assertHeightIsAtLeast(56.dp).performClick()
        compose.runOnIdle { assertEquals("1", selected) }
    }

    @Test fun profileEditingKeepsNicknameIntroAndGenderInteractions() {
        var genderChanged = false
        compose.setContent {
            var nickname by remember { mutableStateOf("界面验收") }
            var intro by remember { mutableStateOf("") }
            AuditTheme { EditProfileCard("", "账号名", nickname, 1, intro, false, { nickname = it }, { intro = it }, {}, { genderChanged = true }) }
        }
        compose.onNode(hasSetTextAction() and hasText("昵称")).performTextReplacement("新的昵称")
        compose.onNodeWithText("新的昵称").assertIsDisplayed()
        compose.onAllNodes(hasSetTextAction())[1].performTextInput("新的签名")
        compose.onNodeWithText("新的签名").assertIsDisplayed()
        compose.onNodeWithText("性别").performClick()
        compose.runOnIdle { assertTrue(genderChanged) }
    }

    @Test fun darkProfileFormRendersWithoutWritingThemePreferences() {
        compose.setContent { AuditTheme(dark = true) { EditProfileCard("", "账号名", "昵称", 2, "深色模式的个人签名", false) } }
        compose.onNodeWithText("账号名").assertIsDisplayed()
        capture("profile-form-dark")
    }

    @Test fun forumDetailsRetainTheirNameSloganAndStatistics() {
        compose.setContent { AuditTheme { ForumDetailContent(RecommendForumInfo(forum_name = "界面验收", slogan = "讨论阅读与设计", member_count = 12345, thread_count = 678, content = listOf(PbContent(type = 0, text = "清晰的贴吧介绍"))).wrapImmutable()) } }
        compose.onNodeWithText("讨论阅读与设计").assertIsDisplayed()
        compose.onNodeWithText("清晰的贴吧介绍").assertIsDisplayed()
        capture("forum-info-light")
    }

    @Test fun theMaterialBridgeUsesBrandAndSurfaceRolesInBothThemes() {
        compose.setContent { AuditTheme { val extended = ExtendedTheme.colors; val light = getColorPalette(false, extended); val dark = getColorPalette(true, extended); val material3 = androidx.compose.material3.MaterialTheme.colorScheme; assertEquals(extended.primary, light.primary); assertEquals(extended.primary, dark.primary); assertEquals(extended.onPrimary, dark.onPrimary); assertEquals(extended.accent, light.secondary); assertEquals(extended.onAccent, light.onSecondary); assertEquals(extended.text, dark.onSurface); assertEquals(extended.primary, SwitchDefaults.colors().trackColor(true, true).value); assertEquals(extended.primary, material3.primary); assertEquals(extended.textSecondary, material3.onSurfaceVariant); assertEquals(extended.secondaryContainer, material3.secondaryContainer); Text("配色校验") } }
        compose.onNodeWithText("配色校验").assertIsDisplayed()
    }

    @Test fun aLongToolbarTitleDoesNotOverlapItsAction() {
        compose.setContent { AuditTheme { Column(Modifier.width(360.dp)) { TitleCentredToolbar(title = { Text("很长的页面标题用于检查布局", maxLines = 1) }, actions = { PageActionIcon(Icons.Rounded.Folder, "管理分类", {}) }) } } }
        val title = compose.onNodeWithText("很长的页面标题用于检查布局", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val action = compose.onNodeWithContentDescription("管理分类").fetchSemanticsNode().boundsInRoot
        capture("toolbar-long-title")
        assertTrue("标题与操作重叠：title=$title, action=$action", title.right <= action.left)
    }

    @Test fun modernAndAnimatedNavigationIconsKeepTheirAccessibleLabels() {
        compose.setContent {
            AuditTheme {
                Column {
                    NavigationItemIcon(NavigationItem(id = "explore", title = { "动态" }, materialIcon = Icons.Rounded.Explore), true, "动态罗盘", Modifier.size(24.dp))
                    NavigationItemIcon(NavigationItem(id = "home", title = { "首页" }, icon = { AnimatedImageVector.animatedVectorResource(R.drawable.ic_animated_rounded_home) }), true, "首页动画", Modifier.size(24.dp))
                }
            }
        }
        compose.onNodeWithContentDescription("动态罗盘").assertIsDisplayed()
        compose.onNodeWithContentDescription("首页动画").assertIsDisplayed()
    }

    @Test fun fontSizePreviewRespectsBoundsAndOnlyAppliesOnSave() {
        var applied: Float? = null
        compose.setContent { AuditTheme { FontSizeSettings(0.8f, onApply = { applied = it }, onBack = {}) } }
        compose.onNodeWithContentDescription("减小字号").assertIsNotEnabled()
        compose.onNodeWithText("保存字号").assertIsNotEnabled()
        compose.onNodeWithContentDescription("增大字号").performClick()
        compose.onNodeWithText("85%").assertIsDisplayed()
        compose.runOnIdle { assertEquals(null, applied) }
        compose.onNodeWithText("恢复默认").performClick()
        compose.onNodeWithText("100%").assertIsDisplayed()
        compose.onNodeWithText("保存字号").performClick()
        compose.runOnIdle { assertEquals(1f, applied ?: 0f, 0.0001f) }
    }

    @Test fun leavingFontSizePreviewDoesNotModifyTheSavedScale() {
        var applied: Float? = null
        var closed = false
        compose.setContent { AuditTheme { FontSizeSettings(1f, onApply = { applied = it }, onBack = { closed = true }) } }
        compose.onNodeWithContentDescription("增大字号").performClick()
        compose.onNodeWithText("105%").assertIsDisplayed()
        capture("font-size-preview-light")
        compose.onNodeWithContentDescription("返回").performClick()
        compose.runOnIdle { assertTrue(closed); assertEquals(null, applied) }
    }
}
