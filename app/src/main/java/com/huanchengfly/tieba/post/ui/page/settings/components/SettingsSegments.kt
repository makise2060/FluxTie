package com.huanchengfly.tieba.post.ui.page.settings.components

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.huanchengfly.tieba.post.ui.widgets.compose.PageSegments
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun <T> SettingsSegments(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    pagerState: PagerState? = null,
) {
    if (options.isEmpty()) return
    val labels = options.map { label(it) }.toImmutableList()
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    PageSegments(
        labels = labels,
        selectedIndex = selectedIndex,
        onSelect = { index -> options.getOrNull(index)?.let(onSelect) },
        modifier = modifier,
        pagerState = pagerState,
    )
}
