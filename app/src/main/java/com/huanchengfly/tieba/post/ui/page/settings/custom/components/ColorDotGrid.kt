package com.huanchengfly.tieba.post.ui.page.settings.custom.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.settings.custom.SeedPresets
import com.huanchengfly.tieba.post.utils.parseColorHexOrNull
import com.materialkolor.PaletteStyle

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ColorDotGrid(
    currentSeedHex: String,
    dynamicSelected: Boolean,
    showFollowSystem: Boolean,
    isNight: Boolean,
    isAmoled: Boolean,
    schemeVariant: PaletteStyle,
    customColors: List<String>,
    onSelectFollowSystem: () -> Unit,
    onSelectColor: (String) -> Unit,
    onAddColor: () -> Unit,
    onDeleteColor: (String) -> Unit,
) {
    val currentArgb = remember(currentSeedHex) { parseColorHexOrNull(currentSeedHex) }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(16.dp),
    ) {
        if (showFollowSystem) {
            ColorDot(
                label = stringResource(R.string.title_seed_follow_system),
                checked = dynamicSelected,
                onClick = onSelectFollowSystem,
            ) { Icon(Icons.Rounded.Colorize, contentDescription = null, modifier = Modifier.size(22.dp)) }
        }
        SeedPresets.forEach { preset ->
            SeedColorDot(
                seedHex = preset.hex,
                label = stringResource(preset.nameRes),
                isNight = isNight,
                isAmoled = isAmoled,
                style = schemeVariant,
                checked = !dynamicSelected && currentArgb == parseColorHexOrNull(preset.hex),
                onClick = { onSelectColor(preset.hex) },
            )
        }
        if (!dynamicSelected && currentArgb != null &&
            SeedPresets.none { parseColorHexOrNull(it.hex) == currentArgb } &&
            customColors.none { parseColorHexOrNull(it) == currentArgb }
        ) {
            SeedColorDot(currentSeedHex, currentSeedHex, isNight, isAmoled, schemeVariant, checked = true,
                onClick = { onSelectColor(currentSeedHex) })
        }
        customColors.forEach { hex ->
            SeedColorDot(
                seedHex = hex,
                label = hex,
                isNight = isNight,
                isAmoled = isAmoled,
                style = schemeVariant,
                checked = !dynamicSelected && currentArgb == parseColorHexOrNull(hex),
                onClick = { onSelectColor(hex) },
                onDelete = { onDeleteColor(hex) },
            )
        }
        ColorDot(label = stringResource(R.string.desc_add_custom_color), onClick = onAddColor) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
private fun SeedColorDot(
    seedHex: String,
    label: String,
    isNight: Boolean,
    isAmoled: Boolean,
    style: PaletteStyle,
    checked: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val seed = remember(seedHex) { Color(parseColorHexOrNull(seedHex) ?: 0xFF2196F3.toInt()) }
    val tones = palettePreview(seed, isNight, style, isAmoled) ?: PaletteTones(seed, seed, seed)
    ColorDot(label, onClick, checked, onDelete) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxHeight().background(tones.primary))
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Box(Modifier.fillMaxWidth().weight(1f).background(tones.secondary))
                Box(Modifier.fillMaxWidth().weight(1f).background(tones.tertiary))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ColorDot(
    label: String,
    onClick: () -> Unit,
    checked: Boolean? = null,
    onDelete: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val isSelected = checked == true
    Box(
        modifier = Modifier.size(48.dp)
            .clip(CircleShape)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) ExtendedTheme.colors.primary else ExtendedTheme.colors.divider,
                shape = CircleShape,
            )
            .combinedClickable(
                role = if (checked == null) Role.Button else Role.RadioButton,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
                onLongClickLabel = if (onDelete != null) stringResource(R.string.title_delete) else null,
                onLongClick = onDelete?.let { delete ->
                    {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        delete()
                    }
                },
            )
            .semantics {
                contentDescription = label
                if (checked != null) selected = checked
            }
            .padding(if (isSelected) 4.dp else 1.dp)
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        content()
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.7f)).padding(4.dp),
            )
        }
    }
}
