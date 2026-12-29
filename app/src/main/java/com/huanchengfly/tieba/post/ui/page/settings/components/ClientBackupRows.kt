package com.huanchengfly.tieba.post.ui.page.settings.components

import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.feedback.AppFeedback
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Checkbox
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolderRepository
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolders
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.ClientBackup
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import com.huanchengfly.tieba.post.utils.HistoryUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ClientBackupRows() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUid = AccountUtil.currentAccount?.uid
    val folders = remember(context) { FavoriteFolderRepository(context) }
    var showExportOptions by remember { mutableStateOf(false) }
    var includeDrafts by rememberSaveable { mutableStateOf(false) }
    var includeHistory by rememberSaveable { mutableStateOf(false) }
    var includeFavorites by rememberSaveable { mutableStateOf(false) }
    var exportUid by rememberSaveable { mutableStateOf<String?>(null) }
    var restoreUid by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<ClientBackup.Data?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun runBackupTask(failureRes: Int, block: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                block()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                AppFeedback.showLong(context, context.getString(failureRes))
            } finally {
                busy = false
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            val exportDrafts = includeDrafts
            val exportHistory = includeHistory
            val favoriteUid = exportUid
            if (includeFavorites && (favoriteUid == null || AccountUtil.currentAccount?.uid != favoriteUid)) {
                AppFeedback.showLong(context, context.getString(R.string.client_backup_account_changed))
                return@rememberLauncherForActivityResult
            }
            runBackupTask(R.string.client_backup_export_failed) {
                withContext(Dispatchers.IO) {
                    val bytes = ClientBackup.encode(
                        preferences = context.dataStore.data.first(),
                        rules = DatabaseUtil.getAllBlocks(),
                        pinnedForums = DatabaseUtil.getTopForums().map { it.forumId },
                        drafts = if (exportDrafts) DatabaseUtil.getDraftsForBackup(ClientBackup.DRAFT_LIMIT) else emptyList(),
                        history = if (exportHistory) listOf(HistoryUtil.TYPE_THREAD, HistoryUtil.TYPE_FORUM).flatMap { type ->
                            DatabaseUtil.getHistoryByType(type, pageSize = ClientBackup.HISTORY_LIMIT_PER_TYPE)
                        } else emptyList(),
                        favoriteFolders = favoriteUid?.let { folders.dataFlow(it).first() },
                    )
                    checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
                }
                AppFeedback.short(context, R.string.client_backup_exported)
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runBackupTask(R.string.client_backup_invalid) {
            pendingRestore = withContext(Dispatchers.IO) {
                checkNotNull(context.contentResolver.openInputStream(uri)).use(ClientBackup::decode)
            }
        }
    }

    SettingRow(
        icon = Icons.Outlined.FileUpload,
        title = stringResource(R.string.client_backup_export),
        summary = stringResource(R.string.client_backup_export_summary),
        onClick = {
            if (!busy) {
                includeDrafts = false
                includeHistory = false
                includeFavorites = false
                showExportOptions = true
            }
        },
    )
    CardDivider()
    SettingRow(
        icon = Icons.Outlined.FileDownload,
        title = stringResource(R.string.client_backup_import),
        onClick = {
            if (!busy) {
                restoreUid = AccountUtil.currentAccount?.uid
                restoreLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            }
        },
    )

    if (showExportOptions) {
        AlertDialog(
            onDismissRequest = { showExportOptions = false },
            shape = RoundedCornerShape(28.dp),
            backgroundColor = ExtendedTheme.colors.card,
            title = { Text(stringResource(R.string.client_backup_export)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(R.string.client_backup_privacy), color = ExtendedTheme.colors.textSecondary)
                    Row(
                        Modifier.fillMaxWidth().clickable { includeDrafts = !includeDrafts },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = includeDrafts, onCheckedChange = { includeDrafts = it })
                        Text(stringResource(R.string.client_backup_include_drafts))
                    }
                    Row(
                        Modifier.fillMaxWidth().clickable { includeHistory = !includeHistory },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = includeHistory, onCheckedChange = { includeHistory = it })
                        Text(stringResource(R.string.client_backup_include_history))
                    }
                    if (currentUid != null) {
                        Row(
                            Modifier.fillMaxWidth().clickable { includeFavorites = !includeFavorites },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = includeFavorites, onCheckedChange = { includeFavorites = it })
                            Text(stringResource(R.string.client_backup_include_favorites))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showExportOptions = false
                    exportUid = currentUid.takeIf { includeFavorites }
                    exportLauncher.launch("FluxTie-backup.json")
                }) { Text(stringResource(R.string.button_sure_default)) }
            },
            dismissButton = {
                TextButton(onClick = { showExportOptions = false }) { Text(stringResource(R.string.button_cancel)) }
            },
        )
    }

    pendingRestore?.let { backup ->
        val favoriteBackup = backup.favoriteFolders
        val favoriteUid = restoreUid
        val canRestore = favoriteBackup == null || (favoriteUid != null && favoriteUid == currentUid)
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            shape = RoundedCornerShape(28.dp),
            backgroundColor = ExtendedTheme.colors.card,
            title = { Text(stringResource(R.string.client_backup_import)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(
                        R.string.client_backup_restore_summary,
                        backup.settings.size, backup.rules.size, backup.pinnedForums.size, backup.drafts.size, backup.history.size,
                    ))
                    if (!canRestore) {
                        Text(stringResource(if (currentUid == null) R.string.client_backup_restore_login else R.string.client_backup_account_changed))
                    } else if (favoriteBackup != null) {
                        Text(stringResource(R.string.client_backup_restore_favorites, favoriteBackup.folders.size))
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = canRestore, onClick = {
                    if (favoriteBackup != null && AccountUtil.currentAccount?.uid != favoriteUid) return@TextButton
                    pendingRestore = null
                    runBackupTask(R.string.client_backup_restore_failed) {
                        DatabaseUtil.restoreLocalData(backup.pinnedForums, backup.drafts, backup.history)
                        BlockManager.mergeRules(backup.rules)
                        context.dataStore.edit { ClientBackup.applySettings(it, backup.settings) }
                        if (favoriteBackup != null) {
                            checkNotNull(folders.edit(favoriteUid) { current ->
                                check(AccountUtil.currentAccount?.uid == favoriteUid)
                                FavoriteFolders.merge(current, favoriteBackup, System.currentTimeMillis()).data
                            })
                        }
                        AppFeedback.short(context, R.string.client_backup_restored)
                    }
                }) { Text(stringResource(R.string.button_sure_default)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text(stringResource(R.string.button_cancel)) }
            },
        )
    }
}
