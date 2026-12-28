package com.huanchengfly.tieba.post.ui.page.threadstore

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.PromptDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState

@Composable
internal fun FavoriteFolderFilterBar(
    folders: List<FavoriteFolder>,
    selectedFolderId: String?,
    onSelect: (String?) -> Unit,
    onManage: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Chip(
            text = stringResource(R.string.title_search_filter_all),
            invertColor = selectedFolderId == null,
            onClick = { onSelect(null) },
        )
        folders.forEach { folder ->
            val prefixIcon: (@Composable () -> Unit)? = if (folder.pinned) {
                {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                }
            } else null
            Chip(
                text = folder.name,
                invertColor = selectedFolderId == folder.id,
                prefixIcon = prefixIcon,
                onClick = { onSelect(folder.id) },
            )
        }
        Chip(
            text = stringResource(R.string.favorite_folders_manage),
            onClick = onManage,
        )
    }
}

@Composable
internal fun FavoriteFolderManagerDialog(
    folders: List<FavoriteFolder>,
    entryCounts: Map<String, Int>,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit,
    onRename: (String, String) -> Unit,
    onDelete: (String) -> Unit,
    onSetPinned: (String, Boolean) -> Unit,
    onMove: (String, Int) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    var renameTarget by remember { mutableStateOf<FavoriteFolder?>(null) }
    var deleteTarget by remember { mutableStateOf<FavoriteFolder?>(null) }
    val createDialogState = rememberDialogState()
    val renameDialogState = rememberDialogState()
    val deleteDialogState = rememberDialogState()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.favorite_folders_manage)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = stringResource(R.string.favorite_folders_local_only),
                    fontSize = 12.sp,
                    color = ExtendedTheme.colors.textSecondary,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = { createDialogState.show() }) {
                        Text(text = stringResource(R.string.favorite_folders_create))
                    }
                    TextButton(onClick = onExport) {
                        Text(text = stringResource(R.string.favorite_folders_export))
                    }
                    TextButton(onClick = onImport) {
                        Text(text = stringResource(R.string.favorite_folders_import))
                    }
                }
                if (folders.isEmpty()) {
                    Text(
                        text = stringResource(R.string.favorite_folders_no_folders),
                        fontSize = 13.sp,
                        color = ExtendedTheme.colors.textSecondary,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
                folders.forEachIndexed { index, folder ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = folder.name,
                                fontSize = 14.sp,
                                fontWeight = if (folder.pinned) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                            )
                            Text(
                                text = stringResource(
                                    R.string.favorite_folders_count,
                                    entryCounts[folder.id] ?: 0,
                                ),
                                fontSize = 11.sp,
                                color = ExtendedTheme.colors.textSecondary,
                            )
                        }
                        IconButton(onClick = { onSetPinned(folder.id, !folder.pinned) }) {
                            Icon(
                                imageVector = Icons.Rounded.PushPin,
                                contentDescription = stringResource(
                                    if (folder.pinned) R.string.favorite_folders_unpin
                                    else R.string.favorite_folders_pin
                                ),
                                tint = if (folder.pinned) ExtendedTheme.colors.primary else ExtendedTheme.colors.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { onMove(folder.id, index - 1) }, enabled = index > 0) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = stringResource(R.string.favorite_folders_move_up),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = { onMove(folder.id, index + 1) }, enabled = index < folders.lastIndex) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = stringResource(R.string.favorite_folders_move_down),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = {
                            renameTarget = folder
                            renameDialogState.show()
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.DriveFileRenameOutline,
                                contentDescription = stringResource(R.string.favorite_folders_rename),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = {
                            deleteTarget = folder
                            deleteDialogState.show()
                        }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.title_delete),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    if (index != folders.lastIndex) {
                        Divider(color = ExtendedTheme.colors.divider)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.button_ok))
            }
        },
    )

    PromptDialog(
        dialogState = createDialogState,
        initialValue = "",
        title = { Text(text = stringResource(R.string.favorite_folders_create)) },
        content = { Text(text = stringResource(R.string.favorite_folders_name_hint)) },
        onConfirm = { name -> onCreate(name) },
    )

    PromptDialog(
        dialogState = renameDialogState,
        initialValue = renameTarget?.name.orEmpty(),
        title = { Text(text = stringResource(R.string.favorite_folders_rename)) },
        onConfirm = { name -> renameTarget?.let { onRename(it.id, name) } },
        onCancel = { renameTarget = null },
    )

    ConfirmDialog(
        dialogState = deleteDialogState,
        onConfirm = { deleteTarget?.let { onDelete(it.id) } },
        onDismiss = { deleteTarget = null },
        title = { Text(text = stringResource(R.string.title_delete)) },
        content = {
            Text(text = stringResource(R.string.favorite_folders_delete_confirm, deleteTarget?.name.orEmpty()))
        },
    )
}

@Composable
internal fun FavoriteFolderAssignDialog(
    threadTitle: String,
    folders: List<FavoriteFolder>,
    currentFolderId: String?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(R.string.favorite_folders_assign)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = threadTitle,
                    fontSize = 13.sp,
                    color = ExtendedTheme.colors.textSecondary,
                    maxLines = 2,
                )
                Text(
                    text = stringResource(R.string.favorite_folders_local_only),
                    fontSize = 11.sp,
                    color = ExtendedTheme.colors.textSecondary,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                )
                FolderSelectRow(
                    title = stringResource(R.string.favorite_folders_none),
                    selected = currentFolderId == null,
                    onClick = { onSelect(null) },
                )
                folders.forEach { folder ->
                    FolderSelectRow(
                        title = folder.name,
                        selected = currentFolderId == folder.id,
                        onClick = { onSelect(folder.id) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.button_cancel))
            }
        },
    )
}

@Composable
private fun FolderSelectRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            fontSize = 14.sp,
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = stringResource(R.string.desc_checked),
                tint = ExtendedTheme.colors.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
