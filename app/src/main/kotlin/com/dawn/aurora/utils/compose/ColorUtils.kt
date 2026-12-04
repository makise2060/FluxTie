package com.dawn.aurora.utils.compose

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.dawn.aurora.App
import com.dawn.aurora.utils.ColorUtils
import com.dawn.aurora.utils.ThemeUtil
import com.dawn.aurora.utils.appPreferences

fun Color.darken(i: Float = 0.1F): Color {
    return Color(ColorUtils.getDarkerColor(toArgb(), i))
}

fun Color.calcStatusBarColor(): Color {
    val context = App.INSTANCE
    var darkerStatusBar = true
    val isToolbarPrimaryColor =
        context.appPreferences.toolbarPrimaryColor
    val isDynamicColor = context.appPreferences.useDynamicColorTheme
    if (ThemeUtil.isTranslucentTheme() || !isToolbarPrimaryColor || isDynamicColor) {
        darkerStatusBar = false
    } else if (!context.appPreferences.statusBarDarker) {
        darkerStatusBar = false
    }
    return if (darkerStatusBar) darken() else this
}
