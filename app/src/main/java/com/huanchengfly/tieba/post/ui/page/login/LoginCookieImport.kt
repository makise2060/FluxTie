package com.huanchengfly.tieba.post.ui.page.login

import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.feedback.AppFeedback
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.AlertDialog
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal class ImportedLoginCookie(val bduss: String, val sToken: String) {
    fun header() = "BDUSS=" + bduss + "; STOKEN=" + sToken
}

private const val MAX_COOKIE_INPUT = 16_384

internal fun parseLoginCookie(input: String): ImportedLoginCookie? {
    if (input.length > MAX_COOKIE_INPUT) return null
    val fields = mutableMapOf<String, String>()
    for (segment in input.lineSequence().flatMap { line ->
        line.trim().let { if (it.startsWith("Cookie:", ignoreCase = true)) it.substringAfter(':') else it }.split(';').asSequence()
    }) {
        val name = segment.substringBefore('=').trim().uppercase()
        if ('=' !in segment || name !in setOf("BDUSS", "STOKEN")) continue
        val value = segment.substringAfter('=').trim().removeSurrounding(Char(34).toString())
        if (value.isBlank() || value.length > 4096 || value.any { it.code !in 33..126 || it.code in listOf(34, 44, 59, 92) }) return null
        val previous = fields.put(name, value)
        if (previous != null && previous != value) return null
    }
    val bduss = fields["BDUSS"] ?: return null
    val token = fields["STOKEN"] ?: return null
    return ImportedLoginCookie(bduss, token)
}

@Composable
internal fun LoginCookieImportDialog(onDismiss: () -> Unit, onLoggedIn: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var working by remember { mutableStateOf(false) }
    val credentials = remember(text) { parseLoginCookie(text) }
    val colors = ExtendedTheme.colors
    AlertDialog(
        onDismissRequest = { if (!working) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        backgroundColor = colors.card,
        title = { Text(stringResource(R.string.login_cookie_import), color = colors.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.login_cookie_description), color = colors.textSecondary)
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.length <= MAX_COOKIE_INPUT) text = it },
                    enabled = !working,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    visualTransformation = PasswordVisualTransformation(),
                    label = { Text(stringResource(R.string.login_cookie_input)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (text.isNotBlank()) {
                    Text(
                        stringResource(if (credentials == null) R.string.login_cookie_invalid else R.string.login_cookie_ready),
                        style = MaterialTheme.typography.caption,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !working && credentials != null, onClick = {
                val cookie = credentials ?: return@TextButton
                if (working) return@TextButton
                working = true
                scope.launch {
                    try {
                        val signedIn = withContext(Dispatchers.IO) {
                            val account = AccountUtil.fetchAccountFlow(cookie.bduss, cookie.sToken, cookie.header()).first()
                            val accountId = DatabaseUtil.getAccountByUid(account.uid)?.id ?: return@withContext false
                            AccountUtil.switchAccount(context, accountId)
                        }
                        if (signedIn) {
                            text = ""
                            AppFeedback.short(context, R.string.text_login_success)
                            onLoggedIn()
                        } else AppFeedback.short(context, R.string.login_cookie_failed)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (_: Exception) {
                        AppFeedback.short(context, R.string.login_cookie_failed)
                    } finally {
                        working = false
                    }
                }
            }) { Text(stringResource(if (working) R.string.text_please_wait else R.string.button_sure_default)) }
        },
        dismissButton = {
            TextButton(enabled = !working, onClick = onDismiss) { Text(stringResource(R.string.button_cancel)) }
        },
    )
}
