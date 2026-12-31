package com.huanchengfly.tieba.post

import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityManager
import android.app.Application
import android.app.UiModeManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.ImageDecoder
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.annotation.Keep
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.compose.ui.graphics.toArgb
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.github.gzuliyujiang.oaid.DeviceID
import com.github.panpf.sketch.Sketch
import com.github.panpf.sketch.SketchFactory
import com.github.panpf.sketch.datasource.AssetDataSource
import com.github.panpf.sketch.datasource.BasedFileDataSource
import com.github.panpf.sketch.datasource.ByteArrayDataSource
import com.github.panpf.sketch.datasource.ContentDataSource
import com.github.panpf.sketch.datasource.ResourceDataSource
import com.github.panpf.sketch.decode.DrawableDecodeResult
import com.github.panpf.sketch.decode.DrawableDecoder
import com.github.panpf.sketch.decode.GifAnimatedDrawableDecoder
import com.github.panpf.sketch.decode.GifMovieDrawableDecoder
import com.github.panpf.sketch.decode.HeifAnimatedDrawableDecoder
import com.github.panpf.sketch.decode.WebpAnimatedDrawableDecoder
import com.github.panpf.sketch.fetch.FetchResult
import com.github.panpf.sketch.http.OkHttpStack
import com.github.panpf.sketch.request.PauseLoadWhenScrollingDrawableDecodeInterceptor
import com.github.panpf.sketch.request.internal.RequestContext
import com.huanchengfly.tieba.post.components.ClipBoardLinkDetector
import com.huanchengfly.tieba.post.components.OAIDGetter

import com.huanchengfly.tieba.post.diagnostics.DiagnosticsRuntime
import com.huanchengfly.tieba.post.im.ImManager
import com.huanchengfly.tieba.post.ui.common.theme.compose.dynamicTonalPalette
import com.huanchengfly.tieba.post.ui.common.theme.interfaces.ThemeSwitcher
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AppIconUtil
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.PrivacyNotice
import com.huanchengfly.tieba.post.widget.HotWidgetContent
import com.huanchengfly.tieba.post.utils.ClientUtils
import com.huanchengfly.tieba.post.utils.DEFAULT_SEED_COLOR
import com.huanchengfly.tieba.post.utils.EmoticonManager
import com.huanchengfly.tieba.post.utils.SharedPreferencesUtil
import com.huanchengfly.tieba.post.utils.StartupMetrics
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.Util
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.packageInfo
import com.huanchengfly.tieba.post.utils.parseColorHexOrNull
import dagger.hilt.android.HiltAndroidApp
import java.nio.ByteBuffer
import kotlin.concurrent.thread
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking


@HiltAndroidApp
class App : Application(), SketchFactory {
    private val mActivityList: MutableList<Activity> = mutableListOf()

