package com.huanchengfly.tieba.post.ui.page.settings.sync

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingRow
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingsDetailPage
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.ui.widgets.compose.PageSegments
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Destination
@Composable
fun WebDavSettingsPage(navigator: DestinationsNavigator) {
    val uid = LocalAccount.current?.uid
    val accountsLoaded by AccountUtil.accountsLoaded.collectAsStateWithLifecycle()
    SettingsDetailPage(R.string.webdav_title, navigator) {
        item {
            WebDavSettingsContent(uid, accountsLoaded, onLogin = { navigator.navigate(LoginPageDestination) })
        }
    }
}

@Composable
internal fun WebDavSettingsContent(uid: String?, accountsLoaded: Boolean, onLogin: () -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    Column {
        PageSegments(
            labels = persistentListOf(stringResource(R.string.webdav_local_tab), stringResource(R.string.webdav_account_tab)),
            selectedIndex = selected,
            onSelect = { selected = it },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        when {
            selected == 0 -> key(WebDavScope.LOCAL) { WebDavSettingsForm(WebDavScope.LOCAL) }
            !accountsLoaded -> WebDavLoadingCard()
            uid == null -> EmptyState(
                title = stringResource(R.string.webdav_sign_in_title),
                subtitle = stringResource(R.string.webdav_sign_in),
                illustration = EmptyIllustration.Astronaut,
                scrollable = false,
            ) {
                com.huanchengfly.tieba.post.ui.widgets.compose.Button(onClick = onLogin) { Text(stringResource(R.string.webdav_sign_in_action)) }
            }
            else -> key(uid) { WebDavSettingsForm(uid) }
        }
    }
}

private class WebDavDraft {
    var address by mutableStateOf("")
    var userName by mutableStateOf("")
    var password by mutableStateOf("")
    var wifiOnly by mutableStateOf(true)
    var automatic by mutableStateOf(false)
    var syncStickers by mutableStateOf(false)

    fun load(profile: WebDavProfile?) {
        address = profile?.address.orEmpty()
        userName = profile?.userName.orEmpty()
        password = ""
        wifiOnly = profile?.wifiOnly ?: true
        automatic = profile?.automatic ?: false
        syncStickers = profile?.syncStickers ?: false
    }

    fun profile(saved: WebDavProfile?): WebDavProfile? = webDavProfileFromForm(
        address, userName, password, wifiOnly, automatic, syncStickers, saved,
    )
}

@Composable
private fun WebDavLoadingCard() {
    AppearanceCard {
        Text(stringResource(R.string.text_loading), Modifier.padding(16.dp), style = MaterialTheme.typography.body2)
    }
}

@Composable
private fun WebDavSettingsForm(uid: String) {
    val localSettings = uid == WebDavScope.LOCAL
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val statuses by WebDavSyncCoordinator.statuses.collectAsStateWithLifecycle()
    val actions by WebDavSyncCoordinator.actions.collectAsStateWithLifecycle()
    val lastSyncTimes by WebDavSyncCoordinator.lastSyncTimes.collectAsStateWithLifecycle()
    val draft = remember { WebDavDraft() }
    var profile by remember { mutableStateOf<WebDavProfile?>(null) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var editingConnection by rememberSaveable { mutableStateOf(false) }
    var showRemove by rememberSaveable { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<Int?>(null) }
    var testingProfile by remember { mutableStateOf<WebDavProfile?>(null) }
    val connectionAction = actions["$uid/connection"]
    val status = statuses[uid]
    val candidate = draft.profile(profile)
    val saved = profile
    val isSaved = saved != null && saved.sameConfigurationAs(candidate) && draft.password.isEmpty()
    val busy = saving || status == WebDavStatus.Syncing ||
        listOf("connection", "settings-backup", "settings-restore").any { actions["$uid/$it"]?.running == true }
    val showFields = saved == null || editingConnection

    LaunchedEffect(uid) {
        try {
            profile = WebDavProfiles.read(context, uid)
            draft.load(profile)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            feedback = R.string.webdav_local_storage_error
        } finally {
            loading = false
        }
    }

    if (loading) {
        WebDavLoadingCard()
        return
    }

    fun saveProfile(updated: WebDavProfile?) {
        focus.clearFocus()
        if (updated == null) {
            feedback = R.string.webdav_invalid_configuration
            return
        }
        saving = true
        scope.launch {
            try {
                WebDavScope.requireSettingsOwner(uid, AccountUtil.getUid())
                WebDavProfiles.write(context, uid, updated)
                WebDavSyncCoordinator.forgetStatus(uid)
                profile = updated
                draft.load(updated)
                editingConnection = false
                feedback = R.string.webdav_saved
            } catch (error: CancellationException) {
                throw error
            } catch (error: WebDavException) {
                feedback = error.failure.messageRes()
            } catch (_: Exception) {
                feedback = R.string.webdav_local_storage_error
            } finally {
                saving = false
            }
        }
    }

    fun testConnection(current: WebDavProfile?) {
        focus.clearFocus()
        if (current == null) {
            feedback = R.string.webdav_invalid_configuration
            return
        }
        feedback = null
        testingProfile = current
        scope.launch { WebDavSyncCoordinator.testConnection(context, uid, current) }
    }

    Column {
        SyncOverview(
            localSettings = localSettings,
            profile = saved,
            status = status,
            lastSync = lastSyncTimes[uid],
            syncEnabled = !busy && isSaved,
            onSync = { scope.launch { WebDavSyncCoordinator.sync(context, uid) } },
        )
        SectionLabel(stringResource(R.string.webdav_connection_section))
        AppearanceCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showFields) {
                    WebDavConnectionFields(draft, saved, enabled = !busy)
                    Text(
                        stringResource(R.string.webdav_provider_hint),
                        color = ExtendedTheme.colors.textSecondary,
                        style = MaterialTheme.typography.caption,
                    )
                } else {
                    Text(stringResource(R.string.webdav_address), style = MaterialTheme.typography.caption, color = ExtendedTheme.colors.textSecondary)
                    Text(saved?.address.orEmpty(), style = MaterialTheme.typography.body2, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { testConnection(candidate) },
                        enabled = !busy,
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp),
                        shape = RoundedCornerShape(20.dp),
                    ) { Text(stringResource(R.string.webdav_test_connection)) }
                    if (showFields) {
                        Button(
                            onClick = { saveProfile(candidate) },
                            enabled = !busy && !isSaved,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(20.dp),
                            elevation = null,
                        ) { Text(stringResource(R.string.webdav_save_connection)) }
                    } else {
                        TextButton(
                            onClick = { editingConnection = true; feedback = null },
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                        ) { Text(stringResource(R.string.webdav_edit_connection)) }
                    }
                }
                val connectionResult = when {
                    connectionAction?.running == true -> R.string.webdav_testing_connection
                    feedback != null -> feedback
                    testingProfile?.sameConfigurationAs(candidate) != true -> null
                    connectionAction?.result == WebDavStatus.Connected -> R.string.webdav_connection_ok
                    connectionAction?.result is WebDavStatus.Failed -> (connectionAction.result as WebDavStatus.Failed).failure.messageRes()
                    else -> null
                }
                if (connectionResult != null) {
                    Text(stringResource(connectionResult), color = ExtendedTheme.colors.textSecondary, style = MaterialTheme.typography.body2)
                }
                if (showFields && saved != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(enabled = !busy, onClick = { draft.load(saved); editingConnection = false; feedback = null }) {
                            Text(stringResource(R.string.button_cancel))
                        }
                        TextButton(enabled = !busy, onClick = { showRemove = true }) { Text(stringResource(R.string.webdav_remove)) }
                    }
                }
            }
        }
        SectionLabel(stringResource(if (localSettings) R.string.webdav_transfer_section else R.string.webdav_options_section))
        AppearanceCard {
            SettingRow(
                icon = Icons.Rounded.Wifi,
                title = stringResource(R.string.webdav_wifi_only),
                checked = draft.wifiOnly,
                enabled = !busy,
                onClick = { draft.wifiOnly = !draft.wifiOnly },
                trailing = { Switch(checked = draft.wifiOnly, onCheckedChange = null, enabled = !busy) },
            )
            if (!localSettings) {
                CardDivider()
                SettingRow(
                    icon = Icons.Rounded.Schedule,
                    title = stringResource(R.string.webdav_automatic),
                    summary = stringResource(R.string.webdav_automatic_summary),
                    checked = draft.automatic,
                    enabled = !busy,
                    onClick = { draft.automatic = !draft.automatic },
                    trailing = { Switch(checked = draft.automatic, onCheckedChange = null, enabled = !busy) },
                )
                CardDivider()
                SettingRow(
                    icon = Icons.Rounded.Cookie,
                    title = stringResource(R.string.webdav_sync_stickers),
                    summary = stringResource(R.string.webdav_stickers_summary),
                    checked = draft.syncStickers,
                    enabled = !busy,
                    onClick = { draft.syncStickers = !draft.syncStickers },
                    trailing = { Switch(checked = draft.syncStickers, onCheckedChange = null, enabled = !busy) },
                )
            }
            if (!showFields && !isSaved && candidate != null) {
                TextButton(onClick = { saveProfile(candidate) }, enabled = !busy, modifier = Modifier.align(Alignment.End).padding(end = 12.dp)) {
                    Text(stringResource(R.string.webdav_save))
                }
            }
        }
        WebDavSettingsBackupSection(uid = uid, formProfile = { draft.profile(profile) }, externalBusy = busy, legacyAccountBackup = !localSettings)
    }

    if (showRemove) {
        AlertDialog(
            onDismissRequest = { showRemove = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(stringResource(R.string.webdav_remove)) },
            text = { Text(stringResource(R.string.webdav_remove_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    showRemove = false
                    saving = true
                    scope.launch {
                        try {
                            WebDavScope.requireSettingsOwner(uid, AccountUtil.getUid())
                            WebDavProfiles.clear(context, uid)
                            WebDavSyncCoordinator.forgetStatus(uid)
                            profile = null
                            draft.load(null)
                            testingProfile = null
                            feedback = R.string.webdav_removed
                        } catch (error: CancellationException) {
                            throw error
                        } catch (error: WebDavException) {
                            feedback = error.failure.messageRes()
                        } catch (_: Exception) {
                            feedback = R.string.webdav_local_storage_error
                        } finally {
                            saving = false
                        }
                    }
                }) { Text(stringResource(R.string.webdav_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { showRemove = false }) { Text(stringResource(R.string.button_cancel)) }
            },
        )
    }
}

@Composable
private fun SyncOverview(localSettings: Boolean, profile: WebDavProfile?, status: WebDavStatus?, lastSync: Long?, syncEnabled: Boolean, onSync: () -> Unit) {
    val colors = ExtendedTheme.colors
    val statusLabel = when {
        status == WebDavStatus.Syncing -> R.string.webdav_sync_running
        status == WebDavStatus.Complete -> R.string.webdav_sync_complete
        status is WebDavStatus.Partial -> R.string.webdav_partial_title
        status is WebDavStatus.Failed -> R.string.webdav_sync_failed_title
        profile == null -> R.string.webdav_not_configured
        else -> R.string.webdav_ready
    }
    val detail = when (status) {
        is WebDavStatus.Partial -> stringResource(R.string.webdav_sync_partial, stringResource(status.failure.messageRes()))
        is WebDavStatus.Failed -> stringResource(status.failure.messageRes())
        else -> if (localSettings) stringResource(R.string.webdav_local_scope) else if (profile == null) stringResource(R.string.webdav_setup_hint) else stringResource(R.string.webdav_sync_scope)
    }
    AppearanceCard {
        Column(Modifier.fillMaxWidth().background(colors.primaryContainer).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(colors.onPrimaryContainer.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                    Icon(if (profile == null) Icons.Rounded.CloudOff else Icons.Rounded.CloudSync, contentDescription = null, tint = colors.onPrimaryContainer)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(statusLabel), color = colors.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
                    Text(detail, color = colors.onPrimaryContainer, style = MaterialTheme.typography.body2)
                }
            }
            if (lastSync != null && profile != null) {
                val formatted = remember(lastSync) { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(lastSync)) }
                Text(stringResource(R.string.webdav_last_success, formatted), style = MaterialTheme.typography.caption, color = colors.onPrimaryContainer)
            }
            if (profile != null && !localSettings) {
                Button(onClick = onSync, enabled = syncEnabled, shape = RoundedCornerShape(20.dp), elevation = null, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.webdav_sync_now))
                }
            }
        }
    }
}

