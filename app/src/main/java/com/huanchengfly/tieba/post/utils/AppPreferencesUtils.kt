package com.huanchengfly.tieba.post.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.getBoolean
import com.huanchengfly.tieba.post.getFloat
import com.huanchengfly.tieba.post.getInt
import com.huanchengfly.tieba.post.getLong
import com.huanchengfly.tieba.post.getString
import com.huanchengfly.tieba.post.utils.ThemeUtil.TRANSLUCENT_THEME_LIGHT
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

internal const val REPLY_SEND_INTERVAL_KEY = "reply_send_interval_seconds"
internal const val KEY_ADAPTIVE_SPLIT_ENABLED = "adaptive_split_enabled"
internal const val KEY_ADAPTIVE_LARGE_SCREEN_NAV = "adaptive_large_screen_nav"
internal const val KEY_ADAPTIVE_THREAD_SPLIT_MODE = "adaptive_thread_split_mode"
internal const val KEY_ADAPTIVE_THREAD_REPLY_SINGLE_COLUMN = "adaptive_thread_reply_single_column"
internal const val KEY_ADAPTIVE_FEED_DENSITY = "adaptive_feed_density"
internal const val KEY_ADAPTIVE_LIST_PANE_WIDTH = "adaptive_list_pane_width"

internal const val LARGE_SCREEN_NAV_BOTTOM_DOCK = "bottom_dock"
internal const val LARGE_SCREEN_NAV_SIDE_RAIL = "side_rail"

internal const val THREAD_SPLIT_MODE_SPLIT = "split"
internal const val THREAD_SPLIT_MODE_READING_COLUMN = "reading_column"

internal const val FEED_DENSITY_AUTO = "auto"
internal const val FEED_DENSITY_SINGLE = "single"
internal const val FEED_DENSITY_GRID = "grid"

internal val Preferences.replySendIntervalSeconds: Int
    get() = this[stringPreferencesKey(REPLY_SEND_INTERVAL_KEY)]?.toIntOrNull() ?: 0

open class AppPreferencesUtils private constructor(ctx: Context) {
    companion object {
        private val PREVIEW_UPDATES_KEY = booleanPreferencesKey("checkCIUpdate")
        private var instance: AppPreferencesUtils? = null

        fun getInstance(context: Context): AppPreferencesUtils {
            return instance ?: AppPreferencesUtils(context).also {
                instance = it
            }
        }
    }

    private val contextWeakReference: WeakReference<Context> = WeakReference(ctx)

    private val context: Context
        get() = contextWeakReference.get()!!

    private val preferencesDataStore: DataStore<Preferences>
        get() = context.dataStore

