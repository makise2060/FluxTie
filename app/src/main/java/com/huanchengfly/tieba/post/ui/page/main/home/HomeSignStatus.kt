package com.huanchengfly.tieba.post.ui.page.main.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.huanchengfly.tieba.post.ui.page.settings.oksign.autoSignIntroKey
import com.huanchengfly.tieba.post.ui.widgets.compose.PageIconBadge
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AutoSignDashboard
import com.huanchengfly.tieba.post.utils.AutoSignPhase
import com.huanchengfly.tieba.post.utils.AutoSignScheduler
import com.huanchengfly.tieba.post.utils.AutoSignSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private val SignSuccessLight = Color(0xFF15803D)
private val SignSuccessDark = Color(0xFF4ADE80)
private val SignSuccessBgLight = Color(0xFFDCFCE7)
private val SignSuccessBgDark = Color(0x294ADE80)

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
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    context.toastShort(R.string.settings_save_error)
                } finally {
                    enabling = false
                }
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
    if (details) {
        HomeSignDetailsSheet(
            snapshot = snapshot,
            enabled = enabled,
            onDismiss = { details = false },
            onManualSign = onManualSign,
            onSettings = {
                details = false
                onSettings()
            },
        )
    }
}

@Composable
internal fun HomeAutoSignCapsule(
    snapshot: AutoSignSnapshot,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    val running = snapshot.isRunning
    val total = (snapshot.signed + snapshot.pending + snapshot.failed).coerceAtLeast(0)
    val finished = !running && total > 0 && snapshot.pending == 0
    val allSuccess = finished && snapshot.failed == 0 && snapshot.message.isBlank()
    val reducedMotion = LocalReducedMotion.current
    val successColor = if (colors.isNightMode) SignSuccessDark else SignSuccessLight
    val surfaceBase = if (colors.card == colors.background) colors.floorCard else colors.card

    val targetContainer = when {
        running -> colors.primaryContainer.copy(alpha = if (colors.isNightMode) 0.52f else 0.68f)
            .compositeOver(surfaceBase)
        else -> surfaceBase
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainer,
        animationSpec = if (reducedMotion) snap() else tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard),
        label = "SignCapsuleContainer",
    )

    val iconTint = when {
        running -> colors.primary
        finished -> successColor
        enabled -> colors.primary
        else -> colors.textSecondary
    }
    val iconVector = when {
        finished -> Icons.Rounded.CheckCircle
        else -> Icons.Rounded.EventAvailable
    }

    val description = stringResource(R.string.auto_sign_status_description)
    val status = stringResource(R.string.auto_sign_state_description, snapshot.signed, snapshot.pending, snapshot.failed)

    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(100))
            .background(containerColor)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                contentDescription = description
                stateDescription = status
            }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = iconTint,
            )
            SignProgressBlocks(
                signed = snapshot.signed,
                pending = snapshot.pending,
                failed = snapshot.failed,
                running = running,
                allSuccess = allSuccess,
                enabled = enabled,
                compact = true,
                modifier = Modifier
                    .width(44.dp)
                    .height(10.dp),
            )
        }
    }
}

internal data class RunningSignTrackLayout(
    val waveWidth: Float,
    val trackStart: Float,
    val pendingWidth: Float,
    val failWidth: Float,
)

internal fun computeRunningSignTrackLayout(
    width: Float,
    signed: Int,
    pending: Int,
    failed: Int,
    compact: Boolean,
    strokePx: Float,
    gapPx: Float,
): RunningSignTrackLayout {
    if (width <= 0f) return RunningSignTrackLayout(0f, 0f, 0f, 0f)
    val total = (signed + pending + failed).coerceAtLeast(0)
    val rawRatio = if (total > 0) signed.toFloat() / total else 0.65f
    val waveWidth = width * rawRatio.coerceIn(if (compact) 0.52f else 0.18f, 1f)
    val trackStart = (waveWidth + gapPx * 1.5f).coerceAtMost(width)
    val remaining = (width - trackStart).coerceAtLeast(0f)
    if (remaining <= strokePx) {
        return RunningSignTrackLayout(waveWidth, trackStart, 0f, 0f)
    }
    val failWidth = if (failed > 0 && total > 0) {
        val minFailWidth = minOf(strokePx * 2f, remaining)
        (width * (failed.toFloat() / total)).coerceIn(minFailWidth, remaining)
    } else 0f
    val pendingWidth = (remaining - failWidth - if (failWidth > 0f) gapPx else 0f).coerceAtLeast(0f)
    return RunningSignTrackLayout(waveWidth, trackStart, pendingWidth, failWidth)
}

