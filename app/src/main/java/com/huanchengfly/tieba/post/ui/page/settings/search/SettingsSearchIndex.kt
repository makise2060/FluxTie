package com.huanchengfly.tieba.post.ui.page.settings.search

import android.content.Context
import android.icu.text.Transliterator
import android.os.Build
import androidx.annotation.StringRes
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.page.destinations.AboutPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.AccountManagePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.BackgroundImageSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.BlockSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.CustomSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.DataSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HabitSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LinkSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.MemeEmoticonPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.OKSignSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.PrivacyGuidePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThemePalettePageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UpdateSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.WebDavSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.settings.settingsCategoryEntries
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.ramcosta.composedestinations.spec.Direction

internal enum class SettingsDestination(@StringRes val title: Int, val direction: (String) -> Direction) {
    CUSTOM(R.string.settings_group_appearance, { anchor -> CustomSettingsPageDestination(anchor = anchor) }),
    PALETTE(R.string.title_theme_palette, { anchor -> ThemePalettePageDestination(anchor = anchor) }),
    BACKGROUND(R.string.title_background_image_section, { BackgroundImageSettingsPageDestination }),
    HABIT(R.string.settings_group_reading, { anchor -> HabitSettingsPageDestination(anchor = anchor) }),
    MEME(R.string.title_meme_emoticon, { MemeEmoticonPageDestination }),
    BLOCK(R.string.settings_group_block, { anchor -> BlockSettingsPageDestination(anchor = anchor) }),
    OKSIGN(R.string.settings_sign_entry_title, { OKSignSettingsPageDestination }),
    ABOUT(R.string.title_about, { AboutPageDestination }),
    UPDATE(R.string.title_software_update, { anchor -> UpdateSettingsPageDestination(anchor = anchor) }),
    ACCOUNT(R.string.title_account_manage, { AccountManagePageDestination }),
    LINKS(R.string.settings_group_links, { anchor -> LinkSettingsPageDestination(anchor = anchor) }),
    DATA(R.string.settings_group_data, { anchor -> DataSettingsPageDestination(anchor = anchor) }),
    WEBDAV(R.string.webdav_title, { WebDavSettingsPageDestination }),
    PRIVACY_GUIDE(R.string.privacy_guide_title, { PrivacyGuidePageDestination });

    fun navigate(navigator: DestinationsNavigator, anchor: String) = navigator.navigate(direction(anchor))
}

internal data class SettingsSearchEntry(
    @StringRes val titleRes: Int,
    val destination: SettingsDestination,
    @StringRes val summaryRes: Int? = null,
    val keywords: List<String> = emptyList(),
    val anchor: String = "",
)

internal data class SettingsSearchIndexedEntry(
    val entry: SettingsSearchEntry,
    val title: String,
    val summary: String,
    val pinyin: String,
    val initials: String,
)

