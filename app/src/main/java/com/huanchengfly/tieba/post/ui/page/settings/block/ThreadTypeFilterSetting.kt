package com.huanchengfly.tieba.post.ui.page.settings.block

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Checkbox
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.ThreadFilterKind
import com.huanchengfly.tieba.post.ui.common.hiddenThreadKinds
import com.huanchengfly.tieba.post.ui.common.setHiddenThreadKinds
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.settings.components.NavigationSettingRow
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import kotlinx.collections.immutable.PersistentSet
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.IOException

@Composable
internal fun ThreadTypeFilterSetting() {
    val context = LocalContext.current
    val savedSelection by remember(context) {
        context.dataStore.data.map { it.hiddenThreadKinds() }.distinctUntilChanged()
    }.collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val dialog = rememberDialogState()
    var draft by remember { mutableStateOf<PersistentSet<ThreadFilterKind>>(persistentSetOf()) }
    var saving by remember { mutableStateOf(false) }
    val summary = ThreadFilterKind.entries.filter { it in savedSelection.orEmpty() }
        .map { stringResource(it.title) }
        .joinToString("、")
        .ifEmpty { stringResource(R.string.filter_content_types_off) }

    NavigationSettingRow(
        icon = Icons.Rounded.FilterList,
        title = stringResource(R.string.filter_content_types),
        summary = summary.takeIf { savedSelection != null },
        enabled = savedSelection != null && !saving,
        onClick = {
            savedSelection?.let {
                draft = it
                dialog.show()
            }
        },
    )
    ConfirmDialog(
        dialogState = dialog,
        title = { Text(stringResource(R.string.filter_content_types)) },
        confirmText = stringResource(R.string.filter_content_types_apply),
        onConfirm = {
            val selection = draft
            if (selection != savedSelection) {
                saving = true
                scope.launch {
                    try {
                        context.dataStore.edit { it.setHiddenThreadKinds(selection) }
                    } catch (_: IOException) {
                        context.toastShort(R.string.filter_content_types_save_error)
                    } finally {
                        saving = false
                    }
                }
            }
        },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(
                text = stringResource(R.string.filter_content_types_hint),
                color = ExtendedTheme.colors.textSecondary,
                style = MaterialTheme.typography.body2,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            ThreadFilterKind.entries.forEach { kind ->
                val checked = kind in draft
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(
                        value = checked,
                        role = Role.Checkbox,
                        onValueChange = { draft = if (it) draft.add(kind) else draft.remove(kind) },
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(kind.title), Modifier.weight(1f).padding(vertical = 8.dp))
                    Checkbox(checked = checked, onCheckedChange = null)
                }
            }
        }
    }
}
