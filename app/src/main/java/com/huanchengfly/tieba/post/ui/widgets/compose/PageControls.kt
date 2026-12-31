package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import kotlinx.collections.immutable.ImmutableList
import kotlin.math.roundToInt

suspend fun PagerState.selectPage(index: Int, reducedMotion: Boolean) {
    if (reducedMotion) scrollToPage(index)
    else animateScrollToPage(index, animationSpec = tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard))
}

@Composable
fun PageIconBadge(icon: ImageVector, modifier: Modifier = Modifier, size: Dp = 40.dp, secondary: Boolean = false) {
    val colors = ExtendedTheme.colors
    Box(
        modifier.size(size).clip(RoundedCornerShape(12.dp))
            .background(if (secondary) colors.secondaryContainer else colors.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(size * 0.55f), tint = if (secondary) colors.onSecondaryContainer else colors.onPrimaryContainer)
    }
}

@Composable
fun PageActionIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
) {
    val colors = ExtendedTheme.colors
    val bgColor = if (active) colors.primaryContainer else colors.floorCard.copy(alpha = 0.72f)
    val tintColor = when {
        !enabled -> colors.textDisabled
        active -> colors.onPrimaryContainer
        else -> colors.text.copy(alpha = 0.85f)
    }
    Box(
        modifier = modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(bgColor)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, Modifier.size(20.dp), tint = tintColor) }
}

/**
 * 与看帖页右上角悬浮岛同源的顶栏胶囊容器：
 * 统一「我的收藏 / 浏览记录 / 离线帖子 / 表情包管理」等页面顶栏右侧按钮的视觉语言。
 */
@Composable
fun TopActionIsland(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = ExtendedTheme.colors
    val bgColor = colors.card.copy(alpha = if (colors.isNightMode) 0.90f else 0.95f)
    val borderColor = colors.divider.copy(alpha = if (colors.isNightMode) 0.45f else 0.65f)
    val ambient = Color.Black.copy(alpha = if (colors.isNightMode) 0.28f else 0.10f)
    val spot = Color.Black.copy(alpha = if (colors.isNightMode) 0.38f else 0.16f)
    Row(
        modifier = modifier
            .height(42.dp)
            .shadow(elevation = 4.dp, shape = CircleShape, ambientColor = ambient, spotColor = spot)
            .clip(CircleShape)
            .background(bgColor)
            .border(0.5.dp, borderColor, CircleShape)
            .padding(horizontal = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}

@Composable
fun TopActionIslandButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
) {
    val colors = ExtendedTheme.colors
    val tintColor = when {
        !enabled -> colors.textDisabled
        active -> colors.onPrimaryContainer
        else -> colors.text
    }
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .then(if (active) Modifier.background(colors.primaryContainer) else Modifier)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, Modifier.size(20.dp), tint = tintColor)
    }
}

@Composable
fun CollapsibleSearchBar(
    expanded: Boolean,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidth: Dp = 560.dp,
) {
    val reducedMotion = LocalReducedMotion.current
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(expanded) {
        if (expanded) {
            runCatching { focusRequester.requestFocus() }
        } else {
            keyboard?.hide()
        }
    }
    AnimatedVisibility(
        visible = expanded,
        enter = if (reducedMotion) EnterTransition.None else {
            expandVertically(tween(MotionTokens.DurationFast, easing = MotionTokens.EasingEnter)) +
                fadeIn(tween(MotionTokens.DurationFast, easing = MotionTokens.EasingEnter))
        },
        exit = if (reducedMotion) ExitTransition.None else {
            shrinkVertically(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)) +
                fadeOut(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit))
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            PageSearchField(
                value = value,
                onValueChange = onValueChange,
                placeholder = placeholder,
                onTrailingClose = onClose,
                focusRequester = focusRequester,
                modifier = Modifier.widthIn(max = maxWidth).fillMaxWidth(),
            )
        }
    }
}

