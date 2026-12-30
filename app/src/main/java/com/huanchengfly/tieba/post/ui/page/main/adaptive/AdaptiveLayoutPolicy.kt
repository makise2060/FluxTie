package com.huanchengfly.tieba.post.ui.page.main.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.rememberPreferenceAsState
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowHeightSizeClass
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowSizeClass
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.utils.DevicePosture
import com.huanchengfly.tieba.post.ui.utils.MainNavigationType
import com.huanchengfly.tieba.post.utils.FEED_DENSITY_AUTO
import com.huanchengfly.tieba.post.utils.FEED_DENSITY_GRID
import com.huanchengfly.tieba.post.utils.FEED_DENSITY_SINGLE
import com.huanchengfly.tieba.post.utils.KEY_ADAPTIVE_FEED_DENSITY
import com.huanchengfly.tieba.post.utils.KEY_ADAPTIVE_LIST_PANE_WIDTH
import com.huanchengfly.tieba.post.utils.KEY_ADAPTIVE_SPLIT_ENABLED
import com.huanchengfly.tieba.post.utils.KEY_ADAPTIVE_THREAD_REPLY_SINGLE_COLUMN
import com.huanchengfly.tieba.post.utils.KEY_ADAPTIVE_THREAD_SPLIT_MODE
import com.huanchengfly.tieba.post.utils.THREAD_SPLIT_MODE_READING_COLUMN
import com.huanchengfly.tieba.post.utils.THREAD_SPLIT_MODE_SPLIT
import com.huanchengfly.tieba.post.utils.appPreferences
import kotlin.math.roundToInt

/**
 * 全站语义化内容宽度上限令牌：
 * 取代各页面散落的百分比缩放，确保大屏横屏阅读行宽、表单和弹层保持一致的视觉秩序。
 */
object ContentWidth {
    /** 帖子正文、楼中楼、连载阅读、私信消息区、长图阅读列 */
    val Reading: Dp = 680.dp

    /** 设置页、表单页、我的页、关于页、隐私指引 */
    val Form: Dp = 600.dp

    /** 信息流 / 吧页 / 热榜 / 搜索 / 收藏 / 历史在单列模式下的舒适居中上限 */
    val FeedSingle: Dp = 720.dp

    /** 大屏弹窗与任务表单（发帖 / 回复 / 登录） */
    val OverlayForm: Dp = 540.dp

    /** 大屏通用对话框 */
    val OverlayDialog: Dp = 520.dp

    /** 大屏居中 BottomSheet / 楼中楼 Sheet */
    val OverlaySheet: Dp = 600.dp

    /** 大屏动作菜单（帖子操作栏、长按菜单） */
    val OverlayMenu: Dp = 420.dp

    /** 宽屏用户主页 1:2 双栏总宽上限 */
    val ProfileSplit: Dp = 1040.dp
}

/**
 * 五档视口形态分类：
 * 结合宽度、高度与折叠姿态，显式隔离手机横屏（CompactLandscape）与平板/折叠屏。
 */
enum class AdaptiveViewport {
    /** 手机竖屏 / 窄分屏（W < 600dp）：手机体验零回归 */
    CompactPortrait,

    /** 手机横屏 / 矮分屏（W >= 600dp, H < 480dp）：紧凑无字侧栏 + 禁双栏 + 居中限宽 */
    CompactLandscape,

    /** 平板竖屏 / 折叠展开中屏（600 <= W < 840dp, H >= 480dp）：带标签侧栏 + 居中/多列 + FormSheet */
    MediumTablet,

    /** 平板横屏 / 大屏展开（W >= 840dp, H >= 480dp）：带标签侧栏 + 主从双栏 / 独立帖分栏 + FormSheet */
    ExpandedTablet,

    /** 折叠屏 Book 姿态（半折垂直折痕）：优先沿物理铰链居中分栏 */
    FoldableBook,
}

data class AdaptiveSpec(
    val viewport: AdaptiveViewport,
    val navigationType: MainNavigationType,
    val compactRail: Boolean,
    val allowSplitPane: Boolean,
    val allowFormSheet: Boolean,
    val allowMultiColumn: Boolean,
) {
    val usesRail: Boolean get() = navigationType == MainNavigationType.NAVIGATION_RAIL
    val isLargeScreen: Boolean
        get() = viewport == AdaptiveViewport.MediumTablet ||
            viewport == AdaptiveViewport.ExpandedTablet ||
            viewport == AdaptiveViewport.FoldableBook
}

