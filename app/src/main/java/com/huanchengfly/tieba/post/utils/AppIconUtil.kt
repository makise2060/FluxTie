package com.huanchengfly.tieba.post.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.dataStore
import kotlinx.collections.immutable.persistentListOf

/**
 * 桌面图标配置：仅保留「浅色 / 暗色」明暗双模式（均基于 C1 主帖与液态玻璃回帖造型，支持 Android 13+ 系统单色主题图标）。
 */
data class IconSpec(
    val isDark: Boolean = false,
)

data class IconLayerRes(
    @param:DrawableRes val bgDrawableRes: Int,
    @param:DrawableRes val fgDrawableRes: Int,
)

internal enum class LauncherIconMode { System, Light, Dark }

object LauncherIcons {
    // 真实宿主 Activity（永不禁用，所有桌面图标均由 activity-alias 承载）
    const val MAIN_ACTIVITY = "com.huanchengfly.tieba.post.MainActivityV2"

    // 现行明暗双模式别名
    const val NEW_ICON = "com.huanchengfly.tieba.post.MainActivityIconDefault" // 浅色模式（默认）
    const val DARK_ICON = "com.huanchengfly.tieba.post.MainActivityIconDeckAuroraDark" // 暗色模式

    // 历史遗留别名（仅保留常量用于升级平滑迁移与禁用清理）
    const val DECK_HORIZON = "com.huanchengfly.tieba.post.MainActivityIconDeckHorizon"
    const val DECK_GLACIER = "com.huanchengfly.tieba.post.MainActivityIconDeckGlacier"
    const val NEW_ICON_INVERT = "com.huanchengfly.tieba.post.MainActivityIconInvert"
    const val PRISM_HORIZON = "com.huanchengfly.tieba.post.MainActivityIconPrismHorizon"
    const val PRISM_GLACIER = "com.huanchengfly.tieba.post.MainActivityIconPrismGlacier"
    const val DECK_HORIZON_DARK = "com.huanchengfly.tieba.post.MainActivityIconDeckHorizonDark"
    const val DECK_GLACIER_DARK = "com.huanchengfly.tieba.post.MainActivityIconDeckGlacierDark"
    const val PRISM_AURORA_DARK = "com.huanchengfly.tieba.post.MainActivityIconPrismAuroraDark"
    const val PRISM_HORIZON_DARK = "com.huanchengfly.tieba.post.MainActivityIconPrismHorizonDark"
    const val PRISM_GLACIER_DARK = "com.huanchengfly.tieba.post.MainActivityIconPrismGlacierDark"
    const val NEW_ICON_THEMED = "com.huanchengfly.tieba.post.MainActivityIconThemed"
    const val PRISM_THEMED = "com.huanchengfly.tieba.post.MainActivityIconPrismThemed"
    const val OLD_ICON = "com.huanchengfly.tieba.post.MainActivityIconOld"
    private const val LIGHT_ICON = "com.huanchengfly.tieba.post.MainActivityIconLight"

    const val DEFAULT_ICON = "system"

    private val LEGACY_DARK_ICONS = setOf(
        DARK_ICON,
        DECK_HORIZON_DARK,
        DECK_GLACIER_DARK,
        PRISM_AURORA_DARK,
        PRISM_HORIZON_DARK,
        PRISM_GLACIER_DARK,
    )

    val ICONS = persistentListOf(
        NEW_ICON,
        LIGHT_ICON,
        DARK_ICON,
        DECK_HORIZON,
        DECK_GLACIER,
        NEW_ICON_INVERT,
        PRISM_HORIZON,
        PRISM_GLACIER,
        DECK_HORIZON_DARK,
        DECK_GLACIER_DARK,
        PRISM_AURORA_DARK,
        PRISM_HORIZON_DARK,
        PRISM_GLACIER_DARK,
        NEW_ICON_THEMED,
        PRISM_THEMED,
        OLD_ICON,
    )

    internal fun preferenceMode(icon: String?, useThemed: Boolean = false): LauncherIconMode = when {
        icon == null || icon == DEFAULT_ICON || useThemed || icon == NEW_ICON_THEMED || icon == PRISM_THEMED -> LauncherIconMode.System
        icon in LEGACY_DARK_ICONS -> LauncherIconMode.Dark
        else -> LauncherIconMode.Light
    }

    fun resolveSpec(icon: String?, useThemed: Boolean = false): IconSpec {
        return IconSpec(isDark = when (preferenceMode(icon, useThemed)) {
            LauncherIconMode.System -> App.isSystemNight
            LauncherIconMode.Light -> false
            LauncherIconMode.Dark -> true
        })
    }

    internal fun toComponent(mode: LauncherIconMode, systemDark: Boolean = false): String = when (mode) {
        LauncherIconMode.System -> if (systemDark) DARK_ICON else NEW_ICON
        LauncherIconMode.Light -> LIGHT_ICON
        LauncherIconMode.Dark -> DARK_ICON
    }

    fun getLayerRes(spec: IconSpec): IconLayerRes =
        if (spec.isDark) {
            IconLayerRes(
                bgDrawableRes = R.drawable.ic_launcher_deck_aurora_dark_bg,
                fgDrawableRes = R.drawable.ic_launcher_deck_aurora_dark_fg,
            )
        } else {
            IconLayerRes(
                bgDrawableRes = R.drawable.ic_launcher_new_background,
                fgDrawableRes = R.drawable.ic_launcher_new_foreground,
            )
        }

    fun getRoundMipmapRes(icon: String?, isThemed: Boolean = false): Int {
        val spec = resolveSpec(icon, isThemed)
        return if (spec.isDark) {
            R.mipmap.ic_launcher_deck_aurora_dark_round
        } else {
            R.mipmap.ic_launcher_new_round
        }
    }

    const val OLD_LAUNCHER_ICON = "com.huanchengfly.tieba.post.activities.MainActivity"
}

object AppIconUtil {
    const val PREF_KEY_APP_ICON = "app_icon"
    private var appliedIcon: String? = null

    private val context: Context
        get() = App.INSTANCE

    private val appPreferences: AppPreferencesUtils
        get() = context.appPreferences

    internal suspend fun applyMode(mode: LauncherIconMode) {
        context.dataStore.edit {
            it[stringPreferencesKey(PREF_KEY_APP_ICON)] =
                if (mode == LauncherIconMode.System) LauncherIcons.DEFAULT_ICON else LauncherIcons.toComponent(mode)
            it[booleanPreferencesKey("useThemedIcon")] = false
        }
        setIcon()
    }

    @Synchronized
    fun setIcon() {
        val mode = LauncherIcons.preferenceMode(appPreferences.appIcon, appPreferences.useThemedIcon)
        val targetIcon = LauncherIcons.toComponent(mode, systemDark = mode == LauncherIconMode.System && App.isSystemNight)
        if (targetIcon == appliedIcon) return
        // 确保宿主 MainActivityV2 始终启用（自愈历史版本遗留禁用状态）
        context.packageManager.enableComponent(ComponentName(context, LauncherIcons.MAIN_ACTIVITY))

        // 先启用目标别名，再禁用其余别名，避免桌面图标瞬时消失
        context.packageManager.enableComponent(ComponentName(context, targetIcon))
        LauncherIcons.ICONS.forEach { alias ->
            if (alias != targetIcon) {
                runCatching {
                    context.packageManager.disableComponent(ComponentName(context, alias))
                }
            }
        }
        runCatching {
            context.packageManager.disableComponent(
                ComponentName(context, LauncherIcons.OLD_LAUNCHER_ICON)
            )
        }
        appliedIcon = targetIcon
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
