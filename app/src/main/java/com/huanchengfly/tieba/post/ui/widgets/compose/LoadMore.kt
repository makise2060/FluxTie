package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.FractionalThreshold
import androidx.compose.material.MaterialTheme
import androidx.compose.material.ProvideTextStyle
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.loadMoreIndicator
import com.huanchengfly.tieba.post.ui.common.theme.compose.loadMoreIndicatorContent
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val LoadDistance = 70.dp

@OptIn(ExperimentalMaterialApi::class, FlowPreview::class)
@Composable
fun LoadMoreLayout(
    isLoading: Boolean,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    enableLoadMore: Boolean = true,
    loadEnd: Boolean = false,
    indicator: @Composable (Boolean, Boolean, Boolean) -> Unit = { loading, end, willLoad ->
        DefaultIndicator(
            isLoading = loading,
            loadEnd = end,
            willLoad = willLoad
        )
    },
    lazyListState: LazyListState? = null,
    staggeredGridState: LazyStaggeredGridState? = null,
    isEmpty: Boolean = (lazyListState?.layoutInfo?.totalItemsCount
        ?: staggeredGridState?.layoutInfo?.totalItemsCount
        ?: 0) == 0,
    preloadCount: Int = 3,
    // 指示器展开位:胶囊底边停在容器底缘之上该距离。
    // 容器底部有底栏/悬浮元素(回复栏、悬浮底栏胶囊)时传入其高度,胶囊即从底栏后滑出、停在其上沿;
    // 默认 70dp 保持无底栏页面(胶囊滑出后悬于底缘上方)的既有观感。
    indicatorBottomInset: Dp = LoadDistance,
    content: @Composable () -> Unit,
) {
    val loadDistance = with(LocalDensity.current) { LoadDistance.toPx() }
    val indicatorInsetPx = with(LocalDensity.current) { indicatorBottomInset.toPx() }

    val curOnLoadMore by rememberUpdatedState(newValue = onLoadMore)
    var lastTriggerTime by remember { mutableLongStateOf(0L) }
    var waitingStateReset by remember { mutableStateOf(false) }
    val loadMoreFlow = remember {
        MutableSharedFlow<Long>(
            extraBufferCapacity = 1,
            onBufferOverflow = BufferOverflow.DROP_LATEST
        )
    }
    val coroutineScope = rememberCoroutineScope()
    DisposableEffect(Unit) {
        val job = coroutineScope.launch {
            loadMoreFlow
                .sample(500)
                .collect {
                    curOnLoadMore()
                    waitingStateReset = true
                    lastTriggerTime = it
                }
        }

        onDispose { job.cancel() }
    }

    val canLoadMore = remember(enableLoadMore, loadEnd) { enableLoadMore && !loadEnd }
    val curIsEmpty by rememberUpdatedState(newValue = isEmpty)
    val curIsLoading by rememberUpdatedState(newValue = isLoading)
    val curCanLoadMore by rememberUpdatedState(newValue = canLoadMore)
    val curPreloadCount by rememberUpdatedState(newValue = preloadCount)

    // 处理列表 / 瀑布流滚动到底部时自动加载更多
    val curLazyListState by rememberUpdatedState(newValue = lazyListState)
    val curStaggeredGridState by rememberUpdatedState(newValue = staggeredGridState)
    LaunchedEffect(curLazyListState, curStaggeredGridState) {
        snapshotFlow {
            val shouldPreload =
                !curIsEmpty && !curIsLoading && curCanLoadMore && curPreloadCount > 0
            if (!shouldPreload) return@snapshotFlow false
            val listState = curLazyListState
            val gridState = curStaggeredGridState
            val listReady = listState != null && listState.layoutInfo.totalItemsCount > 0 &&
                (listState.firstVisibleItemIndex + listState.layoutInfo.visibleItemsInfo.size - 1 >=
                    listState.layoutInfo.totalItemsCount - curPreloadCount)
            val gridReady = gridState != null && gridState.layoutInfo.totalItemsCount > 0 &&
                ((gridState.layoutInfo.visibleItemsInfo.maxOfOrNull { it.index } ?: -1) >=
                    gridState.layoutInfo.totalItemsCount - curPreloadCount)
            listReady || gridReady
        }
            .distinctUntilChanged()
            .collect {
                if (it && !curIsLoading) {
                    coroutineScope.launch {
                        loadMoreFlow.emit(System.currentTimeMillis())
                    }
                }
            }
    }

    val swipeableState = rememberSwipeableState(false) { newValue ->
        if (newValue && !curIsLoading && curCanLoadMore) {
            val curTime = System.currentTimeMillis()
            coroutineScope.launch {
                loadMoreFlow.emit(curTime)
            }
            curTime - lastTriggerTime >= 500
        } else !newValue
    }

    val isStateReset by remember { derivedStateOf { abs(swipeableState.offset.value - loadDistance) < 1f } }
    LaunchedEffect(waitingStateReset, isStateReset) {
        if (waitingStateReset && isStateReset) {
            waitingStateReset = false
        }
    }

    LaunchedEffect(isLoading) { if (!isLoading) swipeableState.animateTo(isLoading) }

    Box(
        modifier = Modifier
            .nestedScroll(swipeableState.LoadPreDownPostUpNestedScrollConnection)
            .swipeable(
                state = swipeableState,
                anchors = mapOf(
                    loadDistance to false,
                    -loadDistance to true,
                ),
                thresholds = { _, _ -> FractionalThreshold(0.5f) },
                orientation = Orientation.Vertical,
                enabled = enableLoadMore && !waitingStateReset,
            )
            .fillMaxSize()
            .then(modifier)
    ) {
        content()

        Box(modifier = Modifier
            .align(Alignment.BottomCenter)
            .offset {
                // 指示器纵向位置按拉动进度在「隐藏位」与「展开位」之间线性过渡:
                // - 隐藏位固定为容器底缘之下 loadDistance(胶囊整体藏出底缘,底栏/屏幕底不会"截胡");
                // - 展开位为容器底缘之上 indicatorBottomInset(有底栏页面传入底栏高度,停在其上沿)。
                // 旧实现直接 1:1 平移(offset - inset):底部有底栏时隐藏位会"浮"进底栏后的可见区,
                // 拉动一开始胶囊就整体弹出(蹦跳),且最终停在过高处。
                val progress = ((loadDistance - swipeableState.offset.value) / (loadDistance * 2f))
                    .coerceIn(0f, 1f)
                val indicatorOffsetY = loadDistance + (-indicatorInsetPx - loadDistance) * progress
                IntOffset(0, indicatorOffsetY.roundToInt())
            }
        ) {
            if (enableLoadMore && swipeableState.offset.value != loadDistance) {
                indicator(isLoading, loadEnd, swipeableState.targetValue)
            }
        }
    }
}

