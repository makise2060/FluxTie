package com.huanchengfly.tieba.post.ui.page.settings.habit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ViewCompact
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.HideImage
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SpeakerNotesOff
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Upcoming
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.putInt
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.ChoiceSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.ListSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingsDetailPage
import com.huanchengfly.tieba.post.ui.page.settings.components.SwitchSettingRow
import com.huanchengfly.tieba.post.utils.REPLY_SEND_INTERVAL_KEY
import com.huanchengfly.tieba.post.utils.POSTING_RISK_SHOW_ON_UPDATE
import com.huanchengfly.tieba.post.utils.isPhotoPickerAvailable
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

internal val habitSettingsItemKeys = listOf("home", "reading", "media", "compose", "collect")

@Destination
@Composable
fun HabitSettingsPage(navigator: DestinationsNavigator, anchor: String = "") {
    SettingsDetailPage(R.string.settings_group_reading, navigator, anchor, habitSettingsItemKeys) {
        item(key = "home") {
            ReadingSection(R.string.habit_home_section) {
                StartPageSetting()
                CardDivider()
                SwitchSettingRow(Icons.Rounded.Explore, stringResource(R.string.title_hide_explore), key = "hideExplore", defaultValue = false)
                CardDivider()
                SwitchSettingRow(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    title = stringResource(R.string.title_hide_chat_entry),
                    summary = stringResource(R.string.summary_hide_chat_entry),
                    key = "hide_chat_entry",
                    defaultValue = false,
                )
                CardDivider()
                SwitchSettingRow(Icons.Rounded.History, stringResource(R.string.settings_home_page_show_history_forum), key = "homePageShowHistoryForum", defaultValue = true)
                CardDivider()
                SwitchSettingRow(Icons.Rounded.ViewAgenda, stringResource(R.string.settings_forum_single), key = "listSingle", defaultValue = false)
                CardDivider()
                SwitchSettingRow(
                    icon = Icons.Rounded.ViewCompact,
                    title = stringResource(R.string.title_compact_feed_card),
                    summary = stringResource(R.string.tip_compact_feed_card_summary),
                    key = "compact_feed_card",
                    defaultValue = false,
                )
            }
        }
        item(key = "reading") {
            ReadingSection(R.string.habit_reading_section) {
                ListSettingRow(
                    icon = Icons.AutoMirrored.Rounded.Sort,
                    title = stringResource(R.string.title_settings_default_sort_type),
                    entries = mapOf("0" to stringResource(R.string.title_sort_by_reply), "1" to stringResource(R.string.title_sort_by_send)),
                    defaultValue = "0",
                    key = "default_sort_type",
                )
                CardDivider()
                ListSettingRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.settings_forum_fab_function),
                    entries = mapOf(
                        "post" to stringResource(R.string.btn_post),
                        "refresh" to stringResource(R.string.btn_refresh),
                        "back_to_top" to stringResource(R.string.btn_back_to_top),
                        "hide" to stringResource(R.string.btn_hide),
                    ),
                    defaultValue = "post",
                    key = "forumFabFunction",
                )
                CardDivider()
                SwitchSettingRow(Icons.Rounded.SpeakerNotesOff, stringResource(R.string.title_hide_reply), key = "hideReply", defaultValue = false)
                CardDivider()
                SwitchSettingRow(
                    Icons.Rounded.Person, stringResource(R.string.title_show_both_username_and_nickname),
                    key = "show_both_username_and_nickname", defaultValue = false,
                )
                CardDivider()
                SwitchSettingRow(
                    icon = Icons.Rounded.LocalFireDepartment,
                    title = stringResource(R.string.title_show_hot_reply_badge),
                    summary = stringResource(R.string.summary_show_hot_reply_badge),
                    key = "show_hot_reply_badge",
                    defaultValue = true,
                )
            }
        }
        item(key = "media") {
            ReadingSection(R.string.title_habit_group_image) {
                ListSettingRow(
                    icon = Icons.Rounded.Image,
                    title = stringResource(R.string.title_settings_image_load_type),
                    entries = mapOf(
                        "0" to stringResource(R.string.title_image_load_type_smart_origin),
                        "1" to stringResource(R.string.title_image_load_type_smart_load),
                        "2" to stringResource(R.string.title_image_load_type_all_origin),
                        "3" to stringResource(R.string.title_image_load_type_all_no),
                    ),
                    defaultValue = "0",
                    key = "image_load_type",
                )
                CardDivider()
                SwitchSettingRow(Icons.Rounded.HideImage, stringResource(R.string.title_hide_media), key = "hideMedia", defaultValue = false)
                CardDivider()
                SwitchSettingRow(
                    Icons.Rounded.NightsStay, stringResource(R.string.settings_image_darken_when_night_mode),
                    key = "imageDarkenWhenNightMode", defaultValue = true,
                )
            }
        }
        item(key = "compose") {
            ReadingSection(R.string.habit_compose_section) {
                SwitchSettingRow(
                    icon = Icons.Rounded.Upcoming,
                    title = stringResource(R.string.title_lift_up_bottom_bar),
                    summary = stringResource(R.string.summary_lift_up_bottom_bar),
                    key = "liftUpBottomBar",
                    defaultValue = true,
                )
                CardDivider()
                SwitchSettingRow(
                    icon = Icons.Rounded.VerifiedUser,
                    title = stringResource(R.string.posting_risk_on_update),
                    summary = stringResource(R.string.posting_risk_on_update_summary),
                    key = POSTING_RISK_SHOW_ON_UPDATE,
                    defaultValue = true,
                )
                CardDivider()
                ListSettingRow(
                    icon = Icons.Rounded.Schedule,
                    title = stringResource(R.string.title_reply_send_interval),
                    entries = mapOf(
                        "0" to stringResource(R.string.reply_send_interval_unlimited),
                        "8" to stringResource(R.string.reply_send_interval_seconds, 8),
                        "15" to stringResource(R.string.reply_send_interval_seconds, 15),
                    ),
                    defaultValue = "0",
                    key = REPLY_SEND_INTERVAL_KEY,
                )
                CardDivider()
                ListSettingRow(
                    icon = Icons.Rounded.WaterDrop,
                    title = stringResource(R.string.title_settings_image_watermark),
                    entries = mapOf(
                        "0" to stringResource(R.string.title_image_watermark_none),
                        "1" to stringResource(R.string.title_image_watermark_user_name),
                        "2" to stringResource(R.string.title_image_watermark_forum_name),
                    ),
                    defaultValue = "2",
                    key = "pic_watermark_type",
                )
                CardDivider()
                PhotoPickerSetting()
            }
        }
        item(key = "collect") {
            ReadingSection(R.string.title_habit_group_collect) {
                SwitchSettingRow(
                    icon = Icons.Rounded.StarBorder,
                    title = stringResource(R.string.settings_collect_thread_see_lz),
                    summaryOn = stringResource(R.string.tip_collect_thread_see_lz_on),
                    summaryOff = stringResource(R.string.tip_collect_thread_see_lz),
                    key = "collect_thread_see_lz",
                    defaultValue = true,
                )
                CardDivider()
                SwitchSettingRow(
                    icon = Icons.AutoMirrored.Rounded.Sort,
                    title = stringResource(R.string.settings_collect_thread_desc_sort),
                    summaryOn = stringResource(R.string.tip_collect_thread_desc_sort_on),
                    summaryOff = stringResource(R.string.tip_collect_thread_desc_sort),
                    key = "collect_thread_desc_sort",
                    defaultValue = false,
                )
            }
        }
    }
}

