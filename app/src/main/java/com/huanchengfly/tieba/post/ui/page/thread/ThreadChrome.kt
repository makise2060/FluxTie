package com.huanchengfly.tieba.post.ui.page.thread

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Face6
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIslandButton
import com.huanchengfly.tieba.post.utils.compose.calcStatusBarColor

internal class ThreadChromeScroll(private val hideAfter: Float, private val showAfter: Float) {
    var hidden by mutableStateOf(false)
        private set
    private var travel = 0f

    fun show() {
        hidden = false
        travel = 0f
    }

    fun onDrag(delta: Float, atStart: Boolean) {
        if (atStart && delta > 0f) {
            hidden = false
            travel = 0f
            return
        }
        val towardsToggle = if (hidden) delta else -delta
        if (towardsToggle <= 0f) {
            if (towardsToggle < 0f) travel = 0f
            return
        }
        travel += towardsToggle
        if (travel >= if (hidden) showAfter else hideAfter) {
            hidden = !hidden
            travel = 0f
        }
    }
}

internal class ThreadChrome(val visible: Boolean, val scroll: NestedScrollConnection)

@Composable
internal fun rememberScrollChrome(
    canScrollBackward: () -> Boolean,
    pinned: Boolean = false,
    hideThresholdDp: androidx.compose.ui.unit.Dp = 24.dp,
    showThresholdDp: androidx.compose.ui.unit.Dp = 12.dp,
    onHide: (() -> Unit)? = null,
): ThreadChrome {
    val density = LocalDensity.current
    val gesture = remember(density, hideThresholdDp, showThresholdDp) {
        with(density) { ThreadChromeScroll(hideThresholdDp.toPx(), showThresholdDp.toPx()) }
    }
    val context = LocalContext.current
    val accessibility = remember(context) {
        context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    }
    var touchExploration by remember(accessibility) { mutableStateOf(accessibility.isTouchExplorationEnabled) }
    DisposableEffect(accessibility) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { touchExploration = it }
        accessibility.addTouchExplorationStateChangeListener(listener)
        onDispose { accessibility.removeTouchExplorationStateChangeListener(listener) }
    }
    val keepVisible = pinned || touchExploration
    val latestPinned = rememberUpdatedState(keepVisible)
    val latestCanScrollBackward = rememberUpdatedState(canScrollBackward)
    val latestOnHide = rememberUpdatedState(onHide)
    val scroll = remember(gesture) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && !latestPinned.value) {
                    val canBack = latestCanScrollBackward.value()
                    if (available.y != 0f || !canBack) {
                        val wasHidden = gesture.hidden
                        gesture.onDrag(available.y, atStart = !canBack)
                        if (!wasHidden && gesture.hidden) {
                            latestOnHide.value?.invoke()
                        }
                    }
                }
                return Offset.Zero
            }
        }
    }
    return ThreadChrome(keepVisible || !gesture.hidden, scroll)
}

@Composable
internal fun rememberThreadChrome(listState: LazyListState, pinned: Boolean): ThreadChrome =
    rememberScrollChrome(
        canScrollBackward = { listState.canScrollBackward },
        pinned = pinned,
        hideThresholdDp = 20.dp,
        showThresholdDp = 12.dp,
    )

@Composable
internal fun CollapsibleThreadToolbar(visible: Boolean, content: @Composable () -> Unit) {
    Column {
        Spacer(
            Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
                .background(ExtendedTheme.colors.topBar.calcStatusBarColor())
        )
        AnimatedVisibility(
            visible = visible,
            enter = expandVertically(tween(MotionTokens.DurationFast, easing = MotionTokens.EasingEnter), expandFrom = Alignment.Top),
            exit = shrinkVertically(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit), shrinkTowards = Alignment.Top),
        ) { content() }
    }
}

@Composable
internal fun ThreadReplyControls(
    sortType: Int,
    seeLz: Boolean,
    enabled: Boolean,
    sortMenuOpen: Boolean,
    onSortMenuChange: (Boolean) -> Unit,
    onFilter: (Int, Boolean) -> Unit,
    inIsland: Boolean = false,
) {
    val hot = ThreadSortType.SORT_TYPE_HOT
    val asc = ThreadSortType.SORT_TYPE_DEFAULT
    val desc = ThreadSortType.SORT_TYPE_DESC
    val sortLabel = stringResource(when (sortType) {
        hot -> R.string.title_hot_sort
        desc -> R.string.title_desc
        else -> R.string.title_asc
    })
    Box {
        if (inIsland) {
            TopActionIslandButton(
                icon = Icons.AutoMirrored.Rounded.Sort,
                description = stringResource(R.string.thread_current_sort, sortLabel),
                onClick = { onSortMenuChange(true) },
                enabled = enabled,
            )
        } else {
            IconButton(onClick = { onSortMenuChange(true) }, enabled = enabled) {
                Icon(Icons.AutoMirrored.Rounded.Sort, stringResource(R.string.thread_current_sort, sortLabel))
            }
        }
        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { onSortMenuChange(false) }) {
            listOf(hot to R.string.title_hot_sort, asc to R.string.title_asc, desc to R.string.title_desc)
                .forEach { (value, label) ->
                    DropdownMenuItem(
                        modifier = Modifier.semantics { selected = value == sortType },
                        onClick = {
                            onSortMenuChange(false)
                            onFilter(value, seeLz)
                        },
                    ) {
                        Text(stringResource(label), fontWeight = if (value == sortType) FontWeight.Bold else FontWeight.Normal)
                    }
                }
        }
    }
    if (inIsland) {
        TopActionIslandButton(
            icon = Icons.Rounded.Face6,
            description = stringResource(R.string.title_see_lz),
            onClick = { onFilter(sortType, !seeLz) },
            enabled = enabled,
            active = seeLz,
            modifier = Modifier.semantics { selected = seeLz },
        )
    } else {
        IconButton(
            onClick = { onFilter(sortType, !seeLz) },
            enabled = enabled,
            modifier = Modifier.semantics { selected = seeLz },
        ) {
            Icon(
                Icons.Rounded.Face6,
                contentDescription = stringResource(R.string.title_see_lz),
                tint = if (seeLz) ExtendedTheme.colors.primary else ExtendedTheme.colors.textSecondary,
            )
        }
    }
}
