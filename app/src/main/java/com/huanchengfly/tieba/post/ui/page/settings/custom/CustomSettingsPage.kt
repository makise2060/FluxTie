package com.huanchengfly.tieba.post.ui.page.settings.custom

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material.icons.rounded.TabletMac
import androidx.compose.material.icons.rounded.Tonality
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ViewStream
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberAdaptiveThreadSplitMode
import com.huanchengfly.tieba.post.utils.FEED_DENSITY_AUTO
import com.huanchengfly.tieba.post.utils.FEED_DENSITY_GRID
import com.huanchengfly.tieba.post.utils.FEED_DENSITY_SINGLE
import com.huanchengfly.tieba.post.utils.KEY_ADAPTIVE_FEED_DENSITY
import com.huanchengfly.tieba.post.utils.KEY_ADAPTIVE_SPLIT_ENABLED
import com.huanchengfly.tieba.post.utils.KEY_ADAPTIVE_THREAD_REPLY_SINGLE_COLUMN
import com.huanchengfly.tieba.post.utils.KEY_ADAPTIVE_THREAD_SPLIT_MODE
import com.huanchengfly.tieba.post.utils.THREAD_SPLIT_MODE_READING_COLUMN
import com.huanchengfly.tieba.post.utils.THREAD_SPLIT_MODE_SPLIT
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.activities.AppFontSizeActivity
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.goToActivity
import com.huanchengfly.tieba.post.putString
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.anim.KEY_REDUCED_MOTION
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.BackgroundImageSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThemePalettePageDestination
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.ChoiceSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.NavigationSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingsDetailPage
import com.huanchengfly.tieba.post.ui.page.settings.components.SwitchSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.custom.components.PaletteSwatches
import com.huanchengfly.tieba.post.ui.page.settings.custom.components.PaletteTones
import com.huanchengfly.tieba.post.ui.widgets.compose.FluxTieBrandIconCanvas
import com.huanchengfly.tieba.post.utils.AppIconUtil
import com.huanchengfly.tieba.post.utils.IconSpec
import com.huanchengfly.tieba.post.utils.LauncherIconMode
import com.huanchengfly.tieba.post.utils.LauncherIcons
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.IOException

internal val customSettingsItemKeys = listOf("theme", "display", "bars", "adaptive", "motion")
private val iconChanges = CoroutineScope(Dispatchers.IO.limitedParallelism(1))

