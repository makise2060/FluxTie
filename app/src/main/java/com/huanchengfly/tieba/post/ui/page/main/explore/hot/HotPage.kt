package com.huanchengfly.tieba.post.ui.page.main.explore.hot

import com.huanchengfly.tieba.post.ui.feedback.AppFeedback
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Tab
import androidx.compose.material.Text
import androidx.compose.material.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.hiltViewModel
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.HotTopicListPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.TopicDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.RankBadge
import com.huanchengfly.tieba.post.ui.widgets.compose.ScrollableTabRow
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadCardActionRow
import com.huanchengfly.tieba.post.utils.LocalReadThreadIds
import com.huanchengfly.tieba.post.ui.widgets.compose.TopicHorizontalCard
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.BlockManager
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

@OptIn(ExperimentalMaterialApi::class)
@Destination
@Composable
fun HotPage(viewModel: HotViewModel = hiltViewModel()) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val account = LocalAccount.current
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
    val refresh = {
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
    val refreshing = topics.loading || threads.loading || forums.loading
    val pullRefreshState = rememberPullRefreshState(refreshing, refresh)
    val promptLogin = { AppFeedback.short(context, R.string.title_empty_login) }

    Box(modifier = Modifier.fillMaxSize().pullRefresh(pullRefreshState)) {
        MyLazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = LocalMainBottomInsets.current),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item("topics-heading") {
                RankHeading(R.string.hot_topic_rank) {
                    TextButton(onClick = { navigator.navigate(HotTopicListPageDestination) }) {
                        Text(stringResource(R.string.text_all))
                    }
                }
            }
            rankStatus("topics", topics) { viewModel.topics(refresh = true) }
            if (topics.items.isNotEmpty()) {
                item("topics") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        itemsIndexed(topics.items.take(5), key = { _, holder -> holder.get { topic_id } }) { index, holder ->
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
            item("thread-heading") { RankHeading(R.string.hot_rank_threads) }
            item("thread-metrics") {
                RankTabs(ThreadMetric.entries, threadMetric, ThreadMetric::label) { threadMetric = it }
            }
            rankStatus("thread", threads) { viewModel.threads(threadMetric, refresh = true) }
            items(threads.items.take(if (expandThreads) threads.items.size else 10), key = { "thread-${it.id}" }) { thread ->
                val agreed = authenticatedState.agreements[thread.id] ?: thread.agreed
                val likes = thread.likes?.let { count ->
                    (count + (if (agreed == thread.agreed) 0 else if (agreed) 1 else -1)).coerceAtLeast(0)
                }
                val topic = topics.items.firstOrNull { it.get { topic_id } == thread.topicId }?.get()
                Surface(
                    color = ExtendedTheme.colors.floorCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().debounceClickable(onClick = {
                                navigator.navigate(ThreadPageDestination(threadId = thread.id))
                            }).padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            RankBadge(rank = thread.rank)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    thread.title.ifBlank { stringResource(R.string.hot_rank_open_thread) },
                                    style = MaterialTheme.typography.subtitle1,
                                    color = if (thread.id in LocalReadThreadIds.current) {
                                        ExtendedTheme.colors.textSecondary
                                    } else {
                                        ExtendedTheme.colors.text
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (thread.reason.isNotBlank()) RankDetail(thread.reason)
                            }
                        }
                        if (topic != null) {
                            TextButton(onClick = { navigator.navigate(TopicDetailPageDestination(topic.topic_id, topic.topic_name)) }) {
                                Text(stringResource(R.string.title_topic, topic.topic_name), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        ThreadCardActionRow(
                            threadId = thread.id,
                            forumName = thread.forumName,
                            forumAvatar = thread.forumAvatar ?: forums.items.firstOrNull {
                                it.name.equals(thread.forumName, ignoreCase = true)
                            }?.avatar,
                            onForumClick = { navigator.navigate(ForumPageDestination(thread.forumName)) },
                            replyCount = thread.replies,
                            onReply = { navigator.navigate(ThreadPageDestination(threadId = thread.id, scrollToReply = true)) },
                            agreeCount = likes,
                            agreed = agreed,
                            onAgree = if (thread.firstPostId <= 0) null else {{
                                if (account == null) promptLogin() else viewModel.agree(thread)
                            }},
                        )
                    }
                }
            }
            if (threads.items.size > 10) item("thread-expand") { RankExpand(expandThreads) { expandThreads = !expandThreads } }
            item("forum-heading") { RankHeading(R.string.hot_rank_forums) }
            item("forum-metrics") {
                RankTabs(ForumMetric.entries, forumMetric, ForumMetric::label) { forumMetric = it }
            }
            rankStatus("forum", forums) { viewModel.forums(forumMetric, refresh = true) }
            items(forums.items.take(if (expandForums) forums.items.size else 5), key = { "forum-${it.id}" }) { forum ->
                val followed = authenticatedState.follows[forum.id] ?: forum.followed
                Surface(
                    color = ExtendedTheme.colors.floorCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).debounceClickable(onClick = {
                                navigator.navigate(ForumPageDestination(forum.name))
                            }).padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RankBadge(rank = forum.rank)
                            Avatar(data = forum.avatar, contentDescription = null, modifier = Modifier.size(36.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(stringResource(R.string.title_forum_name, forum.name), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (forum.reason.isNotBlank()) RankDetail(forum.reason)
                                forum.members?.let { RankDetail(stringResource(R.string.forum_member_count, it.getShortNumString())) }
                            }
                        }
                        TextButton(onClick = { if (account == null) promptLogin() else viewModel.follow(forum, account.tbs) }) {
                            Text(stringResource(if (followed) R.string.text_followed else R.string.button_follow))
                        }
                    }
                }
            }
            if (forums.items.size > 5) item("forum-expand") { RankExpand(expandForums) { expandForums = !expandForums } }
        }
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
private fun RankHeading(@StringRes title: Int, action: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(title), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.h6, modifier = Modifier.weight(1f))
        action()
    }
}

