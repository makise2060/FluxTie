package com.huanchengfly.tieba.post.ui.page.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.MaterialTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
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
    val colors = ExtendedTheme.colors
    var draft by remember(uid) { mutableStateOf(keywords.joinToString("\n")) }
    var saving by remember(uid) { mutableStateOf(false) }
    val parsed = remember(draft) { parseChatKeywords(draft) }
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        backgroundColor = colors.card,
        title = {
            Text(
                text = stringResource(R.string.chat_keyword_settings),
                color = colors.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.chat_keyword_description),
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100))
                        .background(colors.primaryContainer)
                        .clickable(enabled = !saving) {
                            val result = mergeBuiltinChatKeywords(draft)
                            draft = result.mergedText
                            if (result.addedCount > 0) {
                                context.toastShort(
                                    context.getString(R.string.chat_keyword_import_builtin_added, result.addedCount)
                                )
                            } else {
                                context.toastShort(R.string.chat_keyword_import_builtin_none)
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.chat_keyword_import_builtin),
                        color = colors.onPrimaryContainer,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { if (it.length <= CHAT_KEYWORD_INPUT_LIMIT) draft = it },
                    label = { Text(stringResource(R.string.chat_keyword_settings)) },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !saving,
                    isError = parsed == null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (parsed == null) {
                    Text(
                        text = stringResource(R.string.chat_keyword_limit, CHAT_KEYWORD_MAX_COUNT, CHAT_KEYWORD_MAX_LENGTH),
                        color = MaterialTheme.colors.error,
                        fontSize = 12.sp,
                    )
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
