package com.huanchengfly.tieba.post.ui.page.settings.oksign

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingRow
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.utils.AutoSignScheduler
import com.huanchengfly.tieba.post.utils.AccountUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal val autoSignIntroKey = booleanPreferencesKey("auto_sign_intro_seen")

@Composable
internal fun AutoSignSettingRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val enabled by context.dataStore.collectPreferenceAsState(booleanPreferencesKey("auto_sign"), false)
    var confirming by rememberSaveable { mutableStateOf(false) }
    var saving by rememberSaveable { mutableStateOf(false) }
    fun changeEnabled(value: Boolean) {
        saving = true
        scope.launch {
            try {
                withContext(Dispatchers.IO) { AutoSignScheduler.setEnabled(context, value) }
                confirming = false
                context.toastShort(if (value) R.string.auto_sign_enabled_first_open else R.string.toast_auto_sign_disabled)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                context.toastShort(R.string.settings_save_error)
            } finally {
                saving = false
            }
        }
    }
    SettingRow(
        icon = Icons.Rounded.EventAvailable,
        title = stringResource(R.string.title_auto_sign),
        summary = stringResource(when {
            enabled && !AccountUtil.isLoggedIn() -> R.string.auto_sign_enabled_after_login
            enabled -> R.string.summary_auto_sign_on
            else -> R.string.summary_auto_sign
        }),
        checked = enabled,
        enabled = !saving,
        onClick = { if (enabled) changeEnabled(false) else confirming = true },
        trailing = { Switch(checked = enabled, onCheckedChange = null, enabled = !saving) },
    )
    if (confirming) AutoSignEnableDialog(onDismiss = { confirming = false }, onEnable = { changeEnabled(true) }, enabling = saving)
}

@Composable
internal fun AutoSignEnableDialog(onDismiss: () -> Unit, onEnable: () -> Unit, onOnce: (() -> Unit)? = null, enabling: Boolean = false) {
    val colors = ExtendedTheme.colors
    val loggedIn = AccountUtil.isLoggedIn()
    AlertDialog(
        onDismissRequest = { if (!enabling) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        backgroundColor = colors.card,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Surface(color = colors.primaryContainer, shape = CircleShape) {
                    Icon(Icons.Rounded.EventAvailable, null, Modifier.padding(14.dp).size(28.dp), tint = colors.onPrimaryContainer)
                }
                Text(stringResource(R.string.auto_sign_enable_title), style = MaterialTheme.typography.h6, fontWeight = FontWeight.SemiBold, color = colors.text)
            }
        },
        text = { Text(stringResource(if (loggedIn) R.string.auto_sign_enable_body else R.string.auto_sign_enable_body_after_login), style = MaterialTheme.typography.body2, color = colors.textSecondary) },
        buttons = {
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onEnable,
                    enabled = !enabling,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(24.dp),
                    elevation = null,
                    colors = ButtonDefaults.buttonColors(backgroundColor = colors.primary, contentColor = colors.onPrimary),
                ) { Text(stringResource(if (loggedIn) R.string.auto_sign_enable_action else R.string.auto_sign_enable_after_login_action)) }
                TextButton(
                    enabled = !enabling,
                    onClick = onOnce ?: onDismiss,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                ) { Text(stringResource(if (onOnce != null) R.string.auto_sign_once else R.string.button_cancel), color = colors.textSecondary) }
            }
        },
    )
}
