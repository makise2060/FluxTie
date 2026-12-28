package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.settings.oksign.AutoSignEnableDialog
import com.huanchengfly.tieba.post.ui.page.settings.oksign.AutoSignSettingRow
import com.huanchengfly.tieba.post.ui.page.settings.oksign.autoSignIntroKey
import com.huanchengfly.tieba.post.utils.AutoSignDashboard
import com.huanchengfly.tieba.post.utils.AutoSignPhase
import com.huanchengfly.tieba.post.utils.AutoSignScheduler
import com.huanchengfly.tieba.post.utils.AutoSignSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun HomeAutoSignStatus(uid: String, onManualSign: () -> Unit, onSettings: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val enabled by context.dataStore.collectPreferenceAsState(booleanPreferencesKey("auto_sign"), false)
    val introSeen by context.dataStore.collectPreferenceAsState(autoSignIntroKey, false)
    val snapshot by remember(context, uid) { AutoSignDashboard.observe(context, uid) }
        .collectAsState(initial = AutoSignSnapshot(uid = uid, date = AutoSignScheduler.todayDateKey()))
    var intro by rememberSaveable(uid) { mutableStateOf(false) }
    var details by rememberSaveable(uid) { mutableStateOf(false) }
    var enabling by rememberSaveable(uid) { mutableStateOf(false) }
    HomeAutoSignCapsule(snapshot, enabled) {
        if (!introSeen && !enabled && !snapshot.isRunning) intro = true else details = true
    }
    if (intro) AutoSignEnableDialog(
        onDismiss = { intro = false },
        onEnable = {
            enabling = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { AutoSignScheduler.setEnabled(context, true) }
                    intro = false
                    details = true
                    context.toastShort(R.string.auto_sign_enabled_first_open)
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { context.toastShort(R.string.settings_save_error) }
                finally { enabling = false }
            }
        },
        onOnce = {
            scope.launch {
                context.dataStore.edit { it[autoSignIntroKey] = true }
                intro = false
                details = true
                onManualSign()
            }
        },
        enabling = enabling,
    )
    if (details) HomeSignDetails(snapshot, onDismiss = { details = false }, onManualSign = onManualSign, onSettings = { details = false; onSettings() })
}

@Composable
internal fun HomeAutoSignCapsule(snapshot: AutoSignSnapshot, enabled: Boolean, onClick: () -> Unit) {
    val colors = ExtendedTheme.colors
    val running = snapshot.isRunning
    val reducedMotion = LocalReducedMotion.current
    val phase = if (running && !reducedMotion) {
        rememberInfiniteTransition(label = "SignMarquee").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(MotionTokens.DurationSignMarquee, easing = MotionTokens.EasingLinear)),
            label = "SignMarqueePhase",
        )
    } else rememberUpdatedState(0f)
    val background = if (enabled || running) colors.primaryContainer else colors.chip
    val ink = if (enabled || running) colors.onPrimaryContainer else colors.text
    val description = stringResource(R.string.auto_sign_status_description)
    val status = stringResource(R.string.auto_sign_state_description, snapshot.signed, snapshot.pending, snapshot.failed)
    Box(
        Modifier.padding(end = 4.dp).width(152.dp).heightIn(min = 48.dp).clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description; stateDescription = status }
            .drawWithCache {
                val inset = 1.dp.toPx()
                val outline = Path().apply {
                    addRoundRect(RoundRect(Rect(inset, inset, size.width - inset, size.height - inset), CornerRadius(16.dp.toPx())))
                }
                val measure = PathMeasure().apply { setPath(outline, true) }
                val length = measure.length
                val segment = Path()
                onDrawWithContent {
                    drawContent()
                    if (running) {
                        drawPath(outline, colors.primary.copy(alpha = 0.18f), style = Stroke(1.5.dp.toPx()))
                        val start = phase.value * length
                        val end = start + length * 0.3f
                        segment.reset()
                        measure.getSegment(start, minOf(end, length), segment, true)
                        if (end > length) measure.getSegment(0f, end - length, segment, true)
                        drawPath(segment, colors.primary, style = Stroke(1.5.dp.toPx()))
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                stringResource(when {
                    running && snapshot.automatic -> R.string.auto_sign_running
                    running -> R.string.auto_sign_manual_running
                    snapshot.message.isNotBlank() || snapshot.failed > 0 -> R.string.auto_sign_needs_retry
                    enabled -> R.string.title_auto_sign
                    else -> R.string.auto_sign_status_title
                }),
                color = ink,
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.Medium,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.auto_sign_signed_count, snapshot.signed), color = ink, fontSize = 10.sp, lineHeight = 13.sp)
                Text(stringResource(R.string.auto_sign_pending_count, snapshot.pending), color = ink, fontSize = 10.sp, lineHeight = 13.sp)
                Text(stringResource(R.string.auto_sign_failed_count, snapshot.failed), color = if (snapshot.failed > 0) MaterialTheme.colors.error else ink, fontSize = 10.sp, lineHeight = 13.sp)
            }
        }
    }
}

