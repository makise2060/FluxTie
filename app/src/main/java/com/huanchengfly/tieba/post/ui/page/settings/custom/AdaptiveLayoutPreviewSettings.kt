package com.huanchengfly.tieba.post.ui.page.settings.custom

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.putBoolean
import com.huanchengfly.tieba.post.putString
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberAdaptiveLargeScreenNav
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberAdaptiveThreadReplySingleColumn
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberAdaptiveThreadSplitMode
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.utils.FEED_DENSITY_AUTO
import com.huanchengfly.tieba.post.utils.FEED_DENSITY_GRID
import com.huanchengfly.tieba.post.utils.FEED_DENSITY_SINGLE
import com.huanchengfly.tieba.post.utils.KEY_ADAPTIVE_FEED_DENSITY
import com.huanchengfly.tieba.post.utils.KEY_ADAPTIVE_LARGE_SCREEN_NAV
import com.huanchengfly.tieba.post.utils.KEY_ADAPTIVE_SPLIT_ENABLED
import com.huanchengfly.tieba.post.utils.KEY_ADAPTIVE_THREAD_REPLY_SINGLE_COLUMN
import com.huanchengfly.tieba.post.utils.KEY_ADAPTIVE_THREAD_SPLIT_MODE
import com.huanchengfly.tieba.post.utils.LARGE_SCREEN_NAV_BOTTOM_DOCK
import com.huanchengfly.tieba.post.utils.LARGE_SCREEN_NAV_SIDE_RAIL
import com.huanchengfly.tieba.post.utils.THREAD_SPLIT_MODE_READING_COLUMN
import com.huanchengfly.tieba.post.utils.THREAD_SPLIT_MODE_SPLIT
import kotlinx.coroutines.launch

/**
 * 大屏与横屏布局可视化设置板块：
 * 使用迷你平板线框缩略图替代抽象文字说明，直观呈现各选项对真实排版的改变。
 */
