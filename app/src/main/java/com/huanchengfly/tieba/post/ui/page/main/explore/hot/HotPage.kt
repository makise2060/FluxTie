package com.huanchengfly.tieba.post.ui.page.main.explore.hot

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed as staggeredItemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.layout.ContentScale
import com.github.panpf.sketch.compose.AsyncImage
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.RankedForum
import com.huanchengfly.tieba.post.api.models.RankedThread
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.hiltViewModel
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.feedback.AppFeedback
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HotTopicListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.TopicDetailPageDestination
import androidx.compose.foundation.layout.widthIn
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.page.main.adaptive.AdaptiveFeedLayout
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberOpenFeedThread
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.RankBadge
import com.huanchengfly.tieba.post.ui.widgets.compose.TopicHorizontalCard
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.LocalReadThreadIds
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.widget.HotWidgetContent
import com.huanchengfly.tieba.post.widget.HotWidgetEntry
import com.ramcosta.composedestinations.annotation.Destination
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toPersistentList

internal enum class ThreadMetric(val code: String, @StringRes val label: Int) {
    Views("thread_uv_num", R.string.hot_rank_most_views),
    Likes("thread_agree_num", R.string.hot_rank_most_likes),
}

internal enum class ForumMetric(val code: String, @StringRes val label: Int) {
    Followers("forum_like_num", R.string.hot_rank_most_followers),
    Posts("forum_post_num", R.string.hot_rank_most_posts),
    Answers("forum_thread_qa_avg_time", R.string.hot_rank_fastest_answers),
    Views("forum_thread_view", R.string.hot_rank_popular_forums),
}

private const val DEFAULT_VISIBLE_THREADS = 5
private const val DEFAULT_VISIBLE_FORUMS = 5

@Composable
private fun hotCardSurface(): Color {
    val colors = ExtendedTheme.colors
    return if (colors.card == colors.background) colors.floorCard else colors.card
}

