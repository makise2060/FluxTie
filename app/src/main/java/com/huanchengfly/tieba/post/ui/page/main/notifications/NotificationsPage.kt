package com.huanchengfly.tieba.post.ui.page.main.notifications

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.Tab
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.chat.ChatListPage
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.LikesNotificationsPage
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.NotificationsListPage
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.NotificationsType
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PagerTabIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.TabRow
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Destination(deepLinks = [DeepLink(uriPattern = "tblite://notifications/{initialTab}")])
@Composable
fun NotificationsPage(navigator: DestinationsNavigator, initialTab: String = "reply") {
    ProvideNavigator(navigator = navigator) { NotificationsPageContent(initialTab) }
}

@Composable
fun NotificationsPage(initialTab: Int = 0) {
    NotificationsPageContent(when (initialTab) {
        1 -> "at"
        2 -> "chat"
        else -> "reply"
    })
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotificationsPageContent(initialTab: String) {
    val navigator = LocalNavigator.current
    val pages = listOf(
        NotificationTab("reply", stringResource(R.string.title_reply_me)) { NotificationsListPage(NotificationsType.ReplyMe) },
        NotificationTab("at", stringResource(R.string.title_at_me)) { NotificationsListPage(NotificationsType.AtMe) },
        NotificationTab("likes", stringResource(R.string.title_notifications_likes)) { LikesNotificationsPage() },
        NotificationTab("chat", stringResource(R.string.title_chat)) { ChatListPage() },
    )
    val startPage = notificationTabId(initialTab)
    val pagerState = rememberPagerState(initialPage = pages.indexOfFirst { it.id == startPage }) { pages.size }
    val coroutineScope = rememberCoroutineScope()
    MyScaffold(
        backgroundColor = Color.Transparent,
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TitleCentredToolbar(
                title = { Text(stringResource(R.string.title_notifications)) },
                navigationIcon = { BackNavigationIcon(navigator::navigateUp) },
            ) {
                TabRow(
                    selectedTabIndex = pagerState.currentPage,
                    indicator = { positions -> PagerTabIndicator(pagerState, positions) },
                    divider = {},
                    backgroundColor = Color.Transparent,
                    contentColor = ExtendedTheme.colors.onTopBar,
                ) {
                    pages.forEachIndexed { index, page ->
                        Tab(
                            text = { Text(page.title) },
                            selected = pagerState.currentPage == index,
                            onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                        )
                    }
                }
            }
        },
    ) { paddingValues ->
        LazyLoadHorizontalPager(
            state = pagerState,
            contentPadding = paddingValues,
            key = { pages[it].id },
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.Top,
            userScrollEnabled = true,
        ) { pages[it].content() }
    }
}

private data class NotificationTab(val id: String, val title: String, val content: @Composable () -> Unit)

internal fun notificationTabId(initialTab: String): String = when (initialTab) {
    "0", "reply" -> "reply"
    "1", "at" -> "at"
    "2", "chat" -> "chat"
    "likes" -> "likes"
    else -> "reply"
}