@Composable
private fun <Metric> RankTabs(options: List<Metric>, selected: Metric, title: (Metric) -> Int, select: (Metric) -> Unit) {
    ScrollableTabRow(
        selectedTabIndex = options.indexOf(selected),
        backgroundColor = Color.Transparent,
        contentColor = ExtendedTheme.colors.text,
        edgePadding = 12.dp,
        divider = {},
    ) {
        options.forEach { metric ->
            Tab(selected = metric == selected, onClick = { select(metric) }, text = { Text(stringResource(title(metric))) })
        }
    }
}

private fun LazyListScope.rankStatus(key: String, section: RankSection<*>, retry: () -> Unit) {
    if (section.items.isEmpty() || section.failed || section.rule.isNotBlank()) {
        item("$key-status") {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                if (section.failed) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.tip_load_failed_retry), modifier = Modifier.weight(1f))
                        TextButton(onClick = retry) { Text(stringResource(R.string.button_retry)) }
                    }
                } else if (section.items.isEmpty()) {
                    if (section.loading || !section.requested) {
                        CircularProgressIndicator(Modifier.padding(12.dp).size(18.dp), strokeWidth = 2.dp)
                    } else {
                        EmptyState(title = stringResource(R.string.title_empty), illustration = EmptyIllustration.Box, scrollable = false)
                    }
                }
                if (section.rule.isNotBlank()) RankDetail(section.rule)
            }
        }
    }
}

@Composable
private fun RankDetail(text: String) {
    Text(text, style = MaterialTheme.typography.caption, color = ExtendedTheme.colors.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
}

@Composable
private fun RankExpand(expanded: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(if (expanded) R.string.action_show_less else R.string.title_topic_rank_expand))
    }
}