@Composable
private fun HomeSignDetails(snapshot: AutoSignSnapshot, onDismiss: () -> Unit, onManualSign: () -> Unit, onSettings: () -> Unit) {
    val colors = ExtendedTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        backgroundColor = colors.card,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.auto_sign_status_title), Modifier.weight(1f), color = colors.text, style = MaterialTheme.typography.h6, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, stringResource(R.string.btn_close), tint = colors.textSecondary) }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SignTotal(snapshot.signed, stringResource(R.string.tip_signed), Icons.Rounded.CheckCircle, colors.primary, Modifier.weight(1f))
                    SignTotal(snapshot.pending, stringResource(R.string.auto_sign_pending_label), Icons.Rounded.Schedule, colors.textSecondary, Modifier.weight(1f))
                    SignTotal(snapshot.failed, stringResource(R.string.auto_sign_failed_label), Icons.Rounded.ErrorOutline, MaterialTheme.colors.error, Modifier.weight(1f))
                }
                Text(
                    when {
                        snapshot.phase == AutoSignPhase.WAITING -> stringResource(R.string.auto_sign_waiting_network)
                        snapshot.isRunning -> stringResource(if (snapshot.automatic) R.string.auto_sign_running else R.string.auto_sign_manual_running)
                        snapshot.message.isNotBlank() -> snapshot.message
                        snapshot.completed -> stringResource(R.string.auto_sign_finished)
                        else -> stringResource(R.string.auto_sign_counts_scope)
                    },
                    color = colors.textSecondary,
                    style = MaterialTheme.typography.body2,
                )
                Divider(color = colors.divider)
                AutoSignSettingRow()
            }
        },
        confirmButton = {
            Button(
                enabled = !snapshot.isRunning,
                onClick = onManualSign,
                shape = RoundedCornerShape(24.dp),
                elevation = null,
                colors = ButtonDefaults.buttonColors(backgroundColor = colors.primary, contentColor = colors.onPrimary),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(stringResource(if (snapshot.pending > 0 || snapshot.failed > 0 || snapshot.message.isNotBlank()) R.string.auto_sign_retry else R.string.auto_sign_start_now))
            }
        },
        dismissButton = { TextButton(onClick = onSettings) { Text(stringResource(R.string.title_settings)) } },
    )
}

@Composable
private fun SignTotal(count: Int, label: String, icon: ImageVector, tint: Color, modifier: Modifier) {
    val colors = ExtendedTheme.colors
    Surface(color = colors.chip, shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, null, Modifier.size(20.dp), tint = tint)
            Text(count.toString(), color = colors.text, style = MaterialTheme.typography.h6, fontWeight = FontWeight.SemiBold)
            Text(label, color = colors.textSecondary, style = MaterialTheme.typography.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
