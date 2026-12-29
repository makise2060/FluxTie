package com.huanchengfly.tieba.post.ui.common.theme.compose

import android.annotation.SuppressLint
import android.os.Build
import androidx.compose.material.Colors
import androidx.compose.material.ContentAlpha
import androidx.compose.material.MaterialTheme
import androidx.compose.material.darkColors
import androidx.compose.material.lightColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.common.anim.KEY_REDUCED_MOTION
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.ReducedMotionPolicy
import com.huanchengfly.tieba.post.ui.common.anim.rememberSystemAnimationsEnabled
import com.huanchengfly.tieba.post.utils.DEFAULT_SEED_COLOR
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.compose.darken
import com.huanchengfly.tieba.post.utils.parseColorHexOrNull
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme

@Stable
data class ExtendedColors(
    val theme: String,
    val isNightMode: Boolean,
    val primary: Color = Color.Unspecified,
    val onPrimary: Color = Color.Unspecified,
    val accent: Color = Color.Unspecified,
    val onAccent: Color = Color.Unspecified,
    val primaryContainer: Color = Color.Unspecified,
    val onPrimaryContainer: Color = Color.Unspecified,
    val secondaryContainer: Color = Color.Unspecified,
    val onSecondaryContainer: Color = Color.Unspecified,
    val topBar: Color = Color.Unspecified,
    val onTopBar: Color = Color.Unspecified,
    val onTopBarSecondary: Color = Color.Unspecified,
    val onTopBarActive: Color = Color.Unspecified,
    val topBarSurface: Color = Color.Unspecified,
    val onTopBarSurface: Color = Color.Unspecified,
    val bottomBar: Color = Color.Unspecified,
    val bottomBarSurface: Color = Color.Unspecified,
    val onBottomBarSurface: Color = Color.Unspecified,
    val text: Color = Color.Unspecified,
    val textSecondary: Color = Color.Unspecified,
    val textDisabled: Color = Color.Unspecified,
    val background: Color = Color.Unspecified,
    val chip: Color = Color.Unspecified,
    val onChip: Color = Color.Unspecified,
    val unselected: Color = Color.Unspecified,
    val card: Color = Color.Unspecified,
    val floorCard: Color = Color.Unspecified,
    val divider: Color = Color.Unspecified,
    val shadow: Color = Color.Unspecified,
    val indicator: Color = Color.Unspecified,
    val windowBackground: Color = Color.Unspecified,
    val placeholder: Color = Color.Unspecified,
)

val LocalExtendedColors = staticCompositionLocalOf {
    ExtendedColors(
        ThemeUtil.THEME_DEFAULT,
        false,
    )
}

internal fun ExtendedColors.withSurfaceContainers(): ExtendedColors = copy(
    primaryContainer = primaryContainer.takeOrElse { primary.copy(alpha = 0.12f) },
    onPrimaryContainer = onPrimaryContainer.takeOrElse { primary },
    secondaryContainer = secondaryContainer.takeOrElse { accent.copy(alpha = 0.12f) },
    onSecondaryContainer = onSecondaryContainer.takeOrElse { accent },
)

internal fun getMaterial3Palette(colors: ExtendedColors): androidx.compose.material3.ColorScheme {
    val base = if (colors.isNightMode) androidx.compose.material3.darkColorScheme() else androidx.compose.material3.lightColorScheme()
    return base.copy(
        primary = colors.primary, onPrimary = colors.onPrimary,
        primaryContainer = colors.primaryContainer, onPrimaryContainer = colors.onPrimaryContainer,
        secondary = colors.accent, onSecondary = colors.onAccent,
        secondaryContainer = colors.secondaryContainer, onSecondaryContainer = colors.onSecondaryContainer,
        tertiary = colors.accent, onTertiary = colors.onAccent,
        tertiaryContainer = colors.secondaryContainer, onTertiaryContainer = colors.onSecondaryContainer,
        background = colors.background, onBackground = colors.text,
        surface = colors.card, onSurface = colors.text,
        surfaceVariant = colors.floorCard, onSurfaceVariant = colors.textSecondary,
        surfaceTint = colors.primary, outline = colors.textDisabled, outlineVariant = colors.divider,
        inverseSurface = colors.text, inverseOnSurface = colors.card, inversePrimary = colors.primaryContainer,
        surfaceBright = colors.chip, surfaceDim = colors.windowBackground,
        surfaceContainerLowest = colors.windowBackground, surfaceContainerLow = colors.card,
        surfaceContainer = colors.floorCard, surfaceContainerHigh = colors.chip, surfaceContainerHighest = colors.chip,
    )
}


