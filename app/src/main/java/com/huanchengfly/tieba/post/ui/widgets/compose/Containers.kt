package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth

/**
 * 语义化居中限宽容器：
 * 取代旧版按百分比缩窄（1280dp 平板上 0.75f 仍高达 960dp 超宽行长），
 * 改用固定语义上限 [maxWidth]（默认阅读列 680dp），
 * 手机竖屏（<600dp）与双栏左窗（~380dp）下保持 100% 满宽零回归。
 */
@Composable
fun Container(
    modifier: Modifier = Modifier,
    fluid: Boolean = false,
    maxWidth: Dp = ContentWidth.Reading,
    content: @Composable () -> Unit,
) {
    if (fluid) {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
        return
    }
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth(),
        ) {
            content()
        }
    }
}

/**
 * 整页/整列表级居中限宽外壳：
 * 适用于「我的」、设置子页、热榜、搜索结果、历史、收藏、聊天页等单列页面。
 */
@Composable
fun CenteredWidthBox(
    maxWidth: Dp,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopCenter,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = contentAlignment,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth(),
            content = content,
        )
    }
}
