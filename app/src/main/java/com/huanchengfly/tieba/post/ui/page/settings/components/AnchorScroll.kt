package com.huanchengfly.tieba.post.ui.page.settings.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier

/**
 * 搜索锚点定位：按分组/条目 itemKey 定位。
 * 列表滚动只负责把目标 item 预取进组合窗口（顺序表顺序对应真实 LazyListScope 声明顺序），
 * 精确滚动位置由目标组件上的 BringIntoViewRequester 决定，不使用固定滚动下标或硬编码延迟。
 */
internal suspend fun LazyListState.scrollToAnchor(anchor: String, orderedItemKeys: List<String>) {
    val index = orderedItemKeys.indexOf(anchor)
    if (anchor.isNotBlank() && index >= 0) {
        scrollToItem(index)
    }
}

@Composable
internal fun Modifier.settingsAnchor(key: String, anchor: String): Modifier {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(anchor, key) {
        if (key.isNotBlank() && key == anchor) {
            requester.bringIntoView()
        }
    }
    return this.then(Modifier.bringIntoViewRequester(requester))
}