fun resolveAdaptiveSpec(
    windowSizeClass: WindowSizeClass,
    posture: DevicePosture = DevicePosture.NormalPosture,
): AdaptiveSpec {
    val w = windowSizeClass.widthSizeClass
    val h = windowSizeClass.heightSizeClass

    if (posture is DevicePosture.BookPosture &&
        w != WindowWidthSizeClass.Compact &&
        h != WindowHeightSizeClass.Compact
    ) {
        return AdaptiveSpec(
            viewport = AdaptiveViewport.FoldableBook,
            navigationType = MainNavigationType.NAVIGATION_RAIL,
            compactRail = w == WindowWidthSizeClass.Medium,
            allowSplitPane = true,
            allowFormSheet = true,
            allowMultiColumn = true,
        )
    }

    if (w == WindowWidthSizeClass.Compact) {
        return AdaptiveSpec(
            viewport = AdaptiveViewport.CompactPortrait,
            navigationType = MainNavigationType.BOTTOM_NAVIGATION,
            compactRail = false,
            allowSplitPane = false,
            allowFormSheet = false,
            allowMultiColumn = false,
        )
    }

    if (h == WindowHeightSizeClass.Compact) {
        return AdaptiveSpec(
            viewport = AdaptiveViewport.CompactLandscape,
            navigationType = MainNavigationType.NAVIGATION_RAIL,
            compactRail = true,
            allowSplitPane = false,
            allowFormSheet = false,
            allowMultiColumn = false,
        )
    }

    if (w == WindowWidthSizeClass.Medium) {
        return AdaptiveSpec(
            viewport = AdaptiveViewport.MediumTablet,
            navigationType = MainNavigationType.NAVIGATION_RAIL,
            compactRail = false,
            allowSplitPane = false,
            allowFormSheet = true,
            allowMultiColumn = true,
        )
    }

    return AdaptiveSpec(
        viewport = AdaptiveViewport.ExpandedTablet,
        navigationType = MainNavigationType.NAVIGATION_RAIL,
        compactRail = false,
        allowSplitPane = true,
        allowFormSheet = true,
        allowMultiColumn = true,
    )
}

/**
 * 统一信息流网格列数计算真源（借鉴 TiebaPura 窄窗闸门 + Oolong 双栏左窗自适应）：
 * - 窄窗 (<600dp)、矮窗（手机横屏）或位于主从双栏左栏时恒为 1 列；
 * - 平板竖屏 (600..839dp) 默认 2 列，平板横屏全屏流 (>=840dp) 默认 3 列；
 * - 支持用户偏好切换（auto / single / grid）。
 */
fun adaptiveFeedColumns(
    availableWidthDp: Float,
    isHeightCompact: Boolean,
    densityPref: String = FEED_DENSITY_AUTO,
    inSplitPane: Boolean = false,
): Int {
    if (inSplitPane || isHeightCompact || !availableWidthDp.isFinite() || availableWidthDp < 600f) {
        return 1
    }
    return when (densityPref) {
        FEED_DENSITY_SINGLE -> 1
        FEED_DENSITY_GRID -> when {
            availableWidthDp >= 1080f -> 3
            availableWidthDp >= 600f -> 2
            else -> 1
        }
        else -> when {
            availableWidthDp >= 900f -> 3
            availableWidthDp >= 600f -> 2
            else -> 1
        }
    }
}

/**
 * 首页「我的吧」网格动态列数（借鉴 Oolong ForumGridCells，并兼容无障碍大字号单列回落）：
 */
fun adaptiveForumGridColumns(
    availableWidthDp: Float,
    largeText: Boolean = false,
): Int {
    if (largeText || !availableWidthDp.isFinite() || availableWidthDp < 300f) return 1
    return if (availableWidthDp >= 360f) {
        (availableWidthDp / 172f).toInt().coerceAtLeast(2)
    } else {
        2
    }
}

/**
 * 独立全屏看帖时的左右分栏计划（吸收 TiebaPura 左主楼+图集/数据、右回复区设计）：
 */
