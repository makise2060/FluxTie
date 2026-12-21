package com.huanchengfly.tieba.post.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import kotlinx.collections.immutable.persistentListOf

enum class IconShape {
    /** 几何图形（叠楼气泡帖，默认造型） */
    GEOMETRIC,

    /** 液态文字（棱镜折流 F） */
    LIQUID_TEXT,
}

enum class IconPalette {
    /** 极光星云（钴蓝 × 冰青 × 鸢尾紫，默认） */
    AURORA,

    /** 破晓流金（海蓝 × 天青 × 琥珀金） */
    HORIZON,

    /** 冰川极昼（皇室蓝 × 电光青 × 翡翠薄荷） */
    GLACIER,

    /** 动态莫奈（Material You 跟随系统壁纸取色） */
    MONET,
}

data class IconSpec(
    val shape: IconShape = IconShape.GEOMETRIC,
    val palette: IconPalette = IconPalette.AURORA,
    val pinnedDark: Boolean = false,
)

data class IconLayerRes(
    @param:DrawableRes val bgDrawableRes: Int? = null,
    @param:ColorRes val bgColorRes: Int? = null,
    @param:DrawableRes val fgDrawableRes: Int,
)

object LauncherIcons {
    // 真实宿主 Activity（永不禁用，所有桌面图标均由 activity-alias 承载）
    const val MAIN_ACTIVITY = "com.huanchengfly.tieba.post.MainActivityV2"

    // 造型一：几何图形（叠楼气泡帖，默认系列）
    const val NEW_ICON = "com.huanchengfly.tieba.post.MainActivityIconDefault" // 极光星云（默认）
    const val DECK_HORIZON = "com.huanchengfly.tieba.post.MainActivityIconDeckHorizon" // 破晓流金
    const val DECK_GLACIER = "com.huanchengfly.tieba.post.MainActivityIconDeckGlacier" // 冰川极昼

    // 造型二：液态文字（棱镜折流 F，极光星云复用历史 MainActivityIconInvert 保证升级兼容）
    const val NEW_ICON_INVERT = "com.huanchengfly.tieba.post.MainActivityIconInvert"
    const val PRISM_AURORA = NEW_ICON_INVERT
    const val PRISM_HORIZON = "com.huanchengfly.tieba.post.MainActivityIconPrismHorizon"
    const val PRISM_GLACIER = "com.huanchengfly.tieba.post.MainActivityIconPrismGlacier"

    // 常驻暗色水晶独立别名
    const val DECK_AURORA_DARK = "com.huanchengfly.tieba.post.MainActivityIconDeckAuroraDark"
    const val DECK_HORIZON_DARK = "com.huanchengfly.tieba.post.MainActivityIconDeckHorizonDark"
    const val DECK_GLACIER_DARK = "com.huanchengfly.tieba.post.MainActivityIconDeckGlacierDark"
    const val PRISM_AURORA_DARK = "com.huanchengfly.tieba.post.MainActivityIconPrismAuroraDark"
    const val PRISM_HORIZON_DARK = "com.huanchengfly.tieba.post.MainActivityIconPrismHorizonDark"
    const val PRISM_GLACIER_DARK = "com.huanchengfly.tieba.post.MainActivityIconPrismGlacierDark"

    // 双造型动态莫奈别名 + 历史旧版兼容别名
    const val NEW_ICON_THEMED = "com.huanchengfly.tieba.post.MainActivityIconThemed"
    const val PRISM_THEMED = "com.huanchengfly.tieba.post.MainActivityIconPrismThemed"
    const val OLD_ICON = "com.huanchengfly.tieba.post.MainActivityIconOld"

    const val DEFAULT_ICON = NEW_ICON

    val ICONS = persistentListOf(
        NEW_ICON,
        DECK_HORIZON,
        DECK_GLACIER,
        PRISM_AURORA,
        PRISM_HORIZON,
        PRISM_GLACIER,
        DECK_AURORA_DARK,
        DECK_HORIZON_DARK,
        DECK_GLACIER_DARK,
        PRISM_AURORA_DARK,
        PRISM_HORIZON_DARK,
        PRISM_GLACIER_DARK,
        NEW_ICON_THEMED,
        PRISM_THEMED,
        OLD_ICON,
    )

