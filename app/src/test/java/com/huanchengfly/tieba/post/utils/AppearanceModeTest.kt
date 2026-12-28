package com.huanchengfly.tieba.post.utils

import android.app.UiModeManager
import org.junit.Assert.assertEquals
import org.junit.Test

class AppearanceModeTest {
    @Test
    fun coldSplashOverrideFollowsTheAppModeRatherThanLauncherIcon() {
        assertEquals(UiModeManager.MODE_NIGHT_AUTO, ThemeUtil.splashNightMode(true, ThemeUtil.THEME_AMOLED_DARK))
        assertEquals(UiModeManager.MODE_NIGHT_YES, ThemeUtil.splashNightMode(false, ThemeUtil.THEME_AMOLED_DARK))
        assertEquals(UiModeManager.MODE_NIGHT_YES, ThemeUtil.splashNightMode(false, ThemeUtil.THEME_GREY_DARK))
        assertEquals(UiModeManager.MODE_NIGHT_NO, ThemeUtil.splashNightMode(false, ThemeUtil.THEME_CUSTOM))
    }

    @Test
    fun launcherModeMigratesLegacyChoicesAndKeepsSeparateAliases() {
        assertEquals(LauncherIconMode.System, LauncherIcons.preferenceMode(null))
        assertEquals(LauncherIconMode.System, LauncherIcons.preferenceMode(LauncherIcons.DEFAULT_ICON))
        assertEquals(LauncherIconMode.Light, LauncherIcons.preferenceMode(LauncherIcons.NEW_ICON))
        assertEquals(LauncherIconMode.Dark, LauncherIcons.preferenceMode(LauncherIcons.DECK_HORIZON_DARK))
        assertEquals(LauncherIconMode.System, LauncherIcons.preferenceMode(LauncherIcons.NEW_ICON_THEMED))
        assertEquals(3, LauncherIconMode.entries.map { LauncherIcons.toComponent(it) }.distinct().size)
        assertEquals(LauncherIcons.NEW_ICON, LauncherIcons.toComponent(LauncherIconMode.System, systemDark = false))
        assertEquals(LauncherIcons.DARK_ICON, LauncherIcons.toComponent(LauncherIconMode.System, systemDark = true))
        assertEquals(LauncherIcons.toComponent(LauncherIconMode.Light), LauncherIcons.toComponent(LauncherIconMode.Light, systemDark = true))
    }
}
