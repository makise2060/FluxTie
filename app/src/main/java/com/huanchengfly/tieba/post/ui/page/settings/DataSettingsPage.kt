package com.huanchengfly.tieba.post.ui.page.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.page.destinations.WebDavSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.ClientBackupRows
import com.huanchengfly.tieba.post.ui.page.settings.components.NavigationSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingsDetailPage
import com.huanchengfly.tieba.post.ui.page.settings.components.SwitchSettingRow
import com.huanchengfly.tieba.post.utils.ImageCacheUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal val dataSettingsItemKeys = listOf("webdav", "backup", "cache")

@Destination
@Composable
fun DataSettingsPage(navigator: DestinationsNavigator, anchor: String = "") {
    SettingsDetailPage(R.string.settings_group_data, navigator, anchor, dataSettingsItemKeys) {
        item(key = "webdav") {
            Column {
                SectionLabel(stringResource(R.string.data_cloud_section_title))
                AppearanceCard {
                    NavigationSettingRow(
                        icon = Icons.Rounded.CloudSync,
                        title = stringResource(R.string.webdav_title),
                        summary = stringResource(R.string.data_webdav_summary),
                        onClick = { navigator.navigate(WebDavSettingsPageDestination) },
                    )
                }
            }
        }
        item(key = "backup") {
            Column {
                SectionLabel(stringResource(R.string.data_backup_section_title))
                AppearanceCard { ClientBackupRows() }
            }
        }
        item(key = "cache") {
            Column {
                SectionLabel(stringResource(R.string.data_storage_section_title))
                AppearanceCard { CacheSettings() }
            }
        }
    }
}

@Composable
private fun CacheSettings() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var size by remember { mutableStateOf<String?>(null) }
    var clearing by remember { mutableStateOf(false) }
    LaunchedEffect(context) {
        size = withContext(Dispatchers.IO) { runCatching { ImageCacheUtil.getCacheSize(context) }.getOrDefault("") }
    }
    SettingRow(
        icon = Icons.Rounded.CleaningServices,
        title = stringResource(R.string.title_clear_picture_cache),
        summary = if (clearing) stringResource(R.string.image_cache_clearing)
            else size?.takeIf(String::isNotBlank)?.let { stringResource(R.string.image_cache_summary, it) },
        enabled = size != null && !clearing,
        onClick = {
            clearing = true
            scope.launch {
                try {
                    size = ImageCacheUtil.getFormatSize(ImageCacheUtil.clearImageAllCache(context).toDouble())
                    context.toastShort(R.string.toast_clear_picture_cache_success)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    size = withContext(Dispatchers.IO) { runCatching { ImageCacheUtil.getCacheSize(context) }.getOrDefault("") }
                    context.toastShort(R.string.image_cache_clear_failed)
                } finally {
                    clearing = false
                }
            }
        },
    )
    CardDivider()
    SwitchSettingRow(
        icon = Icons.Rounded.DeleteSweep,
        title = stringResource(R.string.title_clear_cache_on_exit),
        summary = stringResource(R.string.tip_clear_cache_on_exit_summary),
        key = "clear_cache_on_exit",
        defaultValue = false,
    )
}
