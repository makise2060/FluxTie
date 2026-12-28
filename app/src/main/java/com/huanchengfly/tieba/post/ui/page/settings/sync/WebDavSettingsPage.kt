package com.huanchengfly.tieba.post.ui.page.settings.sync

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.settingsListContentPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Destination
@Composable
fun WebDavSettingsPage(navigator: DestinationsNavigator) {
    val uid = LocalAccount.current?.uid
    val accountsLoaded by AccountUtil.accountsLoaded.collectAsState()
    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            TitleCentredToolbar(
                title = { Text(stringResource(R.string.webdav_title)) },
                navigationIcon = { BackNavigationIcon(onBackPressed = { navigator.navigateUp() }) },
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentPadding = settingsListContentPadding(),
        ) {
            item {
                when {
                    !accountsLoaded -> Text(stringResource(R.string.text_loading))
                    uid == null -> Text(stringResource(R.string.webdav_sign_in))
                    else -> key(uid) { WebDavSettingsForm(uid) }
                }
            }
        }
    }
}

@Composable
private fun WebDavSettingsForm(uid: String) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val statuses by WebDavSyncCoordinator.statuses.collectAsState()
    val actionStates by WebDavSyncCoordinator.actions.collectAsState()
    val lastSyncTimes by WebDavSyncCoordinator.lastSyncTimes.collectAsState()
    LaunchedEffect("last-sync-$uid") {
        WebDavSyncCoordinator.readLastSync(context, uid)?.let { timestamp ->
            WebDavSyncCoordinator.seedLastSync(uid, timestamp)
        }
    }
    val status = statuses[uid]
    val connectionAction = actionStates["$uid/connection"]
    var profile by remember { mutableStateOf<WebDavProfile?>(null) }
    var address by remember { mutableStateOf("") }
    var userName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var wifiOnly by remember { mutableStateOf(true) }
    var automatic by remember { mutableStateOf(false) }
    var syncStickers by remember { mutableStateOf(false) }
    var isEditing by remember { mutableStateOf(true) }
    var showRemove by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<Int?>(null) }
    var connectionFailure by remember { mutableStateOf<WebDavError?>(null) }

    LaunchedEffect("load-$uid") {
        try {
            WebDavProfiles.read(context, uid)?.let { saved ->
                address = saved.address
                userName = saved.userName
                wifiOnly = saved.wifiOnly
                automatic = saved.automatic
                syncStickers = saved.syncStickers
                profile = saved
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            feedback = R.string.webdav_local_storage_error
        } finally {
            isEditing = false
        }
    }

    val isBusy = isEditing || status == WebDavStatus.Syncing || connectionAction?.running == true
    val saved = profile
    val sameEndpoint = saved != null && saved.address == address.trim() && saved.userName == userName.trim()
    val isSaved = saved != null && sameEndpoint && saved.wifiOnly == wifiOnly && saved.automatic == automatic &&
        saved.syncStickers == syncStickers && password.isEmpty()

    fun formProfile(): WebDavProfile? {
        val secret = password.ifEmpty { if (sameEndpoint) saved?.password.orEmpty() else "" }
        return WebDavProfile(address.trim(), userName.trim(), secret, wifiOnly, automatic, syncStickers = syncStickers)
            .takeIf { it.endpoint() != null }
    }

    Column {
        AppearanceCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.webdav_summary), style = MaterialTheme.typography.body2)
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it.take(2048) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.webdav_address)) },
                    placeholder = { Text(stringResource(R.string.webdav_address_example)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    singleLine = true,
                    enabled = !isBusy,
                )
                OutlinedTextField(
                    value = userName,
                    onValueChange = { userName = it.take(256) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.webdav_user_name)) },
                    singleLine = true,
                    enabled = !isBusy,
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.take(1024) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.webdav_password)) },
                    placeholder = { if (sameEndpoint) Text(stringResource(R.string.webdav_password_saved)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    enabled = !isBusy,
                )
                WebDavToggle(R.string.webdav_wifi_only, wifiOnly, !isBusy) { wifiOnly = it }
                WebDavToggle(R.string.webdav_sync_stickers, syncStickers, !isBusy) { syncStickers = it }
                WebDavToggle(R.string.webdav_automatic, automatic, !isBusy) { automatic = it }
                Text(stringResource(R.string.webdav_merge_hint), style = MaterialTheme.typography.caption)
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isBusy && !isSaved,
                    onClick = {
                        val updated = formProfile()
                        if (updated == null) {
                            feedback = R.string.webdav_invalid_configuration
                        } else {
                            isEditing = true
                            scope.launch {
                                try {
                                    WebDavProfiles.write(context, uid, updated)
                                    WebDavSyncCoordinator.forgetStatus(uid)
                                    profile = updated
                                    password = ""
                                    feedback = R.string.webdav_saved
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (_: Exception) {
                                    feedback = R.string.webdav_local_storage_error
                                } finally {
                                    isEditing = false
                                }
                            }
                        }
                    },
                ) { Text(stringResource(R.string.webdav_save)) }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isBusy,
                    onClick = {
                        val candidate = formProfile()
                        if (candidate == null) {
                            connectionFailure = WebDavError.INVALID_CONFIGURATION
                        } else {
                            feedback = null
                            connectionFailure = null
                            scope.launch {
                                try {
                                    WebDavSyncCoordinator.testConnection(context, uid, candidate)
                                } catch (error: CancellationException) {
                                    throw error
                                } catch (error: WebDavException) {
                                    connectionFailure = error.failure
                                } catch (_: Exception) {
                                    connectionFailure = WebDavError.LOCAL_STORAGE
                                }
                            }
                        }
                    },
                ) { Text(stringResource(R.string.webdav_test_connection)) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(
                        enabled = !isBusy && isSaved,
                        onClick = {
                            feedback = null
                            scope.launch { WebDavSyncCoordinator.sync(context, uid) }
                        },
                    ) { Text(stringResource(R.string.webdav_sync_now)) }
                    TextButton(
                        enabled = !isBusy && saved != null,
                        onClick = { showRemove = true },
                    ) { Text(stringResource(R.string.webdav_remove)) }
                }
                feedback?.let { Text(stringResource(it), style = MaterialTheme.typography.body2) }
                val connectionText = when {
                    connectionAction?.running == true -> stringResource(R.string.webdav_testing_connection)
                    connectionFailure != null -> stringResource(checkNotNull(connectionFailure).messageRes())
                    connectionAction?.result is WebDavStatus.Connected -> stringResource(R.string.webdav_connection_ok)
                    connectionAction?.result is WebDavStatus.Failed ->
                        stringResource((connectionAction?.result as WebDavStatus.Failed).failure.messageRes())
                    else -> null
                }
                connectionText?.let { Text(it, style = MaterialTheme.typography.body2) }
                val resultText = when (val current = status) {
                    WebDavStatus.Syncing -> stringResource(R.string.webdav_sync_running)
                    WebDavStatus.Complete -> stringResource(R.string.webdav_sync_complete)
                    is WebDavStatus.Partial ->
                        stringResource(R.string.webdav_sync_partial, stringResource(current.failure.messageRes()))
                    is WebDavStatus.Failed -> stringResource(current.failure.messageRes())
                    else -> null
                }
                resultText?.let { Text(it, style = MaterialTheme.typography.body2) }
                lastSyncTimes[uid]?.let { timestamp ->
                    val formatted = remember(timestamp) {
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(timestamp))
                    }
                    Text(stringResource(R.string.webdav_last_success, formatted), style = MaterialTheme.typography.caption)
                }
            }
        }

        WebDavSettingsBackupSection(
            uid = uid,
            formProfile = { formProfile() },
            externalBusy = isBusy,
        )
    }

    if (showRemove) {
        AlertDialog(
            onDismissRequest = { showRemove = false },
            title = { Text(stringResource(R.string.webdav_remove)) },
            text = { Text(stringResource(R.string.webdav_remove_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    showRemove = false
                    isEditing = true
                    scope.launch {
                        try {
                            WebDavProfiles.clear(context, uid)
                            WebDavSyncCoordinator.forgetStatus(uid)
                            profile = null
                            address = ""
                            userName = ""
                            password = ""
                            wifiOnly = true
                            automatic = false
                            syncStickers = false
                            feedback = R.string.webdav_removed
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            feedback = R.string.webdav_local_storage_error
                        } finally {
                            isEditing = false
                        }
                    }
                }) { Text(stringResource(R.string.webdav_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { showRemove = false }) { Text(stringResource(R.string.btn_close)) }
            },
        )
    }
}

@Composable
private fun WebDavSettingsBackupSection(
    uid: String,
    formProfile: () -> WebDavProfile?,
    externalBusy: Boolean,
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val actionStates by WebDavSyncCoordinator.actions.collectAsState()
    var isFetchingRestore by remember { mutableStateOf(false) }
    var fetchFailure by remember { mutableStateOf<WebDavError?>(null) }
    var pendingRestore by remember { mutableStateOf<Pair<WebDavProfile, WebDavSettingsSnapshot>?>(null) }

    val backupAction = actionStates["$uid/settings-backup"]
    val restoreAction = actionStates["$uid/settings-restore"]
    val isBusy = externalBusy || isFetchingRestore || backupAction?.running == true || restoreAction?.running == true

    Column {
        SectionLabel(stringResource(R.string.webdav_settings_section))
        AppearanceCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.webdav_settings_source_hint), style = MaterialTheme.typography.caption)
                Text(stringResource(R.string.webdav_settings_privacy), style = MaterialTheme.typography.body2)
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isBusy,
                    onClick = {
                        val candidate = formProfile()
                        if (candidate == null) {
                            fetchFailure = WebDavError.INVALID_CONFIGURATION
                        } else {
                            fetchFailure = null
                            scope.launch { WebDavSyncCoordinator.backupSettings(context, uid, candidate) }
                        }
                    },
                ) { Text(stringResource(R.string.webdav_backup_settings)) }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isBusy,
                    onClick = {
                        val candidate = formProfile()
                        if (candidate == null) {
                            fetchFailure = WebDavError.INVALID_CONFIGURATION
                        } else {
                            isFetchingRestore = true
                            fetchFailure = null
                            scope.launch {
                                try {
                                    val snapshot = WebDavSyncCoordinator.loadSettingsForRestore(context, uid, candidate)
                                    if (formProfile() == candidate) {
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
                ) { Text(stringResource(R.string.webdav_restore_settings)) }

                val progressText = when {
                    isFetchingRestore -> stringResource(R.string.webdav_settings_loading)
                    backupAction?.running == true -> stringResource(R.string.webdav_settings_backing_up)
                    restoreAction?.running == true -> stringResource(R.string.webdav_settings_restoring)
                    else -> null
                }
                val resultText = when {
                    progressText != null -> progressText
                    fetchFailure != null -> stringResource(checkNotNull(fetchFailure).messageRes())
                    else -> when (val result = backupAction?.result ?: restoreAction?.result) {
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
                resultText?.let { Text(it, style = MaterialTheme.typography.body2) }
            }
        }
    }

    pendingRestore?.let { (candidate, snapshot) ->
        AlertDialog(
            onDismissRequest = { if (restoreAction?.running != true) pendingRestore = null },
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
                    enabled = restoreAction?.running != true,
                    onClick = {
                        pendingRestore = null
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
                    },
                ) { Text(stringResource(R.string.button_sure_default)) }
            },
            dismissButton = {
                TextButton(
                    enabled = restoreAction?.running != true,
                    onClick = { pendingRestore = null },
                ) { Text(stringResource(R.string.button_cancel)) }
            },
        )
    }
}

@Composable
private fun WebDavToggle(title: Int, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(title), modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

private fun WebDavError.messageRes() = when (this) {
    WebDavError.INVALID_CONFIGURATION -> R.string.webdav_invalid_configuration
    WebDavError.UNAUTHORIZED -> R.string.webdav_unauthorized
    WebDavError.DIRECTORY_MISSING -> R.string.webdav_directory_missing
    WebDavError.LOCKED -> R.string.webdav_locked
    WebDavError.REMOTE_BACKUP_MISSING -> R.string.webdav_remote_backup_missing
    WebDavError.NETWORK -> R.string.webdav_network_error
    WebDavError.SERVER -> R.string.webdav_server_error
    WebDavError.CONFLICT -> R.string.webdav_conflict
    WebDavError.UNSAFE_UPDATE -> R.string.webdav_unsafe_update
    WebDavError.INVALID_DOCUMENT -> R.string.webdav_invalid_document
    WebDavError.WIFI_REQUIRED -> R.string.webdav_wifi_required
    WebDavError.ACCOUNT_CHANGED -> R.string.webdav_account_changed
    WebDavError.LOCAL_STORAGE -> R.string.webdav_local_storage_error
}
