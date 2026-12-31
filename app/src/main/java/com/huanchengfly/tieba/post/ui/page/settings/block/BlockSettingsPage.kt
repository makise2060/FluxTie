package com.huanchengfly.tieba.post.ui.page.settings.block

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.HideSource
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.REPLY_LEVEL_KEY
import com.huanchengfly.tieba.post.ui.common.replyLevelChoices
import com.huanchengfly.tieba.post.ui.page.destinations.BlockListPageDestination
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalInSplitDetailPane
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.ListSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.NavigationSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.SwitchSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.scrollToAnchor
import com.huanchengfly.tieba.post.ui.page.settings.components.settingsListContentPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.utils.KEY_HIDE_BLOCKED_CONTENT
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

internal val blockSettingsItemKeys = listOf("feed", "replies", "rules", "transfer")

@Destination
@Composable
fun BlockSettingsPage(
    navigator: DestinationsNavigator,
    anchor: String = "",
) {
    val inSplitDetail = LocalInSplitDetailPane.current
    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            if (!inSplitDetail) {
                TitleCentredToolbar(
                    title = {
                        Text(
                            text = stringResource(R.string.settings_group_block),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.h6,
                        )
                    },
                    navigationIcon = { BackNavigationIcon(onBackPressed = { navigator.navigateUp() }) },
                )
            }
        },
    ) { paddingValues ->
        val listState = rememberLazyListState()
        LaunchedEffect(anchor) {
            listState.scrollToAnchor(anchor, blockSettingsItemKeys)
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .then(if (inSplitDetail) Modifier.statusBarsPadding() else Modifier),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                contentPadding = settingsListContentPadding(),
            ) {
                item(key = "feed") {
                    Column {
                        SectionLabel(text = stringResource(R.string.filter_feed_section))
                        AppearanceCard {
                            ThreadTypeFilterSetting()
                            CardDivider()
                            SwitchSettingRow(
                                icon = Icons.Rounded.VideocamOff,
                                title = stringResource(R.string.settings_block_video),
                                summary = stringResource(R.string.settings_block_video_summary),
                                key = "blockVideo",
                                defaultValue = false,
                            )
                            CardDivider()
                            SwitchSettingRow(
                                icon = Icons.Rounded.Group,
                                title = stringResource(R.string.settings_show_followed_only),
                                summary = stringResource(R.string.settings_show_followed_only_summary),
                                key = "showFollowedOnly",
                                defaultValue = false,
                            )
                        }
                    }
                }
                item(key = "replies") {
                    Column {
                        SectionLabel(text = stringResource(R.string.filter_replies_section))
                        AppearanceCard {
                            ListSettingRow(
                                icon = Icons.Rounded.FilterList,
                                title = stringResource(R.string.filter_reply_level),
                                entries = replyLevelChoices.associate { level ->
                                    level.toString() to if (level == 0) stringResource(R.string.filter_reply_level_off)
                                    else stringResource(R.string.filter_reply_level_choice, level)
                                },
                                defaultValue = "0",
                                key = REPLY_LEVEL_KEY,
                            )
                        }
                    }
                }
                item(key = "rules") {
                    Column {
                        SectionLabel(text = stringResource(R.string.filter_rules_section))
                        AppearanceCard {
                            NavigationSettingRow(
                                icon = Icons.Rounded.Block,
                                title = stringResource(R.string.title_block_list),
                                summary = stringResource(R.string.block_rule_management_summary),
                                onClick = { navigator.navigate(BlockListPageDestination) },
                            )
                            CardDivider()
                            SwitchSettingRow(
                                icon = Icons.Rounded.HideSource,
                                title = stringResource(R.string.block_enhanced_title),
                                summary = stringResource(R.string.block_enhanced_summary),
                                key = KEY_HIDE_BLOCKED_CONTENT,
                                defaultValue = false,
                            )
                        }
                    }
                }
                item(key = "transfer") {
                    Column {
                        SectionLabel(text = stringResource(R.string.filter_rules_transfer_section))
                        AppearanceCard { BlockBackupRows() }
                    }
                }
            }
        }
    }
}
