package com.huanchengfly.tieba.post.ui.page.chat

import androidx.compose.foundation.layout.Column
import androidx.compose.material.AlertDialog
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.datastore.preferences.core.edit
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.utils.AccountUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Composable
internal fun rememberChatKeywords(uid: String): List<String>? {
    if (uid.isBlank()) return emptyList()
    val context = LocalContext.current
    val input by key(uid) {
        remember(context, uid) {
            val preference = chatKeywordKey(uid)
            context.dataStore.data.map { it[preference].orEmpty() }
        }.collectAsState(initial = null)
    }
    return remember(input) { input?.let { parseChatKeywords(it).orEmpty() } }
}

@Composable
internal fun ChatKeywordEditor(uid: String, keywords: List<String>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var draft by remember(uid) { mutableStateOf(keywords.joinToString("\n")) }
    var saving by remember(uid) { mutableStateOf(false) }
    val parsed = remember(draft) { parseChatKeywords(draft) }
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(R.string.chat_keyword_settings)) },
        text = {
            Column {
                Text(stringResource(R.string.chat_keyword_description))
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= CHAT_KEYWORD_INPUT_LIMIT) draft = it },
                    label = { Text(stringResource(R.string.chat_keyword_settings)) },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !saving,
                    isError = parsed == null,
                )
                if (parsed == null) {
                    Text(stringResource(R.string.chat_keyword_limit, CHAT_KEYWORD_MAX_COUNT, CHAT_KEYWORD_MAX_LENGTH))
                }
            }
        },
        confirmButton = {
            TextButton(enabled = parsed != null && !saving, onClick = {
                val value = parsed ?: return@TextButton
                saving = true
                scope.launch {
                    try {
                        context.dataStore.edit { preferences ->
                            check(AccountUtil.currentAccount?.uid == uid)
                            val preference = chatKeywordKey(uid)
                            if (value.isEmpty()) preferences.remove(preference)
                            else preferences[preference] = value.joinToString("\n")
                        }
                        onDismiss()
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        context.toastShort(R.string.chat_keyword_save_failed)
                    } finally {
                        saving = false
                    }
                }
            }) { Text(stringResource(R.string.button_sure_default)) }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) { Text(stringResource(R.string.button_cancel)) }
        },
    )
}