@SuppressLint("ConflictingOnColor")
fun getColorPalette(
    darkTheme: Boolean,
    extendedColors: ExtendedColors
): Colors {
    val primaryColor = extendedColors.primary
    val secondaryColor = extendedColors.accent
    return if (darkTheme) {
        darkColors(
            primary = primaryColor,
            primaryVariant = primaryColor.darken(),
            onPrimary = extendedColors.onPrimary,
            secondary = secondaryColor,
            secondaryVariant = secondaryColor.darken(),
            onSecondary = extendedColors.onAccent,
            background = extendedColors.background,
            onBackground = extendedColors.text,
            surface = extendedColors.card,
            onSurface = extendedColors.text,
        )
    } else {
        lightColors(
            primary = primaryColor,
            primaryVariant = primaryColor.darken(),
            onPrimary = extendedColors.onPrimary,
            secondary = secondaryColor,
            secondaryVariant = secondaryColor.darken(),
            onSecondary = extendedColors.onAccent,
            background = extendedColors.background,
            onBackground = extendedColors.text,
            surface = extendedColors.card,
            onSurface = extendedColors.text,
        )
    }
}

@Composable
private fun getDynamicColor(
    theme: String,
    tonalPalette: TonalPalette,
): ExtendedColors {
    val isDarkColorPalette = ThemeUtil.isNightMode(theme)
    return if (isDarkColorPalette) {
        if (theme == ThemeUtil.THEME_AMOLED_DARK) {
            getBlackDarkDynamicColor(tonalPalette)
        } else {
            getDarkDynamicColor(tonalPalette)
        }
    } else {
        getLightDynamicColor(tonalPalette)
    }
}

@Composable
private fun getDynamicTopBarColor(
    tonalPalette: TonalPalette,
    isNightMode: Boolean = false,
): Color {
    val topBarUsePrimaryColor =
        LocalContext.current.appPreferences.toolbarPrimaryColor
    val primaryColor = tonalPalette.primary40
    val backgroundColor = tonalPalette.neutralVariant99
    return if (topBarUsePrimaryColor) {
        primaryColor
    } else {
        backgroundColor
    }
}

@Composable
private fun getDynamicOnTopBarColor(
    tonalPalette: TonalPalette,
): Color {
    val topBarUsePrimaryColor =
        LocalContext.current.appPreferences.toolbarPrimaryColor
    val onPrimaryColor = tonalPalette.primary100
    val onBackgroundColor = tonalPalette.neutralVariant10
    return if (topBarUsePrimaryColor) {
        onPrimaryColor
    } else {
        onBackgroundColor
    }
}

@Composable
private fun getDynamicOnTopBarSecondaryColor(
    tonalPalette: TonalPalette,
    isNightMode: Boolean = false,
): Color {
    val topBarUsePrimaryColor =
        LocalContext.current.appPreferences.toolbarPrimaryColor
    val primaryColor = tonalPalette.primary80
    val backgroundColor = tonalPalette.neutralVariant40
    return if (topBarUsePrimaryColor) {
        primaryColor
    } else {
        backgroundColor
    }
}

