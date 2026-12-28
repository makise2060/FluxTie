package com.huanchengfly.tieba.post.ui.page.settings.block

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.AlertDialog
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
                Toast.makeText(context, R.string.block_backup_exported, Toast.LENGTH_SHORT).show()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                Toast.makeText(context, R.string.block_backup_export_failed, Toast.LENGTH_LONG).show()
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
                Toast.makeText(context, R.string.block_backup_import_failed, Toast.LENGTH_LONG).show()
            } finally {
                busy = false
            }
        }
    }
    SettingRow(
        icon = Icons.Outlined.FileUpload,
        title = stringResource(R.string.block_backup_export),
        onClick = { if (!busy) export.launch("FluxTie-block-rules.json") },
    )
    CardDivider()
    SettingRow(
        icon = Icons.Outlined.FileDownload,
        title = stringResource(R.string.block_backup_import),
        onClick = { if (!busy) restore.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
    )
    pending?.let { rules ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(R.string.block_backup_import)) },
            text = { Text(stringResource(R.string.block_backup_confirm, rules.size)) },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    busy = true
                    scope.launch {
                        try {
                            val count = withContext(Dispatchers.IO) { BlockManager.mergeRules(rules) }
                            Toast.makeText(context, context.getString(R.string.block_backup_imported, count), Toast.LENGTH_LONG).show()
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            Toast.makeText(context, R.string.block_backup_import_failed, Toast.LENGTH_LONG).show()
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