@OptIn(ExperimentalMaterialApi::class)
@Destination
@Composable
fun HotPage(viewModel: HotViewModel = hiltViewModel()) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val account = LocalAccount.current
    val colors = ExtendedTheme.colors
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val rules by BlockManager.rules.collectAsStateWithLifecycle()
    var threadMetric by rememberSaveable { mutableStateOf(ThreadMetric.Views) }
    var forumMetric by rememberSaveable { mutableStateOf(ForumMetric.Followers) }
    var expandThreads by rememberSaveable(threadMetric) { mutableStateOf(false) }
    var expandForums by rememberSaveable(forumMetric) { mutableStateOf(false) }

    LaunchedEffect(account?.uid, threadMetric, forumMetric) {
        viewModel.setAccount(account?.uid)
        viewModel.topics()
        viewModel.threads(threadMetric)
        viewModel.forums(forumMetric)
    }
    LaunchedEffect(viewModel, context) {
        viewModel.actionErrors.collect {
            AppFeedback.short(context, R.string.tip_load_failed_retry)
        }
    }
    var manualRefreshing by remember { mutableStateOf(false) }
    val refresh = {
        manualRefreshing = true
        viewModel.topics(refresh = true)
        viewModel.threads(threadMetric, refresh = true)
        viewModel.forums(forumMetric, refresh = true)
    }
    onGlobalEvent<GlobalEvent.Refresh>(filter = { it.key == "hot" }) { refresh() }
    val authenticatedState = if (state.accountUid == account?.uid) state else HotUiState()
    val topics = authenticatedState.topics
    val threadRank = authenticatedState.threads[threadMetric] ?: RankSection()
    LaunchedEffect(topics, threadRank) {
        val topicEntries = topics.takeIf { it.requested && !it.loading && !it.failed }?.items?.take(10)?.mapIndexed { index, holder ->
            val topic = holder.get()
            HotWidgetEntry(topic.topic_id, topic.topic_name, index + 1)
        }
        val threadEntries = threadRank.takeIf { it.requested && !it.loading && !it.failed }?.items?.take(10)?.map { thread ->
            HotWidgetEntry(thread.id, thread.title, thread.rank, forum = thread.forumName)
        }
        HotWidgetContent.capture(context.applicationContext, topicEntries, threadEntries)
    }
    val forumRank = authenticatedState.forums[forumMetric] ?: RankSection()
    val threads = remember(threadRank, rules) {
        val snapshot = rules
        threadRank.copy(items = if (snapshot == null) persistentListOf() else threadRank.items.filterNot { snapshot.forumMatch(it.forumName) != null }.toPersistentList())
    }
    val forums = remember(forumRank, rules) {
        val snapshot = rules
        forumRank.copy(items = if (snapshot == null) persistentListOf() else forumRank.items.filterNot { snapshot.forumMatch(it.name) != null }.toPersistentList())
    }
    val anyLoading = topics.loading || threads.loading || forums.loading
    LaunchedEffect(anyLoading) {
        if (!anyLoading) manualRefreshing = false
    }
    val refreshing = manualRefreshing && anyLoading
    val pullRefreshState = rememberPullRefreshState(refreshing, refresh)
    val openFeedThread = rememberOpenFeedThread(navigator)
    val promptLogin = { AppFeedback.short(context, R.string.title_empty_login) }

    val lazyListState = rememberLazyListState()
    val staggeredGridState = rememberLazyStaggeredGridState()
    val bottomInset = LocalMainBottomInsets.current

    Box(
        modifier = Modifier.fillMaxSize().pullRefresh(pullRefreshState),
        contentAlignment = Alignment.TopCenter,
    ) {
        AdaptiveFeedLayout(
            lazyListState = lazyListState,
            staggeredGridState = staggeredGridState,
            singleColumnContent = { listState ->
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    MyLazyColumn(
                        state = listState,
                        modifier = Modifier
                            .widthIn(max = ContentWidth.FeedSingle)
                            .fillMaxSize(),
                        contentPadding = PaddingValues(top = 6.dp, bottom = 14.dp + bottomInset),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        // 1. 话题榜
                        item("topics-heading") {
                            RankHeading(R.string.hot_topic_rank) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(100))
                                        .clickable(role = Role.Button) { navigator.navigate(HotTopicListPageDestination) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.text_all),
                                        color = colors.primary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                        rankStatus("topics", topics) { viewModel.topics(refresh = true) }
                        if (topics.items.isNotEmpty()) {
                            item("topics") {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    itemsIndexed(topics.items.take(6), key = { _, holder -> holder.get { topic_id } }) { index, holder ->
                                        val topic = holder.get()
                                        TopicHorizontalCard(
                                            rank = index + 1,
                                            title = topic.topic_name,
                                            imageUrl = topic.topic_image,
                                            discussNum = topic.discuss_num,
                                            tag = topic.topic_tag,
                                            onClick = {
                                                navigator.navigate(TopicDetailPageDestination(topic.topic_id, topic.topic_name, index + 1, topic.topic_tag))
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        // 2. 帖子榜（紧凑高密度排行卡，首屏默认 5 条）
                        item("thread-heading") {
                            RankHeading(
                                title = R.string.hot_rank_threads,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        item("thread-metrics") {
                            RankFilterPills(ThreadMetric.entries, threadMetric, ThreadMetric::label) { threadMetric = it }
                        }
                        rankStatus(
                            key = "thread",
                            section = threads,
                            skeletonCount = DEFAULT_VISIBLE_THREADS,
                            skeletonRow = { HotThreadSkeletonRow() },
                            retry = { viewModel.threads(threadMetric, refresh = true) },
                        )
                        items(
                            threads.items.take(if (expandThreads) threads.items.size else DEFAULT_VISIBLE_THREADS),
                            key = { "thread-${it.id}" }
                        ) { thread ->
                            val agreed = authenticatedState.agreements[thread.id] ?: thread.agreed
                            val likes = thread.likes?.let { count ->
                                (count + (if (agreed == thread.agreed) 0 else if (agreed) 1 else -1)).coerceAtLeast(0)
                            }
                            val topic = topics.items.firstOrNull { it.get { topic_id } == thread.topicId }?.get()
                            val isRead = thread.id in LocalReadThreadIds.current
                            HotThreadCompactRow(
                                thread = thread,
                                topicName = topic?.topic_name,
                                agreed = agreed,
                                likes = likes,
                                isRead = isRead,
                                onOpenThread = { openFeedThread(thread.id, null, null, false) },
                                onOpenForum = { navigator.navigate(ForumPageDestination(thread.forumName)) },
                                onOpenTopic = topic?.let { t -> { navigator.navigate(TopicDetailPageDestination(t.topic_id, t.topic_name)) } },
                                onAgree = if (thread.firstPostId <= 0) null else ({
                                    if (account == null) promptLogin() else viewModel.agree(thread)
                                }),
                            )
                        }
                        if (threads.items.size > DEFAULT_VISIBLE_THREADS) {
                            item("thread-expand") {
                                RankExpand(expandThreads) { expandThreads = !expandThreads }
                            }
                        }

                        // 3. 吧榜
                        item("forum-heading") {
                            RankHeading(
                                title = R.string.hot_rank_forums,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        item("forum-metrics") {
                            RankFilterPills(ForumMetric.entries, forumMetric, ForumMetric::label) { forumMetric = it }
                        }
                        rankStatus(
                            key = "forum",
                            section = forums,
                            skeletonCount = DEFAULT_VISIBLE_FORUMS,
                            skeletonRow = { HotForumSkeletonRow() },
                            retry = { viewModel.forums(forumMetric, refresh = true) },
                        )
                        items(
                            forums.items.take(if (expandForums) forums.items.size else DEFAULT_VISIBLE_FORUMS),
                            key = { "forum-${it.id}" }
                        ) { forum ->
                            val followed = authenticatedState.follows[forum.id] ?: forum.followed
                            HotForumCompactRow(
                                forum = forum,
                                followed = followed,
                                onOpenForum = { navigator.navigate(ForumPageDestination(forum.name)) },
                                onToggleFollow = { if (account == null) promptLogin() else viewModel.follow(forum, account.tbs) },
                            )
                        }
                        if (forums.items.size > DEFAULT_VISIBLE_FORUMS) {
                            item("forum-expand") {
                                RankExpand(expandForums) { expandForums = !expandForums }
                            }
                        }
                    }
                }
            },
            staggeredGridContent = { columns, gridState ->
                val gridVisibleDefault = (columns * 3).coerceAtLeast(6)
                LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Fixed(columns),
                    state = gridState,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalItemSpacing = 12.dp,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp + bottomInset),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "topics-heading", span = StaggeredGridItemSpan.FullLine) {
                        RankHeading(R.string.hot_topic_rank) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100))
                                    .clickable(role = Role.Button) { navigator.navigate(HotTopicListPageDestination) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.text_all),
                                    color = colors.primary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                    if (topics.items.isNotEmpty()) {
                        item(key = "topics-horizontal-row", span = StaggeredGridItemSpan.FullLine) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                itemsIndexed(
                                    items = topics.items.take(10),
                                    key = { _, holder -> holder.get { topic_id } },
                                ) { index, holder ->
                                    val topic = holder.get()
                                    TopicHorizontalCard(
                                        rank = index + 1,
                                        title = topic.topic_name,
                                        imageUrl = topic.topic_image,
                                        discussNum = topic.discuss_num,
                                        tag = topic.topic_tag,
                                        onClick = {
                                            navigator.navigate(
                                                TopicDetailPageDestination(
                                                    topic.topic_id,
                                                    topic.topic_name,
                                                    index + 1,
                                                    topic.topic_tag,
                                                )
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    } else if (topics.failed) {
                        item(key = "topics-status", span = StaggeredGridItemSpan.FullLine) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.tip_load_failed_retry),
                                    fontSize = 13.sp,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { viewModel.topics(refresh = true) }) {
                                    Text(stringResource(R.string.button_retry))
                                }
                            }
                        }
                    } else if (topics.loading || !topics.requested) {
                        item(key = "topics-skeleton-row", span = StaggeredGridItemSpan.FullLine) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 2.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                userScrollEnabled = false,
                            ) {
                                items(6) {
                                    Box(
                                        modifier = Modifier
                                            .width(156.dp)
                                            .height(152.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(colors.card)
                                            .border(0.5.dp, colors.divider.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                                    )
                                }
                            }
                        }
                    } else {
                        item(key = "topics-empty", span = StaggeredGridItemSpan.FullLine) {
                            EmptyState(
                                title = stringResource(R.string.title_empty),
                                illustration = EmptyIllustration.Box,
                                scrollable = false,
                            )
                        }
                    }
                    item(key = "thread-heading", span = StaggeredGridItemSpan.FullLine) {
                        RankHeading(title = R.string.hot_rank_threads, modifier = Modifier.padding(top = 6.dp))
                    }
                    item(key = "thread-metrics", span = StaggeredGridItemSpan.FullLine) {
                        RankFilterPills(ThreadMetric.entries, threadMetric, ThreadMetric::label) { threadMetric = it }
                    }
                    val threadsLoadingEmpty = threads.items.isEmpty() && !threads.failed && (threads.loading || !threads.requested)
                    val visibleHotThreads = threads.items.take(if (expandThreads) threads.items.size else gridVisibleDefault)
                    val threadRows = visibleHotThreads.chunked(columns)
                    val defaultGridRows = (gridVisibleDefault + columns - 1) / columns
                    if (threadsLoadingEmpty) {
                        items(
                            count = defaultGridRows,
                            key = { rowIdx -> "thread-row-$rowIdx" },
                            span = { StaggeredGridItemSpan.FullLine },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                repeat(columns) {
                                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                        HotThreadSkeletonRow(inGrid = true)
                                    }
                                }
                            }
                        }
                    } else if (threads.failed && threads.items.isEmpty()) {
                        item(key = "thread-status", span = StaggeredGridItemSpan.FullLine) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.tip_load_failed_retry),
                                    fontSize = 13.sp,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { viewModel.threads(threadMetric, refresh = true) }) {
                                    Text(stringResource(R.string.button_retry))
                                }
                            }
                        }
                    } else {
                        threadRows.forEachIndexed { rowIdx, rowThreads ->
                            item(
                                key = "thread-row-$rowIdx",
                                span = StaggeredGridItemSpan.FullLine,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    rowThreads.forEach { thread ->
                                        val agreed = authenticatedState.agreements[thread.id] ?: thread.agreed
                                        val likes = thread.likes?.let { count ->
                                            (count + (if (agreed == thread.agreed) 0 else if (agreed) 1 else -1)).coerceAtLeast(0)
                                        }
                                        val topic = topics.items.firstOrNull { it.get { topic_id } == thread.topicId }?.get()
                                        val isRead = thread.id in LocalReadThreadIds.current
                                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                            HotThreadCompactRow(
                                                thread = thread,
                                                topicName = topic?.topic_name,
                                                agreed = agreed,
                                                likes = likes,
                                                isRead = isRead,
                                                inGrid = true,
                                                onOpenThread = { openFeedThread(thread.id, null, null, false) },
                                                onOpenForum = { navigator.navigate(ForumPageDestination(thread.forumName)) },
                                                onOpenTopic = topic?.let { t -> { navigator.navigate(TopicDetailPageDestination(t.topic_id, t.topic_name)) } },
                                                onAgree = if (thread.firstPostId <= 0) null else ({
                                                    if (account == null) promptLogin() else viewModel.agree(thread)
                                                }),
                                            )
                                        }
                                    }
                                    repeat(columns - rowThreads.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                    if (threadsLoadingEmpty || threads.items.size > gridVisibleDefault) {
                        item(key = "thread-expand", span = StaggeredGridItemSpan.FullLine) {
                            if (threadsLoadingEmpty) {
                                Spacer(modifier = Modifier.fillMaxWidth().height(32.dp))
                            } else {
                                RankExpand(expandThreads) { expandThreads = !expandThreads }
                            }
                        }
                    }
                    item(key = "forum-heading", span = StaggeredGridItemSpan.FullLine) {
                        RankHeading(title = R.string.hot_rank_forums, modifier = Modifier.padding(top = 6.dp))
                    }
                    item(key = "forum-metrics", span = StaggeredGridItemSpan.FullLine) {
                        RankFilterPills(ForumMetric.entries, forumMetric, ForumMetric::label) { forumMetric = it }
                    }
                    val forumsLoadingEmpty = forums.items.isEmpty() && !forums.failed && (forums.loading || !forums.requested)
                    val visibleHotForums = forums.items.take(if (expandForums) forums.items.size else gridVisibleDefault)
                    val forumRows = visibleHotForums.chunked(columns)
                    if (forumsLoadingEmpty) {
                        items(
                            count = defaultGridRows,
                            key = { rowIdx -> "forum-row-$rowIdx" },
                            span = { StaggeredGridItemSpan.FullLine },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                repeat(columns) {
                                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                        HotForumSkeletonRow(inGrid = true)
                                    }
                                }
                            }
                        }
                    } else if (forums.failed && forums.items.isEmpty()) {
                        item(key = "forum-status", span = StaggeredGridItemSpan.FullLine) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.tip_load_failed_retry),
                                    fontSize = 13.sp,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { viewModel.forums(forumMetric, refresh = true) }) {
                                    Text(stringResource(R.string.button_retry))
                                }
                            }
                        }
                    } else {
                        forumRows.forEachIndexed { rowIdx, rowForums ->
                            item(
                                key = "forum-row-$rowIdx",
                                span = StaggeredGridItemSpan.FullLine,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    rowForums.forEach { forum ->
                                        val followed = authenticatedState.follows[forum.id] ?: forum.followed
                                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                            HotForumCompactRow(
                                                forum = forum,
                                                followed = followed,
                                                inGrid = true,
                                                onOpenForum = { navigator.navigate(ForumPageDestination(forum.name)) },
                                                onToggleFollow = { if (account == null) promptLogin() else viewModel.follow(forum, account.tbs) },
                                            )
                                        }
                                    }
                                    repeat(columns - rowForums.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                    if (forumsLoadingEmpty || forums.items.size > gridVisibleDefault) {
                        item(key = "forum-expand", span = StaggeredGridItemSpan.FullLine) {
                            if (forumsLoadingEmpty) {
                                Spacer(modifier = Modifier.fillMaxWidth().height(32.dp))
                            } else {
                                RankExpand(expandForums) { expandForums = !expandForums }
                            }
                        }
                    }
                }
            },
        )
        PullRefreshLogoIndicator(
            refreshing = refreshing,
            state = pullRefreshState,
            modifier = Modifier.align(Alignment.TopCenter),
            backgroundColor = ExtendedTheme.colors.pullRefreshIndicator,
            contentColor = ExtendedTheme.colors.onPrimary,
        )
    }
}

