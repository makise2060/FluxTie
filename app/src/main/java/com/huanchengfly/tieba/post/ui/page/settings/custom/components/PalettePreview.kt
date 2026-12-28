package com.huanchengfly.tieba.post.ui.page.settings.custom.components

import android.util.LruCache
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
internal data class PaletteTones(val primary: Color, val secondary: Color, val tertiary: Color)

private data class PreviewKey(val seed: Color, val isNight: Boolean, val style: PaletteStyle, val isAmoled: Boolean)
private val previewCache = LruCache<PreviewKey, ColorScheme>(96)
private val previewDispatcher = Dispatchers.Default.limitedParallelism(2)

@Composable
internal fun palettePreview(
    seed: Color,
    isNight: Boolean,
    style: PaletteStyle,
    isAmoled: Boolean = false,
): PaletteTones? = palettePreviewScheme(seed, isNight, style, isAmoled)?.let {
    PaletteTones(it.primary, it.secondary, it.tertiary)
}

@Composable
internal fun palettePreviewScheme(
    seed: Color,
    isNight: Boolean,
    style: PaletteStyle,
    isAmoled: Boolean,
): ColorScheme? {
    val request = PreviewKey(seed, isNight, style, isAmoled)
    return key(request) {
        val scheme by produceState<ColorScheme?>(previewCache.get(request), request) {
            if (value == null) {
                value = withContext(previewDispatcher) {
                    previewCache.get(request) ?: dynamicColorScheme(
                        seedColor = seed,
                        isDark = isNight,
                        isAmoled = isAmoled && isNight,
                        style = style,
                    ).also { previewCache.put(request, it) }
                }
            }
        }
        scheme
    }
}

@Composable
internal fun PaletteSwatches(tones: PaletteTones) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(tones.primary, tones.secondary, tones.tertiary).forEach { color ->
            Box(Modifier.size(12.dp).clip(CircleShape).background(color))
        }
    }
}
