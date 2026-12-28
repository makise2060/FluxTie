package com.huanchengfly.tieba.post.ui.page.settings.custom.components

import androidx.annotation.StringRes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.materialkolor.PaletteStyle
import kotlinx.coroutines.launch

@Composable
internal fun PaletteStylePicker(
    styles: Map<PaletteStyle, Int>,
    applied: PaletteStyle,
    seed: Color,
    isNight: Boolean,
    isAmoled: Boolean,
    saving: Boolean,
    onApply: (PaletteStyle) -> Unit,
) {
    val options = styles.keys.toList()
    val pager = rememberPagerState(initialPage = options.indexOf(applied).coerceAtLeast(0)) { options.size }
    val candidate = options[pager.settledPage]
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    fun moveTo(page: Int) = scope.launch {
        val target = page.coerceIn(options.indices)
        if (reducedMotion) pager.scrollToPage(target) else pager.animateScrollToPage(
            target,
            animationSpec = tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard),
        )
    }

    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 8.dp,
            userScrollEnabled = !saving,
            modifier = Modifier.fillMaxWidth(),
        ) { index ->
            val style = options[index]
            PaletteSample(seed, isNight, isAmoled, style, styles.getValue(style), applied == style)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(enabled = !saving && pager.canScrollBackward, onClick = { moveTo(pager.currentPage - 1) }) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = stringResource(R.string.palette_previous_style))
            }
            Text(
                stringResource(R.string.palette_style_position, pager.currentPage + 1, options.size),
                style = MaterialTheme.typography.caption,
                color = ExtendedTheme.colors.textSecondary,
            )
            IconButton(enabled = !saving && pager.canScrollForward, onClick = { moveTo(pager.currentPage + 1) }) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(R.string.palette_next_style))
            }
        }
        Button(
            enabled = !saving && !pager.isScrollInProgress && candidate != applied,
            onClick = { onApply(candidate) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 48.dp),
            shape = RoundedCornerShape(24.dp),
            elevation = null,
        ) { Text(stringResource(if (candidate == applied) R.string.palette_style_current else R.string.palette_style_apply)) }
    }
}

@Composable
private fun PaletteSample(seed: Color, night: Boolean, amoled: Boolean, style: PaletteStyle, @StringRes title: Int, applied: Boolean) {
    val scheme = palettePreviewScheme(seed, night, style, amoled)
    val theme = ExtendedTheme.colors
    val surface = scheme?.surface ?: theme.background
    val text = scheme?.onSurface ?: theme.text
    val muted = scheme?.onSurfaceVariant ?: theme.textSecondary
    val primary = scheme?.primary ?: theme.primary
    val container = scheme?.primaryContainer ?: theme.primaryContainer
    val onContainer = scheme?.onPrimaryContainer ?: theme.onPrimaryContainer
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(surface).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(title), Modifier.weight(1f), color = text, fontWeight = FontWeight.SemiBold)
            Text(
                stringResource(if (applied) R.string.palette_style_current else R.string.palette_style_preview),
                color = muted,
                style = MaterialTheme.typography.caption,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(container).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(primary))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.palette_sample_title), color = onContainer, style = MaterialTheme.typography.body2)
                Box(Modifier.fillMaxWidth(0.66f).height(4.dp).clip(CircleShape).background(onContainer.copy(alpha = 0.32f)))
            }
            PaletteSwatches(PaletteTones(primary, scheme?.secondary ?: theme.accent, scheme?.tertiary ?: theme.accent))
        }
    }
}
