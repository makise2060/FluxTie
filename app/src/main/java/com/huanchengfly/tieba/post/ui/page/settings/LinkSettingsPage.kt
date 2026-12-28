package com.huanchengfly.tieba.post.ui.page.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.page.settings.components.AppLinksSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.ChoiceSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingsDetailPage
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.IOException

internal val linkSettingsItemKeys = listOf("browser", "app_links")
private val webViewKey = booleanPreferencesKey("use_webview")
private val customTabsKey = booleanPreferencesKey("use_custom_tabs")

private enum class BrowserMode(val title: Int) {
    BuiltIn(R.string.link_mode_built_in),
    CustomTabs(R.string.link_mode_custom_tabs),
    External(R.string.link_mode_external),
}

@Destination
@Composable
fun LinkSettingsPage(navigator: DestinationsNavigator, anchor: String = "") {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mode by remember(context) {
        context.dataStore.data.map { preferences ->
            when {
                preferences[webViewKey] != false -> BrowserMode.BuiltIn
                preferences[customTabsKey] != false -> BrowserMode.CustomTabs
                else -> BrowserMode.External
            }
        }.distinctUntilChanged()
    }.collectAsState(initial = null)
    SettingsDetailPage(R.string.settings_group_links, navigator, anchor, linkSettingsItemKeys) {
        item(key = "browser") {
            Column {
                SectionLabel(stringResource(R.string.link_browser_section_title))
                AppearanceCard {
                    ChoiceSettingRow(
                        icon = Icons.Rounded.Public,
                        title = stringResource(R.string.link_browser_mode),
                        entries = BrowserMode.entries.associate { it.name to stringResource(it.title) },
                        selected = mode?.name,
                        enabled = mode != null,
                        onSelect = { name ->
                            val selected = BrowserMode.valueOf(name)
                            if (selected != mode) {
                                scope.launch {
                                    try {
                                        context.dataStore.edit { preferences ->
                                            preferences[webViewKey] = selected == BrowserMode.BuiltIn
                                            if (selected != BrowserMode.BuiltIn) {
                                                preferences[customTabsKey] = selected == BrowserMode.CustomTabs
                                            }
                                        }
                                    } catch (_: IOException) {
                                        context.toastShort(R.string.settings_save_error)
                                    }
                                }
                            }
                        },
                    )
                }
            }
        }
        item(key = "app_links") {
            Column {
                SectionLabel(stringResource(R.string.link_system_section))
                AppearanceCard { AppLinksSettingRow() }
            }
        }
    }
}