internal object SettingsSearchIndex {
    private val transliterator: Transliterator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching { Transliterator.getInstance("Han-Latin; Latin-ASCII; Lower") }.getOrNull()
        } else null
    }

    val entries: List<SettingsSearchEntry> = settingsCategoryEntries + listOf(
        SettingsSearchEntry(R.string.title_account_manage, SettingsDestination.ACCOUNT, keywords = listOf("账号", "登录", "bduss")),
        SettingsSearchEntry(R.string.title_about, SettingsDestination.ABOUT, keywords = listOf("开源", "开发者", "反馈", "日志")),

        SettingsSearchEntry(R.string.title_theme_mode, SettingsDestination.CUSTOM, keywords = listOf("深色", "浅色", "夜间", "跟随系统"), anchor = "theme"),
        SettingsSearchEntry(R.string.title_dark_style, SettingsDestination.CUSTOM, keywords = listOf("纯黑", "amoled", "深邃灰"), anchor = "theme"),
        SettingsSearchEntry(R.string.title_theme_palette, SettingsDestination.PALETTE, keywords = listOf("主题色", "种子色", "自定义颜色"), anchor = "theme_color"),
        SettingsSearchEntry(R.string.title_scheme_style, SettingsDestination.PALETTE, keywords = listOf("柔和", "中性", "鲜明", "monet"), anchor = "palette_style"),
        SettingsSearchEntry(R.string.settings_app_icon, SettingsDestination.CUSTOM, keywords = listOf("桌面图标"), anchor = "display"),
        SettingsSearchEntry(R.string.title_settings_status_bar_darker, SettingsDestination.CUSTOM, keywords = listOf("状态栏"), anchor = "bars"),
        SettingsSearchEntry(R.string.tip_toolbar_primary_color, SettingsDestination.CUSTOM, keywords = listOf("顶栏", "工具栏颜色"), anchor = "bars"),
        SettingsSearchEntry(R.string.title_floating_bottom_nav, SettingsDestination.CUSTOM, keywords = listOf("导航栏", "底栏"), anchor = "bars"),
        SettingsSearchEntry(R.string.title_auto_hide_bottom_bar, SettingsDestination.CUSTOM, keywords = listOf("底栏", "滚动"), anchor = "bars"),
        SettingsSearchEntry(R.string.settings_adaptive_split_title, SettingsDestination.CUSTOM, R.string.settings_adaptive_split_summary, keywords = listOf("平板", "折叠屏", "横屏", "双栏", "分栏"), anchor = "adaptive"),
        SettingsSearchEntry(R.string.settings_adaptive_thread_layout_title, SettingsDestination.CUSTOM, keywords = listOf("平板", "横屏", "分栏", "阅读列", "看帖"), anchor = "adaptive"),
        SettingsSearchEntry(R.string.settings_adaptive_reply_single_title, SettingsDestination.CUSTOM, R.string.settings_adaptive_reply_single_summary, keywords = listOf("平板", "回复单列", "分栏"), anchor = "adaptive"),
        SettingsSearchEntry(R.string.settings_adaptive_feed_density_title, SettingsDestination.CUSTOM, keywords = listOf("平板", "多列", "网格", "密度"), anchor = "adaptive"),
        SettingsSearchEntry(R.string.title_reduced_motion, SettingsDestination.CUSTOM, keywords = listOf("动画", "动效"), anchor = "motion"),
        SettingsSearchEntry(R.string.title_predictive_back, SettingsDestination.CUSTOM, keywords = listOf("手势", "侧滑"), anchor = "motion"),
        SettingsSearchEntry(R.string.title_background_image_section, SettingsDestination.BACKGROUND, keywords = listOf("壁纸", "透明", "模糊")),
        SettingsSearchEntry(R.string.title_custom_font_size, SettingsDestination.CUSTOM, keywords = listOf("字号", "文字"), anchor = "display"),

        SettingsSearchEntry(R.string.settings_default_start, SettingsDestination.HABIT, keywords = listOf("首页", "启动"), anchor = "home"),
        SettingsSearchEntry(R.string.title_hide_explore, SettingsDestination.HABIT, keywords = listOf("动态", "首页"), anchor = "home"),
        SettingsSearchEntry(R.string.title_hide_chat_entry, SettingsDestination.HABIT, R.string.summary_hide_chat_entry, keywords = listOf("私信", "消息", "隐藏", "骚扰"), anchor = "home"),
        SettingsSearchEntry(R.string.settings_forum_single, SettingsDestination.HABIT, keywords = listOf("单列", "双列"), anchor = "home"),
        SettingsSearchEntry(R.string.title_compact_feed_card, SettingsDestination.HABIT, keywords = listOf("布局", "信息流"), anchor = "home"),
        SettingsSearchEntry(R.string.settings_home_page_show_history_forum, SettingsDestination.HABIT, keywords = listOf("经过贴吧", "最近逛的吧"), anchor = "home"),
        SettingsSearchEntry(R.string.title_settings_default_sort_type, SettingsDestination.HABIT, anchor = "reading"),
        SettingsSearchEntry(R.string.settings_forum_fab_function, SettingsDestination.HABIT, keywords = listOf("悬浮按钮", "回到顶部"), anchor = "reading"),
        SettingsSearchEntry(R.string.title_hide_reply, SettingsDestination.HABIT, anchor = "reading"),
        SettingsSearchEntry(R.string.title_show_both_username_and_nickname, SettingsDestination.HABIT, anchor = "reading"),
        SettingsSearchEntry(R.string.title_show_hot_reply_badge, SettingsDestination.HABIT, R.string.summary_show_hot_reply_badge, keywords = listOf("热门回帖", "高赞", "精彩回帖", "标签"), anchor = "reading"),
        SettingsSearchEntry(R.string.title_settings_image_load_type, SettingsDestination.HABIT, keywords = listOf("图片", "省流量", "无图"), anchor = "media"),
        SettingsSearchEntry(R.string.settings_image_darken_when_night_mode, SettingsDestination.HABIT, anchor = "media"),
        SettingsSearchEntry(R.string.title_hide_media, SettingsDestination.HABIT, keywords = listOf("图片", "视频"), anchor = "media"),
        SettingsSearchEntry(R.string.title_lift_up_bottom_bar, SettingsDestination.HABIT, keywords = listOf("全面屏", "回复栏"), anchor = "compose"),
        SettingsSearchEntry(R.string.posting_risk_on_update, SettingsDestination.HABIT, anchor = "compose"),
        SettingsSearchEntry(R.string.title_reply_send_interval, SettingsDestination.HABIT, anchor = "compose"),
        SettingsSearchEntry(R.string.title_settings_image_watermark, SettingsDestination.HABIT, anchor = "compose"),
        SettingsSearchEntry(R.string.title_do_not_use_photo_picker, SettingsDestination.HABIT, anchor = "compose"),
        SettingsSearchEntry(R.string.settings_collect_thread_see_lz, SettingsDestination.HABIT, anchor = "collect"),
        SettingsSearchEntry(R.string.settings_collect_thread_desc_sort, SettingsDestination.HABIT, anchor = "collect"),
        SettingsSearchEntry(R.string.settings_incognito_mode, SettingsDestination.PRIVACY_GUIDE, keywords = listOf("隐私", "无痕", "历史")),

        SettingsSearchEntry(R.string.filter_content_types, SettingsDestination.BLOCK, keywords = listOf("投票", "带货", "推广", "抽奖", "打分"), anchor = "feed"),
        SettingsSearchEntry(R.string.settings_block_video, SettingsDestination.BLOCK, keywords = listOf("视频"), anchor = "feed"),
        SettingsSearchEntry(R.string.settings_show_followed_only, SettingsDestination.BLOCK, anchor = "feed"),
        SettingsSearchEntry(R.string.filter_reply_level, SettingsDestination.BLOCK, keywords = listOf("回帖", "等级", "楼层", "折叠"), anchor = "replies"),
        SettingsSearchEntry(R.string.title_block_list, SettingsDestination.BLOCK, keywords = listOf("黑名单", "白名单", "屏蔽词"), anchor = "rules"),
        SettingsSearchEntry(R.string.block_enhanced_title, SettingsDestination.BLOCK, R.string.block_enhanced_summary, keywords = listOf("贴吧", "彻底隐藏"), anchor = "rules"),
        SettingsSearchEntry(R.string.block_backup_export, SettingsDestination.BLOCK, anchor = "transfer"),
        SettingsSearchEntry(R.string.block_backup_import, SettingsDestination.BLOCK, anchor = "transfer"),

        SettingsSearchEntry(R.string.link_browser_mode, SettingsDestination.LINKS, keywords = listOf("内置浏览器", "custom tabs", "chrome"), anchor = "browser"),
        SettingsSearchEntry(R.string.title_open_by_default, SettingsDestination.LINKS, keywords = listOf("链接", "跳转", "默认打开"), anchor = "app_links"),
        SettingsSearchEntry(R.string.title_clear_picture_cache, SettingsDestination.DATA, keywords = listOf("缓存", "空间"), anchor = "cache"),
        SettingsSearchEntry(R.string.title_clear_cache_on_exit, SettingsDestination.DATA, keywords = listOf("退出"), anchor = "cache"),
        SettingsSearchEntry(R.string.client_backup_export, SettingsDestination.DATA, keywords = listOf("导出", "换机"), anchor = "backup"),
        SettingsSearchEntry(R.string.client_backup_import, SettingsDestination.DATA, keywords = listOf("恢复", "导入", "换机"), anchor = "backup"),
        SettingsSearchEntry(R.string.webdav_title, SettingsDestination.WEBDAV, keywords = listOf("同步", "收藏", "坚果云")),

        SettingsSearchEntry(R.string.title_update_channel, SettingsDestination.UPDATE, keywords = listOf("稳定版", "beta", "预览版"), anchor = "channel"),
        SettingsSearchEntry(R.string.title_auto_check_update, SettingsDestination.UPDATE, keywords = listOf("更新", "版本"), anchor = "automatic"),
        SettingsSearchEntry(R.string.title_auto_check_interval, SettingsDestination.UPDATE, keywords = listOf("更新", "频率"), anchor = "interval"),
        SettingsSearchEntry(R.string.title_auto_download_update, SettingsDestination.UPDATE, keywords = listOf("更新", "后台下载", "静默下载"), anchor = "background_download"),
    )

    private fun indexedEntry(context: Context, entry: SettingsSearchEntry): SettingsSearchIndexedEntry {
        val title = context.getString(entry.titleRes)
        val summary = entry.summaryRes?.let { context.getString(it) }.orEmpty()
        val py = transliterator?.transliterate(title)
            ?.replace(Regex("[^a-z0-9\\s]"), "")
            ?.trim()
            .orEmpty()
        val initials = py.split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .mapNotNull { it.firstOrNull() }
            .joinToString("")
        return SettingsSearchIndexedEntry(entry, title, summary, py.replace(" ", ""), initials)
    }

    fun build(context: Context): List<SettingsSearchIndexedEntry> =
        entries.map { indexedEntry(context, it) }

    /** 多词检索打分：值越小越靠前，null 表示不命中。 */
    fun search(query: String, index: List<SettingsSearchIndexedEntry>): List<SettingsSearchIndexedEntry> {
        val query = query.trim().lowercase()
        if (query.isEmpty()) return emptyList()
        val terms = query.split(Regex("\\s+")).filter { it.isNotBlank() }
        return index.mapNotNull { item ->
            var total = 0
            for (term in terms) {
                val score = scoreOf(term, item) ?: return@mapNotNull null
                total += score
            }
            total to item
        }
            .sortedWith(compareBy({ it.first }, { it.second.title }))
            .map { it.second }
    }

    private fun scoreOf(term: String, item: SettingsSearchIndexedEntry): Int? = when {
        item.title.contains(term) -> 0
        item.summary.contains(term) -> 1
        item.entry.keywords.any { it.lowercase().contains(term) || term.contains(it.lowercase()) } -> 2
        item.pinyin.contains(term) -> 3
        item.initials.startsWith(term) -> 4
        isSubsequence(term, item.pinyin) -> 6
        else -> null
    }

    private fun isSubsequence(query: String, target: String): Boolean {
        if (query.isEmpty() || target.isEmpty()) return false
        var i = 0
        for (c in target) {
            if (c == query[i]) {
                i++
                if (i == query.length) return true
            }
        }
        return false
    }
}
