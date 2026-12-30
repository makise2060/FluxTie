package com.huanchengfly.tieba.post.ui.page.main.adaptive

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.ui.page.destinations.MainPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

internal typealias OpenFeedThread = (Long, Long?, ThreadInfo?, Boolean) -> Unit

internal val LocalSplitThreadOpener = staticCompositionLocalOf<OpenFeedThread?> { null }

@Composable
internal fun rememberOpenFeedThread(navigator: DestinationsNavigator): OpenFeedThread {
    val adaptive = LocalSplitThreadOpener.current
    return remember(adaptive, navigator) {
        adaptive ?: { threadId, forumId, snapshot, reply ->
            navigator.navigate(
                ThreadPageDestination(
                    threadId = threadId,
                    forumId = forumId,
                    threadInfo = snapshot,
                    scrollToReply = reply,
                )
            )
        }
    }
}

@Composable
internal fun rememberOpenSplitThreadRequest(navigator: DestinationsNavigator): (SplitThreadRequest) -> Unit {
    val adaptive = LocalSplitThreadRequestOpener.current
    return remember(adaptive, navigator) {
        adaptive ?: { req ->
            navigator.navigate(
                ThreadPageDestination(
                    threadId = req.threadId,
                    forumId = req.forumId,
                    postId = req.postId,
                    seeLz = req.seeLz,
                    sortType = req.sortType,
                    threadInfo = req.threadInfo,
                    scrollToReply = req.scrollToReply,
                )
            )
        }
    }
}

@Composable
internal fun AdaptiveExploreReader(navigator: DestinationsNavigator, content: @Composable () -> Unit) {
    AdaptiveThreadSplitHost(
        navigator = navigator,
        currentRoute = MainPageDestination,
        content = content,
    )
}
