package com.huanchengfly.tieba.post.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import kotlinx.collections.immutable.persistentListOf

object LauncherIcons {
    // 真实宿主 Activity（永不禁用，所有桌面图标均由 activity-alias 承载）
    const val MAIN_ACTIVITY = "com.huanchengfly.tieba.post.MainActivityV2"

    // 造型一：叠楼气泡帖（6A 默认系列）
    const val NEW_ICON = "com.huanchengfly.tieba.post.MainActivityIconDefault" // 极光星云（默认）
    const val DECK_HORIZON = "com.huanchengfly.tieba.post.MainActivityIconDeckHorizon" // 破晓流金
    const val DECK_GLACIER = "com.huanchengfly.tieba.post.MainActivityIconDeckGlacier" // 冰川极昼

    // 造型二：棱镜折流（方案 4 第二系列，极光星云复用历史 MainActivityIconInvert 保证覆盖升级兼容）
    const val NEW_ICON_INVERT = "com.huanchengfly.tieba.post.MainActivityIconInvert"
    const val PRISM_AURORA = NEW_ICON_INVERT
    const val PRISM_HORIZON = "com.huanchengfly.tieba.post.MainActivityIconPrismHorizon"
    const val PRISM_GLACIER = "com.huanchengfly.tieba.post.MainActivityIconPrismGlacier"

    // 常驻暗色水晶独立别名（方便用户在任意系统主题下固定使用暗色水晶图标）
    const val DECK_AURORA_DARK = "com.huanchengfly.tieba.post.MainActivityIconDeckAuroraDark"
    const val DECK_HORIZON_DARK = "com.huanchengfly.tieba.post.MainActivityIconDeckHorizonDark"
    const val DECK_GLACIER_DARK = "com.huanchengfly.tieba.post.MainActivityIconDeckGlacierDark"
    const val PRISM_AURORA_DARK = "com.huanchengfly.tieba.post.MainActivityIconPrismAuroraDark"
    const val PRISM_HORIZON_DARK = "com.huanchengfly.tieba.post.MainActivityIconPrismHorizonDark"
    const val PRISM_GLACIER_DARK = "com.huanchengfly.tieba.post.MainActivityIconPrismGlacierDark"

    // 动态莫奈与遗留兼容别名
    const val NEW_ICON_THEMED = "com.huanchengfly.tieba.post.MainActivityIconThemed"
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
        OLD_ICON,
    )

    val LIGHT_TO_DARK = mapOf(
        NEW_ICON to DECK_AURORA_DARK,
        DECK_HORIZON to DECK_HORIZON_DARK,
        DECK_GLACIER to DECK_GLACIER_DARK,
        PRISM_AURORA to PRISM_AURORA_DARK,
        PRISM_HORIZON to PRISM_HORIZON_DARK,
        PRISM_GLACIER to PRISM_GLACIER_DARK,
    )

    val DARK_TO_LIGHT = LIGHT_TO_DARK.entries.associate { (k, v) -> v to k }

    fun normalizeIcon(icon: String?): String = when {
        icon.isNullOrBlank() || icon == MAIN_ACTIVITY -> NEW_ICON
        ICONS.contains(icon) -> icon
        else -> DEFAULT_ICON
    }

    fun isDarkPinned(icon: String?): Boolean = DARK_TO_LIGHT.containsKey(normalizeIcon(icon))

    fun toLightBase(icon: String?): String {
        val norm = normalizeIcon(icon)
        return DARK_TO_LIGHT[norm] ?: norm
    }

    fun toDarkPinned(icon: String?): String = LIGHT_TO_DARK[toLightBase(icon)] ?: DECK_AURORA_DARK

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
    )

    val THEMED_ICON_MAPPING = SUPPORT_THEMED_ICON.associateWith { NEW_ICON_THEMED }

    fun getRoundMipmapRes(icon: String?, isThemed: Boolean = false): Int {
        if (isThemed) return R.mipmap.ic_launcher_new_themed_round
        return when (icon) {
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

    fun getSplashVectorPair(icon: String?): Pair<Int, Int> = when (icon) {
        DECK_HORIZON -> R.drawable.ic_launcher_deck_horizon_bg to R.drawable.ic_launcher_deck_horizon_fg
        DECK_GLACIER -> R.drawable.ic_launcher_deck_glacier_bg to R.drawable.ic_launcher_deck_glacier_fg
        PRISM_AURORA -> R.drawable.ic_launcher_prism_aurora_bg to R.drawable.ic_launcher_prism_aurora_fg
        PRISM_HORIZON -> R.drawable.ic_launcher_prism_horizon_bg to R.drawable.ic_launcher_prism_horizon_fg
        PRISM_GLACIER -> R.drawable.ic_launcher_prism_glacier_bg to R.drawable.ic_launcher_prism_glacier_fg
        DECK_AURORA_DARK -> R.drawable.ic_launcher_deck_aurora_dark_bg to R.drawable.ic_launcher_deck_aurora_dark_fg
        DECK_HORIZON_DARK -> R.drawable.ic_launcher_deck_horizon_dark_bg to R.drawable.ic_launcher_deck_horizon_dark_fg
        DECK_GLACIER_DARK -> R.drawable.ic_launcher_deck_glacier_dark_bg to R.drawable.ic_launcher_deck_glacier_dark_fg
        PRISM_AURORA_DARK -> R.drawable.ic_launcher_prism_aurora_dark_bg to R.drawable.ic_launcher_prism_aurora_dark_fg
        PRISM_HORIZON_DARK -> R.drawable.ic_launcher_prism_horizon_dark_bg to R.drawable.ic_launcher_prism_horizon_dark_fg
        PRISM_GLACIER_DARK -> R.drawable.ic_launcher_prism_glacier_dark_bg to R.drawable.ic_launcher_prism_glacier_dark_fg
        else -> R.drawable.ic_launcher_new_background to R.drawable.ic_launcher_new_foreground
    }

    const val OLD_LAUNCHER_ICON = "com.huanchengfly.tieba.post.activities.MainActivity"
}

object AppIconUtil {
    const val PREF_KEY_APP_ICON = "app_icon"

    private val context: Context
        get() = App.INSTANCE

    private val appPreferences: AppPreferencesUtils
        get() = context.appPreferences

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
