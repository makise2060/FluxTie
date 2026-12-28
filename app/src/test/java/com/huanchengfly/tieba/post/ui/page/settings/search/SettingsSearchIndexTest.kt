package com.huanchengfly.tieba.post.ui.page.settings.search

import com.huanchengfly.tieba.post.ui.page.settings.about.updateSettingsItemKeys
import com.huanchengfly.tieba.post.ui.page.settings.block.blockSettingsItemKeys
import com.huanchengfly.tieba.post.ui.page.settings.custom.customSettingsItemKeys
import com.huanchengfly.tieba.post.ui.page.settings.custom.paletteItemKeys
import com.huanchengfly.tieba.post.ui.page.settings.dataSettingsItemKeys
import com.huanchengfly.tieba.post.ui.page.settings.habit.habitSettingsItemKeys
import com.huanchengfly.tieba.post.ui.page.settings.linkSettingsItemKeys
import com.huanchengfly.tieba.post.ui.page.settings.settingsCategoryEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 索引路由契约：每个枚举目标必须导航到真实生成的路由，锚点必须落在目标页 key 清单内。 */
class SettingsSearchIndexTest {

    @Test
    fun `every destination navigates to its generated route`() {
        val expectedBaseRoutes = mapOf(
            SettingsDestination.CUSTOM to "custom_settings_page",
            SettingsDestination.PALETTE to "theme_palette_page",
            SettingsDestination.BACKGROUND to "background_image_settings_page",
            SettingsDestination.HABIT to "habit_settings_page",
            SettingsDestination.MEME to "meme_emoticon_page",
            SettingsDestination.BLOCK to "block_settings_page",
            SettingsDestination.OKSIGN to "o_k_sign_settings_page",
            SettingsDestination.ABOUT to "about_page",
            SettingsDestination.UPDATE to "update_settings_page",
            SettingsDestination.ACCOUNT to "account_manage_page",
            SettingsDestination.LINKS to "link_settings_page",
            SettingsDestination.DATA to "data_settings_page",
            SettingsDestination.WEBDAV to "web_dav_settings_page",
            SettingsDestination.PRIVACY_GUIDE to "privacy_guide_page",
        )
        for (destination in SettingsDestination.entries) {
            assertEquals(expectedBaseRoutes.getValue(destination), destination.direction("anchor_value").route.substringBefore('?'))
        }
    }

    @Test
    fun `anchor carrying destinations serialize anchor into route`() {
        val anchorDestinations = listOf(
            SettingsDestination.CUSTOM,
            SettingsDestination.PALETTE,
            SettingsDestination.HABIT,
            SettingsDestination.BLOCK,
            SettingsDestination.UPDATE,
            SettingsDestination.LINKS,
            SettingsDestination.DATA,
        )
        for (destination in anchorDestinations) {
            assertTrue(destination.direction("anchor_value").route.contains("anchor=anchor_value"))
        }
    }

    @Test
    fun `entry anchors stay within target page item keys`() {
        val allowedAnchors = mapOf(
            SettingsDestination.CUSTOM to customSettingsItemKeys.toSet(),
            SettingsDestination.PALETTE to paletteItemKeys.toSet(),
            SettingsDestination.BLOCK to blockSettingsItemKeys.toSet(),
            SettingsDestination.LINKS to linkSettingsItemKeys.toSet(),
            SettingsDestination.DATA to dataSettingsItemKeys.toSet(),
            SettingsDestination.HABIT to habitSettingsItemKeys.toSet(),
            SettingsDestination.UPDATE to updateSettingsItemKeys.toSet(),
        )
        val violations = SettingsSearchIndex.entries
            .filter { it.anchor.isNotBlank() && it.anchor !in allowedAnchors[it.destination].orEmpty() }
            .map { it.destination.name + ":" + it.anchor }
        assertTrue("锚点越界: $violations", violations.isEmpty())
    }

    @Test
    fun categoryEntriesUseTheDestinationTitleAndLinkDirectly() {
        for (entry in settingsCategoryEntries) {
            assertEquals(entry.destination.title, entry.titleRes)
            assertTrue(entry.anchor.isBlank())
            assertTrue(entry in SettingsSearchIndex.entries)
        }
    }

    @Test
    fun noDuplicateSearchEntries() {
        val duplicates = SettingsSearchIndex.entries
            .groupingBy { Triple(it.titleRes, it.destination, it.anchor) }
            .eachCount()
            .filterValues { it > 1 }
            .keys
        assertTrue("重复路由条目: $duplicates", duplicates.isEmpty())
    }
}
