package com.huanchengfly.tieba.post.ui.page.main.notifications

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.rememberPreferenceAsState
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.chat.ChatListPage
import com.huanchengfly.tieba.post.ui.page.destinations.MainPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.NotificationsPageDestination
import com.huanchengfly.tieba.post.ui.page.main.LocalUsesNavigationRail
import com.huanchengfly.tieba.post.ui.page.main.adaptive.AdaptiveChatSplitHost
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.LikesNotificationsPage
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.NotificationsListPage
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.NotificationsType
import com.huanchengfly.tieba.post.ui.widgets.compose.AccountNavIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PageSegments
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.selectPage
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Destination(deepLinks = [DeepLink(uriPattern = "tblite://notifications/{initialTab}")])
@Composable
fun NotificationsPage(navigator: DestinationsNavigator, initialTab: String = "reply") {
    ProvideNavigator(navigator = navigator) {
        NotificationsPageContent(initialTab, showBack = true)
    }
}

@Composable
fun NotificationsPage(initialTab: Int = 0) {
    NotificationsPageContent(
        initialTab = when (initialTab) {
            1 -> "at"
            2 -> "chat"
            else -> "reply"
        },
        showBack = false,
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NotificationsPageContent(initialTab: String, showBack: Boolean) {
    val navigator = LocalNavigator.current
    val colors = ExtendedTheme.colors
    val usesRail = LocalUsesNavigationRail.current
    val hideChatEntry by rememberPreferenceAsState(
        key = booleanPreferencesKey("hide_chat_entry"),
        defaultValue = LocalContext.current.appPreferences.hideChatEntry,
    )
    val pages = buildList {
        add(NotificationTab("reply", stringResource(R.string.title_reply_me)) { NotificationsListPage(NotificationsType.ReplyMe) })
        add(NotificationTab("at", stringResource(R.string.title_at_me)) { NotificationsListPage(NotificationsType.AtMe) })
        add(NotificationTab("likes", stringResource(R.string.title_notifications_likes)) { LikesNotificationsPage() })
        if (!hideChatEntry) {
            add(
                NotificationTab("chat", stringResource(R.string.title_chat)) {
                    AdaptiveChatSplitHost(
                        navigator = navigator,
                        currentRoute = if (showBack) NotificationsPageDestination else MainPageDestination,
                    ) {
                        ChatListPage()
                    }
                }
            )
        }
    }
    val startPage = notificationTabId(initialTab, hideChatEntry = hideChatEntry)
    val pagerState = rememberPagerState(initialPage = pages.indexOfFirst { it.id == startPage }.coerceAtLeast(0)) { pages.size }
    val coroutineScope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    LaunchedEffect(hideChatEntry, pages.size) {
        if (pagerState.currentPage >= pages.size) {
            pagerState.scrollToPage((pages.size - 1).coerceAtLeast(0))
        }
    }

    if (showBack) {
        MyScaffold(
            backgroundColor = Color.Transparent,
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TitleCentredToolbar(
                    title = { Text(stringResource(R.string.title_notifications)) },
                    navigationIcon = { BackNavigationIcon(navigator::navigateUp) },
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        PageSegments(
                            labels = pages.map { it.title }.toImmutableList(),
                            selectedIndex = pagerState.currentPage,
                            onSelect = { index -> coroutineScope.launch { pagerState.selectPage(index, reducedMotion) } },
                            pagerState = pagerState,
                            modifier = Modifier
                                .widthIn(max = 480.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        )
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
    } else {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            val inlineHeader = maxWidth >= 600.dp
            Column(modifier = Modifier.fillMaxSize()) {
                if (inlineHeader) {
                    // 宽屏融合顶栏：标题与紧凑胶囊分段同排，释放垂直空间并消除扁担拉宽感
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (!usesRail) {
                                AccountNavIcon(spacer = false, size = 32.dp)
                            }
                            Text(
                                text = stringResource(R.string.title_notifications),
                                color = colors.text,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.semantics { heading() },
                            )
                        }
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterEnd,
                        ) {
                            PageSegments(
                                labels = pages.map { it.title }.toImmutableList(),
                                selectedIndex = pagerState.currentPage,
                                onSelect = { index -> coroutineScope.launch { pagerState.selectPage(index, reducedMotion) } },
                                pagerState = pagerState,
                                modifier = Modifier
                                    .widthIn(max = 460.dp)
                                    .fillMaxWidth(),
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (!usesRail) {
                            AccountNavIcon(spacer = false, size = 32.dp)
                        }
                        Text(
                            text = stringResource(R.string.title_notifications),
                            color = colors.text,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() },
                        )
                    }
                    PageSegments(
                        labels = pages.map { it.title }.toImmutableList(),
                        selectedIndex = pagerState.currentPage,
                        onSelect = { index -> coroutineScope.launch { pagerState.selectPage(index, reducedMotion) } },
                        pagerState = pagerState,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    )
                }
                LazyLoadHorizontalPager(
                    state = pagerState,
                    key = { pages[it].id },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.Top,
                    userScrollEnabled = true,
                ) { pages[it].content() }
            }
        }
    }
}

private data class NotificationTab(val id: String, val title: String, val content: @Composable () -> Unit)

internal fun notificationTabId(initialTab: String, hideChatEntry: Boolean = false): String = when (initialTab) {
    "0", "reply" -> "reply"
    "1", "at" -> "at"
    "2", "chat" -> if (hideChatEntry) "reply" else "chat"
    "likes" -> "likes"
    else -> "reply"
}