@Composable
private fun getDynamicOnTopBarActiveColor(
    tonalPalette: TonalPalette,
): Color {
    val topBarUsePrimaryColor =
        LocalContext.current.appPreferences.toolbarPrimaryColor
    val primaryColor = tonalPalette.primary100
    val backgroundColor = tonalPalette.neutralVariant0
    return if (topBarUsePrimaryColor) {
        primaryColor
    } else {
        backgroundColor
    }
}

@Composable
private fun getDynamicTopBarSurfaceColor(
    tonalPalette: TonalPalette,
): Color {
    val topBarUsePrimaryColor =
        LocalContext.current.appPreferences.toolbarPrimaryColor
    val primaryColor = tonalPalette.primary90
    val backgroundColor = tonalPalette.neutralVariant95
    return if (topBarUsePrimaryColor) {
        primaryColor
    } else {
        backgroundColor
    }
}

@Composable
private fun getDynamicOnTopBarSurfaceColor(
    tonalPalette: TonalPalette,
): Color {
    val topBarUsePrimaryColor =
        LocalContext.current.appPreferences.toolbarPrimaryColor
    val primaryColor = tonalPalette.primary10
    val backgroundColor = tonalPalette.neutralVariant30
    return if (topBarUsePrimaryColor) {
        primaryColor
    } else {
        backgroundColor
    }
}

@Composable
private fun getLightDynamicColor(tonalPalette: TonalPalette): ExtendedColors {
    return ExtendedColors(
        theme = "dynamic",
        isNightMode = false,
        primary = tonalPalette.primary40,
        onPrimary = tonalPalette.primary100,
        accent = tonalPalette.secondary40,
        onAccent = tonalPalette.secondary100,
        topBar = getDynamicTopBarColor(tonalPalette),
        onTopBar = getDynamicOnTopBarColor(tonalPalette),
        onTopBarSecondary = getDynamicOnTopBarSecondaryColor(tonalPalette),
        onTopBarActive = getDynamicOnTopBarActiveColor(tonalPalette),
        topBarSurface = getDynamicTopBarSurfaceColor(tonalPalette),
        onTopBarSurface = getDynamicOnTopBarSurfaceColor(tonalPalette),
        bottomBar = tonalPalette.neutralVariant99,
        bottomBarSurface = tonalPalette.neutralVariant95,
        onBottomBarSurface = tonalPalette.neutralVariant30,
        text = tonalPalette.neutralVariant10,
        textSecondary = tonalPalette.neutralVariant40,
        textDisabled = tonalPalette.neutralVariant70,
        background = tonalPalette.neutralVariant99,
        chip = tonalPalette.neutralVariant95,
        onChip = tonalPalette.neutralVariant40,
        unselected = tonalPalette.neutralVariant60,
        card = tonalPalette.neutralVariant99,
        floorCard = tonalPalette.neutralVariant95,
        divider = tonalPalette.neutralVariant95,
        shadow = tonalPalette.neutralVariant90,
        indicator = tonalPalette.neutralVariant95,
        windowBackground = tonalPalette.neutralVariant99,
        placeholder = tonalPalette.neutralVariant100,
    )
}

@Composable
private fun getDarkDynamicColor(tonalPalette: TonalPalette): ExtendedColors {
    return ExtendedColors(
        theme = "dynamic",
        isNightMode = true,
        primary = tonalPalette.primary80,
        onPrimary = tonalPalette.primary10,
        accent = tonalPalette.secondary80,
        onAccent = tonalPalette.secondary20,
        topBar = tonalPalette.neutralVariant10,
        onTopBar = tonalPalette.neutralVariant90,
        onTopBarSecondary = tonalPalette.neutralVariant70,
        onTopBarActive = tonalPalette.neutralVariant100,
        topBarSurface = tonalPalette.neutralVariant20,
        onTopBarSurface = tonalPalette.neutralVariant70,
        bottomBar = tonalPalette.neutralVariant10,
        bottomBarSurface = tonalPalette.neutralVariant20,
        onBottomBarSurface = tonalPalette.neutralVariant70,
        text = tonalPalette.neutralVariant90,
        textSecondary = tonalPalette.neutralVariant70,
        textDisabled = tonalPalette.neutralVariant50,
        background = tonalPalette.neutralVariant10,
        chip = tonalPalette.neutralVariant20,
        onChip = tonalPalette.neutralVariant60,
        unselected = tonalPalette.neutralVariant40,
        card = tonalPalette.neutralVariant20,
        floorCard = tonalPalette.neutralVariant20,
        divider = tonalPalette.neutralVariant20,
        shadow = tonalPalette.neutralVariant20,
        indicator = tonalPalette.neutralVariant10,
        windowBackground = tonalPalette.neutralVariant10,
        placeholder = tonalPalette.neutralVariant50,
    )
}