    private val coroutineScope: CoroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())


    var ignoreBatteryOptimizationsDialog by DataStoreDelegates.boolean(defaultValue = false)

    var appIcon by DataStoreDelegates.string(
        defaultValue = LauncherIcons.DEFAULT_ICON,
        key = AppIconUtil.PREF_KEY_APP_ICON
    )

    var useThemedIcon by DataStoreDelegates.boolean(defaultValue = false)

    var autoSign by DataStoreDelegates.boolean(defaultValue = false, key = "auto_sign")

    var autoSignTime by DataStoreDelegates.string(
        defaultValue = "09:00",
        key = "auto_sign_time"
    )

    var blockVideo by DataStoreDelegates.boolean(defaultValue = false)

    var showFollowedOnly by DataStoreDelegates.boolean(defaultValue = false)

    val previewUpdatesEnabled: Flow<Boolean>
        get() = preferencesDataStore.data
            .map { it[PREVIEW_UPDATES_KEY] ?: false }
            .distinctUntilChanged()

    suspend fun setPreviewUpdatesEnabled(enabled: Boolean) {
        preferencesDataStore.edit { it[PREVIEW_UPDATES_KEY] = enabled }
    }

    var autoCheckUpdate by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "auto_check_update"
    )

    // 自动检查更新频率（天，字符串存储与选择对话框一致）：0=每次启动，1/3/7/14/30
    var autoCheckIntervalDays by DataStoreDelegates.string(
        defaultValue = "0",
        key = "auto_check_interval_days"
    )

    // 上次自动检查更新的时间戳（毫秒），配合频率选项节流
    var lastAutoCheckAt by DataStoreDelegates.long(
        defaultValue = 0L,
        key = "last_auto_check_at"
    )

    // 发现更新后静默在后台下载（完成后发「可以安装」通知，不弹窗打断）
    var autoDownloadUpdate by DataStoreDelegates.boolean(
        defaultValue = false,
        key = "auto_download_update"
    )

    // 滚动时自动隐藏悬浮底栏（上滑隐藏、下滑出现）；默认常驻不收起
    var autoHideBottomBar by DataStoreDelegates.boolean(
        defaultValue = false,
        key = "auto_hide_bottom_bar"
    )

    // 退出应用时自动清理图片缓存
    var clearCacheOnExit by DataStoreDelegates.boolean(
        defaultValue = false,
        key = "clear_cache_on_exit"
    )

    // 信息流紧凑卡片：收窄卡片留白与列表间距，单屏容纳更多内容
    var compactFeedCard by DataStoreDelegates.boolean(
        defaultValue = false,
        key = "compact_feed_card"
    )

    var ignoredUpdateVersion by DataStoreDelegates.string(key = "ignored_update_version")

    var updateCheckCache by DataStoreDelegates.string(key = "update_check_cache")

    var collectThreadSeeLz by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "collect_thread_see_lz"
    )

    var collectThreadDescSort by DataStoreDelegates.boolean(
        defaultValue = false,
        key = "collect_thread_desc_sort"
    )

    var customPrimaryColor by DataStoreDelegates.string(
        defaultValue = "#FF2196F3",
        key = "custom_primary_color"
    )

    var customStatusBarFontDark by DataStoreDelegates.boolean(
        defaultValue = false,
        key = "custom_status_bar_font_dark"
    )

    var toolbarPrimaryColor by DataStoreDelegates.boolean(
        defaultValue = false,
        key = "custom_toolbar_primary_color"
    )

    var defaultSortType by DataStoreDelegates.string(
        key = "default_sort_type",
        defaultValue = "0"
    )

    var darkTheme by DataStoreDelegates.string(key = "dark_theme", defaultValue = "grey_dark")

    var doNotUsePhotoPicker by DataStoreDelegates.boolean(defaultValue = false)

    var useDynamicColorTheme by DataStoreDelegates.boolean(defaultValue = false)
    var useSeedTheme by DataStoreDelegates.boolean(defaultValue = true, key = "use_seed_theme")

    var followSystemNight by DataStoreDelegates.boolean(
        defaultValue = true,
        key = ThemeUtil.KEY_FOLLOW_SYSTEM_NIGHT
    )

    var fontScale by DataStoreDelegates.float(defaultValue = 1.0f)

    var forumFabFunction by DataStoreDelegates.string(defaultValue = "post")

    var hideBlockedContent by DataStoreDelegates.boolean(defaultValue = false, key = KEY_HIDE_BLOCKED_CONTENT)

    var hideExplore by DataStoreDelegates.boolean(defaultValue = false)

    var defaultStart by DataStoreDelegates.int(defaultValue = 0)

    var hideForumIntroAndStat by DataStoreDelegates.boolean(defaultValue = false)

    var incognitoMode by DataStoreDelegates.boolean(defaultValue = false)

    var hideMedia by DataStoreDelegates.boolean(defaultValue = false)

    var hideReply by DataStoreDelegates.boolean(defaultValue = false)

    var homePageScroll by DataStoreDelegates.boolean(defaultValue = false)

    var homePageShowHistoryForum by DataStoreDelegates.boolean(defaultValue = true)

    var imageDarkenWhenNightMode by DataStoreDelegates.boolean(defaultValue = true)

    var imageLoadType by DataStoreDelegates.string(
        key = "image_load_type",
        defaultValue = "0"
    )

    var imeHeight by DataStoreDelegates.int(defaultValue = 800)

    var liftUpBottomBar by DataStoreDelegates.boolean(defaultValue = true)
    var floatingBottomNav by DataStoreDelegates.boolean(defaultValue = true)

    // 平板 / 折叠屏 / 横屏自适应布局偏好
    var adaptiveSplitEnabled by DataStoreDelegates.boolean(
        defaultValue = true,
        key = KEY_ADAPTIVE_SPLIT_ENABLED
    )
    var adaptiveLargeScreenNav by DataStoreDelegates.string(
        defaultValue = LARGE_SCREEN_NAV_BOTTOM_DOCK,
        key = KEY_ADAPTIVE_LARGE_SCREEN_NAV
    )
    var adaptiveThreadSplitMode by DataStoreDelegates.string(
        defaultValue = THREAD_SPLIT_MODE_SPLIT,
        key = KEY_ADAPTIVE_THREAD_SPLIT_MODE
    )
    var adaptiveThreadReplySingleColumn by DataStoreDelegates.boolean(
        defaultValue = false,
        key = KEY_ADAPTIVE_THREAD_REPLY_SINGLE_COLUMN
    )
    var adaptiveFeedDensity by DataStoreDelegates.string(
        defaultValue = FEED_DENSITY_AUTO,
        key = KEY_ADAPTIVE_FEED_DENSITY
    )
    var adaptiveListPaneWidth by DataStoreDelegates.float(
        defaultValue = 0f,
        key = KEY_ADAPTIVE_LIST_PANE_WIDTH
    )

    var listItemsBackgroundIntermixed by DataStoreDelegates.boolean(defaultValue = true)

    var listSingle by DataStoreDelegates.boolean(defaultValue = false)

    var littleTail by DataStoreDelegates.string(key = "little_tail")

    var loadPictureWhenScroll by DataStoreDelegates.boolean(defaultValue = true)

    var oldTheme by DataStoreDelegates.string(key = "old_theme")

    var oksignSlowMode by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "oksign_slow_mode"
    )

    var oksignUseOfficialOksign by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "oksign_use_official_oksign"
    )

    var oksignFailAutoStop by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "oksign_fail_auto_stop"
    )

    var oksignForumBlacklist by DataStoreDelegates.string(
        defaultValue = "",
        key = "oksign_forum_blacklist"
    )

    var picWatermarkType by DataStoreDelegates.string(
        defaultValue = "2",
        key = "pic_watermark_type",
    )


    internal suspend fun readReplySendIntervalSeconds(): Int =
        preferencesDataStore.data.first().replySendIntervalSeconds

    var writeGuardDay by DataStoreDelegates.string(key = "write_guard_day")

    var writeGuardDailyCount by DataStoreDelegates.int(
        defaultValue = 0,
        key = "write_guard_daily_count"
    )

    var writeGuardLastContent by DataStoreDelegates.string(key = "write_guard_last_content")

    var writeGuardLastContentAt by DataStoreDelegates.long(
        defaultValue = 0L,
        key = "write_guard_last_content_at"
    )

    var writeGuardLastWriteAt by DataStoreDelegates.long(
        defaultValue = 0L,
        key = "write_guard_last_write_at"
    )

    var writeGuardRiskCooldownUntil by DataStoreDelegates.long(
        defaultValue = 0L,
        key = "write_guard_risk_cooldown_until"
    )

    var writeGuardRiskFailureCount by DataStoreDelegates.int(
        defaultValue = 0,
        key = "write_guard_risk_failure_count"
    )

    var radius by DataStoreDelegates.int(defaultValue = 8)

    var signDay by DataStoreDelegates.int(defaultValue = -1, key = "sign_day")

    var showBlockTip by DataStoreDelegates.boolean(defaultValue = true)

    var showBothUsernameAndNickname by DataStoreDelegates.boolean(
        defaultValue = false,
        key = "show_both_username_and_nickname"
    )

    var showHotReplyBadge by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "show_hot_reply_badge"
    )

    var hideChatEntry by DataStoreDelegates.boolean(
        defaultValue = false,
        key = "hide_chat_entry"
    )


    var showShortcutInThread by DataStoreDelegates.boolean(defaultValue = true)

    var showTopForumInNormalList by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "show_top_forum_in_normal_list"
    )

    var statusBarDarker by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "status_bar_darker"
    )

    var theme by DataStoreDelegates.string(defaultValue = ThemeUtil.THEME_CUSTOM)

    var translucentBackgroundAlpha by DataStoreDelegates.int(
        defaultValue = 255,
        key = "translucent_background_alpha"
    )

    var translucentBackgroundBlur by DataStoreDelegates.int(key = "translucent_background_blur")

    var translucentBackgroundTheme by DataStoreDelegates.int(
        defaultValue = TRANSLUCENT_THEME_LIGHT,
        key = "translucent_background_theme"
    )

    var translucentThemeBackgroundPath by DataStoreDelegates.string(key = "translucent_theme_background_path")

    var translucentPrimaryColor by DataStoreDelegates.string(key = "translucent_primary_color")

    var useCustomTabs by DataStoreDelegates.boolean(
        defaultValue = true,
        key = "use_custom_tabs"
    )

    var useWebView by DataStoreDelegates.boolean(defaultValue = true, key = "use_webview")

    private object DataStoreDelegates {
        fun int(
            defaultValue: Int = 0,
            key: String? = null
        ) = object : ReadWriteProperty<AppPreferencesUtils, Int> {
            private var prefValue = defaultValue
            private var initialized = false

            override fun getValue(thisRef: AppPreferencesUtils, property: KProperty<*>): Int {
                val finalKey = key ?: property.name
                if (!initialized) {
                    initialized = true
                    prefValue = thisRef.preferencesDataStore.getInt(finalKey, defaultValue)
                    thisRef.coroutineScope.launch {
                        thisRef.preferencesDataStore.data
                            .map { it[intPreferencesKey(finalKey)] }
                            .distinctUntilChanged()
                            .collect {
                                prefValue = it ?: defaultValue
                            }
                    }
                }
                return prefValue
            }

            override fun setValue(
                thisRef: AppPreferencesUtils,
                property: KProperty<*>,
                value: Int
            ) {
                prefValue = value
                thisRef.coroutineScope.launch {
                    thisRef.preferencesDataStore.edit {
                        it[intPreferencesKey(key ?: property.name)] = value
                    }
                }
            }
        }

        fun string(
            defaultValue: String? = null,
            key: String? = null
        ) = object : ReadWriteProperty<AppPreferencesUtils, String?> {
            private var prefValue = defaultValue
            private var initialized = false

            override fun getValue(thisRef: AppPreferencesUtils, property: KProperty<*>): String? {
                val finalKey = key ?: property.name
                if (!initialized) {
                    initialized = true
                    prefValue = thisRef.preferencesDataStore.getString(finalKey)
                        ?: defaultValue
                    thisRef.coroutineScope.launch {
                        thisRef.preferencesDataStore.data
                            .map { it[stringPreferencesKey(finalKey)] }
                            .distinctUntilChanged()
                            .collect {
                                prefValue = it ?: defaultValue
                            }
                    }
                }
                return prefValue
            }

            override fun setValue(
                thisRef: AppPreferencesUtils,
                property: KProperty<*>,
                value: String?
            ) {
                prefValue = value
                thisRef.coroutineScope.launch {
                    thisRef.preferencesDataStore.edit {
                        if (value == null) {
                            it.remove(stringPreferencesKey(key ?: property.name))
                        } else {
                            it[stringPreferencesKey(key ?: property.name)] = value
                        }
                    }
                }
            }
        }

        fun float(
            defaultValue: Float = 0F,
            key: String? = null
        ) = object : ReadWriteProperty<AppPreferencesUtils, Float> {
            private var prefValue = defaultValue
            private var initialized = false

            override fun getValue(thisRef: AppPreferencesUtils, property: KProperty<*>): Float {
                val finalKey = key ?: property.name
                if (!initialized) {
                    initialized = true
                    prefValue =
                        thisRef.preferencesDataStore.getFloat(finalKey, defaultValue)
                    thisRef.coroutineScope.launch {
                        thisRef.preferencesDataStore.data
                            .map { it[floatPreferencesKey(finalKey)] }
                            .distinctUntilChanged()
                            .collect {
                                prefValue = it ?: defaultValue
                            }
                    }
                }
                return prefValue
            }

            override fun setValue(
                thisRef: AppPreferencesUtils,
                property: KProperty<*>,
                value: Float
            ) {
                prefValue = value
                thisRef.coroutineScope.launch {
                    thisRef.preferencesDataStore.edit {
                        it[floatPreferencesKey(key ?: property.name)] = value
                    }
                }
            }
        }

        fun long(
            defaultValue: Long = 0L,
            key: String? = null
        ) = object : ReadWriteProperty<AppPreferencesUtils, Long> {
            private var prefValue = defaultValue
            private var initialized = false

            override fun getValue(thisRef: AppPreferencesUtils, property: KProperty<*>): Long {
                val finalKey = key ?: property.name
                if (!initialized) {
                    initialized = true
                    prefValue =
                        thisRef.preferencesDataStore.getLong(finalKey, defaultValue)
                    thisRef.coroutineScope.launch {
                        thisRef.preferencesDataStore.data
                            .map { it[longPreferencesKey(finalKey)] }
                            .distinctUntilChanged()
                            .collect {
                                prefValue = it ?: defaultValue
                            }
                    }
                }
                return prefValue
            }

            override fun setValue(
                thisRef: AppPreferencesUtils,
                property: KProperty<*>,
                value: Long
            ) {
                prefValue = value
                thisRef.coroutineScope.launch {
                    thisRef.preferencesDataStore.edit {
                        it[longPreferencesKey(key ?: property.name)] = value
                    }
                }
            }
        }

        fun boolean(
            defaultValue: Boolean = false,
            key: String? = null
        ) = object : ReadWriteProperty<AppPreferencesUtils, Boolean> {
            private var prefValue = defaultValue
            private var initialized = false

            override fun getValue(thisRef: AppPreferencesUtils, property: KProperty<*>): Boolean {
                val finalKey = key ?: property.name
                if (!initialized) {
                    initialized = true
                    prefValue =
                        thisRef.preferencesDataStore.getBoolean(finalKey, defaultValue)
                    thisRef.coroutineScope.launch {
                        thisRef.preferencesDataStore.data
                            .map { it[booleanPreferencesKey(finalKey)] }
                            .distinctUntilChanged()
                            .collect {
                                prefValue = it ?: defaultValue
                            }
                    }
                }
                return prefValue
            }

            override fun setValue(
                thisRef: AppPreferencesUtils,
                property: KProperty<*>,
                value: Boolean
            ) {
                prefValue = value
                thisRef.coroutineScope.launch {
                    thisRef.preferencesDataStore.edit {
                        it[booleanPreferencesKey(key ?: property.name)] = value
                    }
                }
            }
        }
    }
}

val Context.appPreferences: AppPreferencesUtils
    get() = AppPreferencesUtils.getInstance(this)
