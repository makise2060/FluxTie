package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.LocalConfiguration
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Checkbox
import androidx.compose.material.CheckboxDefaults
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog as WindowDialog
import androidx.compose.ui.window.DialogProperties
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.utils.acknowledgePostingRisk
import com.huanchengfly.tieba.post.utils.postingRiskInstallStamp
import com.huanchengfly.tieba.post.utils.shouldShowPostingRisk
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun rememberPostingRiskNoticeCleared(): Boolean {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingInstall by remember { mutableStateOf<Long?>(null) }
    var checked by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(context) {
        val installStamp = withContext(Dispatchers.IO) { context.postingRiskInstallStamp() }
        val preferences = try {
            context.dataStore.data.first()
        } catch (_: IOException) {
            emptyPreferences()
        }
        if (preferences.shouldShowPostingRisk(installStamp)) pendingInstall = installStamp
        checked = true
    }

    pendingInstall?.let { installStamp ->
        PostingRiskNoticeDialog(saving = saving) { skipUpdates ->
            if (!saving) {
                saving = true
                scope.launch {
                    try {
                        context.dataStore.edit { it.acknowledgePostingRisk(installStamp, skipUpdates) }
                    } catch (_: IOException) {
                        context.toastShort(R.string.settings_save_error)
                    } finally {
                        pendingInstall = null
                        saving = false
                    }
                }
            }
        }
    }
    return checked && pendingInstall == null
}

@Composable
internal fun PostingRiskNoticeDialog(saving: Boolean, onAcknowledge: (skipUpdates: Boolean) -> Unit) {
    val colors = ExtendedTheme.colors
    var skipUpdates by rememberSaveable { mutableStateOf(false) }
    val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.84f).coerceAtLeast(320f).dp
    WindowDialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = ContentWidth.OverlayDialog)
                .heightIn(max = maxHeight)
                .fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = colors.card,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(16.dp))
                        .background(colors.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.GppMaybe, contentDescription = null, tint = colors.primary)
                }
                Text(
                    stringResource(R.string.title_post_or_reply_warning),
                    color = colors.text,
                    style = MaterialTheme.typography.h6,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(stringResource(R.string.posting_risk_message), color = colors.text, style = MaterialTheme.typography.body2)
                Text(stringResource(R.string.posting_risk_advice), color = colors.textSecondary, style = MaterialTheme.typography.body2)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                        .background(colors.chip)
                        .toggleable(skipUpdates, enabled = !saving, role = Role.Checkbox) { skipUpdates = it }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = skipUpdates,
                        onCheckedChange = null,
                        enabled = !saving,
                        colors = CheckboxDefaults.colors(checkedColor = colors.primary, checkmarkColor = colors.onPrimary),
                    )
                    Text(stringResource(R.string.posting_risk_skip_updates), color = colors.text, style = MaterialTheme.typography.body2)
                }
                Button(
                    onClick = { onAcknowledge(skipUpdates) },
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(backgroundColor = colors.primary, contentColor = colors.onPrimary),
                    elevation = null,
                ) { Text(stringResource(R.string.posting_risk_acknowledge)) }
            }
        }
    }
}