@Composable
private fun getBlackDarkDynamicColor(tonalPalette: TonalPalette): ExtendedColors {
    return ExtendedColors(
        theme = "dynamic",
        isNightMode = true,
        primary = tonalPalette.primary80,
        onPrimary = tonalPalette.primary10,
        accent = tonalPalette.secondary80,
        onAccent = tonalPalette.secondary20,
        topBar = tonalPalette.neutralVariant0,
        onTopBar = tonalPalette.neutralVariant90,
        onTopBarSecondary = tonalPalette.neutralVariant70,
        onTopBarActive = tonalPalette.neutralVariant100,
        topBarSurface = tonalPalette.neutralVariant10,
        onTopBarSurface = tonalPalette.neutralVariant70,
        bottomBar = tonalPalette.neutralVariant0,
        bottomBarSurface = tonalPalette.neutralVariant10,
        onBottomBarSurface = tonalPalette.neutralVariant70,
        text = tonalPalette.neutralVariant90,
        textSecondary = tonalPalette.neutralVariant70,
        textDisabled = tonalPalette.neutralVariant50,
        background = tonalPalette.neutralVariant0,
        chip = tonalPalette.neutralVariant10,
        onChip = tonalPalette.neutralVariant50,
        unselected = tonalPalette.neutralVariant40,
        card = tonalPalette.neutralVariant10,
        floorCard = tonalPalette.neutralVariant10,
        divider = tonalPalette.neutralVariant10,
        shadow = tonalPalette.neutralVariant10,
        indicator = tonalPalette.neutralVariant10,
        windowBackground = tonalPalette.neutralVariant0,
        placeholder = tonalPalette.neutralVariant50,
    )
}