@Composable
private fun HotThreadCompactRow(
    thread: RankedThread,
    topicName: String?,
    agreed: Boolean,
    likes: Long?,
    isRead: Boolean,
    inGrid: Boolean = false,
    onOpenThread: () -> Unit,
    onOpenForum: () -> Unit,
    onOpenTopic: (() -> Unit)?,
    onAgree: (() -> Unit)?,
) {
    val colors = ExtendedTheme.colors
    val shape = RoundedCornerShape(if (inGrid) 16.dp else 14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (inGrid) Modifier else Modifier.padding(horizontal = 12.dp))
            .clip(shape)
            .background(hotCardSurface())
            .then(
                if (inGrid) Modifier.border(0.5.dp, colors.divider.copy(alpha = 0.55f), shape)
                else Modifier
            )
            .debounceClickable(onClick = onOpenThread)
            .padding(horizontal = if (inGrid) 13.dp else 11.dp, vertical = if (inGrid) 11.dp else 9.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.Top,
    ) {
        RankBadge(
            rank = thread.rank,
            modifier = Modifier.padding(top = 1.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = thread.title.ifBlank { stringResource(R.string.hot_rank_open_thread) },
                fontSize = 14.sp,
                lineHeight = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isRead) colors.textSecondary else colors.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (thread.reason.isNotBlank()) {
                Text(
                    text = thread.reason,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (thread.forumName.isNotBlank()) {
                        Surface(
                            color = colors.floorCard,
                            shape = RoundedCornerShape(100),
                            modifier = Modifier
                                .clip(RoundedCornerShape(100))
                                .debounceClickable(onClick = onOpenForum),
                        ) {
                            Text(
                                text = stringResource(R.string.title_forum_name, thread.forumName),
                                fontSize = 10.5.sp,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    if (!topicName.isNullOrBlank() && onOpenTopic != null) {
                        Surface(
                            color = colors.primaryContainer.copy(alpha = if (colors.isNightMode) 0.55f else 0.7f),
                            shape = RoundedCornerShape(100),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(100))
                                .debounceClickable(onClick = onOpenTopic),
                        ) {
                            Text(
                                text = stringResource(R.string.title_topic, topicName),
                                fontSize = 10.5.sp,
                                color = colors.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (thread.replies != null && thread.replies > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(12.5.dp),
                            )
                            Text(
                                text = thread.replies.getShortNumString(),
                                fontSize = 11.sp,
                                color = colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                    if (likes != null || onAgree != null) {
                        val agreeColor = if (agreed) colors.primary else colors.textSecondary
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(100))
                                .then(if (onAgree != null) Modifier.debounceClickable(onClick = onAgree) else Modifier)
                                .padding(start = 2.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = if (agreed) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(R.string.title_agree),
                                tint = agreeColor,
                                modifier = Modifier.size(13.dp),
                            )
                            if (likes != null && likes > 0) {
                                Text(
                                    text = likes.getShortNumString(),
                                    fontSize = 11.sp,
                                    color = agreeColor,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HotForumCompactRow(
    forum: RankedForum,
    followed: Boolean,
    inGrid: Boolean = false,
    onOpenForum: () -> Unit,
    onToggleFollow: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    val shape = RoundedCornerShape(if (inGrid) 16.dp else 14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (inGrid) Modifier.heightIn(min = 60.dp) else Modifier.padding(horizontal = 12.dp))
            .clip(shape)
            .background(hotCardSurface())
            .then(
                if (inGrid) Modifier.border(0.5.dp, colors.divider.copy(alpha = 0.55f), shape)
                else Modifier
            )
            .debounceClickable(onClick = onOpenForum)
            .padding(horizontal = if (inGrid) 13.dp else 11.dp, vertical = if (inGrid) 11.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        RankBadge(rank = forum.rank)
        Avatar(
            data = forum.avatar,
            contentDescription = null,
            size = 36.dp,
            shape = RoundedCornerShape(10.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.title_forum_name, forum.name),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val detail = buildString {
                if (forum.reason.isNotBlank()) append(forum.reason)
                forum.members?.let {
                    if (isNotEmpty()) append(" · ")
                    append(stringResource(R.string.forum_member_count, it.getShortNumString()))
                }
            }
            if (detail.isNotBlank()) {
                Text(
                    text = detail,
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Surface(
            color = if (followed) colors.floorCard else colors.primaryContainer,
            shape = RoundedCornerShape(100),
            modifier = Modifier
                .clip(RoundedCornerShape(100))
                .debounceClickable(onClick = onToggleFollow),
        ) {
            Text(
                text = stringResource(if (followed) R.string.text_followed else R.string.button_follow),
                color = if (followed) colors.textSecondary else colors.onPrimaryContainer,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun RankHeading(
    @StringRes title: Int,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
) {
    val colors = ExtendedTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(title),
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.text,
            modifier = Modifier.weight(1f),
        )
        action()
    }
}

@Composable
private fun <Metric> RankFilterPills(
    options: List<Metric>,
    selected: Metric,
    title: (Metric) -> Int,
    select: (Metric) -> Unit,
) {
    val colors = ExtendedTheme.colors
    val reducedMotion = LocalReducedMotion.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        items(options) { metric ->
            val active = metric == selected
            val bg by animateColorAsState(
                targetValue = if (active) colors.primaryContainer else hotCardSurface(),
                animationSpec = if (reducedMotion) snap() else tween(MotionTokens.DurationFast, easing = MotionTokens.EasingStandard),
                label = "RankPillBg",
            )
            val fg by animateColorAsState(
                targetValue = if (active) colors.onPrimaryContainer else colors.textSecondary,
                animationSpec = if (reducedMotion) snap() else tween(MotionTokens.DurationFast, easing = MotionTokens.EasingStandard),
                label = "RankPillFg",
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(100))
                    .background(bg)
                    .clickable(role = Role.Tab) { select(metric) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(title(metric)),
                    color = fg,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun LazyListScope.rankStatus(
    key: String,
    section: RankSection<*>,
    skeletonCount: Int = 0,
    skeletonRow: (@Composable () -> Unit)? = null,
    retry: () -> Unit,
) {
    val isLoadingEmpty = section.items.isEmpty() && !section.failed && (section.loading || !section.requested)
    if (section.rule.isNotBlank()) {
        item("$key-rule") {
            Text(
                text = section.rule,
                fontSize = 11.5.sp,
                color = ExtendedTheme.colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
        }
    } else if (isLoadingEmpty && skeletonCount > 0) {
        item("$key-rule") {
            Box(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 2.dp)
                    .width(128.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(ExtendedTheme.colors.floorCard)
            )
        }
    }
    if (isLoadingEmpty && skeletonCount > 0 && skeletonRow != null) {
        items(skeletonCount, key = { "$key-skeleton-$it" }) {
            skeletonRow()
        }
    } else if (section.items.isEmpty() || section.failed) {
        item("$key-status") {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                if (section.failed) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.tip_load_failed_retry),
                            fontSize = 13.sp,
                            color = ExtendedTheme.colors.textSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = retry) { Text(stringResource(R.string.button_retry)) }
                    }
                } else if (section.items.isEmpty()) {
                    if (section.loading || !section.requested) {
                        CircularProgressIndicator(Modifier.padding(10.dp).size(18.dp), strokeWidth = 2.dp)
                    } else {
                        EmptyState(title = stringResource(R.string.title_empty), illustration = EmptyIllustration.Box, scrollable = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun HotThreadSkeletonRow(inGrid: Boolean = false) {
    val colors = ExtendedTheme.colors
    val placeholder = colors.floorCard
    val shape = RoundedCornerShape(if (inGrid) 16.dp else 14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (inGrid) Modifier.heightIn(min = 84.dp) else Modifier.padding(horizontal = 12.dp))
            .clip(shape)
            .background(hotCardSurface())
            .then(
                if (inGrid) Modifier.border(0.5.dp, colors.divider.copy(alpha = 0.55f), shape)
                else Modifier
            )
            .padding(horizontal = if (inGrid) 13.dp else 11.dp, vertical = if (inGrid) 11.dp else 10.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(placeholder)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .height(15.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(placeholder)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.46f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(placeholder)
            )
            Box(
                modifier = Modifier
                    .width(68.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(100))
                    .background(placeholder)
            )
        }
    }
}

@Composable
private fun HotForumSkeletonRow(inGrid: Boolean = false) {
    val colors = ExtendedTheme.colors
    val placeholder = colors.floorCard
    val shape = RoundedCornerShape(if (inGrid) 16.dp else 14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (inGrid) Modifier.heightIn(min = 60.dp) else Modifier.padding(horizontal = 12.dp))
            .clip(shape)
            .background(hotCardSurface())
            .then(
                if (inGrid) Modifier.border(0.5.dp, colors.divider.copy(alpha = 0.55f), shape)
                else Modifier
            )
            .padding(horizontal = if (inGrid) 13.dp else 11.dp, vertical = if (inGrid) 11.dp else 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(placeholder)
        )
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(placeholder)
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(placeholder)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.62f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(placeholder)
            )
        }
        Box(
            modifier = Modifier
                .width(54.dp)
                .height(26.dp)
                .clip(RoundedCornerShape(100))
                .background(placeholder)
        )
    }
}

@Composable
private fun RankExpand(expanded: Boolean, onClick: () -> Unit) {
    val colors = ExtendedTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(100))
                .background(hotCardSurface())
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = stringResource(if (expanded) R.string.action_show_less else R.string.title_topic_rank_expand),
                color = colors.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