    @RequiresApi(api = 28)
    private fun setWebViewPath(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val processName = getProcessName(context)
            if (applicationContext.packageName != processName) { //判断不等于默认进程名称
                WebView.setDataDirectorySuffix(processName!!)
            }
        }
    }

    private fun getProcessName(context: Context): String? {
        val manager = context.getSystemService(ACTIVITY_SERVICE) as ActivityManager
        for (processInfo in manager.runningAppProcesses) {
            if (processInfo.pid == Process.myPid()) {
                return processInfo.processName
            }
        }
        return null
    }

    override fun onCreate() {
        INSTANCE = this
        super.onCreate()
        StartupMetrics.mark("application_created")
        val startupExceptionHandler = CoroutineExceptionHandler { _, throwable ->
            android.util.Log.w(TAG, "Uncaught startup background error", throwable)
        }
        val startupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO + startupExceptionHandler)
        val mainStartupScope = CoroutineScope(SupervisorJob() + Dispatchers.Main + startupExceptionHandler)
        val startedActivities = java.util.concurrent.atomic.AtomicInteger(0)
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: android.os.Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) {
                startedActivities.incrementAndGet()
            }
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) {
                if (startedActivities.decrementAndGet() <= 0) {
                    startedActivities.set(0)
                    if (!activity.isChangingConfigurations) {
                        startupScope.launch { AppIconUtil.syncIconInBackground() }
                    }
                }
            }
            override fun onActivitySaveInstanceState(activity: Activity, outState: android.os.Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        ContextCompat.registerReceiver(
            this,
            object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    startupScope.launch {
                        if (startedActivities.get() > 0) {
                            AppIconUtil.syncIconOnForeground()
                        } else {
                            AppIconUtil.syncIconInBackground()
                        }
                    }
                }
            },
            IntentFilter(Intent.ACTION_CONFIGURATION_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        PrivacyNotice.observe(this, startupScope)
        DiagnosticsRuntime.initialize(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            setWebViewPath(this)
        }
        AccountUtil.init(this)
        startupScope.launch {
            try {
                migrateThemeDefaults()
            } catch (error: java.io.IOException) {
                android.util.Log.w(TAG, "Unable to migrate theme defaults", error)
            }
        }
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            startupScope.launch { observeSplashNightMode() }
        }
        ThemeUtils.init(ThemeDelegate)
        mainStartupScope.launch {
            PrivacyNotice.awaitAcceptance()
            runCatching { ClientUtils.init(this@App) }
                .onFailure { android.util.Log.w(TAG, "ClientUtils.init failed", it) }
            runCatching { registerActivityLifecycleCallbacks(ClipBoardLinkDetector) }
            runCatching { registerActivityLifecycleCallbacks(OAIDGetter) }
            startupScope.launch { Config.init(this@App) }
            runCatching { ImManager.onAppStart() }
                .onFailure { android.util.Log.w(TAG, "ImManager.onAppStart failed", it) }
        }
        thread {
            // 冷启动期间不禁用当前 launcher alias，避免跨日夜切换时触发系统弹回桌面（issue #68）
            runCatching { AppIconUtil.syncIconOnForeground() }
                .onFailure { android.util.Log.w(TAG, "syncIconOnForeground failed", it) }
            runCatching { runBlocking { BlockManager.init() } }
                .onFailure { android.util.Log.w(TAG, "BlockManager.init failed", it) }
            runCatching { EmoticonManager.init(this@App) }
                .onFailure { android.util.Log.w(TAG, "EmoticonManager.init failed", it) }
        }
        startupScope.launch {
            BlockManager.rules.collect { rules ->
                if (rules != null) {
                    runCatching { HotWidgetContent.refresh(this@App, rules) }
                        .onFailure { android.util.Log.w(TAG, "HotWidgetContent.refresh failed", it) }
                }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.S)
    private suspend fun observeSplashNightMode() {
        val uiModeManager = getSystemService(UiModeManager::class.java) ?: return
        dataStore.data.map { preferences ->
            ThemeUtil.splashNightMode(
                followSystem = preferences[booleanPreferencesKey(ThemeUtil.KEY_FOLLOW_SYSTEM_NIGHT)] ?: true,
                theme = preferences[stringPreferencesKey(ThemeUtil.KEY_THEME)] ?: ThemeUtil.THEME_CUSTOM,
            )
        }.distinctUntilChanged().catch { error ->
            if (error !is java.io.IOException) throw error
            android.util.Log.w(TAG, "Unable to read startup theme", error)
        }.collect { mode ->
            runCatching { uiModeManager.setApplicationNightMode(mode) }
                .onFailure { android.util.Log.w(TAG, "setApplicationNightMode failed", it) }
        }
    }

    /**
     * 主题默认值迁移（条件幂等，无需标记键）：
     * 对「从未主动选择主题」的用户（use_seed_theme != true 且 useDynamicColorTheme != true）
     * 切到默认种子色主题（custom），修复旧默认（tieba）主色为纯黑的问题。
     * - 点过色卡（seed=true）或使用 Monet（dynamic=true）的用户不受影响；
     * - theme 已是深色系（夜间自动切换写入）时保持不变，仅启用种子色，避免深色中闪变浅色；
     * - old_theme 为空或旧默认时写 custom，避免深色切回浅色时回到黑白。
     */
    private suspend fun migrateThemeDefaults() {
        val sp = getSharedPreferences("theme_migration", Context.MODE_PRIVATE)
        if (sp.getBoolean("seed_defaults_v1", false)) return
        val migrated = dataStore.edit { prefs ->
            val useSeed = prefs[booleanPreferencesKey("use_seed_theme")] ?: false
            val useDynamic = prefs[booleanPreferencesKey("useDynamicColorTheme")] ?: false
            if (useSeed || useDynamic) return@edit
            val theme = prefs[stringPreferencesKey(ThemeUtil.KEY_THEME)]
            if (theme == null || theme == ThemeUtil.THEME_DEFAULT) {
                prefs[stringPreferencesKey(ThemeUtil.KEY_THEME)] = ThemeUtil.THEME_CUSTOM
            }
            val oldTheme = prefs[stringPreferencesKey(ThemeUtil.KEY_OLD_THEME)]
            if (oldTheme == null || oldTheme == ThemeUtil.THEME_DEFAULT) {
                prefs[stringPreferencesKey(ThemeUtil.KEY_OLD_THEME)] = ThemeUtil.THEME_CUSTOM
            }
            prefs[booleanPreferencesKey("use_seed_theme")] = true
            if (prefs[stringPreferencesKey("custom_primary_color")] == null) {
                prefs[stringPreferencesKey("custom_primary_color")] = "#FF2196F3"
            }
        }
        if (migrated[stringPreferencesKey(ThemeUtil.KEY_THEME)] == ThemeUtil.THEME_CUSTOM &&
            ThemeUtil.themeState.value == ThemeUtil.THEME_DEFAULT
        ) ThemeUtil.themeState.value = ThemeUtil.THEME_CUSTOM
        sp.edit().putBoolean("seed_defaults_v1", true).apply()
    }

    //解决魅族 Flyme 系统夜间模式强制反色
    @Keep
    fun mzNightModeUseOf(): Int = 2

    //禁止app字体大小跟随系统字体大小调节
    override fun getResources(): Resources {
        //INSTANCE = this
        val fontScale = appPreferences.fontScale
        val resources = super.getResources()
        if (resources.configuration.fontScale != fontScale) {
            val configuration = resources.configuration
            configuration.fontScale = fontScale
            resources.updateConfiguration(configuration, resources.displayMetrics)
        }
        return resources
    }

    /**
     * 添加Activity
     */
    fun addActivity(activity: Activity) {
        // 判断当前集合中不存在该Activity
        if (!mActivityList.contains(activity)) {
            mActivityList.add(activity) //把当前Activity添加到集合中
        }
    }

    /**
     * 销毁单个Activity
     */
    @JvmOverloads
    fun removeActivity(activity: Activity, finish: Boolean = false) {
        //判断当前集合中存在该Activity
        if (mActivityList.contains(activity)) {
            mActivityList.remove(activity) //从集合中移除
            if (finish) activity.finish() //销毁当前Activity
        }
    }

    /**
     * 销毁所有的Activity
     */
    fun removeAllActivity() {
        //通过循环，把集合中的所有Activity销毁
        for (activity in mActivityList) {
            activity.finish()
        }
    }

    object Config {
        @Volatile
        var inited: Boolean = false

        var isOAIDSupported: Boolean = false
        var statusCode: Int = -200
        var oaid: String = ""
        var encodedOAID: String = ""
        var isTrackLimited: Boolean = false
        var userAgent: String? = null
        var appFirstInstallTime: Long = 0L
        var appLastUpdateTime: Long = 0L

        fun init(context: Context) {
            if (!inited) {
                runCatching {
                    isOAIDSupported = DeviceID.supportedOAID(context)
                    if (isOAIDSupported) {
                        DeviceID.getOAID(context, OAIDGetter)
                    } else {
                        statusCode = -200
                        isTrackLimited = false
                    }
                }.onFailure { error ->
                    isOAIDSupported = false
                    statusCode = -100
                    isTrackLimited = true
                    android.util.Log.w(TAG, "OAID init failed", error)
                }
                userAgent = runCatching { WebSettings.getDefaultUserAgent(context) }
                    .onFailure { android.util.Log.w(TAG, "WebView default UA unavailable", it) }
                    .getOrNull()
                runCatching {
                    val info = context.packageInfo
                    appFirstInstallTime = info.firstInstallTime
                    appLastUpdateTime = info.lastUpdateTime
                }.onFailure { android.util.Log.w(TAG, "PackageInfo lookup failed", it) }
                inited = true
            }
        }
    }

    object ScreenInfo {
        @JvmField
        var EXACT_SCREEN_HEIGHT = 0

        @JvmField
        var EXACT_SCREEN_WIDTH = 0

        @JvmField
        var SCREEN_HEIGHT = 0

        @JvmField
        var SCREEN_WIDTH = 0

        @JvmField
        var DENSITY = 0f
    }

    companion object {
        const val TAG = "App"

        @JvmStatic
        var translucentBackground: Drawable? = null

        private val packageName: String
            get() = INSTANCE.packageName

        @JvmStatic
        lateinit var INSTANCE: App
            private set

        val isInitialized: Boolean
            get() = this::INSTANCE.isInitialized

        val isSystemNight: Boolean
            get() = when (INSTANCE.getSystemService(UiModeManager::class.java)?.nightMode) {
                UiModeManager.MODE_NIGHT_YES -> true
                UiModeManager.MODE_NIGHT_NO -> false
                else -> nightMode == Configuration.UI_MODE_NIGHT_YES
            }

        val isFirstRun: Boolean
            get() = SharedPreferencesUtil.get(SharedPreferencesUtil.SP_APP_DATA)
                .getBoolean("first", true)

        private val nightMode: Int
            get() = Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    }

    object ThemeDelegate : ThemeSwitcher {
        private fun getDefaultColorResId(attrId: Int): Int {
            return when (attrId) {
                R.attr.colorPrimary -> R.color.default_color_primary
                R.attr.colorNewPrimary -> R.color.default_color_primary
                R.attr.colorAccent -> R.color.default_color_accent
                R.attr.colorOnAccent -> R.color.default_color_on_accent
                R.attr.colorToolbar -> R.color.default_color_toolbar
                R.attr.colorToolbarItem -> R.color.default_color_toolbar_item
                R.attr.colorToolbarItemSecondary -> R.color.default_color_toolbar_item_secondary
                R.attr.colorToolbarItemActive -> R.color.default_color_toolbar_item_active
                R.attr.colorToolbarSurface -> R.color.default_color_toolbar_bar
                R.attr.colorOnToolbarSurface -> R.color.default_color_on_toolbar_bar
                R.attr.colorText -> R.color.default_color_text
                R.attr.colorTextSecondary -> R.color.default_color_text_secondary
                R.attr.colorTextOnPrimary -> R.color.default_color_text_on_primary
                R.attr.color_text_disabled -> R.color.default_color_text_disabled
                R.attr.colorBackground -> R.color.default_color_background
                R.attr.colorWindowBackground -> R.color.default_color_window_background
                R.attr.colorChip -> R.color.default_color_chip
                R.attr.colorOnChip -> R.color.default_color_on_chip
                R.attr.colorUnselected -> R.color.default_color_unselected
                R.attr.colorNavBar -> R.color.default_color_nav
                R.attr.colorNavBarSurface -> R.color.default_color_nav_bar_surface
                R.attr.colorOnNavBarSurface -> R.color.default_color_on_nav_bar_surface
                R.attr.colorCard -> R.color.default_color_card
                R.attr.colorFloorCard -> R.color.default_color_floor_card
                R.attr.colorDivider -> R.color.default_color_divider
                R.attr.shadow_color -> R.color.default_color_shadow
                R.attr.colorIndicator -> R.color.default_color_swipe_refresh_view_background
                R.attr.colorPlaceholder -> R.color.default_color_placeholder
                else -> R.color.transparent
            }
        }

        @SuppressLint("DiscouragedApi")
        fun getColorByAttr(context: Context, attrId: Int, theme: String): Int {
            if (!isInitialized) return context.getColorCompat(getDefaultColorResId(attrId))
            val resources = context.resources
            when (attrId) {
                R.attr.colorPrimary -> {
                    if (ThemeUtil.isDynamicTheme(theme) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val dynamicTonalPalette = dynamicTonalPalette(context)
                        return if (ThemeUtil.isNightMode(theme)) {
                            dynamicTonalPalette.primary80.toArgb()
                        } else {
                            dynamicTonalPalette.primary40.toArgb()
                        }
                } else if (ThemeUtil.THEME_CUSTOM == theme) {
                    // 兼容 "0x"/"#" 两种历史格式；解析失败回退默认种子色（与 Compose 端 getSeedColor 兜底一致）
                    return parseColorHexOrNull(context.appPreferences.customPrimaryColor)
                        ?: DEFAULT_SEED_COLOR
                } else if (ThemeUtil.isTranslucentTheme(theme)) {
                    return parseColorHexOrNull(context.appPreferences.translucentPrimaryColor)
                        ?: getColorByAttr(context, attrId, ThemeUtil.THEME_DEFAULT)
                }
                    return context.getColorCompat(
                        resources.getIdentifier(
                            "theme_color_primary_$theme",
                            "color",
                            packageName
                        )
                    )
                }

                R.attr.colorNewPrimary -> {
                    return if (ThemeUtil.isDynamicTheme(theme) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val dynamicTonalPalette = dynamicTonalPalette(context)
                        if (ThemeUtil.isNightMode(theme)) {
                            dynamicTonalPalette.primary80.toArgb()
                        } else {
                            dynamicTonalPalette.primary40.toArgb()
                        }
                    } else if (ThemeUtil.isNightMode(theme)) {
                        context.getColorCompat(R.color.theme_color_new_primary_night)
                    } else if (theme == ThemeUtil.THEME_DEFAULT) {
                        context.getColorCompat(
                            R.color.theme_color_new_primary_light
                        )
                    } else {
                        getColorByAttr(context, R.attr.colorPrimary, theme)
                    }
                }

                R.attr.colorAccent -> {
                    return if (ThemeUtil.isDynamicTheme(theme) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val dynamicTonalPalette = dynamicTonalPalette(context)
                        if (ThemeUtil.isNightMode(theme)) {
                            dynamicTonalPalette.secondary80.toArgb()
                        } else {
                            dynamicTonalPalette.secondary40.toArgb()
                        }
                    } else if (ThemeUtil.THEME_CUSTOM == theme || ThemeUtil.isTranslucentTheme(theme)) {
                        getColorByAttr(context, R.attr.colorPrimary, theme)
                    } else {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_accent_$theme",
                                "color",
                                packageName
                            )
                        )
                    }
                }

                R.attr.colorOnAccent -> {
                    return if (ThemeUtil.isNightMode(theme) || ThemeUtil.isTranslucentTheme(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_on_accent_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else context.getColorCompat(R.color.theme_color_on_accent_light)
                }

                R.attr.colorToolbar -> {
                    return if (ThemeUtil.isNightMode(theme) || ThemeUtil.isTranslucentTheme(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_toolbar_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else {
                        val isPrimaryColor = context.appPreferences.toolbarPrimaryColor
                        if (isPrimaryColor) {
                            getColorByAttr(context, R.attr.colorPrimary, theme)
                        } else {
                            context.getColorCompat(R.color.white)
                        }
                    }
                }

                R.attr.colorText -> {
                    return if (ThemeUtil.isTranslucentTheme(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "color_text_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else context.getColorCompat(if (ThemeUtil.isNightMode(theme)) R.color.color_text_night else R.color.color_text)
                }

                R.attr.color_text_disabled -> {
                    return if (ThemeUtil.isTranslucentTheme(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "color_text_disabled_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else context.getColorCompat(if (ThemeUtil.isNightMode(theme)) R.color.color_text_disabled_night else R.color.color_text_disabled)
                }

                R.attr.colorTextSecondary -> {
                    return if (ThemeUtil.isTranslucentTheme(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "color_text_secondary_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else context.getColorCompat(if (ThemeUtil.isNightMode(theme)) R.color.color_text_secondary_night else R.color.color_text_secondary)
                }

                R.attr.colorTextOnPrimary -> {
                    return if (ThemeUtil.isTranslucentTheme(theme)) {
                        context.getColorCompat(R.color.white)
                    } else getColorByAttr(context, R.attr.colorBackground, theme)
                }

                R.attr.colorBackground -> {
                    if (ThemeUtil.isTranslucentTheme(theme)) {
                        return context.getColorCompat(R.color.transparent)
                    }
                    return if (ThemeUtil.isNightMode(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_background_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else context.getColorCompat(R.color.theme_color_background_light)
                }

                R.attr.colorWindowBackground -> {
                    return if (ThemeUtil.isTranslucentTheme(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_window_background_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else if (ThemeUtil.isNightMode()) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_background_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else {
                        context.getColorCompat(R.color.theme_color_background_light)
                    }
                }

                R.attr.colorChip -> {
                    return if (ThemeUtil.isNightMode(theme) || ThemeUtil.isTranslucentTheme(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_chip_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else context.getColorCompat(R.color.theme_color_chip_light)
                }

                R.attr.colorOnChip -> {
                    return if (ThemeUtil.isNightMode(theme) || ThemeUtil.isTranslucentTheme(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_on_chip_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else context.getColorCompat(R.color.theme_color_on_chip_light)
                }

                R.attr.colorUnselected -> {
                    return context.getColorCompat(
                        if (ThemeUtil.isNightMode(theme)) resources.getIdentifier(
                            "theme_color_unselected_$theme",
                            "color",
                            packageName
                        ) else R.color.theme_color_unselected_day
                    )
                }

                R.attr.colorNavBar -> {
                    if (ThemeUtil.isTranslucentTheme(theme)) {
                        return context.getColorCompat(R.color.transparent)
                    }
                    return if (ThemeUtil.isNightMode(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_nav_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else {
                        context.getColorCompat(R.color.theme_color_nav_light)
                    }
                }

                R.attr.colorFloorCard -> {
                    return if (ThemeUtil.isNightMode(theme) || ThemeUtil.isTranslucentTheme(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_floor_card_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else context.getColorCompat(R.color.theme_color_floor_card_light)
                }

                R.attr.colorCard -> {
                    return if (ThemeUtil.isNightMode(theme) || ThemeUtil.isTranslucentTheme(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_card_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else context.getColorCompat(R.color.theme_color_card_light)
                }

                R.attr.colorDivider -> {
                    return if (ThemeUtil.isNightMode(theme) || ThemeUtil.isTranslucentTheme(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_divider_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else context.getColorCompat(R.color.theme_color_divider_light)
                }

                R.attr.shadow_color -> {
                    return if (ThemeUtil.isTranslucentTheme(theme)) {
                        context.getColorCompat(R.color.transparent)
                    } else context.getColorCompat(if (ThemeUtil.isNightMode(theme)) R.color.theme_color_shadow_night else R.color.theme_color_shadow_day)
                }

                R.attr.colorToolbarItem -> {
                    if (ThemeUtil.isTranslucentTheme(theme)) {
                        return context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_toolbar_item_$theme",
                                "color",
                                packageName
                            )
                        )
                    }
                    return if (ThemeUtil.isNightMode(theme)) {
                        context.getColorCompat(R.color.theme_color_toolbar_item_night)
                    } else context.getColorCompat(if (ThemeUtil.isStatusBarFontDark()) R.color.theme_color_toolbar_item_light else R.color.theme_color_toolbar_item_dark)
                }

                R.attr.colorToolbarItemActive -> {
                    if (ThemeUtil.isTranslucentTheme(theme)) {
                        return context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_toolbar_item_active_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else if (ThemeUtil.isNightMode(theme)) {
                        return getColorByAttr(context, R.attr.colorAccent, theme)
                    }
                    return context.getColorCompat(if (ThemeUtil.isStatusBarFontDark()) R.color.theme_color_toolbar_item_light else R.color.theme_color_toolbar_item_dark)
                }

                R.attr.colorToolbarItemSecondary -> {
                    return if (
                        ThemeUtil.isNightMode(theme) ||
                        ThemeUtil.isTranslucentTheme(theme)
                    ) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_toolbar_item_secondary_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else context.getColorCompat(if (ThemeUtil.isStatusBarFontDark()) R.color.theme_color_toolbar_item_secondary_white else R.color.theme_color_toolbar_item_secondary_light)
                }

                R.attr.colorIndicator -> {
                    return if (ThemeUtil.isNightMode(theme) || ThemeUtil.isTranslucentTheme(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_indicator_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else context.getColorCompat(R.color.theme_color_indicator_light)
                }

                R.attr.colorToolbarSurface -> {
                    return if (ThemeUtil.isTranslucentTheme(theme) || ThemeUtil.isNightMode(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_toolbar_surface_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else {
                        context.getColorCompat(R.color.theme_color_toolbar_surface_light)
                    }
                }

                R.attr.colorOnToolbarSurface -> {
                    return if (ThemeUtil.isTranslucentTheme(theme) || ThemeUtil.isNightMode(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_on_toolbar_surface_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else {
                        context.getColorCompat(R.color.theme_color_on_toolbar_surface_light)
                    }
                }

                R.attr.colorNavBarSurface -> {
                    return if (ThemeUtil.isNightMode(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_nav_bar_surface_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else {
                        context.getColorCompat(R.color.theme_color_nav_bar_surface_light)
                    }
                }

                R.attr.colorOnNavBarSurface -> {
                    return if (ThemeUtil.isNightMode(theme)) {
                        context.getColorCompat(R.color.theme_color_on_nav_bar_surface_dark)
                    } else {
                        context.getColorCompat(R.color.theme_color_on_nav_bar_surface_light)
                    }
                }

                R.attr.colorPlaceholder -> {
                    return if (ThemeUtil.isTranslucentTheme(theme) || ThemeUtil.isNightMode(theme)) {
                        context.getColorCompat(
                            resources.getIdentifier(
                                "theme_color_placeholder_$theme",
                                "color",
                                packageName
                            )
                        )
                    } else {
                        context.getColorCompat(R.color.theme_color_placeholder_light)
                    }
                }
            }
            return Util.getColorByAttr(context, attrId, R.color.transparent)
        }

        override fun getColorByAttr(context: Context, attrId: Int): Int {
            return when (attrId) {
                R.attr.colorPrimary, R.attr.colorNewPrimary, R.attr.colorAccent -> {
                    getColorByAttr(context, attrId, ThemeUtil.getCurrentTheme(checkDynamic = true))
                }

                else -> getColorByAttr(context, attrId, ThemeUtil.getCurrentTheme())
            }
        }

        override fun getColorById(context: Context, colorId: Int): Int {
//            if (!isInitialized) {
//                return context.getColorCompat(colorId)
//            }
            when (colorId) {
                R.color.default_color_primary -> return getColorByAttr(context, R.attr.colorPrimary)
                R.color.default_color_accent -> return getColorByAttr(context, R.attr.colorAccent)
                R.color.default_color_on_accent -> return getColorByAttr(
                    context,
                    R.attr.colorOnAccent
                )

                R.color.default_color_chip -> return getColorByAttr(
                    context,
                    R.attr.colorChip
                )

                R.color.default_color_background -> return getColorByAttr(
                    context,
                    R.attr.colorBackground
                )

                R.color.default_color_window_background -> return getColorByAttr(
                    context,
                    R.attr.colorWindowBackground
                )

                R.color.default_color_toolbar -> return getColorByAttr(context, R.attr.colorToolbar)
                R.color.default_color_toolbar_item -> return getColorByAttr(
                    context,
                    R.attr.colorToolbarItem
                )

                R.color.default_color_toolbar_item_active -> return getColorByAttr(
                    context,
                    R.attr.colorToolbarItemActive
                )

                R.color.default_color_toolbar_item_secondary -> return getColorByAttr(
                    context,
                    R.attr.colorToolbarItemSecondary
                )

                R.color.default_color_toolbar_bar -> return getColorByAttr(
                    context,
                    R.attr.colorToolbarSurface
                )

                R.color.default_color_on_toolbar_bar -> return getColorByAttr(
                    context,
                    R.attr.colorOnToolbarSurface
                )

                R.color.default_color_nav_bar_surface -> return getColorByAttr(
                    context,
                    R.attr.colorNavBarSurface
                )

                R.color.default_color_on_nav_bar_surface -> return getColorByAttr(
                    context,
                    R.attr.colorOnNavBarSurface
                )

                R.color.default_color_card -> return getColorByAttr(context, R.attr.colorCard)
                R.color.default_color_floor_card -> return getColorByAttr(
                    context,
                    R.attr.colorFloorCard
                )

                R.color.default_color_nav -> return getColorByAttr(context, R.attr.colorNavBar)
                R.color.default_color_shadow -> return getColorByAttr(context, R.attr.shadow_color)
                R.color.default_color_unselected -> return getColorByAttr(
                    context,
                    R.attr.colorUnselected
                )

                R.color.default_color_text -> return getColorByAttr(context, R.attr.colorText)
                R.color.default_color_text_on_primary -> return getColorByAttr(
                    context,
                    R.attr.colorTextOnPrimary
                )

                R.color.default_color_text_secondary -> return getColorByAttr(
                    context,
                    R.attr.colorTextSecondary
                )

                R.color.default_color_text_disabled -> return getColorByAttr(
                    context,
                    R.attr.color_text_disabled
                )

                R.color.default_color_divider -> return getColorByAttr(context, R.attr.colorDivider)
                R.color.default_color_swipe_refresh_view_background -> return getColorByAttr(
                    context,
                    R.attr.colorIndicator
                )
            }
            return context.getColorCompat(colorId)
        }
    }

    @SuppressLint("NewApi")
    override fun createSketch(): Sketch = Sketch.Builder(this).apply {
        httpStack(OkHttpStack.Builder().apply {
            userAgent(System.getProperty("http.agent"))
        }.build())
        components {
            addDrawableDecodeInterceptor(PauseLoadWhenScrollingDrawableDecodeInterceptor())

            val gifAnimatedFactory = GifAnimatedDrawableDecoder.Factory()
            val webpAnimatedFactory = WebpAnimatedDrawableDecoder.Factory()
            val heifAnimatedFactory = HeifAnimatedDrawableDecoder.Factory()
            //兼容单帧动图
            fun wrapDecoder(factory: DrawableDecoder.Factory) = object : DrawableDecoder.Factory {
                override fun create(
                    sketch: Sketch,
                    requestContext: RequestContext,
                    fetchResult: FetchResult
                ): DrawableDecoder? {
                    val animatedMimeTypes = setOf("image/gif", "image/webp", "image/heif")
                    if (fetchResult.mimeType !in animatedMimeTypes) return factory.create(
                        sketch,
                        requestContext,
                        fetchResult
                    )

                    val dataSource = fetchResult.dataSource

                    val isActuallyAnimated = try {
                        val source = when (dataSource) {
                            is AssetDataSource -> ImageDecoder.createSource(
                                sketch.context.assets,
                                dataSource.assetFileName
                            )

                            is ResourceDataSource -> ImageDecoder.createSource(
                                dataSource.resources,
                                dataSource.resId
                            )

                            is ContentDataSource -> ImageDecoder.createSource(
                                sketch.context.contentResolver,
                                dataSource.contentUri
                            )

                            is ByteArrayDataSource -> {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    ImageDecoder.createSource(dataSource.data)
                                } else {
                                    ImageDecoder.createSource(ByteBuffer.wrap(dataSource.data))
                                }
                            }

                            is BasedFileDataSource -> ImageDecoder.createSource(dataSource.getFile())

                            else -> null
                        }

                        if (source != null) {
                            var animated = false
                            ImageDecoder.decodeDrawable(source) { _, info, _ ->
                                animated = info.isAnimated
                            }
                            animated
                        } else {
                            false
                        }
                    } catch (e: Throwable) {
                        false
                    }

                    if (!isActuallyAnimated) {
                        return null
                    }

                    return factory.create(sketch, requestContext, fetchResult)
                }
            }

            addDrawableDecoder(wrapDecoder(gifAnimatedFactory))
            addDrawableDecoder(wrapDecoder(webpAnimatedFactory))
            addDrawableDecoder(wrapDecoder(heifAnimatedFactory))

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                val movieFactory = GifMovieDrawableDecoder.Factory()
                addDrawableDecoder(object : DrawableDecoder.Factory {
                    override fun create(sketch: Sketch, requestContext: RequestContext, fetchResult: FetchResult): DrawableDecoder? {
                        val source = fetchResult.dataSource as? com.github.panpf.sketch.datasource.BasedStreamDataSource ?: return null
                        val animated = runCatching {
                            source.newInputStream().buffered().use { com.huanchengfly.tieba.post.ui.common.isAnimatedGif(it) }
                        }.getOrDefault(false)
                        return if (animated) movieFactory.create(sketch, requestContext, fetchResult) else null
                    }
                })
            }
        }
    }.build()
}
