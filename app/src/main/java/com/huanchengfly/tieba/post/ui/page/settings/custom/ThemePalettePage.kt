package com.huanchengfly.tieba.post.ui.page.settings.custom

import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.ChoiceSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingsDetailPage
import com.huanchengfly.tieba.post.ui.page.settings.custom.components.ColorDotGrid
import com.huanchengfly.tieba.post.ui.page.settings.custom.components.HctColorPickerDialog
import com.huanchengfly.tieba.post.ui.page.settings.custom.components.PaletteSwatches
import com.huanchengfly.tieba.post.ui.page.settings.custom.components.PaletteTones
import com.huanchengfly.tieba.post.ui.page.settings.custom.components.palettePreview
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.formatColorHex
import com.huanchengfly.tieba.post.utils.parseColorHexOrNull
import com.materialkolor.PaletteStyle
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.launch
import java.io.IOException

private val seedEnabledKey = booleanPreferencesKey("use_seed_theme")
private val systemColorsKey = booleanPreferencesKey("useDynamicColorTheme")
private val seedColorKey = stringPreferencesKey("custom_primary_color")
private val customSeedsKey = stringPreferencesKey(KEY_CUSTOM_SEED_COLORS)
private val variantKey = stringPreferencesKey("theme_scheme_variant")
private val styleNames = mapOf(
    PaletteStyle.TonalSpot to R.string.scheme_tonal_spot,
    PaletteStyle.Neutral to R.string.scheme_neutral,
    PaletteStyle.Vibrant to R.string.scheme_vibrant,
    PaletteStyle.Expressive to R.string.scheme_expressive,
    PaletteStyle.Fidelity to R.string.scheme_fidelity,
    PaletteStyle.Content to R.string.scheme_content,
    PaletteStyle.Monochrome to R.string.scheme_monochrome,
    PaletteStyle.Rainbow to R.string.scheme_rainbow,
    PaletteStyle.FruitSalad to R.string.scheme_fruit_salad,
)

internal val paletteItemKeys = listOf("theme_color", "palette_style")

@Destination
@Composable
fun ThemePalettePage(navigator: DestinationsNavigator, anchor: String = "") {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val seedEnabled by context.dataStore.collectPreferenceAsState(seedEnabledKey, true)
    val systemColors by context.dataStore.collectPreferenceAsState(systemColorsKey, false)
    val seedHex by context.dataStore.collectPreferenceAsState(seedColorKey, "#FF2196F3")
    val customSeedsRaw by context.dataStore.collectPreferenceAsState(customSeedsKey, "")
    val variantName by context.dataStore.collectPreferenceAsState(variantKey, PaletteStyle.TonalSpot.name)
    val variant = remember(variantName) { styleNames.keys.firstOrNull { it.name == variantName } ?: PaletteStyle.TonalSpot }
    val customSeeds = remember(customSeedsRaw) { parseCustomSeedColors(customSeedsRaw) }
    val seed = remember(seedHex) { Color(parseColorHexOrNull(seedHex) ?: 0xFF2196F3.toInt()) }
    val theme by remember { ThemeUtil.themeState }
    val isNight = ThemeUtil.isNightMode(theme)
    val isAmoled = theme == ThemeUtil.THEME_AMOLED_DARK
    val supportsSystemColors = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val followsSystem = supportsSystemColors && systemColors && !seedEnabled
    val customPicker = rememberDialogState()

    fun selectSeed(hex: String?, addCustom: Boolean = false) {
        scope.launch {
            try {
                context.dataStore.edit { preferences ->
                    preferences[seedEnabledKey] = hex != null
                    preferences[systemColorsKey] = hex == null
                    if (hex != null) {
                        preferences[seedColorKey] = hex
                        if (addCustom) {
                            val stored = parseCustomSeedColors(preferences[customSeedsKey])
                            preferences[customSeedsKey] = serializeCustomSeedColors(stored + hex)
                        }
                    }
                }
                if (!isNight && theme != ThemeUtil.THEME_CUSTOM) ThemeUtil.switchTheme(ThemeUtil.THEME_CUSTOM)
            } catch (_: IOException) {
                context.toastShort(R.string.settings_save_error)
            }
        }
    }

    SettingsDetailPage(R.string.title_theme_palette, navigator, anchor, paletteItemKeys) {
        item(key = "theme_color") {
            Column {
                SectionLabel(text = stringResource(R.string.title_theme_color))
                AppearanceCard {
                    ColorDotGrid(
                        currentSeedHex = seedHex,
                        dynamicSelected = followsSystem,
                        showFollowSystem = supportsSystemColors,
                        isNight = isNight,
                        isAmoled = isAmoled,
                        schemeVariant = variant,
                        customColors = customSeeds,
                        onSelectFollowSystem = { selectSeed(null) },
                        onSelectColor = { selectSeed(it) },
                        onAddColor = { customPicker.show() },
                        onDeleteColor = { hex ->
                            scope.launch {
                                try {
                                    context.dataStore.edit { preferences ->
                                        val stored = parseCustomSeedColors(preferences[customSeedsKey])
                                        preferences[customSeedsKey] = serializeCustomSeedColors(stored - hex)
                                    }
                                } catch (_: IOException) {
                                    context.toastShort(R.string.settings_save_error)
                                }
                            }
                        },
                    )
                }
            }
        }
        item(key = "palette_style") {
            AppearanceCard {
                ChoiceSettingRow(
                    icon = Icons.Rounded.ColorLens,
                    title = stringResource(R.string.title_scheme_style),
                    entries = styleNames.entries.associate { (style, name) -> style.name to stringResource(name) },
                    selected = variant.name,
                    summary = if (followsSystem) stringResource(R.string.summary_palette_uses_system) else null,
                    enabled = !followsSystem,
                    itemIcons = remember(seed, isNight, isAmoled) {
                        styleNames.keys.associate { style -> style.name to styleSwatch(seed, isNight, isAmoled, style) }.toImmutableMap()
                    },
                    onSelect = { name ->
                        scope.launch {
                            try {
                                context.dataStore.edit { it[variantKey] = name }
                            } catch (_: IOException) {
                                context.toastShort(R.string.settings_save_error)
                            }
                        }
                    },
                )
            }
        }
    }
    HctColorPickerDialog(
        dialogState = customPicker,
        initialColor = seed,
        isNight = isNight,
        isAmoled = isAmoled,
        schemeVariant = variant,
        onConfirm = { selectSeed(formatColorHex(it.toArgb()), addCustom = true) },
    )
}

private fun styleSwatch(seed: Color, isNight: Boolean, isAmoled: Boolean, style: PaletteStyle): @Composable () -> Unit = {
    val fallback = ExtendedTheme.colors.divider
    PaletteSwatches(palettePreview(seed, isNight, style, isAmoled) ?: PaletteTones(fallback, fallback, fallback))
}