    val SUPPORT_THEMED_ICON = persistentListOf(
        NEW_ICON,
        DECK_HORIZON,
        DECK_GLACIER,
        PRISM_AURORA,
        PRISM_HORIZON,
        PRISM_GLACIER,
        DECK_AURORA_DARK,
        DECK_HORIZON_DARK,
        DECK_GLACIER_DARK,
        PRISM_AURORA_DARK,
        PRISM_HORIZON_DARK,
        PRISM_GLACIER_DARK,
        NEW_ICON_THEMED,
        PRISM_THEMED,
    )

    val THEMED_ICON_MAPPING = mapOf(
        NEW_ICON to NEW_ICON_THEMED,
        DECK_HORIZON to NEW_ICON_THEMED,
        DECK_GLACIER to NEW_ICON_THEMED,
        DECK_AURORA_DARK to NEW_ICON_THEMED,
        DECK_HORIZON_DARK to NEW_ICON_THEMED,
        DECK_GLACIER_DARK to NEW_ICON_THEMED,
        NEW_ICON_THEMED to NEW_ICON_THEMED,
        PRISM_AURORA to PRISM_THEMED,
        PRISM_HORIZON to PRISM_THEMED,
        PRISM_GLACIER to PRISM_THEMED,
        PRISM_AURORA_DARK to PRISM_THEMED,
        PRISM_HORIZON_DARK to PRISM_THEMED,
        PRISM_GLACIER_DARK to PRISM_THEMED,
        PRISM_THEMED to PRISM_THEMED,
    )

    fun normalizeIcon(icon: String?): String = when {
        icon.isNullOrBlank() || icon == MAIN_ACTIVITY -> NEW_ICON
        ICONS.contains(icon) -> icon
        else -> DEFAULT_ICON
    }

    fun resolveSpec(icon: String?, useThemed: Boolean = false): IconSpec {
        val norm = normalizeIcon(icon)
        if (useThemed || norm == NEW_ICON_THEMED || norm == PRISM_THEMED) {
            val shape = if (
                norm == PRISM_THEMED ||
                norm == PRISM_AURORA || norm == PRISM_HORIZON || norm == PRISM_GLACIER ||
                norm == PRISM_AURORA_DARK || norm == PRISM_HORIZON_DARK || norm == PRISM_GLACIER_DARK
            ) IconShape.LIQUID_TEXT else IconShape.GEOMETRIC
            return IconSpec(shape = shape, palette = IconPalette.MONET, pinnedDark = false)
        }
        return when (norm) {
            DECK_HORIZON -> IconSpec(IconShape.GEOMETRIC, IconPalette.HORIZON, pinnedDark = false)
            DECK_GLACIER -> IconSpec(IconShape.GEOMETRIC, IconPalette.GLACIER, pinnedDark = false)
            DECK_AURORA_DARK -> IconSpec(IconShape.GEOMETRIC, IconPalette.AURORA, pinnedDark = true)
            DECK_HORIZON_DARK -> IconSpec(IconShape.GEOMETRIC, IconPalette.HORIZON, pinnedDark = true)
            DECK_GLACIER_DARK -> IconSpec(IconShape.GEOMETRIC, IconPalette.GLACIER, pinnedDark = true)
            PRISM_AURORA -> IconSpec(IconShape.LIQUID_TEXT, IconPalette.AURORA, pinnedDark = false)
            PRISM_HORIZON -> IconSpec(IconShape.LIQUID_TEXT, IconPalette.HORIZON, pinnedDark = false)
            PRISM_GLACIER -> IconSpec(IconShape.LIQUID_TEXT, IconPalette.GLACIER, pinnedDark = false)
            PRISM_AURORA_DARK -> IconSpec(IconShape.LIQUID_TEXT, IconPalette.AURORA, pinnedDark = true)
            PRISM_HORIZON_DARK -> IconSpec(IconShape.LIQUID_TEXT, IconPalette.HORIZON, pinnedDark = true)
            PRISM_GLACIER_DARK -> IconSpec(IconShape.LIQUID_TEXT, IconPalette.GLACIER, pinnedDark = true)
            else -> IconSpec(IconShape.GEOMETRIC, IconPalette.AURORA, pinnedDark = false)
        }
    }

