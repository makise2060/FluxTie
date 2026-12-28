package com.huanchengfly.tieba.post.ui.page.settings.oksign

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.BrowseGallery
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.OfflinePin
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.WatchLater
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.huanchengfly.tieba.post.ui.page.settings.components.settingsListContentPadding
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.SwitchSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.TimePickerSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.TipCard
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.LocalSnackbarHostState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.utils.AutoSignScheduler
import com.huanchengfly.tieba.post.utils.SignForumFilter
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.isIgnoringBatteryOptimizations
import com.huanchengfly.tieba.post.utils.powerManager
import com.huanchengfly.tieba.post.utils.requestIgnoreBatteryOptimizations
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 一键签到设置：卡片式分组（签到行为 / 后台运行） */
@Destination
@Composable
fun OKSignSettingsPage(
    navigator: DestinationsNavigator,
) {
    val coroutineScope = rememberCoroutineScope()
    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            TitleCentredToolbar(
                title = stringResource(id = R.string.settings_sign_entry_title),
                navigationIcon = {
                    BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                }
            )
        },
    ) { paddingValues ->
        val context = LocalContext.current
        val snackbarHostState = LocalSnackbarHostState.current
        var editingBlacklist by rememberSaveable { mutableStateOf(false) }
        var blacklistText by remember {
            mutableStateOf(context.appPreferences.oksignForumBlacklist.orEmpty())
        }
        val blacklistCount = remember(blacklistText) { SignForumFilter.parse(blacklistText).size }
        // 自动签到开启后时间选择行才可用（替代旧 PrefsScreen 的 depend）
        val autoSignEnabled by context.dataStore.collectPreferenceAsState(
            key = booleanPreferencesKey("auto_sign"),
            defaultValue = false
        )
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = settingsListContentPadding()
        ) {
            // ── 签到行为
            item {
                SectionLabel(
                    text = stringResource(id = R.string.title_oksign_group_sign),
                    icon = Icons.Outlined.OfflinePin
                )
            }
            item {
                AppearanceCard {
                    SwitchSettingRow(
                        icon = Icons.Outlined.BrowseGallery,
                        title = stringResource(id = R.string.title_oksign_slow_mode),
                        summaryOn = stringResource(id = R.string.summary_oksign_slow_mode_on),
                        summaryOff = stringResource(id = R.string.summary_oksign_slow_mode),
                        key = "oksign_slow_mode",
                        defaultValue = true,
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Outlined.Speed,
                        title = stringResource(id = R.string.title_oksign_use_official_oksign),
                        summary = stringResource(id = R.string.summary_oksign_use_official_oksign),
                        key = "oksign_use_official_oksign",
                        defaultValue = true,
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Outlined.Cancel,
                        title = stringResource(id = R.string.title_oksign_fail_auto_stop),
                        summary = stringResource(id = R.string.summary_oksign_fail_auto_stop),
                        key = "oksign_fail_auto_stop",
                        defaultValue = true,
                    )
                    CardDivider()
                    SettingRow(
                        icon = Icons.Outlined.Block,
                        title = stringResource(id = R.string.title_oksign_blacklist),
                        summary = if (blacklistCount == 0) {
                            stringResource(id = R.string.summary_oksign_blacklist_empty)
                        } else {
                            stringResource(id = R.string.summary_oksign_blacklist, blacklistCount)
                        },
                        onClick = { editingBlacklist = true }
                    )
                    CardDivider()
                    SwitchSettingRow(
                        icon = Icons.Outlined.OfflinePin,
                        title = stringResource(id = R.string.title_auto_sign),
                        summaryOn = stringResource(id = R.string.summary_auto_sign_on),
                        summaryOff = stringResource(id = R.string.summary_auto_sign),
                        key = "auto_sign",
                        defaultValue = false,
                        onCheckedChange = { enabled ->
                            coroutineScope.launch {
                                val timeStr = withContext(Dispatchers.IO) {
                                    val t = context.appPreferences.autoSignTime ?: "09:00"
                                    TiebaUtil.initAutoSign(
                                        context = context,
                                        autoSignOverride = enabled,
                                        autoSignTimeOverride = t,
                                    )
                                    t
                                }
                                val (h, m) = AutoSignScheduler.parseHourMinute(timeStr)
                                val msg = if (enabled) {
                                    context.getString(
                                        R.string.toast_auto_sign_scheduled,
                                        AutoSignScheduler.formatHourMinute(h, m)
                                    )
                                } else {
                                    context.getString(R.string.toast_auto_sign_disabled)
                                }
                                snackbarHostState.showSnackbar(msg)
                            }
                        }
                    )
                    CardDivider()
                    TimePickerSettingRow(
                        icon = Icons.Outlined.WatchLater,
                        title = stringResource(id = R.string.title_auto_sign_time),
                        key = "auto_sign_time",
                        defaultValue = "09:00",
                        summary = { context.getString(R.string.summary_auto_sign_time, it) },
                        dialogTitle = stringResource(id = R.string.title_auto_sign_time),
                        enabled = autoSignEnabled,
                        onValueChange = { newTime ->
                            coroutineScope.launch {
                                withContext(Dispatchers.IO) {
                                    TiebaUtil.initAutoSign(
                                        context = context,
                                        autoSignOverride = true,
                                        autoSignTimeOverride = newTime,
                                    )
                                }
                                val (h, m) = AutoSignScheduler.parseHourMinute(newTime)
                                snackbarHostState.showSnackbar(
                                    context.getString(
                                        R.string.toast_auto_sign_scheduled,
                                        AutoSignScheduler.formatHourMinute(h, m)
                                    )
                                )
                            }
                        }
                    )
                }
            }

            // ── 后台运行
            item {
                SectionLabel(
                    text = stringResource(id = R.string.title_oksign_group_background),
                    icon = Icons.Outlined.BatteryAlert
                )
            }
            item {
                AppearanceCard {
                    SettingRow(
                        icon = Icons.Outlined.BatteryAlert,
                        title = stringResource(id = R.string.title_ignore_battery_optimization),
                        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !context.isIgnoringBatteryOptimizations(),
                        summary =
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) stringResource(id = R.string.summary_battery_optimization_old_android_version)
                        else if (context.isIgnoringBatteryOptimizations()) stringResource(id = R.string.summary_battery_optimization_ignored)
                        else stringResource(id = R.string.summary_ignore_battery_optimization),
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                if (!context.powerManager.isIgnoringBatteryOptimizations(context.packageName)) {
                                    context.requestIgnoreBatteryOptimizations()
                                } else {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(context.getString(R.string.toast_ignore_battery_optimization_already))
                                    }
                                }
                            }
                        }
                    )
                }
            }

            item {
                TipCard(
                    text = buildAnnotatedString {
                        withStyle(style = SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(stringResource(id = R.string.tip_start))
                        }
                        append(stringResource(id = R.string.tip_auto_sign))
                    }
                )
            }
        }
        if (editingBlacklist) {
            SignBlacklistEditor(blacklistText, onDismiss = { editingBlacklist = false }) { forums ->
                val normalized = SignForumFilter.encode(forums)
                blacklistText = normalized
                context.appPreferences.oksignForumBlacklist = normalized
                editingBlacklist = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar(
                        context.getString(
                            R.string.toast_oksign_blacklist_saved,
                            forums.size
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SignBlacklistEditor(initialText: String, onDismiss: () -> Unit, onSave: (Set<String>) -> Unit) {
    var draft by rememberSaveable(initialText) { mutableStateOf(SignForumFilter.parse(initialText).joinToString("\n")) }
    val forums = remember(draft) { SignForumFilter.parse(draft) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text(stringResource(R.string.title_oksign_blacklist)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.oksign_blacklist_scope), style = MaterialTheme.typography.body2)
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    label = { Text(stringResource(R.string.oksign_blacklist_names)) },
                    placeholder = { Text(stringResource(R.string.summary_oksign_blacklist_input)) },
                    minLines = 3,
                    maxLines = 5,
                )
                Text(
                    if (forums.isEmpty()) stringResource(R.string.summary_oksign_blacklist_empty)
                    else stringResource(R.string.summary_oksign_blacklist, forums.size),
                    style = MaterialTheme.typography.caption,
                    color = ExtendedTheme.colors.textSecondary,
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(forums) }) { Text(stringResource(R.string.oksign_blacklist_save)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.button_cancel)) } },
    )
}