@Composable
fun DefaultIndicator(
    isLoading: Boolean,
    loadEnd: Boolean,
    willLoad: Boolean,
    loadingText: String = stringResource(id = R.string.text_loading),
    loadEndText: String = stringResource(id = R.string.no_more),
    pullToLoadText: String = stringResource(id = R.string.pull_to_load),
    releaseToLoadText: String = stringResource(id = R.string.release_to_load),
) {
    val contentColor = ExtendedTheme.colors.loadMoreIndicatorContent
    Surface(
        elevation = 4.dp,
        shape = RoundedCornerShape(100),
        color = ExtendedTheme.colors.loadMoreIndicator,
        contentColor = contentColor
    ) {
        ProvideTextStyle(
            value = MaterialTheme.typography.body2.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        ) {
            Row(
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 14.dp, vertical = 9.dp)
                    .animateContentSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = contentColor
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = loadingText, modifier = Modifier.padding(horizontal = 4.dp))
                } else if (loadEnd) {
                    Text(text = loadEndText, modifier = Modifier.padding(horizontal = 4.dp))
                } else {
                    Text(
                        text = if (willLoad) releaseToLoadText else pullToLoadText,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

private val <T> SwipeableState<T>.LoadPreDownPostUpNestedScrollConnection: NestedScrollConnection
    get() = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            val delta = available.toFloat()
            return if (delta > 0 && source == NestedScrollSource.Drag && offset.value < maxBound) {
                performDrag(delta).toOffset()
            } else {
                Offset.Zero
            }
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource
        ): Offset {
            return if (source == NestedScrollSource.Drag) {
                performDrag(available.toFloat()).toOffset()
            } else {
                Offset.Zero
            }
        }

        override suspend fun onPreFling(available: Velocity): Velocity {
            val toFling = Offset(available.x, available.y).toFloat()
            return if (toFling > 0 && offset.value < maxBound) {
                performFling(velocity = toFling)
                // since we go to the anchor with tween settling, consume all for the best UX
                available
            } else {
                Velocity.Zero
            }
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            performFling(velocity = Offset(available.x, available.y).toFloat())
            return available
        }

        private fun Float.toOffset(): Offset = Offset(0f, this)

        private fun Offset.toFloat(): Float = this.y
    }