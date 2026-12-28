package com.huanchengfly.tieba.post.ui.page.settings.about

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Update
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.BuildConfig
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.hiltViewModel
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.ListSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingsDetailPage
import com.huanchengfly.tieba.post.ui.page.settings.components.SwitchSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.settingsAnchor
import com.huanchengfly.tieba.post.update.UpdateChannel
import com.huanchengfly.tieba.post.update.UpdateUiState
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

internal val updateSettingsItemKeys = listOf("status", "channel", "automatic", "interval", "background_download")
private val updateSettingsGroups = listOf("status", "channel", "automatic")

@Destination
@Composable
fun UpdateSettingsPage(navigator: DestinationsNavigator, anchor: String = "") {
    val context = LocalContext.current
    val updateViewModel = hiltViewModel<UpdateViewModel>()
    val channel by updateViewModel.channel.collectAsState()
    val updateState by updateViewModel.state.collectAsState()
    val autoCheckEnabled by context.dataStore.collectPreferenceAsState(booleanPreferencesKey("auto_check_update"), true)
    val group = if (anchor == "interval" || anchor == "background_download") "automatic" else anchor

    SettingsDetailPage(R.string.title_software_update, navigator, group, updateSettingsGroups) {
        item(key = "status") {
            Column {
                SectionLabel(text = stringResource(R.string.title_update_status))
                UpdateStatusCard(updateState, updateViewModel::check)
            }
        }
        item(key = "channel") {
            Column {
                SectionLabel(text = stringResource(R.string.title_update_channel))
                UpdateChannelCard(channel, updateState, updateViewModel::selectChannel)
            }
        }
        item(key = "automatic") {
            Column {
                SectionLabel(text = stringResource(R.string.title_auto_update))
                UpdateAutomaticCard(autoCheckEnabled, anchor)
            }
        }
    }
}

@Composable
private fun UpdateChannelCard(
    channel: UpdateChannel?,
    updateState: UpdateUiState,
    onSelectChannel: (UpdateChannel) -> Unit,
) {
    val colors = ExtendedTheme.colors
    val haptic = LocalHapticFeedback.current
    val channelLocked = updateState is UpdateUiState.Downloading

    AppearanceCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp)
                .selectableGroup()
                .clip(RoundedCornerShape(11.dp))
                .background(lerp(colors.card, colors.text, if (colors.isNightMode) 0.10f else 0.06f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            UpdateChannel.entries.forEach { option ->
                val selected = option == channel
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (selected) {
                                if (colors.isNightMode) colors.primary.copy(alpha = 0.24f) else colors.card
                            } else {
                                Color.Transparent
                            }
                        )
                        .selectable(
                            selected = selected,
                            enabled = channel != null && !channelLocked,
                            role = Role.RadioButton,
                            onClick = {
                                if (!selected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectChannel(option)
                                }
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = when (option) {
                            UpdateChannel.STABLE -> stringResource(R.string.title_update_channel_stable)
                            UpdateChannel.BETA -> stringResource(R.string.title_about_channel_beta_short)
                        },
                        color = if (selected) colors.primary else colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
        Text(
            text = when {
                channelLocked -> stringResource(R.string.tip_update_channel_locked)
                channel == UpdateChannel.BETA -> stringResource(R.string.tip_about_channel_beta_short)
                else -> stringResource(R.string.tip_about_channel_stable_short)
            },
            color = colors.textSecondary,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
        )
    }
}

@Composable
private fun UpdateAutomaticCard(enabled: Boolean, anchor: String) {
    AppearanceCard {
        SwitchSettingRow(
            icon = Icons.Rounded.Update,
            title = stringResource(R.string.title_auto_check_update),
            summaryOn = stringResource(R.string.tip_auto_check_update_on),
            summaryOff = stringResource(R.string.tip_auto_check_update_off),
            key = "auto_check_update",
            defaultValue = true,
        )
        CardDivider()
        Box(Modifier.settingsAnchor("interval", anchor)) {
            ListSettingRow(
                icon = Icons.Rounded.Schedule,
                title = stringResource(R.string.title_auto_check_interval),
                entries = mapOf(
                    "0" to stringResource(R.string.interval_every_launch),
                    "1" to stringResource(R.string.interval_daily),
                    "3" to stringResource(R.string.interval_3_days),
                    "7" to stringResource(R.string.interval_weekly),
                    "14" to stringResource(R.string.interval_biweekly),
                    "30" to stringResource(R.string.interval_monthly),
                ),
                defaultValue = "0",
                key = "auto_check_interval_days",
                enabled = enabled,
            )
        }
        CardDivider()
        Box(Modifier.settingsAnchor("background_download", anchor)) {
            SwitchSettingRow(
                icon = Icons.Rounded.CloudDownload,
                title = stringResource(R.string.title_auto_download_update),
                summary = stringResource(R.string.tip_auto_download_update),
                key = "auto_download_update",
                defaultValue = false,
                enabled = enabled,
            )
        }
    }
}

@Composable
private fun UpdateStatusCard(
    updateState: UpdateUiState,
    onCheckUpdate: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    val isBusy = updateState is UpdateUiState.Checking || updateState is UpdateUiState.Downloading
    val buttonLabel = when (updateState) {
        is UpdateUiState.Checking -> stringResource(R.string.title_about_checking_update)
        is UpdateUiState.Downloading -> if (updateState.indeterminate) {
            stringResource(R.string.title_about_downloading_indeterminate)
        } else {
            stringResource(R.string.title_about_downloading_update, updateState.percent)
        }
        is UpdateUiState.Downloaded -> stringResource(R.string.title_about_install_update)
        else -> stringResource(R.string.title_check_update)
    }

    AppearanceCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Update,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(24.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.tip_about, "v${BuildConfig.VERSION_NAME}"),
                    style = MaterialTheme.typography.subtitle1,
                )
                Text(
                    text = stringResource(R.string.summary_software_update),
                    style = MaterialTheme.typography.body2,
                    color = colors.textSecondary,
                )
            }
        }
        CardDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(colors.primary)
                    .clickable(role = Role.Button, onClick = onCheckUpdate)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = colors.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp),
                    )
                } else {
                    Icon(
                        imageVector = if (updateState is UpdateUiState.Downloaded) {
                            Icons.Outlined.SystemUpdateAlt
                        } else {
                            Icons.Rounded.Update
                        },
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = buttonLabel,
                    color = colors.onPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