@Composable
private fun SignProgressBlocks(
    signed: Int,
    pending: Int,
    failed: Int,
    running: Boolean,
    allSuccess: Boolean,
    enabled: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val successColor = if (colors.isNightMode) SignSuccessDark else SignSuccessLight
    val errorColor = MaterialTheme.colors.error
    val trackColor = colors.textSecondary.copy(alpha = if (colors.isNightMode) 0.22f else 0.16f)
    val signedColor = when {
        allSuccess -> successColor
        enabled || running || signed > 0 -> colors.primary
        else -> colors.textSecondary.copy(alpha = 0.65f)
    }

    val wavePhase = if (running && !reducedMotion) {
        rememberInfiniteTransition(label = "SignWave").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(MotionTokens.DurationSignWave, easing = MotionTokens.EasingLinear)
            ),
            label = "SignWavePhase",
        )
    } else {
        rememberUpdatedState(0f)
    }

    val wavePath = remember { Path() }
    val barThickness: Dp = if (compact) 5.dp else 9.dp
    val waveStroke: Dp = if (compact) 2.2.dp else 3.dp
    val waveAmplitude: Dp = if (compact) 2.2.dp else 3.6.dp
    val waveLength: Dp = if (compact) 11.dp else 16.dp
    val segmentGap: Dp = if (compact) 1.5.dp else 2.5.dp

    Canvas(modifier = modifier) {
        val total = (signed + pending + failed).coerceAtLeast(0)
        val width = size.width
        val height = size.height
        if (width <= 0f || height <= 0f) return@Canvas
        val centerY = height / 2f

        if (running) {
            val strokePx = waveStroke.toPx()
            val gapPx = segmentGap.toPx()
            val ampPx = waveAmplitude.toPx().coerceAtMost((height - strokePx) / 2f).coerceAtLeast(0f)
            val wlPx = waveLength.toPx().coerceAtLeast(1f)
            val layout = computeRunningSignTrackLayout(
                width = width,
                signed = signed,
                pending = pending,
                failed = failed,
                compact = compact,
                strokePx = strokePx,
                gapPx = gapPx,
            )
            val waveWidth = layout.waveWidth
            val trackStart = layout.trackStart
            val failWidth = layout.failWidth
            val pendingWidth = layout.pendingWidth

            // Remaining track on the right of the wave
            if (pendingWidth > 1f || failWidth > 1f) {
                val pillH = if (compact) 4.dp.toPx() else 6.dp.toPx()
                val pillTop = centerY - pillH / 2f
                val pillRadius = CornerRadius(pillH / 2f)
                if (pendingWidth > 1f) {
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(trackStart, pillTop),
                        size = Size(pendingWidth, pillH),
                        cornerRadius = pillRadius,
                    )
                }
                if (failWidth > 1f) {
                    val failLeft = width - failWidth
                    drawRoundRect(
                        color = errorColor,
                        topLeft = Offset(failLeft, pillTop),
                        size = Size(failWidth, pillH),
                        cornerRadius = pillRadius,
                    )
                }
            }

            // M3 Expressive continuous flowing sinusoidal wave
            val phaseRad = wavePhase.value * (2f * PI.toFloat())
            val pad = strokePx / 2f
            val usableEnd = (waveWidth - pad).coerceAtLeast(pad)
            wavePath.reset()
            var x = pad
            val step = 1.5f
            var first = true
            while (x <= usableEnd) {
                val y = centerY + sin((x / wlPx) * (2f * PI.toFloat()) - phaseRad) * ampPx
                if (first) {
                    wavePath.moveTo(x, y)
                    first = false
                } else {
                    wavePath.lineTo(x, y)
                }
                x += step
            }
            if (!first && usableEnd > pad) {
                val endY = centerY + sin((usableEnd / wlPx) * (2f * PI.toFloat()) - phaseRad) * ampPx
                wavePath.lineTo(usableEnd, endY)
            }
            clipRect(left = 0f, top = 0f, right = waveWidth, bottom = height) {
                drawPath(
                    path = wavePath,
                    color = colors.primary,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            return@Canvas
        }

        // Static segmented color blocks
        val barH = barThickness.toPx().coerceAtMost(height)
        val top = centerY - barH / 2f
        val radius = CornerRadius(barH / 2f)
        if (total == 0) {
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, top),
                size = Size(width, barH),
                cornerRadius = radius,
            )
            return@Canvas
        }

        val gapPx = segmentGap.toPx()
        val activeSegments = (if (signed > 0) 1 else 0) + (if (pending > 0) 1 else 0) + (if (failed > 0) 1 else 0)
        val totalGap = gapPx * (activeSegments - 1).coerceAtLeast(0)
        val avail = (width - totalGap).coerceAtLeast(0f)
        val minSeg = if (compact) 3.5.dp.toPx() else 6.dp.toPx()

        var signedW = if (signed > 0) (avail * signed / total).coerceAtLeast(minSeg) else 0f
        var pendingW = if (pending > 0) (avail * pending / total).coerceAtLeast(minSeg) else 0f
        var failedW = if (failed > 0) (avail * failed / total).coerceAtLeast(minSeg) else 0f
        val sumW = signedW + pendingW + failedW
        if (sumW > avail && sumW > 0f) {
            val scale = avail / sumW
            signedW *= scale
            pendingW *= scale
            failedW *= scale
        }

        var cursor = 0f
        if (signedW > 0f) {
            drawRoundRect(signedColor, Offset(cursor, top), Size(signedW, barH), radius)
            cursor += signedW + gapPx
        }
        if (pendingW > 0f) {
            drawRoundRect(trackColor, Offset(cursor, top), Size(pendingW, barH), radius)
            cursor += pendingW + gapPx
        }
        if (failedW > 0f) {
            drawRoundRect(errorColor, Offset(cursor, top), Size(failedW, barH), radius)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeSignDetailsSheet(
    snapshot: AutoSignSnapshot,
    enabled: Boolean,
    onDismiss: () -> Unit,
    onManualSign: () -> Unit,
    onSettings: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val successColor = if (colors.isNightMode) SignSuccessDark else SignSuccessLight
    val successBg = if (colors.isNightMode) SignSuccessBgDark else SignSuccessBgLight
    val errorColor = MaterialTheme.colors.error
    val errorBg = errorColor.copy(alpha = if (colors.isNightMode) 0.18f else 0.12f)
    val trackColor = colors.textSecondary.copy(alpha = if (colors.isNightMode) 0.28f else 0.22f)

    val total = (snapshot.signed + snapshot.pending + snapshot.failed).coerceAtLeast(0)
    val percent = if (total > 0) ((snapshot.signed * 100f) / total).roundToInt() else 0
    val remaining = snapshot.pending + snapshot.failed
    val finished = !snapshot.isRunning && total > 0 && snapshot.pending == 0
    val allSuccess = finished && snapshot.failed == 0 && snapshot.message.isBlank()
    val signedAccent = if (allSuccess) successColor else colors.primary

    val (badgeText, badgeBg, badgeFg) = when {
        snapshot.isRunning && snapshot.automatic -> Triple(stringResource(R.string.auto_sign_running), colors.primaryContainer, colors.onPrimaryContainer)
        snapshot.isRunning -> Triple(stringResource(R.string.auto_sign_manual_running), colors.primaryContainer, colors.onPrimaryContainer)
        allSuccess -> Triple(stringResource(R.string.auto_sign_completed_badge), successBg, successColor)
        finished -> Triple(stringResource(R.string.auto_sign_finished), colors.primaryContainer, colors.onPrimaryContainer)
        snapshot.message.isNotBlank() -> Triple(stringResource(R.string.auto_sign_needs_retry), errorBg, errorColor)
        enabled -> Triple(stringResource(R.string.auto_sign_pending_badge), colors.chip, colors.textSecondary)
        else -> Triple(stringResource(R.string.auto_sign_disabled_label), colors.chip, colors.textSecondary)
    }

    val hintMessage = when {
        snapshot.phase == AutoSignPhase.WAITING -> stringResource(R.string.auto_sign_waiting_network)
        snapshot.isRunning -> stringResource(if (snapshot.automatic) R.string.auto_sign_running else R.string.auto_sign_manual_running)
        snapshot.message.isNotBlank() -> snapshot.message
        finished && snapshot.failed > 0 -> stringResource(R.string.auto_sign_finished_partial_hint, snapshot.failed)
        allSuccess -> stringResource(R.string.auto_sign_finished)
        else -> stringResource(R.string.auto_sign_counts_scope)
    }
    val isErrorHint = !snapshot.isRunning && !finished && snapshot.message.isNotBlank()

    val config = LocalConfiguration.current
    val compactHeight = config.screenHeightDp < 680
    val maxSheetHeight = (config.screenHeightDp * 0.74f).coerceAtLeast(320f).dp
    val contentSpacing = if (compactHeight) 11.dp else 16.dp

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = 440.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.card,
        contentColor = colors.text,
        dragHandle = { BottomSheetDefaults.DragHandle(color = colors.textDisabled.copy(alpha = 0.45f)) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 4.dp, bottom = if (compactHeight) 14.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(contentSpacing),
        ) {
            // Header: Title + Status Badge + Settings Icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.auto_sign_status_title),
                        color = colors.text,
                        fontSize = if (compactHeight) 18.sp else 20.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(100),
                    ) {
                        Text(
                            text = badgeText,
                            color = badgeFg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(if (compactHeight) 36.dp else 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.floorCard)
                        .clickable(role = Role.Button, onClick = onSettings),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.title_settings),
                        modifier = Modifier.size(19.dp),
                        tint = colors.textSecondary,
                    )
                }
            }

            // Hero Progress Block: Big Number + Expressive Progress Bar + Single-Row Color Legend
            Column(verticalArrangement = Arrangement.spacedBy(if (compactHeight) 8.dp else 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = snapshot.signed.toString(),
                            color = colors.text,
                            fontSize = if (compactHeight) 28.sp else 34.sp,
                            lineHeight = if (compactHeight) 30.sp else 36.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(R.string.auto_sign_total_forums, total),
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 3.dp),
                        )
                    }
                    Text(
                        text = "$percent%",
                        color = signedAccent,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 2.dp),
                    )
                }

                SignProgressBlocks(
                    signed = snapshot.signed,
                    pending = snapshot.pending,
                    failed = snapshot.failed,
                    running = snapshot.isRunning,
                    allSuccess = allSuccess,
                    enabled = enabled,
                    compact = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (compactHeight) 11.dp else 14.dp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SignLegendItem(
                        color = signedAccent,
                        label = stringResource(R.string.tip_signed),
                        count = snapshot.signed,
                    )
                    SignLegendItem(
                        color = trackColor,
                        label = stringResource(R.string.auto_sign_pending_label),
                        count = snapshot.pending,
                    )
                    SignLegendItem(
                        color = if (snapshot.failed > 0) errorColor else trackColor,
                        label = stringResource(R.string.auto_sign_failed_label),
                        count = snapshot.failed,
                        highlightColor = if (snapshot.failed > 0) errorColor else colors.text,
                    )
                }
            }

            // Contextual Hint Banner
            Surface(
                color = if (isErrorHint) errorBg else colors.floorCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = hintMessage,
                    color = if (isErrorHint) errorColor else colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                )
            }

            // Compact Auto-Sign Switch Card
            CompactAutoSignToggleCard(enabled = enabled)

            // Full-Width Primary Action Button
            val actionLabel = when {
                snapshot.isRunning && snapshot.automatic -> stringResource(R.string.auto_sign_running)
                snapshot.isRunning -> stringResource(R.string.auto_sign_manual_running)
                finished && snapshot.failed > 0 -> stringResource(R.string.auto_sign_retry_failed_with_count, snapshot.failed)
                remaining > 0 && (snapshot.failed > 0 || snapshot.message.isNotBlank() || snapshot.signed > 0) ->
                    stringResource(R.string.auto_sign_retry_with_count, remaining)
                remaining > 0 -> stringResource(R.string.auto_sign_start_with_count, remaining)
                else -> stringResource(R.string.auto_sign_start_now)
            }
            Button(
                enabled = !snapshot.isRunning,
                onClick = onManualSign,
                shape = RoundedCornerShape(25.dp),
                elevation = null,
                colors = ButtonDefaults.buttonColors(
                    backgroundColor = colors.primary,
                    contentColor = colors.onPrimary,
                    disabledBackgroundColor = colors.chip,
                    disabledContentColor = colors.textSecondary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compactHeight) 44.dp else 50.dp),
            ) {
                Text(
                    text = actionLabel,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun SignLegendItem(
    color: Color,
    label: String,
    count: Int,
    highlightColor: Color = ExtendedTheme.colors.text,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color),
        )
        Text(
            text = label,
            color = ExtendedTheme.colors.textSecondary,
            fontSize = 13.sp,
        )
        Text(
            text = count.toString(),
            color = highlightColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun CompactAutoSignToggleCard(enabled: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = ExtendedTheme.colors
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

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.floorCard)
            .clickable(enabled = !saving, role = Role.Switch) {
                if (enabled) changeEnabled(false) else confirming = true
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PageIconBadge(icon = Icons.Rounded.EventAvailable, size = 38.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.title_auto_sign),
                color = colors.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    when {
                        enabled && !AccountUtil.isLoggedIn() -> R.string.auto_sign_enabled_after_login
                        enabled -> R.string.auto_sign_summary_compact_on
                        else -> R.string.auto_sign_summary_compact
                    }
                ),
                color = colors.textSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(4.dp))
        Switch(checked = enabled, onCheckedChange = null, enabled = !saving)
    }

    if (confirming) {
        AutoSignEnableDialog(
            onDismiss = { confirming = false },
            onEnable = { changeEnabled(true) },
            enabling = saving,
        )
    }
}