data class ThreadSplitPlan(
    val split: Boolean,
    val leftWidthDp: Float = 0f,
    val rightWidthDp: Float = 0f,
    val gapDp: Float = 0f,
    val replyColumns: Int = 1,
)

fun adaptiveThreadSplitLayout(
    availableWidthDp: Float,
    availableHeightDp: Float,
    fold: ReadingFold? = null,
    mode: String = THREAD_SPLIT_MODE_SPLIT,
    replySingleColumn: Boolean = false,
    inSplitDetailPane: Boolean = false,
): ThreadSplitPlan {
    if (inSplitDetailPane || mode == THREAD_SPLIT_MODE_READING_COLUMN) {
        return ThreadSplitPlan(split = false)
    }
    if (!availableWidthDp.isFinite() || !availableHeightDp.isFinite()) {
        return ThreadSplitPlan(split = false)
    }
    if (fold?.horizontal == true) {
        return ThreadSplitPlan(split = false)
    }
    if (availableHeightDp < 480f) {
        return ThreadSplitPlan(split = false)
    }
    // 折叠屏垂直折痕：若两侧均可舒适阅读，沿铰链分栏
    if (fold != null && fold.start in 0f..availableWidthDp && fold.end in fold.start..availableWidthDp) {
        val left = fold.start
        val right = availableWidthDp - fold.end
        if (left >= 300f && right >= 360f) {
            val cols = if (replySingleColumn || right < 640f) 1 else 2
            return ThreadSplitPlan(
                split = true,
                leftWidthDp = left,
                rightWidthDp = right,
                gapDp = (fold.end - fold.start).coerceAtLeast(12f),
                replyColumns = cols,
            )
        }
        return ThreadSplitPlan(split = false)
    }
    if (availableWidthDp < 840f) {
        return ThreadSplitPlan(split = false)
    }
    val gap = 16f
    val usable = availableWidthDp - gap
    val leftWidth = if (replySingleColumn) {
        (usable * 0.48f).coerceIn(360f, 520f)
    } else {
        (usable * 0.37f).coerceIn(340f, 440f)
    }
    val rightWidth = (usable - leftWidth).coerceAtLeast(380f)
    val replyCols = if (replySingleColumn) {
        1
    } else if (rightWidth >= 660f) {
        2
    } else {
        1
    }
    return ThreadSplitPlan(
        split = true,
        leftWidthDp = leftWidth.roundToInt().toFloat(),
        rightWidthDp = rightWidth,
        gapDp = gap,
        replyColumns = replyCols,
    )
}

@Composable
fun rememberAdaptiveSplitEnabled(): Boolean {
    val context = LocalContext.current
    val enabled by rememberPreferenceAsState(
        key = booleanPreferencesKey(KEY_ADAPTIVE_SPLIT_ENABLED),
        defaultValue = context.appPreferences.adaptiveSplitEnabled,
    )
    return enabled
}

@Composable
fun rememberAdaptiveThreadSplitMode(): String {
    val context = LocalContext.current
    val mode by rememberPreferenceAsState(
        key = stringPreferencesKey(KEY_ADAPTIVE_THREAD_SPLIT_MODE),
        defaultValue = context.appPreferences.adaptiveThreadSplitMode ?: THREAD_SPLIT_MODE_SPLIT,
    )
    return mode
}

@Composable
fun rememberAdaptiveThreadReplySingleColumn(): Boolean {
    val context = LocalContext.current
    val single by rememberPreferenceAsState(
        key = booleanPreferencesKey(KEY_ADAPTIVE_THREAD_REPLY_SINGLE_COLUMN),
        defaultValue = context.appPreferences.adaptiveThreadReplySingleColumn,
    )
    return single
}

@Composable
fun rememberAdaptiveFeedDensity(): String {
    val context = LocalContext.current
    val density by rememberPreferenceAsState(
        key = stringPreferencesKey(KEY_ADAPTIVE_FEED_DENSITY),
        defaultValue = context.appPreferences.adaptiveFeedDensity ?: FEED_DENSITY_AUTO,
    )
    return density
}

@Composable
fun rememberAdaptiveListPaneWidth(): Float {
    val context = LocalContext.current
    val width by rememberPreferenceAsState(
        key = floatPreferencesKey(KEY_ADAPTIVE_LIST_PANE_WIDTH),
        defaultValue = context.appPreferences.adaptiveListPaneWidth,
    )
    return width
}