@Composable
private fun WebDavConnectionFields(draft: WebDavDraft, saved: WebDavProfile?, enabled: Boolean) {
    val field = Modifier.fillMaxWidth()
    val shape = RoundedCornerShape(14.dp)
    OutlinedTextField(
        value = draft.address,
        onValueChange = { draft.address = it.take(2048) },
        modifier = field,
        shape = shape,
        label = { Text(stringResource(R.string.webdav_address)) },
        placeholder = { Text(stringResource(R.string.webdav_address_example), maxLines = 1) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        singleLine = true,
        enabled = enabled,
    )
    OutlinedTextField(
        value = draft.userName,
        onValueChange = { draft.userName = it.take(256) },
        modifier = field,
        shape = shape,
        label = { Text(stringResource(R.string.webdav_user_name)) },
        singleLine = true,
        enabled = enabled,
    )
    OutlinedTextField(
        value = draft.password,
        onValueChange = { draft.password = it.take(1024) },
        modifier = field,
        shape = shape,
        label = { Text(stringResource(R.string.webdav_password)) },
        placeholder = {
            if (saved?.matchesFormEndpoint(draft.address, draft.userName) == true) Text(stringResource(R.string.webdav_password_saved))
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = PasswordVisualTransformation(),
        singleLine = true,
        enabled = enabled,
    )
}

internal fun WebDavError.messageRes() = when (this) {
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
