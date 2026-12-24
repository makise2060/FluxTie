package com.huanchengfly.tieba.post.ui.page.settings.custom

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoSizeSelectActual
import androidx.compose.material.icons.rounded.Upcoming
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import android.app.Activity
import android.content.ComponentName
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewCompact
import com.huanchengfly.tieba.post.ui.page.settings.components.settingsListContentPadding
import com.huanchengfly.tieba.post.App
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.activities.AppFontSizeActivity
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.goToActivity
import com.huanchengfly.tieba.post.rememberPreferenceAsMutableState
import com.huanchengfly.tieba.post.rememberPreferenceAsState
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.SwitchSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.custom.components.ColorDotGrid
import com.huanchengfly.tieba.post.ui.page.settings.custom.components.HctColorPickerDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.FluxTieBrandIconCanvas
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch as FluxSwitch
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.utils.AppIconUtil
import com.huanchengfly.tieba.post.utils.IconPalette
import com.huanchengfly.tieba.post.utils.IconShape
import com.huanchengfly.tieba.post.utils.IconSpec
import com.huanchengfly.tieba.post.utils.LauncherIcons
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.formatColorHex
import com.huanchengfly.tieba.post.utils.parseColorHexOrNull
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

private fun parseSeedColor(hex: String): Color =
    Color(parseColorHexOrNull(hex) ?: 0xFF2196F3.toInt())

private data class DarkStyleOption(
    val id: String,
    val name: String,
)

// 深色样式可选项（旧的静谧蓝已随前代主题一并移除）
private val DarkStyleOptions = listOf(
    DarkStyleOption(ThemeUtil.THEME_GREY_DARK, "grey"),
    DarkStyleOption(ThemeUtil.THEME_AMOLED_DARK, "amoled"),
)

/** 外观设置各分组 itemKey（顺序即列表顺序），供搜索锚点定位。 */
private val customSettingsItemKeys = listOf(
    "theme_mode_label", "theme_mode", "dark_style_label", "dark_style", "theme_color_label",
    "theme_color", "palette_style_label", "palette_style", "app_icon_label", "app_icon",
    "background_label", "background", "more_label", "more", "font_size_label", "font_size"
)

