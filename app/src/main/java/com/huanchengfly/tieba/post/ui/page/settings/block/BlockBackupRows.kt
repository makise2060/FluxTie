package com.huanchengfly.tieba.post.ui.page.settings.block

import com.huanchengfly.tieba.post.ui.feedback.AppFeedback
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingRow
import com.huanchengfly.tieba.post.utils.BlockBackup
import com.huanchengfly.tieba.post.utils.BlockManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun BlockBackupRows() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<List<Block>?>(null) }
    var busy by remember { mutableStateOf(false) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null && !busy) scope.launch {
            busy = true
            try {
                withContext(Dispatchers.IO) {
                    BlockManager.init()
                    val data = BlockBackup.encode(BlockManager.rules.value?.entries.orEmpty())
                    checkNotNull(context.contentResolver.openOutputStream(uri, "wt")).use { it.write(data) }
                }
                AppFeedback.short(context, R.string.block_backup_exported)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                AppFeedback.showLong(context, context.getString(R.string.block_backup_export_failed))
            } finally {
                busy = false
            }
        }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) scope.launch {
            busy = true
            try {
                pending = withContext(Dispatchers.IO) {
                    checkNotNull(context.contentResolver.openInputStream(uri)).use(BlockBackup::decode)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                AppFeedback.showLong(context, context.getString(R.string.block_backup_import_failed))
            } finally {
                busy = false
            }
        }
    }
    SettingRow(
        icon = Icons.Rounded.FileUpload,
        title = stringResource(R.string.block_backup_export),
        onClick = { if (!busy) export.launch("FluxTie-block-rules.json") },
    )
    CardDivider()
    SettingRow(
        icon = Icons.Rounded.FileDownload,
        title = stringResource(R.string.block_backup_import),
        onClick = { if (!busy) restore.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
    )
    pending?.let { rules ->
        AlertDialog(
            onDismissRequest = { pending = null },
            shape = RoundedCornerShape(28.dp),
            backgroundColor = ExtendedTheme.colors.card,
            title = { Text(stringResource(R.string.block_backup_import)) },
            text = { Text(stringResource(R.string.block_backup_confirm, rules.size)) },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    busy = true
                    scope.launch {
                        try {
                            val count = withContext(Dispatchers.IO) { BlockManager.mergeRules(rules) }
                            AppFeedback.showLong(context, context.getString(R.string.block_backup_imported, count))
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            AppFeedback.showLong(context, context.getString(R.string.block_backup_import_failed))
                        } finally {
                            busy = false
                        }
                    }
                }) { Text(stringResource(R.string.button_sure_default)) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text(stringResource(R.string.button_cancel)) }
            },
        )
    }
}