@Composable
private fun ReadingSection(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column {
        SectionLabel(stringResource(title))
        AppearanceCard(content)
    }
}

@Composable
private fun StartPageSetting() {
    val context = LocalContext.current
    val startPage by context.dataStore.collectPreferenceAsState(intPreferencesKey("defaultStart"), 0)
    val hideExplore by context.dataStore.collectPreferenceAsState(booleanPreferencesKey("hideExplore"), false)
    ChoiceSettingRow(
        icon = Icons.Rounded.Home,
        title = stringResource(R.string.settings_default_start),
        entries = mapOf("0" to stringResource(R.string.title_main), "1" to stringResource(R.string.title_explore)),
        selected = if (!hideExplore && startPage == 1) "1" else "0",
        summary = if (hideExplore) stringResource(R.string.habit_start_explore_hidden) else null,
        enabled = !hideExplore,
        onSelect = { context.dataStore.putInt("defaultStart", it.toInt()) },
    )
}

@Composable
private fun PhotoPickerSetting() {
    val available = isPhotoPickerAvailable()
    SwitchSettingRow(
        icon = Icons.Rounded.AddPhotoAlternate,
        title = stringResource(R.string.title_do_not_use_photo_picker),
        summary = if (!available) stringResource(R.string.summary_photo_picker_not_supported) else null,
        summaryOn = if (available) stringResource(R.string.summary_do_not_use_photo_picker) else null,
        summaryOff = if (available) stringResource(R.string.summary_use_photo_picker) else null,
        key = "doNotUsePhotoPicker",
        defaultValue = false,
        enabled = available,
    )
}