@Destination
@Composable
fun CustomSettingsPage(
    navigator: DestinationsNavigator,
    anchor: String = "",
) {
    val context = LocalContext.current
    val darkStyleNames = mapOf(
        ThemeUtil.THEME_GREY_DARK to stringResource(id = R.string.title_dark_style_grey),
        ThemeUtil.THEME_AMOLED_DARK to stringResource(id = R.string.title_dark_style_amoled),
    )
    val currentTheme by remember { ThemeUtil.themeState }
    var followSystemNight by rememberPreferenceAsMutableState(
        key = booleanPreferencesKey("follow_system_night"),
        defaultValue = true
    )
    var darkTheme by rememberPreferenceAsMutableState(
        key = stringPreferencesKey(ThemeUtil.KEY_DARK_THEME),
        defaultValue = ThemeUtil.THEME_AMOLED_DARK
    )
    var schemeVariant by rememberPreferenceAsMutableState(
        key = stringPreferencesKey("theme_scheme_variant"),
        defaultValue = "TonalSpot"
    )
    var useSeedTheme by rememberPreferenceAsMutableState(
        key = booleanPreferencesKey("use_seed_theme"),
        defaultValue = true
    )
    var seedColorPref by rememberPreferenceAsMutableState(
        key = stringPreferencesKey("custom_primary_color"),
        defaultValue = "#FF2196F3"
    )
    var customColorsRaw by rememberPreferenceAsMutableState(
        key = stringPreferencesKey(KEY_CUSTOM_SEED_COLORS),
        defaultValue = ""
    )
    val customColors = remember(customColorsRaw) { parseCustomSeedColors(customColorsRaw) }
    // 「跟随系统」= Monet（与种子色互斥：选色卡/自定义色会关掉 dynamic）
    val useDynamicColorTheme by context.dataStore.collectPreferenceAsState(
        key = booleanPreferencesKey("useDynamicColorTheme"),
        defaultValue = false
    )
    val dynamicSelected = useDynamicColorTheme && !useSeedTheme

    val currentIsNight = ThemeUtil.isNightMode()
    val oldTheme by rememberPreferenceAsState(
        key = stringPreferencesKey(ThemeUtil.KEY_OLD_THEME),
        defaultValue = ThemeUtil.THEME_CUSTOM
    )
    val lightPreviewTheme = if (currentIsNight) oldTheme else currentTheme
    val hapticFeedback = LocalHapticFeedback.current
    val schemeStyleLabel = stringResource(id = R.string.title_scheme_style)
    val variantTonalSpot = stringResource(id = R.string.scheme_tonal_spot)
    val variantNeutral = stringResource(id = R.string.scheme_neutral)
    val variantVibrant = stringResource(id = R.string.scheme_vibrant)
    val variantExpressive = stringResource(id = R.string.scheme_expressive)
    val variantFidelity = stringResource(id = R.string.scheme_fidelity)
    val variantContent = stringResource(id = R.string.scheme_content)
    val variantMonochrome = stringResource(id = R.string.scheme_monochrome)
    val variantRainbow = stringResource(id = R.string.scheme_rainbow)
    val variantFruitSalad = stringResource(id = R.string.scheme_fruit_salad)

    val schemeVariants = listOf(
        "TonalSpot", "Neutral", "Vibrant", "Expressive", "Fidelity",
        "Content", "Monochrome", "Rainbow", "FruitSalad",
    )
    val variantLabels = mapOf(
        "TonalSpot" to variantTonalSpot,
        "Neutral" to variantNeutral,
        "Vibrant" to variantVibrant,
        "Expressive" to variantExpressive,
        "Fidelity" to variantFidelity,
        "Content" to variantContent,
        "Monochrome" to variantMonochrome,
        "Rainbow" to variantRainbow,
        "FruitSalad" to variantFruitSalad,
    )

    // HCT 自定义取色器
    val hctPickerDialogState = rememberDialogState()
    val initialPickerColor = parseSeedColor(seedColorPref)

    /** 选定种子色的统一写入（预设/自定义共用） */
    fun applySeedColor(hex: String) {
        seedColorPref = hex
        useSeedTheme = true
        ThemeUtil.setUseDynamicTheme(false)
        ThemeUtil.switchTheme(ThemeUtil.THEME_CUSTOM)
    }

    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            TitleCentredToolbar(
                title = {
                    Text(
                        text = stringResource(id = R.string.title_settings_custom),
                        fontWeight = FontWeight.Bold, style = MaterialTheme.typography.h6
                    )
                },
                navigationIcon = {
                    BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                }
            )
        },
    ) { paddingValues ->
        // 设置搜索锚点定位
        val listState = rememberLazyListState()
        LaunchedEffect(anchor) {
            if (anchor.isNotBlank()) {
                val index = customSettingsItemKeys.indexOf(anchor)
                if (index >= 0) {
                    kotlinx.coroutines.delay(150)
                    listState.animateScrollToItem(index)
                }
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = settingsListContentPadding()
        ) {
            // ── 主题模式
            item(key = "theme_mode_label") {
                SectionLabel(text = stringResource(id = R.string.title_theme_mode), icon = Icons.Rounded.BrightnessAuto)
            }
            item(key = "theme_mode") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                ) {
                    ModeCard(
                        label = stringResource(id = R.string.title_theme_mode_auto),
                        icon = Icons.Rounded.BrightnessAuto,
                        selected = followSystemNight,
                        onClick = {
                            followSystemNight = true
                            // 选「自动」后立即按当前系统夜态对账，不等到下一次 onResume 才生效（issue #10）
                            (context as? Activity)?.let { activity ->
                                if (App.isSystemNight && !ThemeUtil.isNightMode()) {
                                    ThemeUtil.switchToNightMode(activity, false)
                                } else if (!App.isSystemNight && ThemeUtil.isNightMode()) {
                                    ThemeUtil.switchFromNightMode(activity, false)
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                        preview = {
                            Row(Modifier.fillMaxSize()) {
                                MiniScreenPreview(theme = lightPreviewTheme, modifier = Modifier.weight(1f))
                                MiniScreenPreview(theme = darkTheme, modifier = Modifier.weight(1f))
                            }
                        }
                    )
                    ModeCard(
                        label = stringResource(id = R.string.title_theme_mode_light),
                        icon = Icons.Rounded.LightMode,
                        selected = !followSystemNight && !currentIsNight,
                        onClick = {
                            followSystemNight = false
                            if (ThemeUtil.isNightMode()) ThemeUtil.switchNightMode()
                        },
                        modifier = Modifier.weight(1f),
                        preview = { MiniScreenPreview(theme = lightPreviewTheme, modifier = Modifier.fillMaxSize()) }
                    )
                    ModeCard(
                        label = stringResource(id = R.string.title_theme_mode_dark),
                        icon = Icons.Rounded.DarkMode,
                        selected = !followSystemNight && currentIsNight,
                        onClick = {
                            followSystemNight = false
                            if (!ThemeUtil.isNightMode()) ThemeUtil.switchNightMode()
                        },
                        modifier = Modifier.weight(1f),
                        preview = { MiniScreenPreview(theme = darkTheme, modifier = Modifier.fillMaxSize()) }
                    )
                }
            }

            // ── 深色样式
            item(key = "dark_style_label") {
                SectionLabel(text = stringResource(id = R.string.title_dark_style), icon = Icons.Rounded.DarkMode)
            }
            item(key = "dark_style") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                ) {
                    DarkStyleOptions.forEach { option ->
                        DarkStyleCard(
                            name = darkStyleNames[option.id] ?: option.id,
                            theme = option.id,
                            selected = darkTheme == option.id,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                darkTheme = option.id
                                if (ThemeUtil.isNightMode()) {
                                    ThemeUtil.switchTheme(option.id, recordOldTheme = false)
                                }
                            }
                        )
                    }
                }
            }

            // ── 主题色彩（MD3 种子色点网格 + 跟随系统 + HCT 自定义取色器）
            item(key = "theme_color_label") {
                SectionLabel(text = stringResource(id = R.string.title_theme_color), icon = Icons.Rounded.Palette)
            }
            item(key = "theme_color") {
                ColorDotGrid(
                    currentSeedHex = seedColorPref,
                    dynamicSelected = dynamicSelected,
                    showFollowSystem = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    isNight = currentIsNight,
                    schemeVariant = schemeVariant,
                    customColors = customColors,
                    onSelectFollowSystem = {
                        useSeedTheme = false
                        ThemeUtil.setUseDynamicTheme(true)
                        ThemeUtil.switchTheme(ThemeUtil.THEME_CUSTOM)
                    },
                    onSelectColor = { hex -> applySeedColor(hex) },
                    onAddColor = { hctPickerDialogState.show() },
                    onDeleteColor = { hex ->
                        customColorsRaw = serializeCustomSeedColors(customColors - hex)
                    },
                )
            }

            // ── 配色风格（MD3 DynamicSchemeVariant，色卡即预览）
            item(key = "palette_style_label") {
                SectionLabel(text = schemeStyleLabel)
            }
            item(key = "palette_style") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 5.dp)
                ) {
                    schemeVariants.forEach { variantId ->
                        val style = runCatching { PaletteStyle.valueOf(variantId) }
                            .getOrDefault(PaletteStyle.TonalSpot)
                        val variantScheme = remember(seedColorPref, variantId, currentIsNight) {
                            dynamicColorScheme(
                                seedColor = parseSeedColor(seedColorPref),
                                isDark = currentIsNight,
                                style = style,
                            )
                        }
                        VariantCard(
                            label = variantLabels[variantId] ?: variantId,
                            primary = variantScheme.primary,
                            secondary = variantScheme.secondary,
                            tertiary = variantScheme.tertiary,
                            selected = schemeVariant == variantId,
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                schemeVariant = variantId
                                if (useSeedTheme && currentTheme != ThemeUtil.THEME_CUSTOM) {
                                    ThemeUtil.switchTheme(ThemeUtil.THEME_CUSTOM)
                                }
                            }
                        )
                    }
                }
            }

            // ── 应用图标（几何图形 / 液态文字 × 四色阶 × 常驻暗色水晶 + 实时启动动效预览）
            item(key = "app_icon_label") {
                SectionLabel(text = stringResource(id = R.string.settings_app_icon))
            }
            item(key = "app_icon") {
                AppearanceCard {
                    val haptic = LocalHapticFeedback.current
                    val systemDark = isSystemInDarkTheme()
                    var currentSpec by remember {
                        mutableStateOf(
                            LauncherIcons.resolveSpec(
                                icon = context.appPreferences.appIcon,
                                useThemed = context.appPreferences.useThemedIcon
                            )
                        )
                    }
                    var appliedSpec by remember { mutableStateOf(currentSpec) }
                    val latestSpec by rememberUpdatedState(currentSpec)
                    val lifecycleOwner = LocalLifecycleOwner.current

                    // 退出页面或退到后台时再提交 PackageManager 别名切换，
                    // 避免在多步选造型/配色/暗色过程中被 Android 12+ 提前关闭当前页面
                    DisposableEffect(lifecycleOwner) {
                        val flushIfNeeded = {
                            if (latestSpec != appliedSpec) {
                                appliedSpec = latestSpec
                                AppIconUtil.applySpec(latestSpec)
                            }
                        }
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_STOP) {
                                flushIfNeeded()
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                            flushIfNeeded()
                        }
                    }

                    var replayNonce by remember { mutableIntStateOf(0) }
                    val previewIntro = remember { Animatable(1f) }
                    LaunchedEffect(currentSpec, replayNonce) {
                        if (replayNonce > 0) {
                            previewIntro.snapTo(0f)
                            previewIntro.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 580, easing = LinearEasing)
                            )
                        }
                    }

                    val applyNewSpec: (IconSpec) -> Unit = { newSpec ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentSpec = newSpec
                        replayNonce += 1
                        // 立即落盘偏好，桌面别名在退出页面/切后台时平滑生效
                        context.appPreferences.appIcon = LauncherIcons.toComponent(newSpec)
                        context.appPreferences.useThemedIcon = newSpec.palette == IconPalette.MONET
                    }

                    val isMonet = currentSpec.palette == IconPalette.MONET
                    val previewIsDark = !isMonet && (currentSpec.pinnedDark || systemDark)
                    val stageBg by animateColorAsState(
                        targetValue = when {
                            isMonet -> ExtendedTheme.colors.primary.copy(alpha = if (ExtendedTheme.colors.isNightMode) 0.16f else 0.10f)
                            previewIsDark -> Color(0xFF0D111C)
                            else -> Color(0xFFEEF3FB)
                        },
                        animationSpec = tween(durationMillis = MotionTokens.DurationNormal),
                        label = "iconStageBg"
                    )
                    val stageTitleColor by animateColorAsState(
                        targetValue = if (previewIsDark) Color(0xFFF8FAFC) else ExtendedTheme.colors.text,
                        animationSpec = tween(durationMillis = MotionTokens.DurationNormal),
                        label = "iconStageTitle"
                    )
                    val stageSubColor by animateColorAsState(
                        targetValue = if (previewIsDark) Color(0xFF94A3B8) else ExtendedTheme.colors.textSecondary,
                        animationSpec = tween(durationMillis = MotionTokens.DurationNormal),
                        label = "iconStageSub"
                    )

                    val shapeTitle = stringResource(
                        id = if (currentSpec.shape == IconShape.GEOMETRIC) {
                            R.string.icon_shape_geometric
                        } else {
                            R.string.icon_shape_liquid_text
                        }
                    )
                    val paletteTitle = stringResource(
                        id = when (currentSpec.palette) {
                            IconPalette.AURORA -> R.string.icon_palette_aurora
                            IconPalette.HORIZON -> R.string.icon_palette_horizon
                            IconPalette.GLACIER -> R.string.icon_palette_glacier
                            IconPalette.MONET -> R.string.icon_palette_monet
                        }
                    )
                    val modeTag = stringResource(
                        id = when {
                            isMonet -> R.string.icon_mode_themed
                            currentSpec.pinnedDark -> R.string.icon_mode_dark
                            else -> R.string.icon_mode_auto
                        }
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 1. 顶部实时动态预览舞台（点击大图标随时重播该图标专属启动动画）
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(stageBg)
                                .border(
                                    width = 1.dp,
                                    color = if (previewIsDark) Color.White.copy(alpha = 0.08f)
                                    else ExtendedTheme.colors.divider.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        replayNonce += 1
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            FluxTieBrandIconCanvas(
                                spec = currentSpec,
                                isDark = previewIsDark,
                                introProgress = previewIntro.value,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .size(72.dp)
                                    .shadow(
                                        elevation = if (previewIsDark) 10.dp else 6.dp,
                                        shape = RoundedCornerShape(18.dp),
                                        ambientColor = Color.Black.copy(alpha = 0.25f),
                                        spotColor = Color.Black.copy(alpha = 0.28f)
                                    )
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "$shapeTitle · $paletteTitle",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = stageTitleColor,
                                    maxLines = 1
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                if (previewIsDark) Color.White.copy(alpha = 0.12f)
                                                else ExtendedTheme.colors.primary.copy(alpha = 0.12f)
                                            )
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = modeTag,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (previewIsDark) Color(0xFF7DD3FC) else ExtendedTheme.colors.primary,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = stageSubColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(id = R.string.icon_preview_replay_hint),
                                        fontSize = 11.sp,
                                        color = stageSubColor,
                                        maxLines = 2
                                    )
                                }
                            }
                        }

                        // 2. 造型两段式分段胶囊：几何图形 ｜ 液态文字
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ExtendedTheme.colors.divider.copy(alpha = 0.24f))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                IconShape.GEOMETRIC to R.string.icon_shape_geometric,
                                IconShape.LIQUID_TEXT to R.string.icon_shape_liquid_text,
                            ).forEach { (shape, titleRes) ->
                                val active = currentSpec.shape == shape
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            if (active) ExtendedTheme.colors.primary
                                            else Color.Transparent
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {
                                                if (currentSpec.shape != shape) {
                                                    applyNewSpec(currentSpec.copy(shape = shape))
                                                }
                                            }
                                        )
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(id = titleRes),
                                        fontSize = 13.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) ExtendedTheme.colors.onAccent else ExtendedTheme.colors.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // 3. 四款配色矩阵（极光星云 / 破晓流金 / 冰川极昼 / 动态莫奈）—— 全满铺无白边
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(
                                IconPalette.AURORA to R.string.icon_palette_aurora,
                                IconPalette.HORIZON to R.string.icon_palette_horizon,
                                IconPalette.GLACIER to R.string.icon_palette_glacier,
                                IconPalette.MONET to R.string.icon_palette_monet,
                            ).forEach { (palette, labelRes) ->
                                val cardSpec = IconSpec(
                                    shape = currentSpec.shape,
                                    palette = palette,
                                    pinnedDark = if (palette == IconPalette.MONET) false else currentSpec.pinnedDark
                                )
                                val cardDark = palette != IconPalette.MONET && (currentSpec.pinnedDark || systemDark)
                                IconOptionCard(
                                    label = stringResource(id = labelRes),
                                    spec = cardSpec,
                                    isDark = cardDark,
                                    selected = currentSpec.palette == palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = { applyNewSpec(cardSpec) }
                                )
                            }
                        }
                    }

                    CardDivider()

                    // 4. 底部清爽开关：常驻暗色水晶
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                enabled = !isMonet,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    applyNewSpec(currentSpec.copy(pinnedDark = !currentSpec.pinnedDark))
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isMonet) Icons.Rounded.AutoAwesome else Icons.Rounded.NightsStay,
                            contentDescription = null,
                            tint = if (isMonet) ExtendedTheme.colors.textSecondary.copy(alpha = 0.55f)
                            else ExtendedTheme.colors.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.icon_mode_dark),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isMonet) ExtendedTheme.colors.textSecondary else ExtendedTheme.colors.text
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(
                                    id = if (isMonet) R.string.icon_pinned_dark_monet_hint
                                    else R.string.icon_pinned_dark_summary
                                ),
                                fontSize = 12.sp,
                                color = ExtendedTheme.colors.textSecondary
                            )
                        }
                        FluxSwitch(
                            checked = !isMonet && currentSpec.pinnedDark,
                            enabled = !isMonet,
                            onCheckedChange = { checked ->
                                applyNewSpec(currentSpec.copy(pinnedDark = checked))
                            }
                        )
                    }
                }
            }

            // ── 界面背景图（透明度/模糊度调节）
            item(key = "background_label") {
                SectionLabel(
                    text = stringResource(id = R.string.title_background_image_section),
                    icon = Icons.Rounded.PhotoSizeSelectActual
                )
            }
            item(key = "background") {
                BackgroundImageSetting()
            }

            // ── 更多
            item(key = "more_label") {
                SectionLabel(text = stringResource(id = R.string.title_theme_more))
            }
            item(key = "more") {
                AppearanceCard {
                    SwitchSettingRow(
                        icon = Icons.Rounded.PhotoSizeSelectActual,
                        title = stringResource(id = R.string.title_settings_status_bar_darker),
                        summary = stringResource(id = R.string.summary_settings_status_bar_darker),
                        key = "status_bar_darker",
                        defaultValue = true,
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Rounded.FormatColorFill,
                        title = stringResource(id = R.string.tip_toolbar_primary_color),
                        summary = stringResource(id = R.string.tip_toolbar_primary_color_summary),
                        key = "toolbarPrimaryColor",
                        defaultValue = false,
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Rounded.ViewAgenda,
                        title = stringResource(id = R.string.settings_forum_single),
                        key = "listSingle",
                        defaultValue = false,
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Rounded.Explore,
                        title = stringResource(id = R.string.title_hide_explore),
                        key = "hideExplore",
                        defaultValue = false,
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Rounded.Dock,
                        title = stringResource(id = R.string.title_floating_bottom_nav),
                        summary = stringResource(id = R.string.summary_floating_bottom_nav),
                        key = "floatingBottomNav",
                        defaultValue = true,
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Rounded.Upcoming,
                        title = stringResource(id = R.string.title_lift_up_bottom_bar),
                        summary = stringResource(id = R.string.summary_lift_up_bottom_bar),
                        key = "liftUpBottomBar",
                        defaultValue = true,
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Rounded.ViewCompact,
                        title = stringResource(id = R.string.title_compact_feed_card),
                        summary = stringResource(id = R.string.tip_compact_feed_card_summary),
                        key = "compact_feed_card",
                        defaultValue = false,
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Rounded.Forum,
                        title = stringResource(id = R.string.title_feed_card_show_forum_name),
                        summary = stringResource(id = R.string.tip_feed_card_show_forum_name_summary),
                        key = "feed_card_show_forum_name",
                        defaultValue = false,
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Rounded.Animation,
                        title = stringResource(id = R.string.title_splash_animation),
                        summary = stringResource(id = R.string.tip_splash_animation_summary),
                        key = "splash_animation_enabled",
                        defaultValue = true,
                    )
                }
            }

            // ── 字体
            item(key = "font_size_label") {
                SectionLabel(text = stringResource(id = R.string.title_custom_font_size))
            }
            item(key = "font_size") {
                AppearanceCard {
                    SettingRow(
                        icon = Icons.Rounded.FontDownload,
                        title = stringResource(id = R.string.title_custom_font_size),
                        onClick = { context.goToActivity<AppFontSizeActivity>() }
                    )
                }
            }
        }
    }

    HctColorPickerDialog(
        dialogState = hctPickerDialogState,
        initialColor = initialPickerColor,
        isNight = currentIsNight,
        schemeVariant = schemeVariant,
        onConfirm = { color ->
            val hex = formatColorHex(color.toArgb())
            applySeedColor(hex)
            customColorsRaw = serializeCustomSeedColors(customColors + hex)
        }
    )
}