@Composable
private fun getThemeColorForTheme(theme: String): ExtendedColors {
    val context = LocalContext.current
    val nowTheme = ThemeUtil.getCurrentTheme(theme)
    val textColor =
        Color(App.ThemeDelegate.getColorByAttr(context, R.attr.colorText, nowTheme))
    val bottomBarColor =
        Color(App.ThemeDelegate.getColorByAttr(context, R.attr.colorNavBar, nowTheme))
    return ExtendedColors(
        theme = nowTheme,
        isNightMode = ThemeUtil.isNightMode(nowTheme),
        primary = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorNewPrimary,
                nowTheme
            )
        ),
        onPrimary = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorOnAccent,
                nowTheme
            )
        ),
        accent = Color(App.ThemeDelegate.getColorByAttr(context, R.attr.colorAccent, nowTheme)),
        onAccent = Color(App.ThemeDelegate.getColorByAttr(context, R.attr.colorOnAccent, nowTheme)),
        topBar = Color(App.ThemeDelegate.getColorByAttr(context, R.attr.colorToolbar, nowTheme)),
        onTopBar = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorToolbarItem,
                nowTheme
            )
        ),
        onTopBarSecondary = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorToolbarItemSecondary,
                nowTheme
            )
        ),
        onTopBarActive = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorToolbarItemActive,
                nowTheme
            )
        ),
        topBarSurface = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorToolbarSurface,
                nowTheme
            )
        ),
        onTopBarSurface = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorOnToolbarSurface,
                nowTheme
            )
        ),
        bottomBar = bottomBarColor,
        bottomBarSurface = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorNavBarSurface,
                nowTheme
            )
        ),
        onBottomBarSurface = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorOnNavBarSurface,
                nowTheme
            )
        ),
        text = textColor.copy(alpha = ContentAlpha.high),
        textSecondary = textColor.copy(alpha = ContentAlpha.medium),
        textDisabled = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.color_text_disabled,
                nowTheme
            )
        ),
        background = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorBackground,
                nowTheme
            )
        ),
        chip = Color(App.ThemeDelegate.getColorByAttr(context, R.attr.colorChip, nowTheme)),
        onChip = Color(App.ThemeDelegate.getColorByAttr(context, R.attr.colorOnChip, nowTheme)),
        unselected = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorUnselected,
                nowTheme
            )
        ),
        card = Color(App.ThemeDelegate.getColorByAttr(context, R.attr.colorCard, nowTheme)),
        floorCard = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorFloorCard,
                nowTheme
            )
        ),
        divider = Color(App.ThemeDelegate.getColorByAttr(context, R.attr.colorDivider, nowTheme)),
        shadow = Color(App.ThemeDelegate.getColorByAttr(context, R.attr.shadow_color, nowTheme)),
        indicator = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorIndicator,
                nowTheme
            )
        ),
        windowBackground = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorWindowBackground,
                nowTheme
            )
        ),
        placeholder = Color(
            App.ThemeDelegate.getColorByAttr(
                context,
                R.attr.colorPlaceholder,
                nowTheme
            )
        ),
    )
}

/**
 * MD3 种子配色：从种子色 + DynamicSchemeVariant（高保真/内容/鲜明等）生成完整配色。
 */
private fun getSeedColor(
    seedHex: String,
    variantName: String,
    isDark: Boolean,
    isAmoled: Boolean,
    toolbarPrimaryColor: Boolean,
): ExtendedColors {
    val seedColor = Color(parseColorHexOrNull(seedHex) ?: DEFAULT_SEED_COLOR)
    val scheme = dynamicColorScheme(
        seedColor = seedColor,
        isDark = isDark,
        isAmoled = isAmoled && isDark,
        style = runCatching { PaletteStyle.valueOf(variantName) }
            .getOrDefault(PaletteStyle.TonalSpot),
    )
    val onSurfaceSecondary = scheme.onSurfaceVariant
    return ExtendedColors(
        theme = ThemeUtil.THEME_CUSTOM,
        isNightMode = isDark,
        primary = scheme.primary,
        onPrimary = scheme.onPrimary,
        accent = scheme.tertiary,
        onAccent = scheme.onTertiary,
        primaryContainer = scheme.primaryContainer,
        onPrimaryContainer = scheme.onPrimaryContainer,
        secondaryContainer = scheme.secondaryContainer,
        onSecondaryContainer = scheme.onSecondaryContainer,
        topBar = if (toolbarPrimaryColor) scheme.primary else scheme.background,
        onTopBar = if (toolbarPrimaryColor) scheme.onPrimary else scheme.onBackground,
        onTopBarSecondary = if (toolbarPrimaryColor) {
            scheme.onPrimary.copy(alpha = 0.8f)
        } else {
            scheme.onBackground.copy(alpha = 0.6f)
        },
        onTopBarActive = if (toolbarPrimaryColor) scheme.onPrimary else scheme.primary,
        topBarSurface = if (toolbarPrimaryColor) scheme.primaryContainer else scheme.surfaceContainerHigh,
        onTopBarSurface = if (toolbarPrimaryColor) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
        bottomBar = scheme.surface,
        bottomBarSurface = scheme.surfaceContainer,
        onBottomBarSurface = scheme.onSurface,
        text = scheme.onBackground,
        textSecondary = onSurfaceSecondary,
        textDisabled = scheme.outline,
        background = scheme.background,
        chip = scheme.surfaceContainerHigh,
        onChip = scheme.onSurfaceVariant,
        unselected = scheme.onSurfaceVariant.copy(alpha = 0.6f),
        card = scheme.surfaceContainerLow,
        floorCard = scheme.surfaceContainer,
        divider = scheme.outlineVariant,
        shadow = Color.Black.copy(alpha = if (isDark) 0.4f else 0.15f),
        indicator = scheme.primary,
        windowBackground = scheme.background,
        placeholder = scheme.outlineVariant,
    )
}

