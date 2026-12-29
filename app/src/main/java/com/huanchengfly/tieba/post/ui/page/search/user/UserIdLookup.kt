package com.huanchengfly.tieba.post.ui.page.search.user

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import java.net.URI

private val uidMarker = Regex("#([0-9]{1,19})#")

internal fun findTiebaUserId(text: String): Long? {
    val candidate = text.trim()
    if (candidate.isEmpty() || candidate.length > 4096) return null
    fun numericId(value: String): Long? = value.takeIf { it.all { digit -> digit in '0'..'9' } }
        ?.toLongOrNull()?.takeIf { it > 0L }
    if (candidate.all { it in '0'..'9' }) return numericId(candidate)
    val shareIds = uidMarker.findAll(candidate).map { it.groupValues[1] }.distinct().toList()
    if (shareIds.isNotEmpty()) return shareIds.singleOrNull()?.let(::numericId)
    val url = runCatching { URI(candidate) }.getOrNull() ?: return null
    if (url.scheme?.lowercase() !in listOf("https", "http") ||
        !url.host.equals("tieba.baidu.com", ignoreCase = true) || url.rawUserInfo != null ||
        url.path?.startsWith("/home/") != true) return null
    val queryIds = url.rawQuery.orEmpty().split('&').mapNotNull { item ->
        item.takeIf { it.startsWith("uid=") }?.substringAfter('=')
    }.distinct()
    return queryIds.singleOrNull()?.let(::numericId)
}

@Composable
internal fun UserIdLookupDialog(onDismiss: () -> Unit, onOpenProfile: (Long) -> Unit) {
    val colors = ExtendedTheme.colors
    var input by rememberSaveable { mutableStateOf("") }
    val uid = remember(input) { findTiebaUserId(input) }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        backgroundColor = colors.card,
        title = {
            Text(
                text = stringResource(R.string.lookup_tieba_user),
                color = colors.text,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.lookup_tieba_user_description),
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { if (it.length <= 4096) input = it },
                    label = { Text(stringResource(R.string.lookup_tieba_user_hint)) },
                    maxLines = 4,
                    isError = input.isNotBlank() && uid == null,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (input.isNotBlank() && uid == null) {
                    Text(stringResource(R.string.lookup_tieba_user_invalid), color = MaterialTheme.colors.error, style = MaterialTheme.typography.caption)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = uid != null, onClick = { uid?.let(onOpenProfile) }) { Text(stringResource(R.string.button_sure_default)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.button_cancel)) }
        },
    )
}