@Composable
internal fun AdaptiveLayoutVisualSection() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val largeScreenNav = rememberAdaptiveLargeScreenNav()
    val threadSplitMode = rememberAdaptiveThreadSplitMode()
    val replySingleColumn = rememberAdaptiveThreadReplySingleColumn()
    val splitEnabled by context.dataStore.collectPreferenceAsState(
        booleanPreferencesKey(KEY_ADAPTIVE_SPLIT_ENABLED),
        true,
    )
    val feedDensity by context.dataStore.collectPreferenceAsState(
        stringPreferencesKey(KEY_ADAPTIVE_FEED_DENSITY),
        FEED_DENSITY_AUTO,
    )

    Column {
        SectionLabel(text = stringResource(R.string.settings_large_screen_section))
        AppearanceCard {
            // 1. 大屏导航样式：底部悬浮栏 vs 左侧边栏
            VisualOptionGroup(title = stringResource(R.string.settings_adaptive_nav_title)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VisualChoiceCard(
                        title = stringResource(R.string.adaptive_visual_nav_dock_label),
                        subtitle = stringResource(R.string.adaptive_visual_nav_dock_sub),
                        selected = largeScreenNav == LARGE_SCREEN_NAV_BOTTOM_DOCK,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                context.dataStore.putString(KEY_ADAPTIVE_LARGE_SCREEN_NAV, LARGE_SCREEN_NAV_BOTTOM_DOCK)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { accent, muted, bg ->
                        NavBottomDockDiagram(accent, muted, bg)
                    }
                    VisualChoiceCard(
                        title = stringResource(R.string.adaptive_visual_nav_rail_label),
                        subtitle = stringResource(R.string.adaptive_visual_nav_rail_sub),
                        selected = largeScreenNav == LARGE_SCREEN_NAV_SIDE_RAIL,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                context.dataStore.putString(KEY_ADAPTIVE_LARGE_SCREEN_NAV, LARGE_SCREEN_NAV_SIDE_RAIL)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { accent, muted, bg ->
                        NavSideRailDiagram(accent, muted, bg)
                    }
                }
            }

            CardDivider()

            // 2. 横屏看帖布局：三合一缩略图（分栏双列 / 分栏单列 / 居中单列）
            val isSplitTwoCol = threadSplitMode == THREAD_SPLIT_MODE_SPLIT && !replySingleColumn
            val isSplitOneCol = threadSplitMode == THREAD_SPLIT_MODE_SPLIT && replySingleColumn
            val isReadingSingle = threadSplitMode == THREAD_SPLIT_MODE_READING_COLUMN

            VisualOptionGroup(title = stringResource(R.string.settings_adaptive_thread_layout_title)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VisualChoiceCard(
                        title = stringResource(R.string.adaptive_visual_thread_split_two_label),
                        subtitle = stringResource(R.string.adaptive_visual_thread_split_two_sub),
                        selected = isSplitTwoCol,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                context.dataStore.putString(KEY_ADAPTIVE_THREAD_SPLIT_MODE, THREAD_SPLIT_MODE_SPLIT)
                                context.dataStore.putBoolean(KEY_ADAPTIVE_THREAD_REPLY_SINGLE_COLUMN, false)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { accent, muted, bg ->
                        ThreadSplitTwoColDiagram(accent, muted, bg)
                    }
                    VisualChoiceCard(
                        title = stringResource(R.string.adaptive_visual_thread_split_one_label),
                        subtitle = stringResource(R.string.adaptive_visual_thread_split_one_sub),
                        selected = isSplitOneCol,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                context.dataStore.putString(KEY_ADAPTIVE_THREAD_SPLIT_MODE, THREAD_SPLIT_MODE_SPLIT)
                                context.dataStore.putBoolean(KEY_ADAPTIVE_THREAD_REPLY_SINGLE_COLUMN, true)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { accent, muted, bg ->
                        ThreadSplitOneColDiagram(accent, muted, bg)
                    }
                    VisualChoiceCard(
                        title = stringResource(R.string.adaptive_visual_thread_single_label),
                        subtitle = stringResource(R.string.adaptive_visual_thread_single_sub),
                        selected = isReadingSingle,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                context.dataStore.putString(KEY_ADAPTIVE_THREAD_SPLIT_MODE, THREAD_SPLIT_MODE_READING_COLUMN)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { accent, muted, bg ->
                        SingleColumnDiagram(accent, muted, bg)
                    }
                }
            }

            CardDivider()

            // 3. 横屏信息流密度：自动 / 舒适单列 / 高密多列
            VisualOptionGroup(title = stringResource(R.string.settings_adaptive_feed_density_title)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VisualChoiceCard(
                        title = stringResource(R.string.adaptive_visual_feed_auto_label),
                        subtitle = stringResource(R.string.adaptive_visual_feed_auto_sub),
                        selected = feedDensity == FEED_DENSITY_AUTO,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                context.dataStore.putString(KEY_ADAPTIVE_FEED_DENSITY, FEED_DENSITY_AUTO)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { accent, muted, bg ->
                        WaterfallColumnsDiagram(columns = 3, accent = accent, muted = muted, bg = bg)
                    }
                    VisualChoiceCard(
                        title = stringResource(R.string.adaptive_visual_feed_single_label),
                        subtitle = stringResource(R.string.adaptive_visual_feed_single_sub),
                        selected = feedDensity == FEED_DENSITY_SINGLE,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                context.dataStore.putString(KEY_ADAPTIVE_FEED_DENSITY, FEED_DENSITY_SINGLE)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { accent, muted, bg ->
                        SingleColumnDiagram(accent, muted, bg)
                    }
                    VisualChoiceCard(
                        title = stringResource(R.string.adaptive_visual_feed_grid_label),
                        subtitle = stringResource(R.string.adaptive_visual_feed_grid_sub),
                        selected = feedDensity == FEED_DENSITY_GRID,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                context.dataStore.putString(KEY_ADAPTIVE_FEED_DENSITY, FEED_DENSITY_GRID)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { accent, muted, bg ->
                        WaterfallColumnsDiagram(columns = 4, accent = accent, muted = muted, bg = bg)
                    }
                }
            }

            CardDivider()

            // 4. 设置与私信双栏：带迷你双栏线框缩略图的开关行
            val colors = ExtendedTheme.colors
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Switch) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            context.dataStore.putBoolean(KEY_ADAPTIVE_SPLIT_ENABLED, !splitEnabled)
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MiniSplitBadgeDiagram(
                    active = splitEnabled,
                    modifier = Modifier.width(50.dp).height(34.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_adaptive_split_title),
                        color = colors.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = stringResource(R.string.settings_adaptive_split_summary),
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                    )
                }
                Switch(
                    checked = splitEnabled,
                    onCheckedChange = { next ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            context.dataStore.putBoolean(KEY_ADAPTIVE_SPLIT_ENABLED, next)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun VisualOptionGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            color = ExtendedTheme.colors.text,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        content()
    }
}

@Composable
private fun VisualChoiceCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    diagram: @Composable (accent: Color, muted: Color, screenBg: Color) -> Unit,
) {
    val colors = ExtendedTheme.colors
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.divider.copy(alpha = 0.55f),
        animationSpec = tween(MotionTokens.DurationFast),
        label = "VisualChoiceBorder",
    )
    val containerBg by animateColorAsState(
        targetValue = if (selected) {
            colors.primary.copy(alpha = if (colors.isNightMode) 0.14f else 0.08f)
        } else {
            colors.background.copy(alpha = 0.55f)
        },
        animationSpec = tween(MotionTokens.DurationFast),
        label = "VisualChoiceBg",
    )
    val accent = if (selected) colors.primary else colors.textSecondary.copy(alpha = 0.55f)
    val muted = if (selected) colors.primary.copy(alpha = 0.24f) else colors.divider.copy(alpha = 0.65f)
    val screenBg = colors.card

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(containerBg)
            .border(if (selected) 1.5.dp else 0.5.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.55f)
                .clip(RoundedCornerShape(10.dp))
                .background(screenBg)
                .border(0.5.dp, colors.divider.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                .padding(5.dp),
        ) {
            diagram(accent, muted, screenBg)
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(colors.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                color = if (selected) colors.primary else colors.text,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun WireBlock(color: Color, modifier: Modifier = Modifier, corner: Int = 4) {
    Box(modifier = modifier.clip(RoundedCornerShape(corner.dp)).background(color))
}

@Composable
private fun NavBottomDockDiagram(accent: Color, muted: Color, bg: Color) {
    Box(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxSize().padding(bottom = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                WireBlock(muted, Modifier.fillMaxWidth().weight(1.2f))
                WireBlock(muted, Modifier.fillMaxWidth().weight(0.8f))
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                WireBlock(muted, Modifier.fillMaxWidth().weight(0.75f))
                WireBlock(muted, Modifier.fillMaxWidth().weight(1.25f))
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                WireBlock(muted, Modifier.fillMaxWidth().weight(1.0f))
                WireBlock(muted, Modifier.fillMaxWidth().weight(1.0f))
            }
        }
        // 底部居中悬浮药丸 Dock
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.56f)
                .height(8.dp)
                .clip(CircleShape)
                .background(accent),
        )
    }
}

@Composable
private fun NavSideRailDiagram(accent: Color, muted: Color, bg: Color) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // 左侧导航竖栏
        Column(
            modifier = Modifier
                .width(12.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(accent.copy(alpha = 0.22f))
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WireBlock(accent, Modifier.size(6.dp), corner = 3)
            WireBlock(accent.copy(alpha = 0.45f), Modifier.size(5.dp), corner = 3)
            WireBlock(accent.copy(alpha = 0.45f), Modifier.size(5.dp), corner = 3)
        }
        Row(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                WireBlock(muted, Modifier.fillMaxWidth().weight(1.1f))
                WireBlock(muted, Modifier.fillMaxWidth().weight(0.9f))
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                WireBlock(muted, Modifier.fillMaxWidth().weight(0.8f))
                WireBlock(muted, Modifier.fillMaxWidth().weight(1.2f))
            }
        }
    }
}

@Composable
private fun ThreadSplitTwoColDiagram(accent: Color, muted: Color, bg: Color) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // 左 1/3 主楼
        Column(Modifier.weight(0.36f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            WireBlock(accent.copy(alpha = 0.72f), Modifier.fillMaxWidth().weight(1.4f))
            WireBlock(muted, Modifier.fillMaxWidth().weight(0.6f))
        }
        // 右 2/3 双列错落回复
        Row(Modifier.weight(0.64f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                WireBlock(muted, Modifier.fillMaxWidth().weight(0.9f))
                WireBlock(muted, Modifier.fillMaxWidth().weight(1.1f))
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                WireBlock(muted, Modifier.fillMaxWidth().weight(1.25f))
                WireBlock(muted, Modifier.fillMaxWidth().weight(0.75f))
            }
        }
    }
}

