package com.huanchengfly.tieba.post.ui.page.main.adaptive

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.material.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.window.layout.FoldingFeature
import com.huanchengfly.tieba.post.LocalDestination
import com.huanchengfly.tieba.post.LocalDevicePosture
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowSizeClass
import com.huanchengfly.tieba.post.ui.page.destinations.MainPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPage
import com.huanchengfly.tieba.post.ui.utils.DevicePosture
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyBackHandler
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

internal typealias OpenFeedThread = (Long, Long?, ThreadInfo?, Boolean) -> Unit

private val LocalSplitThreadOpener = staticCompositionLocalOf<OpenFeedThread?> { null }

@Composable
internal fun rememberOpenFeedThread(navigator: DestinationsNavigator): OpenFeedThread {
    val adaptive = LocalSplitThreadOpener.current
    return remember(adaptive, navigator) {
        adaptive ?: { threadId, forumId, snapshot, reply ->
            navigator.navigate(ThreadPageDestination(threadId, forumId, threadInfo = snapshot, scrollToReply = reply))
        }
    }
}

@Composable
internal fun AdaptiveExploreReader(navigator: DestinationsNavigator, content: @Composable () -> Unit) {
    val uid = LocalAccount.current?.uid.orEmpty()
    val density = LocalDensity.current.density
    val posture by LocalDevicePosture.current
    val currentDestination = LocalDestination.current
    val isActive = currentDestination?.baseRoute == MainPageDestination.baseRoute
    var windowLeft by remember { mutableStateOf<Float?>(null) }
    var selectedThread by rememberSaveable(uid) { mutableLongStateOf(0L) }
    var selectedForum by rememberSaveable(uid) { mutableStateOf<Long?>(null) }
    var selectedAccount by rememberSaveable(uid) { mutableStateOf<String?>(null) }
    var replyTarget by rememberSaveable(uid) { mutableStateOf(false) }
    var threadSnapshot by remember(uid) { mutableStateOf<ThreadInfo?>(null) }
    val close = {
        selectedThread = 0L
        selectedAccount = null
        threadSnapshot = null
    }
    val detailId = selectedThread.takeIf { it > 0L && selectedAccount == uid }

    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { windowLeft = it.positionInWindow().x }) {
        val viewportHeight = maxHeight
        val origin = windowLeft
        val fold = if (origin == null) null else when (val position = posture) {
            is DevicePosture.BookPosture -> ReadingFold(
                (position.hingePosition.left - origin) / density,
                (position.hingePosition.right - origin) / density,
            )
            is DevicePosture.Separating -> ReadingFold(
                (position.hingePosition.left - origin) / density,
                (position.hingePosition.right - origin) / density,
                horizontal = position.orientation == FoldingFeature.Orientation.HORIZONTAL,
            )
            DevicePosture.NormalPosture -> null
        }
        val plan = readingLayout(maxWidth.value, viewportHeight.value, fold)
        val openPane: OpenFeedThread? = if (plan.split) {
            { threadId, forumId, snapshot, reply ->
                if (threadId > 0L) {
                    selectedThread = threadId
                    selectedForum = forumId
                    selectedAccount = uid
                    replyTarget = reply
                    threadSnapshot = snapshot
                }
            }
        } else null
        LaunchedEffect(plan.split, origin != null, isActive, detailId) {
            if (!plan.split && origin != null && isActive && detailId != null) {
                val next = ThreadPageDestination(detailId, selectedForum, threadInfo = threadSnapshot, scrollToReply = replyTarget)
                close()
                navigator.navigate(next)
            }
        }
        MyBackHandler(enabled = plan.split && detailId != null, currentScreen = MainPageDestination, onBack = close)

        Row(Modifier.fillMaxSize()) {
            if (plan.leadingSpace > 0f) Spacer(Modifier.width(plan.leadingSpace.dp))
            Box(Modifier.width(plan.listWidth.dp).fillMaxHeight()) {
                CompositionLocalProvider(
                    LocalSplitThreadOpener provides openPane,
                    LocalWindowSizeClass provides WindowSizeClass.forContent(DpSize(plan.listWidth.dp, viewportHeight)),
                    content = content,
                )
            }
            if (plan.split) {
                Spacer(Modifier.width(plan.gap.dp))
                Surface(Modifier.weight(1f).fillMaxHeight(), color = ExtendedTheme.colors.background) {
                    if (detailId == null) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            EmptyState(title = stringResource(R.string.adaptive_reader_prompt), illustration = EmptyIllustration.Hide, scrollable = false)
                        }
                    } else key(uid, detailId, replyTarget) {
                        CompositionLocalProvider(
                            LocalWindowSizeClass provides WindowSizeClass.forContent(DpSize(plan.detailWidth.dp, viewportHeight)),
                            LocalDestination provides if (isActive) ThreadPageDestination else currentDestination,
                        ) {
                            ReadingThreadPane(detailId, selectedForum, threadSnapshot, replyTarget, navigator, close)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadingThreadPane(
    threadId: Long,
    forumId: Long?,
    snapshot: ThreadInfo?,
    reply: Boolean,
    navigator: DestinationsNavigator,
    close: () -> Unit,
) {
    val storeOwner = remember {
        object : ViewModelStoreOwner {
            override val viewModelStore = ViewModelStore()
        }
    }
    val latestClose by rememberUpdatedState(close)
    val detailNavigator = remember(navigator) {
        object : DestinationsNavigator by navigator {
            override fun navigateUp(): Boolean {
                latestClose()
                return true
            }
        }
    }
    DisposableEffect(storeOwner) { onDispose { storeOwner.viewModelStore.clear() } }
    CompositionLocalProvider(LocalViewModelStoreOwner provides storeOwner) {
        val controller = rememberNavController()
        NavHost(
            navController = controller,
            startDestination = "reading_detail",
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
        ) {
            composable("reading_detail") {
                ThreadPage(threadId, detailNavigator, forumId = forumId, threadInfo = snapshot, scrollToReply = reply)
            }
        }
    }
}
