package com.huanchengfly.tieba.post.ui.page.settings.sync

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun WebDavSettingsBackupSection(
    uid: String,
    formProfile: () -> WebDavProfile?,
    externalBusy: Boolean,
    legacyAccountBackup: Boolean = false,
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val latestFormProfile by rememberUpdatedState(formProfile)
    val actionStates by WebDavSyncCoordinator.actions.collectAsStateWithLifecycle()
    var isFetchingRestore by remember { mutableStateOf(false) }
    var fetchFailure by remember { mutableStateOf<WebDavError?>(null) }
    var pendingRestore by remember { mutableStateOf<Pair<WebDavProfile, WebDavSettingsSnapshot>?>(null) }
    var showDetails by rememberSaveable { mutableStateOf(false) }
    var lastActionWasRestore by rememberSaveable { mutableStateOf(legacyAccountBackup) }

    val backupAction = actionStates["$uid/settings-backup"]
    val restoreAction = actionStates["$uid/settings-restore"]
    val isBusy = externalBusy || isFetchingRestore || backupAction?.running == true || restoreAction?.running == true

    Column {
        SectionLabel(stringResource(if (legacyAccountBackup) R.string.webdav_legacy_section else R.string.webdav_settings_section))
        AppearanceCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(if (legacyAccountBackup) R.string.webdav_legacy_summary else R.string.webdav_settings_card_summary), style = MaterialTheme.typography.body2)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!legacyAccountBackup) OutlinedButton(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        enabled = !isBusy,
                        onClick = {
                            lastActionWasRestore = false
                            val candidate = latestFormProfile()
                            if (candidate == null) {
                                fetchFailure = WebDavError.INVALID_CONFIGURATION
                            } else {
                                fetchFailure = null
                                scope.launch { WebDavSyncCoordinator.backupSettings(context, uid, candidate) }
                            }
                        },
                    ) { Text(stringResource(R.string.webdav_backup_short)) }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        enabled = !isBusy,
                        onClick = {
                            lastActionWasRestore = true
                            val candidate = latestFormProfile()
                            if (candidate == null) {
                                fetchFailure = WebDavError.INVALID_CONFIGURATION
                            } else {
                                isFetchingRestore = true
                                fetchFailure = null
                                scope.launch {
                                    try {
                                        val snapshot = WebDavSyncCoordinator.loadSettingsForRestore(context, uid, candidate)
                                        if (candidate.sameConfigurationAs(latestFormProfile())) {
                                            pendingRestore = candidate to snapshot
                                        } else {
                                            fetchFailure = WebDavError.ACCOUNT_CHANGED
                                        }
                                    } catch (error: CancellationException) {
                                        throw error
                                    } catch (error: WebDavException) {
                                        fetchFailure = error.failure
                                    } catch (_: Exception) {
                                        fetchFailure = WebDavError.LOCAL_STORAGE
                                    } finally {
                                        isFetchingRestore = false
                                    }
                                }
                            }
                        },
                    ) { Text(stringResource(R.string.webdav_restore_short)) }
                }
                val resultText = when {
                    isFetchingRestore -> stringResource(R.string.webdav_settings_loading)
                    backupAction?.running == true -> stringResource(R.string.webdav_settings_backing_up)
                    restoreAction?.running == true -> stringResource(R.string.webdav_settings_restoring)
                    fetchFailure != null -> stringResource(checkNotNull(fetchFailure).messageRes())
                    else -> when (val result = if (lastActionWasRestore) restoreAction?.result else backupAction?.result) {
                        is WebDavStatus.SettingsBackedUp -> stringResource(
                            R.string.webdav_settings_backup_done,
                            result.summary.settings,
                            result.summary.rules,
                            result.summary.pinnedForums,
                        )
                        is WebDavStatus.SettingsRestored -> stringResource(
                            R.string.webdav_settings_restore_done,
                            result.summary.settings,
                            result.summary.rules,
                            result.summary.pinnedForums,
                        )
                        is WebDavStatus.Failed -> stringResource(result.failure.messageRes())
                        else -> null
                    }
                }
                resultText?.let { Text(it, style = MaterialTheme.typography.body2, color = ExtendedTheme.colors.textSecondary) }
                TextButton(onClick = { showDetails = !showDetails }, modifier = Modifier.align(Alignment.Start)) {
                    Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text(stringResource(if (showDetails) R.string.webdav_hide_details else R.string.webdav_show_details))
                }
                if (showDetails) {
                    Text(stringResource(R.string.webdav_settings_source_hint), style = MaterialTheme.typography.body2, color = ExtendedTheme.colors.textSecondary)
                    Text(stringResource(R.string.webdav_settings_privacy), style = MaterialTheme.typography.body2, color = ExtendedTheme.colors.textSecondary)
                }
            }
        }
    }

    pendingRestore?.let { (candidate, snapshot) ->
        AlertDialog(
            onDismissRequest = { if (!externalBusy) pendingRestore = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text(stringResource(R.string.webdav_settings_restore_confirm_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.webdav_settings_restore_confirm,
                        snapshot.summary.settings,
                        snapshot.summary.rules,
                        snapshot.summary.pinnedForums,
                    )
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !externalBusy,
                    onClick = {
                        pendingRestore = null
                        if (!candidate.sameConfigurationAs(latestFormProfile())) {
                            fetchFailure = WebDavError.ACCOUNT_CHANGED
                        } else {
                            fetchFailure = null
                            scope.launch {
                                try {
                                    WebDavSyncCoordinator.restoreSettings(context, uid, candidate, snapshot)
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (_: Exception) {
                                    fetchFailure = WebDavError.LOCAL_STORAGE
                                }
                            }
                        }
                    },
                ) { Text(stringResource(R.string.webdav_restore_short)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text(stringResource(R.string.button_cancel)) }
            },
        )
    }
}