@Composable
private fun ThemeMiniColors(theme: String): Triple<Color, Color, Color> {
    val context = LocalContext.current
    val background = remember(theme) {
        Color(App.ThemeDelegate.getColorByAttr(context, R.attr.colorBackground, theme))
    }
    val primary = remember(theme) {
        Color(App.ThemeDelegate.getColorByAttr(context, R.attr.colorNewPrimary, theme))
    }
    val text = remember(theme) {
        Color(App.ThemeDelegate.getColorByAttr(context, R.attr.colorText, theme))
    }
    return Triple(background, primary, text)
}

@Composable
private fun MiniScreenPreview(
    theme: String,
    modifier: Modifier = Modifier,
) {
    val (background, primary, text) = ThemeMiniColors(theme)
    Column(
        modifier = modifier
            .background(background)
            .padding(5.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(primary)
        )
        Spacer(modifier = Modifier.size(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.6f)
                .height(4.dp)
                .clip(CircleShape)
                .background(text.copy(alpha = 0.55f))
        )
        Spacer(modifier = Modifier.size(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(3.dp))
                .background(text.copy(alpha = 0.12f))
        )
        Spacer(modifier = Modifier.size(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .height(4.dp)
                .clip(CircleShape)
                .background(text.copy(alpha = 0.3f))
        )
    }
}

@Composable
private fun ModeCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    preview: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val borderColor by animateColorAsState(
        targetValue = if (selected) ExtendedTheme.colors.primary else ExtendedTheme.colors.divider,
        animationSpec = tween(durationMillis = 200),
        label = "modeCardBorder"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                color = if (selected) {
                    ExtendedTheme.colors.primary.copy(alpha = 0.10f)
                } else {
                    ExtendedTheme.colors.card
                }
            )
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.35f)
                .clip(RoundedCornerShape(12.dp))
        ) {
            preview()
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(id = R.string.desc_checked),
                    tint = ExtendedTheme.colors.background,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(ExtendedTheme.colors.primary)
                        .padding(3.dp)
                )
            }
        }
        Spacer(modifier = Modifier.size(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) ExtendedTheme.colors.primary else ExtendedTheme.colors.textSecondary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = if (selected) ExtendedTheme.colors.primary else ExtendedTheme.colors.text
            )
        }
    }
}