    fun toComponent(spec: IconSpec): String = when (spec.palette) {
        IconPalette.MONET -> if (spec.shape == IconShape.LIQUID_TEXT) PRISM_THEMED else NEW_ICON_THEMED
        IconPalette.AURORA -> when {
            spec.shape == IconShape.GEOMETRIC && spec.pinnedDark -> DECK_AURORA_DARK
            spec.shape == IconShape.GEOMETRIC -> NEW_ICON
            spec.pinnedDark -> PRISM_AURORA_DARK
            else -> PRISM_AURORA
        }
        IconPalette.HORIZON -> when {
            spec.shape == IconShape.GEOMETRIC && spec.pinnedDark -> DECK_HORIZON_DARK
            spec.shape == IconShape.GEOMETRIC -> DECK_HORIZON
            spec.pinnedDark -> PRISM_HORIZON_DARK
            else -> PRISM_HORIZON
        }
        IconPalette.GLACIER -> when {
            spec.shape == IconShape.GEOMETRIC && spec.pinnedDark -> DECK_GLACIER_DARK
            spec.shape == IconShape.GEOMETRIC -> DECK_GLACIER
            spec.pinnedDark -> PRISM_GLACIER_DARK
            else -> PRISM_GLACIER
        }
    }

    fun getLayerRes(spec: IconSpec): IconLayerRes {
        if (spec.palette == IconPalette.MONET) {
            return IconLayerRes(
                bgColorRes = R.color.ic_launcher_new_themed_background,
                fgDrawableRes = if (spec.shape == IconShape.LIQUID_TEXT) {
                    R.drawable.ic_launcher_prism_themed_foreground
                } else {
                    R.drawable.ic_launcher_new_themed_foreground
                }
            )
        }
        val pair = when (spec.shape) {
            IconShape.GEOMETRIC -> when (spec.palette) {
                IconPalette.AURORA -> if (spec.pinnedDark) {
                    R.drawable.ic_launcher_deck_aurora_dark_bg to R.drawable.ic_launcher_deck_aurora_dark_fg
                } else {
                    R.drawable.ic_launcher_new_background to R.drawable.ic_launcher_new_foreground
                }
                IconPalette.HORIZON -> if (spec.pinnedDark) {
                    R.drawable.ic_launcher_deck_horizon_dark_bg to R.drawable.ic_launcher_deck_horizon_dark_fg
                } else {
                    R.drawable.ic_launcher_deck_horizon_bg to R.drawable.ic_launcher_deck_horizon_fg
                }
                IconPalette.GLACIER -> if (spec.pinnedDark) {
                    R.drawable.ic_launcher_deck_glacier_dark_bg to R.drawable.ic_launcher_deck_glacier_dark_fg
                } else {
                    R.drawable.ic_launcher_deck_glacier_bg to R.drawable.ic_launcher_deck_glacier_fg
                }
                IconPalette.MONET -> R.drawable.ic_launcher_new_background to R.drawable.ic_launcher_new_foreground
            }
            IconShape.LIQUID_TEXT -> when (spec.palette) {
                IconPalette.AURORA -> if (spec.pinnedDark) {
                    R.drawable.ic_launcher_prism_aurora_dark_bg to R.drawable.ic_launcher_prism_aurora_dark_fg
                } else {
                    R.drawable.ic_launcher_prism_aurora_bg to R.drawable.ic_launcher_prism_aurora_fg
                }
                IconPalette.HORIZON -> if (spec.pinnedDark) {
                    R.drawable.ic_launcher_prism_horizon_dark_bg to R.drawable.ic_launcher_prism_horizon_dark_fg
                } else {
                    R.drawable.ic_launcher_prism_horizon_bg to R.drawable.ic_launcher_prism_horizon_fg
                }
                IconPalette.GLACIER -> if (spec.pinnedDark) {
                    R.drawable.ic_launcher_prism_glacier_dark_bg to R.drawable.ic_launcher_prism_glacier_dark_fg
                } else {
                    R.drawable.ic_launcher_prism_glacier_bg to R.drawable.ic_launcher_prism_glacier_fg
                }
                IconPalette.MONET -> R.drawable.ic_launcher_prism_aurora_bg to R.drawable.ic_launcher_prism_aurora_fg
            }
        }
        return IconLayerRes(bgDrawableRes = pair.first, fgDrawableRes = pair.second)
    }