@Composable
private fun ThreadSplitOneColDiagram(accent: Color, muted: Color, bg: Color) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        // 左 1/2 主楼
        Column(Modifier.weight(0.48f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            WireBlock(accent.copy(alpha = 0.72f), Modifier.fillMaxWidth().weight(1.3f))
            WireBlock(muted, Modifier.fillMaxWidth().weight(0.7f))
        }
        // 右 1/2 单列回复
        Column(Modifier.weight(0.52f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            WireBlock(muted, Modifier.fillMaxWidth().weight(1f))
            WireBlock(muted, Modifier.fillMaxWidth().weight(1f))
            WireBlock(muted, Modifier.fillMaxWidth().weight(1f))
        }
    }
}

@Composable
private fun SingleColumnDiagram(accent: Color, muted: Color, bg: Color) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.fillMaxWidth(0.58f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            WireBlock(accent.copy(alpha = 0.65f), Modifier.fillMaxWidth().weight(1.1f))
            WireBlock(muted, Modifier.fillMaxWidth().weight(0.95f))
            WireBlock(muted, Modifier.fillMaxWidth().weight(0.95f))
        }
    }
}

@Composable
private fun WaterfallColumnsDiagram(columns: Int, accent: Color, muted: Color, bg: Color) {
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
    ) {
        for (col in 0 until columns) {
            val topWeight = when (col % 3) {
                0 -> 1.25f
                1 -> 0.8f
                else -> 1.05f
            }
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(2.5.dp),
            ) {
                WireBlock(if (col == 0) accent.copy(alpha = 0.65f) else muted, Modifier.fillMaxWidth().weight(topWeight), corner = 3)
                WireBlock(muted, Modifier.fillMaxWidth().weight(2.05f - topWeight), corner = 3)
            }
        }
    }
}

@Composable
private fun MiniSplitBadgeDiagram(
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val accent = if (active) colors.primary else colors.textSecondary.copy(alpha = 0.45f)
    val muted = if (active) colors.primary.copy(alpha = 0.22f) else colors.divider.copy(alpha = 0.55f)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(colors.background.copy(alpha = 0.75f))
            .border(1.dp, if (active) accent.copy(alpha = 0.7f) else colors.divider.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Column(Modifier.weight(0.38f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            WireBlock(accent, Modifier.fillMaxWidth().weight(1f), corner = 2)
            WireBlock(muted, Modifier.fillMaxWidth().weight(1f), corner = 2)
            WireBlock(muted, Modifier.fillMaxWidth().weight(1f), corner = 2)
        }
        WireBlock(muted, Modifier.weight(0.62f).fillMaxHeight(), corner = 3)
    }
}