@Composable
private fun DarkStyleCard(
    name: String,
    theme: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val (background, primary, _) = ThemeMiniColors(theme)
    val borderColor by animateColorAsState(
        targetValue = if (selected) ExtendedTheme.colors.primary else ExtendedTheme.colors.divider,
        animationSpec = tween(durationMillis = 200),
        label = "darkStyleBorder"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(background)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(12.dp)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.NightsStay,
                contentDescription = null,
                tint = primary,
                modifier = Modifier.size(18.dp)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(id = R.string.desc_checked),
                    tint = background,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(primary)
                        .padding(2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.size(6.dp))
        Text(
            text = name,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            textAlign = TextAlign.Center,
            color = if (selected) ExtendedTheme.colors.primary else ExtendedTheme.colors.text
        )
    }
}

@Composable
private fun VariantCard(
    label: String,
    primary: Color,
    secondary: Color,
    tertiary: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val borderColor by animateColorAsState(
        targetValue = if (selected) ExtendedTheme.colors.primary else ExtendedTheme.colors.divider,
        animationSpec = tween(durationMillis = 200),
        label = "variantBorder"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(120.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(color = ExtendedTheme.colors.card)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .background(primary)
        )
        Spacer(modifier = Modifier.size(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(primary, secondary, tertiary).forEach { color ->
                Spacer(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
        Spacer(modifier = Modifier.size(4.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) ExtendedTheme.colors.primary else ExtendedTheme.colors.text,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Spacer(modifier = Modifier.size(8.dp))
    }
}

/**
 * 应用图标选项卡：直接复用原生满铺圆角矢量绘制，杜绝系统 AdaptiveIcon 圆形裁切露白边。
 */
@Composable
private fun IconOptionCard(
    label: String,
    spec: IconSpec,
    isDark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ringColor by animateColorAsState(
        targetValue = if (selected) ExtendedTheme.colors.primary else Color.Transparent,
        animationSpec = tween(durationMillis = MotionTokens.DurationFast),
        label = "iconOptionRing"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(RoundedCornerShape(17.dp))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) ringColor else ExtendedTheme.colors.divider.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(17.dp)
                )
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            FluxTieBrandIconCanvas(
                spec = spec,
                isDark = isDark,
                introProgress = 1f,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxSize()
            )
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(2.dp)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(ExtendedTheme.colors.primary)
                        .border(1.5.dp, ExtendedTheme.colors.card, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = stringResource(id = R.string.desc_checked),
                        tint = ExtendedTheme.colors.onAccent,
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) ExtendedTheme.colors.primary else ExtendedTheme.colors.textSecondary,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}
