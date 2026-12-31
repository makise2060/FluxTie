package com.huanchengfly.tieba.post.ui.page.settings.custom

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.settings.components.settingsListContentPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PageActionIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.PageIconBadge
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import kotlin.math.roundToInt

@Composable
internal fun FontSizeSettings(initialScale: Float, saving: Boolean = false, onApply: (Float) -> Unit, onBack: () -> Unit) {
    val colors = ExtendedTheme.colors
    val originalPosition = FontScalePolicy.position(initialScale)
    var position by rememberSaveable(initialScale) { mutableIntStateOf(originalPosition) }
    val scale = FontScalePolicy.scale(position)
    val label = stringResource(when (position) {
        in 0..1 -> R.string.text_size_small
        in 2..3 -> R.string.text_size_little_small
        4 -> R.string.text_size_default
        in 5..6 -> R.string.text_size_little_large
        in 7..8 -> R.string.text_size_large
        else -> R.string.text_size_very_large
    })
    val percent = (scale * 100).roundToInt()
    BackHandler(saving) {}
    MyScaffold(
        backgroundColor = colors.background,
        topBar = { TitleCentredToolbar(title = { Text(stringResource(R.string.title_custom_font_size)) }, navigationIcon = { BackNavigationIcon(onBack) }) },
        bottomBar = {
            Surface(color = colors.card) {
                Box(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(stringResource(R.string.font_size_apply_summary), color = colors.textSecondary, style = MaterialTheme.typography.body2)
                        Button(onClick = { onApply(scale) }, enabled = !saving && position != originalPosition, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(if (saving) R.string.font_size_saving else R.string.font_size_apply))
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding), horizontalAlignment = Alignment.CenterHorizontally) {
            LazyColumn(Modifier.widthIn(max = 600.dp).fillMaxWidth(), contentPadding = settingsListContentPadding(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                item {
                    Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.card).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(label, color = colors.text, style = MaterialTheme.typography.h6)
                                Text(stringResource(R.string.font_size_percent, percent), color = colors.primary, style = MaterialTheme.typography.body1)
                            }
                            TextButton(onClick = { position = FontScalePolicy.DEFAULT_POSITION }, enabled = !saving && position != FontScalePolicy.DEFAULT_POSITION) { Text(stringResource(R.string.font_size_default)) }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PageActionIcon(Icons.Rounded.Remove, stringResource(R.string.font_size_decrease), { position-- }, enabled = !saving && position > 0)
                            val description = stringResource(R.string.font_size_adjust)
                            Slider(
                                value = position.toFloat(), onValueChange = { position = it.roundToInt() }, valueRange = 0f..FontScalePolicy.LAST_POSITION.toFloat(), steps = FontScalePolicy.LAST_POSITION - 1,
                                enabled = !saving, modifier = Modifier.weight(1f).semantics { contentDescription = description },
                                colors = SliderDefaults.colors(thumbColor = colors.primary, activeTrackColor = colors.primary, inactiveTrackColor = colors.divider),
                            )
                            PageActionIcon(Icons.Rounded.Add, stringResource(R.string.font_size_increase), { position++ }, enabled = !saving && position < FontScalePolicy.LAST_POSITION)
                        }
                    }
                }
                item {
                    val density = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                        Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(colors.card).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                PageIconBadge(Icons.Rounded.Forum)
                                Text(stringResource(R.string.font_size_preview_title), color = colors.text, style = MaterialTheme.typography.h6)
                            }
                            Text(stringResource(R.string.font_size_preview_body), color = colors.text, style = MaterialTheme.typography.body1)
                            Text(stringResource(R.string.font_size_preview_detail), color = colors.textSecondary, style = MaterialTheme.typography.caption)
                        }
                    }
                }
            }
        }
    }
}