@Composable
fun PageSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: ((String) -> Unit)? = null,
    onTrailingClose: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
) {
    val colors = ExtendedTheme.colors
    val keyboard = LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.card,
        border = if (focused) BorderStroke(1.dp, colors.primary) else null,
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.body1.copy(color = colors.text),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch?.invoke(value); keyboard?.hide() }),
            modifier = Modifier
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .onFocusChanged { focused = it.isFocused },
        ) { innerTextField ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Rounded.Search, null, Modifier.size(20.dp), tint = colors.textSecondary)
                Box(Modifier.weight(1f).padding(vertical = 8.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, color = colors.textSecondary, style = MaterialTheme.typography.body2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    innerTextField()
                }
                if (value.isNotEmpty() || onTrailingClose != null) {
                    IconButton(onClick = {
                        if (value.isNotEmpty()) onValueChange("")
                        else onTrailingClose?.invoke()
                    }) {
                        Icon(
                            Icons.Rounded.Close,
                            stringResource(if (value.isNotEmpty()) R.string.button_clear else R.string.btn_close),
                            Modifier.size(18.dp),
                            tint = colors.textSecondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PageSegments(
    labels: ImmutableList<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    pagerState: PagerState? = null,
) {
    if (labels.isEmpty()) return
    val colors = ExtendedTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val surface = if (colors.card == colors.background) colors.floorCard else colors.card
    val lastIndex = (labels.size - 1).coerceAtLeast(0)
    val safeSelected = selectedIndex.coerceIn(0, lastIndex)

    var isDragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(safeSelected.toFloat()) }
    var lastHapticIndex by remember { mutableStateOf(safeSelected) }
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestSelected by rememberUpdatedState(safeSelected)
    val latestPagerState by rememberUpdatedState(pagerState)

    val animatedIndex by animateFloatAsState(
        targetValue = safeSelected.toFloat(),
        animationSpec = if (reducedMotion) snap() else spring(dampingRatio = 0.85f, stiffness = 520f),
        label = "PageSegmentSlide",
    )

    val indicatorPosition = when {
        isDragging -> dragPos
        pagerState != null -> (pagerState.currentPage + pagerState.currentPageOffsetFraction)
            .coerceIn(0f, lastIndex.toFloat())
        else -> animatedIndex
    }
    val visualActiveIndex = indicatorPosition.roundToInt().coerceIn(0, lastIndex)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .selectableGroup()
            .clip(RoundedCornerShape(100))
            .background(surface)
            .padding(3.dp),
    ) {
        val segmentWidth = maxWidth / labels.size
        val segmentWidthPx = with(density) { segmentWidth.toPx() }.coerceAtLeast(1f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .pointerInput(labels.size, segmentWidthPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val current = latestPagerState?.let {
                                (it.currentPage + it.currentPageOffsetFraction).coerceIn(0f, lastIndex.toFloat())
                            } ?: latestSelected.toFloat()
                            val hit = (offset.x / segmentWidthPx).toInt().coerceIn(0, lastIndex)
                            dragPos = if (kotlin.math.abs(hit - current) <= 0.6f) current else hit.toFloat()
                            lastHapticIndex = dragPos.roundToInt().coerceIn(0, lastIndex)
                            isDragging = true
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            dragPos = (dragPos + dragAmount / segmentWidthPx).coerceIn(0f, lastIndex.toFloat())
                            val rounded = dragPos.roundToInt().coerceIn(0, lastIndex)
                            if (rounded != lastHapticIndex) {
                                lastHapticIndex = rounded
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = {
                            val target = dragPos.roundToInt().coerceIn(0, lastIndex)
                            isDragging = false
                            latestOnSelect(target)
                        },
                        onDragCancel = {
                            isDragging = false
                        },
                    )
                },
        ) {
            // Sliding pill indicator
            Box(
                modifier = Modifier
                    .offset { IntOffset((indicatorPosition * segmentWidthPx).roundToInt(), 0) }
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(100))
                    .background(colors.primaryContainer),
            )
            // Interactive labels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                labels.forEachIndexed { index, label ->
                    val selected = visualActiveIndex == index
                    val textColor by animateColorAsState(
                        targetValue = if (selected) colors.onPrimaryContainer else colors.textSecondary,
                        animationSpec = if (reducedMotion) snap() else tween(MotionTokens.DurationFast, easing = MotionTokens.EasingStandard),
                        label = "PageSegmentTextColor",
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(100))
                            .selectable(
                                selected = safeSelected == index,
                                role = Role.Tab,
                                onClick = { onSelect(index) },
                            )
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            color = textColor,
                            style = MaterialTheme.typography.body2,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PageMenuItem(icon: ImageVector, text: String, onClick: () -> Unit, enabled: Boolean = true, destructive: Boolean = false) {
    val colors = ExtendedTheme.colors
    val ink = when { !enabled -> colors.textDisabled; destructive -> MaterialTheme.colors.error; else -> colors.text }
    DropdownMenuItem(onClick = onClick, enabled = enabled) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, Modifier.size(22.dp), tint = ink)
            Text(text, color = ink, style = MaterialTheme.typography.body2)
        }
    }
}

@Composable
fun PageFilterChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val colors = ExtendedTheme.colors
    val ink = if (selected) colors.onPrimaryContainer else colors.textSecondary
    Row(modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(24.dp)).background(if (selected) colors.primaryContainer else colors.card).selectable(selected, role = Role.RadioButton, onClick = onClick).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (icon != null) Icon(icon, null, Modifier.size(18.dp), tint = ink)
        Text(text, color = ink, style = MaterialTheme.typography.body2, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}

@Composable
fun PageConfirmDialog(
    title: String,
    message: String,
    icon: ImageVector,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    busy: Boolean = false,
) {
    val colors = ExtendedTheme.colors
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = 460.dp).fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        containerColor = colors.card,
        icon = { PageIconBadge(icon, size = 48.dp) },
        title = { Text(title, color = colors.text, style = MaterialTheme.typography.h6, fontWeight = FontWeight.SemiBold) },
        text = { Text(message, color = colors.textSecondary, style = MaterialTheme.typography.body2) },
        confirmButton = { Button(onClick = onConfirm, enabled = !busy) { Text(confirmText) } },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.button_cancel), color = colors.textSecondary) } },
    )
}