@Composable
fun TiebaLiteTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val theme by remember { ThemeUtil.themeState }
    // 主题键一律只读（写入均由设置页显式操作完成），避免组合期默认值写回 DataStore
    val isDynamicTheme by context.dataStore.collectPreferenceAsState(
        key = booleanPreferencesKey("useDynamicColorTheme"),
        defaultValue = false
    )
    val isDarkColorPalette by remember {
        derivedStateOf {
            ThemeUtil.isNightMode(theme)
                    || (ThemeUtil.isTranslucentTheme(theme) && theme.contains("light"))
        }
    }

    val useDynamicTheme = isDynamicTheme && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val useSeedTheme by context.dataStore.collectPreferenceAsState(
        key = booleanPreferencesKey("use_seed_theme"),
        defaultValue = true
    )
    val seedVariant by context.dataStore.collectPreferenceAsState(
        key = stringPreferencesKey("theme_scheme_variant"),
        defaultValue = "TonalSpot"
    )
    val seedColorPref by context.dataStore.collectPreferenceAsState(
        key = stringPreferencesKey("custom_primary_color"),
        defaultValue = "#FF2196F3"
    )
    val backgroundImagePath by context.dataStore.collectPreferenceAsState(
        key = stringPreferencesKey("translucent_theme_background_path"),
        defaultValue = ""
    )
    val reducedMotionPreference by context.dataStore.collectPreferenceAsState(
        key = booleanPreferencesKey(KEY_REDUCED_MOTION),
        defaultValue = false
    )
    val systemAnimationsEnabled = rememberSystemAnimationsEnabled()
    val reducedMotion = ReducedMotionPolicy.shouldReduceMotion(
        userEnabled = reducedMotionPreference,
        systemAnimationsEnabled = systemAnimationsEnabled
    )
    val toolbarPrimaryColor = context.appPreferences.toolbarPrimaryColor

    val baseColors = when {
        ThemeUtil.isTranslucentTheme(theme) -> getThemeColorForTheme(theme)
        useSeedTheme -> remember(seedColorPref, seedVariant, theme, toolbarPrimaryColor) {
            getSeedColor(
                seedHex = seedColorPref,
                variantName = seedVariant,
                isDark = ThemeUtil.isNightMode(theme),
                isAmoled = theme == ThemeUtil.THEME_AMOLED_DARK,
                toolbarPrimaryColor = toolbarPrimaryColor,
            )
        }
        useDynamicTheme -> getDynamicColor(theme, dynamicTonalPalette(context))
        else -> getThemeColorForTheme(theme)
    }
    // 设置界面背景图后，页面底色透明，让背景图从内容层下方透出（卡片仍保持不透明）
    val surfaceColors = remember(baseColors) { baseColors.withSurfaceContainers() }
    val extendedColors = if (backgroundImagePath.isNotBlank()) {
        surfaceColors.copy(background = Color.Transparent)
    } else {
        surfaceColors
    }

    val colors = getColorPalette(isDarkColorPalette, extendedColors)
    val material3Colors = remember(extendedColors) { getMaterial3Palette(extendedColors) }

    CompositionLocalProvider(
        LocalExtendedColors provides extendedColors,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colors = colors,
            typography = Typography,
            shapes = Shapes,
        ) {
            androidx.compose.material3.MaterialTheme(colorScheme = material3Colors, content = content)
        }
    }
}

object ExtendedTheme {
    val colors: ExtendedColors
        @Composable
        get() = LocalExtendedColors.current
}