    fun getRoundMipmapRes(icon: String?, isThemed: Boolean = false): Int {
        val spec = resolveSpec(icon, isThemed)
        if (spec.palette == IconPalette.MONET) {
            return if (spec.shape == IconShape.LIQUID_TEXT) {
                R.mipmap.ic_launcher_prism_themed_round
            } else {
                R.mipmap.ic_launcher_new_themed_round
            }
        }
        return when (toComponent(spec)) {
            DECK_HORIZON -> R.mipmap.ic_launcher_deck_horizon_round
            DECK_GLACIER -> R.mipmap.ic_launcher_deck_glacier_round
            PRISM_AURORA -> R.mipmap.ic_launcher_prism_aurora_round
            PRISM_HORIZON -> R.mipmap.ic_launcher_prism_horizon_round
            PRISM_GLACIER -> R.mipmap.ic_launcher_prism_glacier_round
            DECK_AURORA_DARK -> R.mipmap.ic_launcher_deck_aurora_dark_round
            DECK_HORIZON_DARK -> R.mipmap.ic_launcher_deck_horizon_dark_round
            DECK_GLACIER_DARK -> R.mipmap.ic_launcher_deck_glacier_dark_round
            PRISM_AURORA_DARK -> R.mipmap.ic_launcher_prism_aurora_dark_round
            PRISM_HORIZON_DARK -> R.mipmap.ic_launcher_prism_horizon_dark_round
            PRISM_GLACIER_DARK -> R.mipmap.ic_launcher_prism_glacier_dark_round
            else -> R.mipmap.ic_launcher_new_round
        }
    }

    const val OLD_LAUNCHER_ICON = "com.huanchengfly.tieba.post.activities.MainActivity"
}

object AppIconUtil {
    const val PREF_KEY_APP_ICON = "app_icon"

    private val context: Context
        get() = App.INSTANCE

    private val appPreferences: AppPreferencesUtils
        get() = context.appPreferences

    fun applySpec(spec: IconSpec) {
        val component = LauncherIcons.toComponent(spec)
        val isMonet = spec.palette == IconPalette.MONET
        appPreferences.appIcon = component
        appPreferences.useThemedIcon = isMonet
        setIcon(icon = component, isThemed = isMonet)
    }

    fun setIcon(
        icon: String = appPreferences.appIcon ?: LauncherIcons.NEW_ICON,
        isThemed: Boolean = appPreferences.useThemedIcon,
    ) {
        // 确保宿主 MainActivityV2 始终启用（自愈历史版本遗留禁用状态）
        context.packageManager.enableComponent(ComponentName(context, LauncherIcons.MAIN_ACTIVITY))

        val normalized = LauncherIcons.normalizeIcon(icon)
        val useThemedIcon = isThemed && LauncherIcons.SUPPORT_THEMED_ICON.contains(normalized)
        val newIcon = if (useThemedIcon) {
            LauncherIcons.THEMED_ICON_MAPPING[normalized] ?: normalized
        } else {
            normalized
        }
        // 先启用目标别名，再禁用其余别名，避免桌面图标瞬时消失
        context.packageManager.enableComponent(ComponentName(context, newIcon))
        LauncherIcons.ICONS.forEach {
            if (it != newIcon) {
                context.packageManager.disableComponent(ComponentName(context, it))
            }
        }
        context.packageManager.disableComponent(
            ComponentName(
                context,
                LauncherIcons.OLD_LAUNCHER_ICON
            )
        )
    }

    fun PackageManager.enableComponent(componentName: ComponentName) {
        setComponentEnabledSetting(
            componentName,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
    }

    fun PackageManager.disableComponent(componentName: ComponentName) {
        setComponentEnabledSetting(
            componentName,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )
    }
}
