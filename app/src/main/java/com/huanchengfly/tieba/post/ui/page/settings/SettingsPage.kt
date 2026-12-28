package com.huanchengfly.tieba.post.ui.page.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.SettingsSearchPageDestination
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.NavigationSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.settingsListContentPadding
import com.huanchengfly.tieba.post.ui.page.settings.search.SettingsDestination
import com.huanchengfly.tieba.post.ui.page.settings.search.SettingsSearchEntry
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

@Composable
internal fun LeadingIcon(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(androidx.compose.material.LocalContentColor provides ExtendedTheme.colors.primary) {
        content()
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.size(56.dp))
    }
}

private class SettingsLink(
    val entry: SettingsSearchEntry,
    val icon: () -> ImageVector,
)

private val settingsSections = listOf(
    R.string.settings_hub_content_title to listOf(
        SettingsLink(SettingsSearchEntry(R.string.settings_group_appearance, SettingsDestination.CUSTOM, R.string.settings_summary_appearance)) { Icons.Rounded.Palette },
        SettingsLink(SettingsSearchEntry(R.string.settings_group_reading, SettingsDestination.HABIT, R.string.settings_summary_reading, listOf("使用习惯"))) { Icons.Rounded.MenuBook },
        SettingsLink(SettingsSearchEntry(R.string.settings_group_block, SettingsDestination.BLOCK, R.string.settings_summary_block)) { Icons.Rounded.Block },
    ),
    R.string.settings_hub_tools_title to listOf(
        SettingsLink(SettingsSearchEntry(R.string.settings_sign_entry_title, SettingsDestination.OKSIGN, R.string.summary_settings_oksign, listOf("自动签到", "一键签到"))) { Icons.Rounded.AutoAwesome },
        SettingsLink(SettingsSearchEntry(R.string.title_meme_emoticon, SettingsDestination.MEME, R.string.summary_meme_emoticon, listOf("斗图", "本地表情"))) { Icons.Rounded.EmojiEmotions },
    ),
    R.string.settings_hub_system_title to listOf(
        SettingsLink(SettingsSearchEntry(R.string.settings_group_links, SettingsDestination.LINKS, R.string.settings_summary_links)) { Icons.Rounded.Link },
        SettingsLink(SettingsSearchEntry(R.string.settings_group_data, SettingsDestination.DATA, R.string.settings_summary_data, listOf("换机", "WebDAV"))) { Icons.Rounded.Storage },
        SettingsLink(SettingsSearchEntry(R.string.title_software_update, SettingsDestination.UPDATE, R.string.settings_summary_software_update)) { Icons.Rounded.SystemUpdate },
        SettingsLink(SettingsSearchEntry(R.string.privacy_guide_title, SettingsDestination.PRIVACY_GUIDE, R.string.settings_summary_privacy, listOf("新手", "帮助"))) { Icons.Rounded.PrivacyTip },
    ),
)

internal val settingsCategoryEntries: List<SettingsSearchEntry>
    get() = settingsSections.flatMap { (_, links) -> links.map(SettingsLink::entry) }

@Destination
@Composable
fun SettingsPage(navigator: DestinationsNavigator) {
    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            TitleCentredToolbar(
                title = {
                    Text(
                        text = stringResource(R.string.title_settings),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.h6,
                    )
                },
                navigationIcon = { BackNavigationIcon(onBackPressed = { navigator.navigateUp() }) },
                actions = {
                    IconButton(onClick = { navigator.navigate(SettingsSearchPageDestination) }) {
                        Icon(Icons.Rounded.Search, stringResource(R.string.tip_settings_search_hint))
                    }
                },
            )
        },
    ) { paddingValues ->
        Box(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                contentPadding = settingsListContentPadding(),
            ) {
                items(settingsSections, key = { it.first }) { (title, links) ->
                    Column {
                        SectionLabel(text = stringResource(title))
                        AppearanceCard {
                            links.forEachIndexed { index, link ->
                                if (index > 0) CardDivider()
                                NavigationSettingRow(
                                    icon = link.icon(),
                                    title = stringResource(link.entry.titleRes),
                                    summary = link.entry.summaryRes?.let { stringResource(it) },
                                    onClick = { link.entry.destination.navigate(navigator, link.entry.anchor) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
