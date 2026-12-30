package com.huanchengfly.tieba.post.ui.page.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import com.huanchengfly.tieba.post.LocalDestination
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.SettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SettingsSearchPageDestination
import com.huanchengfly.tieba.post.ui.page.main.adaptive.AdaptiveSplitHost
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.page.settings.about.UpdateSettingsPage
import com.huanchengfly.tieba.post.ui.page.settings.block.BlockSettingsPage
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.NavigationSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.settingsListContentPadding
import com.huanchengfly.tieba.post.ui.page.settings.custom.CustomSettingsPage
import com.huanchengfly.tieba.post.ui.page.settings.habit.HabitSettingsPage
import com.huanchengfly.tieba.post.ui.page.settings.meme.MemeEmoticonPage
import com.huanchengfly.tieba.post.ui.page.settings.oksign.OKSignSettingsPage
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
fun SettingsPage(
    navigator: DestinationsNavigator,
    initialDest: String? = null,
    initialAnchor: String = "",
) {
    val currentDestination = LocalDestination.current
    val isActive = currentDestination?.baseRoute == SettingsPageDestination.baseRoute
    // 大屏双栏下优先选中外部指定子页，否则默认选中「外观」，避免右侧留大片空白
    var selectedDestName by rememberSaveable(initialDest) {
        mutableStateOf<String?>(initialDest ?: SettingsDestination.CUSTOM.name)
    }
    var selectedAnchor by rememberSaveable(initialDest, initialAnchor) {
        mutableStateOf(initialAnchor)
    }
    val selectedDest = remember(selectedDestName) {
        selectedDestName?.let { name -> SettingsDestination.entries.firstOrNull { it.name == name } }
    }

    AdaptiveSplitHost(
        hasDetail = selectedDest != null,
        isActiveRoute = isActive,
        currentRoute = SettingsPageDestination,
        onCloseDetail = { navigator.navigateUp() },
        onCollapseToSinglePane = {
            // 旋转缩窄回单栏时保留在设置目录，不强制跳转
        },
        emptyPromptRes = R.string.adaptive_settings_prompt,
        detailKey = selectedDest?.name ?: "none",
        listContent = { isSplit ->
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
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .widthIn(max = ContentWidth.Form)
                            .fillMaxWidth(),
                        contentPadding = settingsListContentPadding(),
                    ) {
                        items(settingsSections, key = { it.first }) { (title, links) ->
                            Column {
                                SectionLabel(text = stringResource(title))
                                AppearanceCard {
                                    links.forEachIndexed { index, link ->
                                        if (index > 0) CardDivider()
                                        val isSelectedInSplit = isSplit && selectedDest == link.entry.destination
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(
                                                    if (isSelectedInSplit) {
                                                        Modifier
                                                            .padding(horizontal = 4.dp, vertical = 2.dp)
                                                            .clip(RoundedCornerShape(16.dp))
                                                            .background(
                                                                ExtendedTheme.colors.primary.copy(
                                                                    alpha = if (ExtendedTheme.colors.isNightMode) 0.16f else 0.10f
                                                                )
                                                            )
                                                    } else Modifier
                                                )
                                        ) {
                                            NavigationSettingRow(
                                                icon = link.icon(),
                                                title = stringResource(link.entry.titleRes),
                                                summary = link.entry.summaryRes?.let { stringResource(it) },
                                                onClick = {
                                                    if (isSplit) {
                                                        selectedDestName = link.entry.destination.name
                                                        selectedAnchor = link.entry.anchor
                                                    } else {
                                                        link.entry.destination.navigate(navigator, link.entry.anchor)
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        detailContent = {
            selectedDest?.let { dest ->
                key(dest.name) {
                    SettingsSplitDetailPane(
                        dest = dest,
                        anchor = selectedAnchor,
                        outerNavigator = navigator,
                    )
                }
            }
        },
    )
}

@Composable
private fun SettingsSplitDetailPane(
    dest: SettingsDestination,
    anchor: String = "",
    outerNavigator: DestinationsNavigator,
) {
    val storeOwner = remember(dest.name) {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    DisposableEffect(storeOwner) { onDispose { storeOwner.viewModelStore.clear() } }
    val detailNavigator = remember(outerNavigator) {
        object : DestinationsNavigator by outerNavigator {
            override fun navigateUp(): Boolean = outerNavigator.navigateUp()
        }
    }
    CompositionLocalProvider(LocalViewModelStoreOwner provides storeOwner) {
        val navController = rememberNavController()
        NavHost(
            navController = navController,
            startDestination = "settings_detail_${dest.name}",
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
        ) {
            composable("settings_detail_${dest.name}") {
                when (dest) {
                    SettingsDestination.CUSTOM -> CustomSettingsPage(navigator = detailNavigator, anchor = anchor)
                    SettingsDestination.HABIT -> HabitSettingsPage(navigator = detailNavigator, anchor = anchor)
                    SettingsDestination.BLOCK -> BlockSettingsPage(navigator = detailNavigator)
                    SettingsDestination.OKSIGN -> OKSignSettingsPage(navigator = detailNavigator)
                    SettingsDestination.MEME -> MemeEmoticonPage(navigator = detailNavigator)
                    SettingsDestination.LINKS -> LinkSettingsPage(navigator = detailNavigator)
                    SettingsDestination.DATA -> DataSettingsPage(navigator = detailNavigator)
                    SettingsDestination.UPDATE -> UpdateSettingsPage(navigator = detailNavigator, anchor = anchor)
                    SettingsDestination.PRIVACY_GUIDE -> PrivacyGuidePage(navigator = detailNavigator)
                    else -> CustomSettingsPage(navigator = detailNavigator, anchor = anchor)
                }
            }
        }
    }
}
