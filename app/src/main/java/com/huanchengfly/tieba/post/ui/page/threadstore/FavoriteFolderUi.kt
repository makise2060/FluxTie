package com.huanchengfly.tieba.post.ui.page.threadstore

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.MaterialTheme
import androidx.compose.material.RadioButton
import androidx.compose.material.RadioButtonDefaults
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.PageActionIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.PageFilterChip
import com.huanchengfly.tieba.post.ui.widgets.compose.PageIconBadge
import com.huanchengfly.tieba.post.ui.widgets.compose.PageMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.PromptDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState

@Composable
internal fun FavoriteFolderFilterBar(folders: List<FavoriteFolder>, selectedFolderId: String?, onSelect: (String?) -> Unit) {
    if (folders.isEmpty()) return
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup().padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PageFilterChip(stringResource(R.string.title_search_filter_all), selectedFolderId == null, { onSelect(null) })
        folders.forEach { folder ->
            PageFilterChip(folder.name, selectedFolderId == folder.id, { onSelect(folder.id) }, icon = if (folder.pinned) Icons.Rounded.PushPin else null)
        }
    }
}

@Composable
internal fun FavoriteFolderManagerDialog(
    folders: List<FavoriteFolder>, entryCounts: Map<String, Int>, onDismiss: () -> Unit,
    onCreate: (String) -> Unit, onRename: (String, String) -> Unit, onDelete: (String) -> Unit,
    onSetPinned: (String, Boolean) -> Unit, onMove: (String, Int) -> Unit, onExport: () -> Unit, onImport: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    var renameTarget by remember { mutableStateOf<FavoriteFolder?>(null) }
    var deleteTarget by remember { mutableStateOf<FavoriteFolder?>(null) }
    val createDialog = rememberDialogState()
    val renameDialog = rememberDialogState()
    val deleteDialog = rememberDialogState()
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        backgroundColor = colors.card,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PageIconBadge(Icons.Rounded.Folder)
                Text(stringResource(R.string.favorite_folders_manage), color = colors.text, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.favorite_folders_local_only), color = colors.textSecondary, style = MaterialTheme.typography.body2)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(onClick = { createDialog.show() }, modifier = Modifier.weight(1f)) { Text(stringResource(R.string.favorite_folders_create)) }
                    PageActionIcon(Icons.Rounded.FileUpload, stringResource(R.string.favorite_folders_export), onExport)
                    PageActionIcon(Icons.Rounded.FileDownload, stringResource(R.string.favorite_folders_import), onImport)
                }
                if (folders.isEmpty()) Text(stringResource(R.string.favorite_folders_no_folders), color = colors.textSecondary, style = MaterialTheme.typography.body2, modifier = Modifier.padding(vertical = 16.dp))
                folders.forEachIndexed { index, folder ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(colors.floorCard).padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PageIconBadge(if (folder.pinned) Icons.Rounded.PushPin else Icons.Rounded.Folder, size = 36.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(folder.name, color = colors.text, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(R.string.favorite_folders_count, entryCounts[folder.id] ?: 0), color = colors.textSecondary, style = MaterialTheme.typography.caption)
                        }
                        Box {
                            var expanded by remember(folder.id) { mutableStateOf(false) }
                            PageActionIcon(Icons.Rounded.MoreHoriz, stringResource(R.string.personal_folder_actions), { expanded = true })
                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, shape = RoundedCornerShape(20.dp), containerColor = colors.card) {
                                PageMenuItem(Icons.Rounded.PushPin, stringResource(if (folder.pinned) R.string.favorite_folders_unpin else R.string.favorite_folders_pin), { expanded = false; onSetPinned(folder.id, !folder.pinned) })
                                PageMenuItem(Icons.Rounded.DriveFileRenameOutline, stringResource(R.string.favorite_folders_rename), { expanded = false; renameTarget = folder; renameDialog.show() })
                                PageMenuItem(Icons.Rounded.ArrowUpward, stringResource(R.string.favorite_folders_move_up), { expanded = false; onMove(folder.id, index - 1) }, enabled = index > 0)
                                PageMenuItem(Icons.Rounded.ArrowDownward, stringResource(R.string.favorite_folders_move_down), { expanded = false; onMove(folder.id, index + 1) }, enabled = index < folders.lastIndex)
                                PageMenuItem(Icons.Rounded.DeleteOutline, stringResource(R.string.title_delete), { expanded = false; deleteTarget = folder; deleteDialog.show() }, destructive = true)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.button_ok), color = colors.primary) } },
    )
    PromptDialog(dialogState = createDialog, initialValue = "", title = { Text(stringResource(R.string.favorite_folders_create)) }, content = { Text(stringResource(R.string.favorite_folders_name_hint)) }, onConfirm = onCreate)
    PromptDialog(dialogState = renameDialog, initialValue = renameTarget?.name.orEmpty(), title = { Text(stringResource(R.string.favorite_folders_rename)) }, onConfirm = { name -> renameTarget?.let { onRename(it.id, name) } }, onCancel = { renameTarget = null })
    ConfirmDialog(dialogState = deleteDialog, onConfirm = { deleteTarget?.let { onDelete(it.id) }; deleteTarget = null }, onDismiss = { deleteTarget = null }, title = { Text(stringResource(R.string.title_delete)) }) {
        Text(stringResource(R.string.favorite_folders_delete_confirm, deleteTarget?.name.orEmpty()))
    }
}

@Composable
internal fun FavoriteFolderAssignDialog(threadTitle: String, folders: List<FavoriteFolder>, currentFolderId: String?, onSelect: (String?) -> Unit, onDismiss: () -> Unit) {
    val colors = ExtendedTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss, shape = RoundedCornerShape(28.dp), backgroundColor = colors.card,
        title = { Text(stringResource(R.string.favorite_folders_assign), color = colors.text, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()).selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(threadTitle, color = colors.text, style = MaterialTheme.typography.subtitle1, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.favorite_folders_local_only), color = colors.textSecondary, style = MaterialTheme.typography.body2)
                FolderSelectRow(stringResource(R.string.favorite_folders_none), currentFolderId == null) { onSelect(null) }
                folders.forEach { folder -> FolderSelectRow(folder.name, currentFolderId == folder.id) { onSelect(folder.id) } }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.button_cancel), color = colors.primary) } },
    )
}

@Composable
private fun FolderSelectRow(title: String, selected: Boolean, onClick: () -> Unit) {
    val colors = ExtendedTheme.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp)).background(if (selected) colors.primaryContainer else colors.floorCard).selectable(selected, role = Role.RadioButton, onClick = onClick).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, Modifier.weight(1f), color = if (selected) colors.onPrimaryContainer else colors.text, style = MaterialTheme.typography.body1)
        RadioButton(selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = colors.primary, unselectedColor = colors.textSecondary))
    }
}
