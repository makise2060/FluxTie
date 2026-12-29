package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import kotlinx.collections.immutable.ImmutableList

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
fun PageActionIcon(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = ExtendedTheme.colors
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(48.dp).clip(RoundedCornerShape(16.dp)).background(colors.card),
    ) { Icon(icon, description, Modifier.size(22.dp), tint = if (enabled) colors.text else colors.textDisabled) }
}

@Composable
fun PageSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onSearch: ((String) -> Unit)? = null,
) {
    val colors = ExtendedTheme.colors
    val keyboard = LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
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
            modifier = Modifier.onFocusChanged { focused = it.isFocused },
        ) { innerTextField ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Rounded.Search, null, Modifier.size(22.dp), tint = colors.textSecondary)
                Box(Modifier.weight(1f).padding(vertical = 12.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, color = colors.textSecondary, style = MaterialTheme.typography.body2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    innerTextField()
                }
                if (value.isNotEmpty()) IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.button_clear), Modifier.size(20.dp), tint = colors.textSecondary)
                }
            }
        }
    }
}

@Composable
fun PageSegments(labels: ImmutableList<String>, selectedIndex: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = ExtendedTheme.colors
    val reducedMotion = LocalReducedMotion.current
    Row(
        modifier.fillMaxWidth().selectableGroup().clip(RoundedCornerShape(28.dp)).background(colors.card).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val selected = selectedIndex == index
            val background by animateColorAsState(
                if (selected) colors.primaryContainer else Color.Transparent,
                animationSpec = if (reducedMotion) snap() else tween(MotionTokens.DurationFast, easing = MotionTokens.EasingStandard),
                label = "PageSegmentColor",
            )
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp).clip(RoundedCornerShape(24.dp)).background(background)
                    .selectable(selected, role = Role.Tab, onClick = { onSelect(index) }).padding(horizontal = 8.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (selected) colors.onPrimaryContainer else colors.textSecondary, style = MaterialTheme.typography.body2, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, textAlign = TextAlign.Center)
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
        shape = RoundedCornerShape(28.dp),
        containerColor = colors.card,
        icon = { PageIconBadge(icon, size = 48.dp) },
        title = { Text(title, color = colors.text, style = MaterialTheme.typography.h6, fontWeight = FontWeight.SemiBold) },
        text = { Text(message, color = colors.textSecondary, style = MaterialTheme.typography.body2) },
        confirmButton = { Button(onClick = onConfirm, enabled = !busy) { Text(confirmText) } },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.button_cancel), color = colors.textSecondary) } },
    )
}