@Destination
@Composable
fun CustomSettingsPage(navigator: DestinationsNavigator, anchor: String = "") {
    val context = LocalContext.current
    val storedIcon by context.dataStore.collectPreferenceAsState(
        stringPreferencesKey(AppIconUtil.PREF_KEY_APP_ICON), LauncherIcons.DEFAULT_ICON,
    )
    val themedIcon by context.dataStore.collectPreferenceAsState(booleanPreferencesKey("useThemedIcon"), false)
    val initialIcon = LauncherIcons.preferenceMode(storedIcon, themedIcon)
    var stagedIcon by rememberSaveable { mutableStateOf<LauncherIconMode?>(null) }
    val chosenIcon = stagedIcon ?: initialIcon
    val latestIcon by rememberUpdatedState(stagedIcon)
    var appliedIcon by remember { mutableStateOf<LauncherIconMode?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        fun applyIcon() {
            val selected = latestIcon ?: return
            if (appliedIcon != selected) {
                appliedIcon = selected
                iconChanges.launch {
                    try {
                        AppIconUtil.applyMode(selected)
                    } catch (_: IOException) {
                        context.applicationContext.toastShort(R.string.settings_save_error)
                    }
                }
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) applyIcon()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            applyIcon()
        }
    }

    SettingsDetailPage(R.string.settings_group_appearance, navigator, anchor, customSettingsItemKeys) {
        item(key = "theme") {
            Column {
                SectionLabel(text = stringResource(R.string.appearance_theme_section))
                AppearanceCard {
                    ThemeModeRows()
                    CardDivider()
                    val colors = ExtendedTheme.colors
                    NavigationSettingRow(
                        icon = Icons.Rounded.Palette,
                        title = stringResource(R.string.title_theme_palette),
                        preview = { PaletteSwatches(PaletteTones(colors.primary, colors.secondaryContainer, colors.accent)) },
                        onClick = { navigator.navigate(ThemePalettePageDestination()) },
                    )
                }
            }
        }
        item(key = "display") {
            Column {
                SectionLabel(text = stringResource(R.string.appearance_display_section))
                AppearanceCard {
                    NavigationSettingRow(
                        icon = Icons.Rounded.FontDownload,
                        title = stringResource(R.string.title_custom_font_size),
                        onClick = { context.goToActivity<AppFontSizeActivity>() },
                    )
                    CardDivider()
                    NavigationSettingRow(
                        icon = Icons.Rounded.Image,
                        title = stringResource(R.string.title_background_image_section),
                        onClick = { navigator.navigate(BackgroundImageSettingsPageDestination) },
                    )
                    CardDivider()
                    ChoiceSettingRow(
                        icon = Icons.Rounded.Smartphone,
                        title = stringResource(R.string.settings_app_icon),
                        entries = mapOf(
                            LauncherIconMode.System.name to stringResource(R.string.icon_mode_auto),
                            LauncherIconMode.Light.name to stringResource(R.string.title_theme_mode_light),
                            LauncherIconMode.Dark.name to stringResource(R.string.title_theme_mode_dark),
                        ),
                        selected = chosenIcon.name,
                        itemIcons = persistentMapOf(
                            LauncherIconMode.System.name to appIconOption(App.isSystemNight),
                            LauncherIconMode.Light.name to appIconOption(false),
                            LauncherIconMode.Dark.name to appIconOption(true),
                        ),
                        onSelect = { mode ->
                            LauncherIconMode.valueOf(mode).takeIf { it != chosenIcon }?.let { stagedIcon = it }
                        },
                    )
                }
            }
        }
        item(key = "bars") {
            Column {
                SectionLabel(text = stringResource(R.string.appearance_bars_section))
                AppearanceCard {
                    SwitchSettingRow(
                        icon = Icons.Rounded.Dock,
                        title = stringResource(R.string.title_floating_bottom_nav),
                        summary = stringResource(R.string.summary_floating_bottom_nav),
                        key = "floatingBottomNav",
                        defaultValue = true,
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Rounded.VerticalAlignTop,
                        title = stringResource(R.string.title_auto_hide_bottom_bar),
                        summary = stringResource(R.string.tip_auto_hide_bottom_bar_summary),
                        key = "auto_hide_bottom_bar",
                        defaultValue = false,
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Rounded.FormatColorFill,
                        title = stringResource(R.string.tip_toolbar_primary_color),
                        summary = stringResource(R.string.tip_toolbar_primary_color_summary),
                        key = "toolbarPrimaryColor",
                        defaultValue = false,
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Rounded.Tonality,
                        title = stringResource(R.string.title_settings_status_bar_darker),
                        summary = stringResource(R.string.summary_settings_status_bar_darker),
                        key = "status_bar_darker",
                        defaultValue = true,
                    )
                }
            }
        }
        item(key = "adaptive") {
            val threadSplitMode = rememberAdaptiveThreadSplitMode()
            val feedDensity by context.dataStore.collectPreferenceAsState(
                stringPreferencesKey(KEY_ADAPTIVE_FEED_DENSITY),
                FEED_DENSITY_AUTO,
            )
            val adaptiveScope = rememberCoroutineScope()
            Column {
                SectionLabel(text = stringResource(R.string.settings_large_screen_section))
                AppearanceCard {
                    SwitchSettingRow(
                        icon = Icons.Rounded.TabletMac,
                        title = stringResource(R.string.settings_adaptive_split_title),
                        summary = stringResource(R.string.settings_adaptive_split_summary),
                        key = KEY_ADAPTIVE_SPLIT_ENABLED,
                        defaultValue = true,
                    )
                    CardDivider()
                    ChoiceSettingRow(
                        icon = Icons.Rounded.Splitscreen,
                        title = stringResource(R.string.settings_adaptive_thread_layout_title),
                        entries = mapOf(
                            THREAD_SPLIT_MODE_SPLIT to stringResource(R.string.settings_adaptive_thread_layout_split),
                            THREAD_SPLIT_MODE_READING_COLUMN to stringResource(R.string.settings_adaptive_thread_layout_single),
                        ),
                        selected = threadSplitMode,
                        onSelect = { selected ->
                            adaptiveScope.launch {
                                context.dataStore.putString(KEY_ADAPTIVE_THREAD_SPLIT_MODE, selected)
                            }
                        },
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Rounded.ViewStream,
                        title = stringResource(R.string.settings_adaptive_reply_single_title),
                        summary = stringResource(R.string.settings_adaptive_reply_single_summary),
                        key = KEY_ADAPTIVE_THREAD_REPLY_SINGLE_COLUMN,
                        defaultValue = false,
                        enabled = threadSplitMode == THREAD_SPLIT_MODE_SPLIT,
                    )
                    CardDivider()
                    ChoiceSettingRow(
                        icon = Icons.Rounded.ViewColumn,
                        title = stringResource(R.string.settings_adaptive_feed_density_title),
                        entries = mapOf(
                            FEED_DENSITY_AUTO to stringResource(R.string.settings_adaptive_feed_density_auto),
                            FEED_DENSITY_SINGLE to stringResource(R.string.settings_adaptive_feed_density_single),
                            FEED_DENSITY_GRID to stringResource(R.string.settings_adaptive_feed_density_grid),
                        ),
                        selected = feedDensity,
                        onSelect = { selected ->
                            adaptiveScope.launch {
                                context.dataStore.putString(KEY_ADAPTIVE_FEED_DENSITY, selected)
                            }
                        },
                    )
                }
            }
        }
        item(key = "motion") {
            Column {
                SectionLabel(text = stringResource(R.string.appearance_motion_section))
                AppearanceCard {
                    SwitchSettingRow(
                        icon = Icons.Rounded.SlowMotionVideo,
                        title = stringResource(R.string.title_reduced_motion),
                        summary = stringResource(R.string.summary_reduced_motion),
                        key = KEY_REDUCED_MOTION,
                        defaultValue = false,
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        title = stringResource(R.string.title_predictive_back),
                        summary = stringResource(R.string.summary_predictive_back),
                        key = "predictive_back",
                        defaultValue = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeModeRows() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var savingMode by remember { mutableStateOf(false) }
    val followSystem by context.dataStore.collectPreferenceAsState(booleanPreferencesKey(ThemeUtil.KEY_FOLLOW_SYSTEM_NIGHT), true)
    val darkStyle by context.dataStore.collectPreferenceAsState(
        stringPreferencesKey(ThemeUtil.KEY_DARK_THEME), ThemeUtil.THEME_AMOLED_DARK,
    )
    val isNight = ExtendedTheme.colors.isNightMode
    ChoiceSettingRow(
        icon = Icons.Rounded.Tonality,
        title = stringResource(R.string.title_theme_mode),
        entries = mapOf(
            "system" to stringResource(R.string.title_seed_follow_system),
            "light" to stringResource(R.string.title_theme_mode_light),
            "dark" to stringResource(R.string.title_theme_mode_dark),
        ),
        selected = if (followSystem) "system" else if (isNight) "dark" else "light",
        enabled = !savingMode,
        onSelect = { mode ->
            savingMode = true
            scope.launch {
                try {
                    val follow = mode == "system"
                    ThemeUtil.setAppearanceMode(follow, if (follow) App.isSystemNight else mode == "dark")
                } catch (_: IOException) {
                    context.toastShort(R.string.settings_save_error)
                } finally {
                    savingMode = false
                }
            }
        },
    )
    CardDivider()
    ChoiceSettingRow(
        icon = Icons.Rounded.DarkMode,
        title = stringResource(R.string.title_dark_style),
        entries = mapOf(
            ThemeUtil.THEME_GREY_DARK to stringResource(R.string.title_dark_style_grey),
            ThemeUtil.THEME_AMOLED_DARK to stringResource(R.string.title_dark_style_amoled),
        ),
        selected = darkStyle,
        onSelect = { style ->
            if (style != darkStyle) {
                context.dataStore.putString(ThemeUtil.KEY_DARK_THEME, style)
                if (isNight) ThemeUtil.switchTheme(style, recordOldTheme = false)
            }
        },
    )
}

private fun appIconOption(dark: Boolean): @Composable () -> Unit = {
    FluxTieBrandIconCanvas(
        spec = IconSpec(isDark = dark),
        isDark = dark,
        shape = RoundedCornerShape(9.dp),
        modifier = Modifier.size(38.dp),
    )
}
