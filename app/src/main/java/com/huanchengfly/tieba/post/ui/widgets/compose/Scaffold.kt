package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.DismissValue
import androidx.compose.material.DrawerDefaults
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.FabPosition
import androidx.compose.material.MaterialTheme
import androidx.compose.material.LocalContentColor
import androidx.compose.material.Scaffold
import androidx.compose.material.ScaffoldState
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.SwipeToDismiss
import androidx.compose.material.SnackbarData
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.contentColorFor
import androidx.compose.material.rememberDismissState
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.feedback.FeedbackSurface
import com.huanchengfly.tieba.post.ui.feedback.FeedbackText

@OptIn(ExperimentalMaterialApi::class)
@Composable
private fun SwipeToDismissSnackbarHost(
    hostState: SnackbarHostState,
    bottomPadding: Dp = 0.dp,
) {
    val dismissState = rememberDismissState(
        confirmStateChange = { value ->
            if (value != DismissValue.Default) {
                hostState.currentSnackbarData?.dismiss()
                true
            } else {
                false
            }
        }
    )
    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue != DismissValue.Default) {
            dismissState.reset()
        }
    }
    // Material2 SwipeToDismiss 在 constraints.maxWidth == 0 时会以 0f 覆盖 Default 锚点，
    // 导致 SwipeableState.ensureInit 抛出 IllegalArgumentException（#74）。
    // 极窄分屏或布局过渡帧中可能出现 0 宽约束，此处仅在宽度有效时启用滑动关闭。
    val hostModifier = if (bottomPadding > 0.dp) {
        Modifier.navigationBarsPadding().padding(bottom = bottomPadding)
    } else {
        Modifier
    }
    BoxWithConstraints(modifier = hostModifier) {
        if (constraints.maxWidth > 0) {
            SwipeToDismiss(state = dismissState, background = {}) {
                SnackbarHost(hostState = hostState) { data ->
                    UnifiedFeedbackSnackbar(data)
                }
            }
        } else {
            SnackbarHost(hostState = hostState) { data ->
                UnifiedFeedbackSnackbar(data)
            }
        }
    }
}

@Composable
private fun UnifiedFeedbackSnackbar(data: SnackbarData) {
    FeedbackSurface(dark = ExtendedTheme.colors.isNightMode) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            FeedbackText(data.message, Modifier.weight(1f).padding(vertical = 12.dp))
            data.actionLabel?.let { label ->
                TextButton(
                    onClick = data::performAction,
                    colors = ButtonDefaults.textButtonColors(contentColor = LocalContentColor.current),
                ) {
                    Text(text = label, fontSize = 14.sp)
                }
            }
        }
    }
}

val LocalSnackbarHostState = compositionLocalOf<SnackbarHostState> { error("no scaffold here!") }

@Composable
fun MyScaffold(
    modifier: Modifier = Modifier,
    scaffoldState: ScaffoldState = rememberScaffoldState(),
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    snackbarBottomPadding: Dp = 0.dp,
    snackbarHost: @Composable (SnackbarHostState) -> Unit = {
        SwipeToDismissSnackbarHost(it, bottomPadding = snackbarBottomPadding)
    },
    floatingActionButton: @Composable () -> Unit = {},
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    isFloatingActionButtonDocked: Boolean = false,
    drawerContent: @Composable (ColumnScope.() -> Unit)? = null,
    drawerGesturesEnabled: Boolean = true,
    drawerShape: Shape = MaterialTheme.shapes.large,
    drawerElevation: Dp = DrawerDefaults.Elevation,
    drawerBackgroundColor: Color = MaterialTheme.colors.surface,
    drawerContentColor: Color = contentColorFor(drawerBackgroundColor),
    drawerScrimColor: Color = DrawerDefaults.scrimColor,
    backgroundColor: Color = MaterialTheme.colors.background,
    contentColor: Color = contentColorFor(backgroundColor),
    content: @Composable (PaddingValues) -> Unit
) {
    CompositionLocalProvider(LocalSnackbarHostState provides scaffoldState.snackbarHostState) {
        Scaffold(
            modifier,
            scaffoldState,
            topBar,
            bottomBar,
            snackbarHost,
            floatingActionButton,
            floatingActionButtonPosition,
            isFloatingActionButtonDocked,
            drawerContent,
            drawerGesturesEnabled,
            drawerShape,
            drawerElevation,
            drawerBackgroundColor,
            drawerContentColor,
            drawerScrimColor,
            backgroundColor,
            contentColor,
            content
        )
    }
}
