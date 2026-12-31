package com.huanchengfly.tieba.post.ui.page.subposts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.material.Surface
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.feedback.RegisterFeedbackBottomClearance
import com.huanchengfly.tieba.post.ui.page.thread.rememberScrollChrome
import com.huanchengfly.tieba.post.ui.widgets.compose.dockShell
import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.LocalContentFilters
import com.huanchengfly.tieba.post.api.models.protos.SubPostList
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.bawuType
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.threadBottomBar
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.CopyTextDialogPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.reply.ReplyArgs
import com.huanchengfly.tieba.post.ui.page.reply.ReplyDialog
import com.huanchengfly.tieba.post.ui.page.thread.PostAgreeBtn
import com.huanchengfly.tieba.post.ui.page.thread.PostCard
import com.huanchengfly.tieba.post.ui.page.thread.UserNameText
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.states.SubPostsSkeleton
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.ImageUtil
import com.huanchengfly.tieba.post.ui.common.PicContentRender
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.Surface
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalRootWindowSizeClass
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalFeedCardGridMode
import com.huanchengfly.tieba.post.ui.widgets.compose.CenteredWidthBox
import com.huanchengfly.tieba.post.ui.utils.withPostGallery
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.ramcosta.composedestinations.spec.DestinationStyleBottomSheet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Destination
@Composable
fun SubPostsPage(
    navigator: DestinationsNavigator,
    threadId: Long,
    forumId: Long = 0L,
    postId: Long = 0L,
    subPostId: Long = 0L,
    loadFromSubPost: Boolean = false,
    viewModel: SubPostsViewModel = pageViewModel()
) {
    ProvideNavigator(navigator) {
        SubPostsContent(
            viewModel = viewModel,
            forumId = forumId,
            threadId = threadId,
            postId = postId,
            subPostId = subPostId,
            loadFromSubPost = loadFromSubPost,
            onNavigateUp = { navigator.navigateUp() }
        )
    }
}

@Destination(
    style = DestinationStyleBottomSheet::class
)
@Composable
fun SubPostsSheetPage(
    navigator: DestinationsNavigator,
    threadId: Long,
    forumId: Long = 0L,
    postId: Long = 0L,
    subPostId: Long = 0L,
    loadFromSubPost: Boolean = false,
    viewModel: SubPostsViewModel = pageViewModel()
) {
    val isCompact = LocalRootWindowSizeClass.current.widthSizeClass == WindowWidthSizeClass.Compact
    ProvideNavigator(navigator) {
        if (isCompact) {
            SubPostsContent(
                viewModel = viewModel,
                forumId = forumId,
                threadId = threadId,
                postId = postId,
                subPostId = subPostId,
                loadFromSubPost = loadFromSubPost,
                isSheet = true,
                onNavigateUp = { navigator.navigateUp() }
            )
        } else {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Surface(
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(max = ContentWidth.OverlaySheet)
                        .fillMaxWidth()
                        .fillMaxHeight(0.88f),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = ExtendedTheme.colors.windowBackground,
                    elevation = 8.dp,
                ) {
                    SubPostsContent(
                        viewModel = viewModel,
                        forumId = forumId,
                        threadId = threadId,
                        postId = postId,
                        subPostId = subPostId,
                        loadFromSubPost = loadFromSubPost,
                        isSheet = true,
                        onNavigateUp = { navigator.navigateUp() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
@Composable
internal fun SubPostsContent(
    viewModel: SubPostsViewModel,
    forumId: Long,
    threadId: Long,
    postId: Long,
    subPostId: Long = 0L,
    loadFromSubPost: Boolean = false,
    isSheet: Boolean = false,
    onNavigateUp: () -> Unit = {},
) {
    val navigator = LocalNavigator.current
    val account = LocalAccount.current

    LazyLoad(key = viewModel, loaded = viewModel.initialized) {
        viewModel.send(
            SubPostsUiIntent.Load(
                forumId,
                threadId,
                postId,
                subPostId.takeIf { loadFromSubPost } ?: 0L
            )
        )
    }

    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::isRefreshing,
        initial = false
    )
    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::isLoading,
        initial = false
    )
    val anti by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::anti,
        initial = null
    )
    val forum by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::forum,
        initial = null
    )
    val thread by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::thread,
        initial = null
    )
    val post by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::post,
        initial = null
    )
    val postContentRenders by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::postContentRenders,
        initial = persistentListOf()
    )
    val subPosts by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::subPosts,
        initial = persistentListOf()
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::currentPage,
        initial = 1
    )
    val totalCount by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::totalCount,
        initial = 0
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::hasMore,
        initial = true
    )

    val lazyListState = rememberLazyListState()
    val staggeredGridState = rememberLazyStaggeredGridState()
    val parentListState = rememberLazyListState()

    viewModel.onEvent<SubPostsUiEvent.ScrollToSubPosts> {
        delay(20)
        lazyListState.scrollToItem(2 + subPosts.indexOfFirst { it.id == subPostId })
    }

    val confirmDeleteDialogState = rememberDialogState()
    var deleteSubPost by remember { mutableStateOf<ImmutableHolder<SubPostList>?>(null) }
    ConfirmDialog(
        dialogState = confirmDeleteDialogState,
        onConfirm = {
            if (deleteSubPost == null) {
                val isSelfPost =
                    if (post?.get { author_id } == 0L) post?.get { author?.id } == account?.uid?.toLongOrNull() else post?.get { author_id } == account?.uid?.toLongOrNull()
                viewModel.send(
                    SubPostsUiIntent.DeletePost(
                        forumId = forum?.get { id } ?: forumId,
                        forumName = forum?.get { name }.orEmpty(),
                        threadId = threadId,
                        postId = post?.get { id } ?: postId,
                        deleteMyPost = isSelfPost,
                        tbs = anti?.get { tbs } ?: account?.tbs,
                    )
                )
            } else {
                val isSelfSubPost =
                    if (deleteSubPost!!.get { author_id } == 0L) deleteSubPost!!.get { author?.id } == account?.uid?.toLongOrNull() else
                        deleteSubPost!!.get { author_id } == account?.uid?.toLongOrNull()
                viewModel.send(
                    SubPostsUiIntent.DeletePost(
                        forumId = forum?.get { id } ?: forumId,
                        forumName = forum?.get { name }.orEmpty(),
                        threadId = threadId,
                        postId = post?.get { id } ?: postId,
                        subPostId = deleteSubPost!!.get { id },
                        deleteMyPost = isSelfSubPost,
                        tbs = anti?.get { tbs } ?: account?.tbs,
                    )
                )
            }
        }
    ) {
        Text(
            text = stringResource(
                id = R.string.message_confirm_delete,
                if (deleteSubPost == null && post != null) stringResource(
                    id = R.string.tip_post_floor,
                    post!!.get { floor })
                else stringResource(id = R.string.this_reply)
            )
        )
    }

    val replyDialogState = rememberDialogState()
    var currentReplyArgs by remember { mutableStateOf<ReplyArgs?>(null) }
    if (currentReplyArgs != null) {
        ReplyDialog(args = currentReplyArgs!!, state = replyDialogState)
    }

    onGlobalEvent<GlobalEvent.ReplySuccess>(
        filter = {
            val activePostId = post?.get { id }?.takeIf { id -> id > 0L } ?: postId
            it.threadId == threadId && it.postId != null && it.postId == activePostId
        }
    ) {
        viewModel.send(
            SubPostsUiIntent.Load(
                forum?.get { id } ?: forumId,
                threadId,
                post?.get { id } ?: postId,
                subPostId.takeIf { loadFromSubPost } ?: 0L
            )
        )
    }

    fun showReplyDialog(args: ReplyArgs) {
        currentReplyArgs = args
        replyDialogState.show()
    }

    fun buildParentReplyArgs(): ReplyArgs? {
        val fid = forum?.get { id }?.takeIf { it > 0L } ?: forumId.takeIf { it > 0L } ?: return null
        val targetPostId = post?.get { id }?.takeIf { it > 0L } ?: postId.takeIf { it > 0L } ?: return null
        val parentAuthor = post?.get { author }
        val parentAuthorName = parentAuthor?.nameShow?.takeIf { it.isNotEmpty() } ?: parentAuthor?.name
        return ReplyArgs(
            forumId = fid,
            forumName = forum?.get { name }.orEmpty(),
            threadId = threadId,
            postId = targetPostId,
            replyUserId = parentAuthor?.id ?: post?.get { author_id }?.takeIf { it > 0L },
            replyUserName = parentAuthorName,
            replyUserPortrait = parentAuthor?.portrait,
            replyFloor = post?.get { floor } ?: 0,
        )
    }

    StateScreen(
        modifier = Modifier.fillMaxSize(),
        isEmpty = subPosts.isEmpty(),
        isError = false,
        isLoading = isRefreshing,
        loadingScreen = { SubPostsSkeleton() }
    ) {
        val context = LocalContext.current
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useSplitLayout = !isSheet && maxWidth >= 840.dp && maxHeight >= 480.dp && maxWidth > maxHeight
            val leftPaneWidth = (maxWidth.value * 0.36f).coerceIn(330f, 440f).dp
            val replyColumns = if (useSplitLayout && (maxWidth - leftPaneWidth) >= 540.dp) 2 else 1
            val splitCardColor = ExtendedTheme.colors.let { c ->
                if (c.card == c.background) c.floorCard else c.card
            }
            val splitBorderColor = ExtendedTheme.colors.divider.copy(
                alpha = if (ExtendedTheme.colors.isNightMode) 0.35f else 0.42f
            )
            val cardCorner = if (context.appPreferences.compactFeedCard) 14.dp else 18.dp
            val canReply = account != null && !context.appPreferences.hideReply
            val floatingBottomNav by context.dataStore.collectPreferenceAsState(
                key = booleanPreferencesKey("floatingBottomNav"),
                defaultValue = true,
                initial = remember(context) { context.appPreferences.floatingBottomNav },
            )
            val reducedMotion = LocalReducedMotion.current
            val splitLeftChrome = rememberScrollChrome(
                canScrollBackward = { parentListState.canScrollBackward },
            )
            val splitRightChrome = rememberScrollChrome(
                canScrollBackward = { staggeredGridState.canScrollBackward },
            )
            val splitBackdropColor = ExtendedTheme.colors.background
            val splitBackdrop = rememberLayerBackdrop {
                drawRect(splitBackdropColor)
                drawContent()
            }
            val feedbackClearance = if (useSplitLayout && canReply && floatingBottomNav) 84.dp else 0.dp
            val parentFloor = post?.get { floor } ?: 0
            val replyFloorPlaceholder = if (parentFloor > 0) {
                stringResource(id = R.string.tip_reply_floor_bar, parentFloor)
            } else {
                stringResource(id = R.string.composer_reply_current_floor)
            }
            RegisterFeedbackBottomClearance(feedbackClearance)

        MyScaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarBottomPadding = feedbackClearance,
            topBar = {
                if (!useSplitLayout) {
                    TitleCentredToolbar(
                        title = {
                            Text(text = post?.let {
                                stringResource(
                                    id = R.string.title_sub_posts,
                                    it.get { floor })
                            } ?: stringResource(id = R.string.title_sub_posts_default),
                                fontWeight = FontWeight.Bold, style = MaterialTheme.typography.h6)
                        },
                        navigationIcon = {
                            IconButton(onClick = onNavigateUp) {
                                Icon(
                                    imageVector = if (isSheet) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(id = R.string.btn_close)
                                )
                            }
                        },
                        actions = {
                            if (!isSheet) {
                                IconButton(onClick = {
                                    navigator.navigate(
                                        ThreadPageDestination(
                                            forumId = forum?.get { id } ?: forumId,
                                            threadId = threadId,
                                            postId = post?.get { id } ?: postId
                                        )
                                    )
                                }) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInBrowser,
                                        contentDescription = stringResource(id = R.string.btn_open_origin_thread)
                                    )
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!useSplitLayout && canReply) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ExtendedTheme.colors.threadBottomBar),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier
                                .widthIn(max = ContentWidth.Reading)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Avatar(
                                data = StringUtil.getAvatarUrl(account!!.portrait),
                                size = Sizes.Tiny,
                                contentDescription = account.name,
                            )
                            Row(
                                modifier = Modifier
                                    .padding(vertical = 8.dp)
                                    .weight(1f)
                                    .clip(RoundedCornerShape(100))
                                    .background(ExtendedTheme.colors.bottomBarSurface)
                                    .debounceClickable(onClick = {
                                        buildParentReplyArgs()?.let(::showReplyDialog)
                                    })
                                    .padding(8.dp),
                            ) {
                                Text(
                                    text = replyFloorPlaceholder,
                                    style = MaterialTheme.typography.caption,
                                    color = ExtendedTheme.colors.onBottomBarSurface,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .requiredHeightIn(min = if (context.appPreferences.liftUpBottomBar) 16.dp else 0.dp)
                        ) {
                            Spacer(
                                modifier = Modifier
                                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            if (useSplitLayout) {
                val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val splitTopPadding = statusBarTop + 60.dp
                val colors = ExtendedTheme.colors
                val topIsBlur = floatingBottomNav && isRuntimeShaderSupported()
                val islandBg = colors.card.copy(alpha = if (colors.isNightMode) 0.90f else 0.94f)
                val islandBorder = colors.divider.copy(alpha = if (colors.isNightMode) 0.45f else 0.65f)
                val topEnter: EnterTransition = if (reducedMotion) EnterTransition.None else {
                    slideInVertically(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingEnter)) { -it } +
                        fadeIn(tween(MotionTokens.DurationFast, easing = MotionTokens.EasingEnter))
                }
                val topExit: ExitTransition = if (reducedMotion) ExitTransition.None else {
                    slideOutVertically(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)) { -it } +
                        fadeOut(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit))
                }
                val bottomEnter: EnterTransition = if (reducedMotion) EnterTransition.None else {
                    slideInVertically(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingEnter)) { it } +
                        fadeIn(tween(MotionTokens.DurationFast, easing = MotionTokens.EasingEnter))
                }
                val bottomExit: ExitTransition = if (reducedMotion) ExitTransition.None else {
                    slideOutVertically(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)) { it } +
                        fadeOut(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit))
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (floatingBottomNav) Modifier.layerBackdrop(splitBackdrop) else Modifier)
                    ) {
                        // 左栏：父楼层固定独立滚动卡片
                        MyLazyColumn(
                            state = parentListState,
                            modifier = Modifier
                                .width(leftPaneWidth)
                                .fillMaxHeight()
                                .nestedScroll(splitLeftChrome.scroll),
                            contentPadding = PaddingValues(start = 12.dp, end = 8.dp, top = splitTopPadding, bottom = 92.dp),
                        ) {
                            item(key = "SplitParentPost") {
                                post?.let { p ->
                                    androidx.compose.runtime.CompositionLocalProvider(LocalFeedCardGridMode provides true) {
                                        PostCard(
                                            postHolder = p,
                                            contentRenders = remember(p, postContentRenders) {
                                                postContentRenders.withPostGallery(p.get { id }, p.get { floor })
                                            },
                                            compactCard = true,
                                            canDelete = { it.author_id == account?.uid?.toLongOrNull() || it.author?.id == account?.uid?.toLongOrNull() || thread?.get { author?.id } == account?.uid?.toLongOrNull() },
                                            showSubPosts = false,
                                            onUserClick = { navigator.navigate(UserProfilePageDestination(it.id)) },
                                            onAgree = {
                                                val hasAgreed = p.get { agree?.hasAgree != 0 }
                                                viewModel.send(
                                                    SubPostsUiIntent.Agree(
                                                        forumId,
                                                        threadId,
                                                        post?.get { id } ?: postId,
                                                        agree = !hasAgreed
                                                    )
                                                )
                                            },
                                            onReplyClick = {
                                                val fid = forum?.get { id }?.takeIf { id -> id > 0L } ?: forumId
                                                val targetPid = p.get { id }.takeIf { id -> id > 0L } ?: postId
                                                if (fid != 0L && targetPid != 0L) {
                                                    showReplyDialog(
                                                        ReplyArgs(
                                                            forumId = fid,
                                                            forumName = forum?.get { name } ?: "",
                                                            threadId = threadId,
                                                            postId = targetPid,
                                                            replyUserId = it.author?.id ?: it.author_id,
                                                            replyUserName = it.author?.nameShow.takeIf { name -> !name.isNullOrEmpty() }
                                                                ?: it.author?.name,
                                                            replyUserPortrait = it.author?.portrait,
                                                            replyFloor = it.floor,
                                                        )
                                                    )
                                                }
                                            },
                                            onMenuCopyClick = { navigator.navigate(CopyTextDialogPageDestination(it)) },
                                        ) {
                                            deleteSubPost = null
                                            confirmDeleteDialogState.show()
                                        }
                                    }
                                }
                            }
                        }

                        // 右栏：楼中楼 2 列错落瀑布流
                        LoadMoreLayout(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            indicatorBottomInset = if (canReply) 84.dp else 16.dp,
                            isLoading = isLoading,
                            onLoadMore = {
                                viewModel.send(
                                    SubPostsUiIntent.LoadMore(
                                        forumId,
                                        threadId,
                                        postId,
                                        page = currentPage + 1,
                                    )
                                )
                            },
                            loadEnd = !hasMore,
                            staggeredGridState = staggeredGridState,
                            isEmpty = post == null && subPosts.isEmpty(),
                        ) {
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(replyColumns),
                                state = staggeredGridState,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalItemSpacing = 12.dp,
                                contentPadding = PaddingValues(start = 8.dp, end = 16.dp, top = splitTopPadding, bottom = 92.dp),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .nestedScroll(splitRightChrome.scroll),
                            ) {
                                staggeredItems(
                                    items = subPosts,
                                    key = { it.id },
                                ) { item ->
                                    Surface(
                                        shape = RoundedCornerShape(cardCorner),
                                        color = splitCardColor,
                                        elevation = 0.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(0.5.dp, splitBorderColor, RoundedCornerShape(cardCorner)),
                                    ) {
                                        SubPostItem(
                                            item = item,
                                            canDelete = { it.author_id == account?.uid?.toLongOrNull() || it.author?.id == account?.uid?.toLongOrNull() || thread?.get { author?.id } == account?.uid?.toLongOrNull() },
                                            threadAuthorId = thread?.get { author?.id },
                                            levelFilterTarget = subPostId,
                                            onUserClick = { navigator.navigate(UserProfilePageDestination(it.id)) },
                                            onAgree = {
                                                val hasAgreed = it.agree?.hasAgree != 0
                                                viewModel.send(
                                                    SubPostsUiIntent.Agree(
                                                        forumId,
                                                        threadId,
                                                        post?.get { id } ?: postId,
                                                        subPostId = it.id,
                                                        agree = !hasAgreed
                                                    )
                                                )
                                            },
                                            onReplyClick = {
                                                val fid = forum?.get { id }?.takeIf { id -> id > 0L } ?: forumId
                                                val targetPid = post?.get { id }?.takeIf { id -> id > 0L } ?: postId
                                                if (fid != 0L && targetPid != 0L) {
                                                    showReplyDialog(
                                                        ReplyArgs(
                                                            forumId = fid,
                                                            forumName = forum?.get { name } ?: "",
                                                            threadId = threadId,
                                                            postId = targetPid,
                                                            subPostId = it.id,
                                                            replyUserId = it.author?.id ?: it.author_id,
                                                            replyUserName = it.author?.nameShow.takeIf { name -> !name.isNullOrEmpty() }
                                                                ?: it.author?.name,
                                                            replyUserPortrait = it.author?.portrait,
                                                            replyFloor = post?.get { floor } ?: 0,
                                                        )
                                                    )
                                                }
                                            },
                                            onMenuCopyClick = { navigator.navigate(CopyTextDialogPageDestination(it)) },
                                            onMenuDeleteClick = {
                                                deleteSubPost = it.wrapImmutable()
                                                confirmDeleteDialogState.show()
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 顶部极淡状态栏渐变防打架
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .height(statusBarTop + 14.dp)
                            .background(
                                Brush.verticalGradient(
                                    listOf(colors.background.copy(alpha = 0.78f), Color.Transparent)
                                )
                            )
                    )

                    @Composable
                    fun Modifier.subPostsIslandShell(): Modifier {
                        val ambient = Color.Black.copy(alpha = if (colors.isNightMode) 0.34f else 0.14f)
                        val spot = Color.Black.copy(alpha = if (colors.isNightMode) 0.46f else 0.22f)
                        return if (topIsBlur) {
                            this
                                .shadow(elevation = 8.dp, shape = CircleShape, ambientColor = ambient, spotColor = spot)
                                .dockShell(
                                    backdrop = splitBackdrop,
                                    themeColors = colors,
                                    isBlurEnabled = true,
                                    shape = CircleShape,
                                )
                                .clip(CircleShape)
                        } else {
                            this
                                .shadow(elevation = 8.dp, shape = CircleShape, ambientColor = ambient, spotColor = spot)
                                .clip(CircleShape)
                                .background(islandBg)
                                .border(0.5.dp, islandBorder, CircleShape)
                        }
                    }

                    // 左上悬浮返回岛（随左侧滚动自动隐藏/重现）
                    AnimatedVisibility(
                        visible = splitLeftChrome.visible,
                        enter = topEnter,
                        exit = topExit,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .statusBarsPadding(),
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(start = 12.dp, top = 8.dp, end = 12.dp, bottom = 10.dp)
                                .height(44.dp)
                                .subPostsIslandShell()
                                .padding(start = 4.dp, end = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IconButton(
                                onClick = onNavigateUp,
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(id = R.string.button_back),
                                    tint = colors.text,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                text = post?.let {
                                    stringResource(id = R.string.title_sub_posts, it.get { floor })
                                } ?: stringResource(id = R.string.title_sub_posts_default),
                                color = colors.text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    // 右上悬浮信息与原帖岛（随右侧滚动自动隐藏/重现）
                    AnimatedVisibility(
                        visible = splitRightChrome.visible,
                        enter = topEnter,
                        exit = topExit,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding(),
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(start = 12.dp, top = 8.dp, end = 16.dp, bottom = 10.dp)
                                .height(44.dp)
                                .subPostsIslandShell()
                                .padding(start = if (totalCount > 0) 14.dp else 4.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (totalCount > 0) {
                                Text(
                                    text = stringResource(id = R.string.adaptive_subposts_reply_count, totalCount),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(end = 2.dp),
                                )
                            }
                            IconButton(
                                onClick = {
                                    navigator.navigate(
                                        ThreadPageDestination(
                                            forumId = forum?.get { id } ?: forumId,
                                            threadId = threadId,
                                            postId = post?.get { id } ?: postId
                                        )
                                    )
                                },
                                modifier = Modifier.size(36.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInBrowser,
                                    contentDescription = stringResource(id = R.string.btn_open_origin_thread),
                                    tint = colors.text,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    // 底部悬浮回复栏：开启悬浮底栏用液态玻璃材质，关闭时右下角悬浮操作钮（随右侧滚动隐藏/重现）
                    if (canReply) {
                        val openSubPostReply = {
                            buildParentReplyArgs()?.let(::showReplyDialog)
                            Unit
                        }
                        if (floatingBottomNav) {
                            val isBlurEnabled = isRuntimeShaderSupported()
                            val replyPillBg = if (isBlurEnabled) {
                                if (colors.isNightMode) Color.White.copy(alpha = 0.12f)
                                else Color.Black.copy(alpha = 0.06f)
                            } else {
                                colors.chip.copy(alpha = 0.85f)
                            }
                            AnimatedVisibility(
                                visible = splitRightChrome.visible,
                                enter = bottomEnter,
                                exit = bottomExit,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(horizontal = 24.dp, vertical = 14.dp)
                                        .widthIn(min = 280.dp, max = 420.dp)
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .shadow(
                                            elevation = 10.dp,
                                            shape = CircleShape,
                                            ambientColor = Color.Black.copy(alpha = if (colors.isNightMode) 0.36f else 0.14f),
                                            spotColor = Color.Black.copy(alpha = if (colors.isNightMode) 0.48f else 0.22f),
                                        )
                                        .dockShell(
                                            backdrop = splitBackdrop,
                                            themeColors = colors,
                                            isBlurEnabled = isBlurEnabled,
                                            shape = CircleShape,
                                        )
                                        .then(
                                            if (!isBlurEnabled) Modifier.border(0.5.dp, splitBorderColor, CircleShape)
                                            else Modifier
                                        )
                                        .clip(CircleShape)
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Avatar(
                                        data = StringUtil.getAvatarUrl(account!!.portrait),
                                        size = Sizes.Tiny,
                                        contentDescription = account.name,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .clip(CircleShape)
                                            .background(replyPillBg)
                                            .debounceClickable(onClick = openSubPostReply)
                                            .padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = replyFloorPlaceholder,
                                            style = MaterialTheme.typography.caption,
                                            color = colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        } else {
                            AnimatedVisibility(
                                visible = splitRightChrome.visible,
                                enter = if (reducedMotion) EnterTransition.None else {
                                    fadeIn(tween(MotionTokens.DurationFast, easing = MotionTokens.EasingEnter)) +
                                        scaleIn(initialScale = 0.84f, animationSpec = tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingEnter)) +
                                        slideInVertically(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingEnter)) { it / 2 }
                                },
                                exit = if (reducedMotion) ExitTransition.None else {
                                    fadeOut(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)) +
                                        scaleOut(targetScale = 0.84f, animationSpec = tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)) +
                                        slideOutVertically(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)) { it / 2 }
                                },
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .navigationBarsPadding(),
                            ) {
                                Box(modifier = Modifier.padding(end = 20.dp, bottom = 18.dp, start = 6.dp, top = 6.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .shadow(
                                                elevation = 10.dp,
                                                shape = CircleShape,
                                                ambientColor = Color.Black.copy(alpha = if (colors.isNightMode) 0.42f else 0.22f),
                                                spotColor = Color.Black.copy(alpha = if (colors.isNightMode) 0.54f else 0.30f),
                                            )
                                            .clip(CircleShape)
                                            .background(colors.primary)
                                            .debounceClickable(onClick = openSubPostReply),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = replyFloorPlaceholder,
                                            tint = colors.onPrimary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
            LoadMoreLayout(
                modifier = Modifier.padding(paddingValues),
                // 有回复栏时容器底缘即栏上沿(胶囊从栏后滑出、停在栏上方 8dp);
                // 无回复栏时容器直达屏幕底,需额外避开系统导航栏
                indicatorBottomInset = if (account != null && !LocalContext.current.appPreferences.hideReply) {
                    8.dp
                } else {
                    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 8.dp
                },
                isLoading = isLoading,
                onLoadMore = {
                    viewModel.send(
                        SubPostsUiIntent.LoadMore(
                            forumId,
                            threadId,
                            postId,
//                            subPostId,
                            page = currentPage + 1,
                        )
                    )
                },
                loadEnd = !hasMore,
                lazyListState = lazyListState,
                isEmpty = post == null && subPosts.isEmpty(),
            ) {
                MyLazyColumn(
                    state = lazyListState,
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item(key = "Post$postId") {
                        CenteredWidthBox(maxWidth = ContentWidth.Reading) {
                            post?.let {
                            Column {
                                PostCard(
                                    postHolder = it,
                                    contentRenders = remember(it, postContentRenders) {
                                        postContentRenders.withPostGallery(it.get { id }, it.get { floor })
                                    },
                                    canDelete = { it.author_id == account?.uid?.toLongOrNull() || it.author?.id == account?.uid?.toLongOrNull() || thread?.get { author?.id } ==  account?.uid?.toLongOrNull() },
                                        showSubPosts = false,
                                    onUserClick = {
                                        navigator.navigate(UserProfilePageDestination(it.id))
                                    },
                                    onAgree = {
                                        val hasAgreed = it.get { agree?.hasAgree != 0 }
                                        viewModel.send(
                                            SubPostsUiIntent.Agree(
                                                forumId,
                                                threadId,
                                                post?.get { id } ?: postId,
                                                agree = !hasAgreed
                                            )
                                        )
                                    },
                                    onReplyClick = {
                                        val fid = forum?.get { id }?.takeIf { id -> id > 0L } ?: forumId
                                        val targetPid = post?.get { id }?.takeIf { id -> id > 0L } ?: postId
                                        if (fid != 0L && targetPid != 0L) {
                                            showReplyDialog(
                                                ReplyArgs(
                                                    forumId = fid,
                                                    forumName = forum?.get { name } ?: "",
                                                    threadId = threadId,
                                                    postId = targetPid,
                                                    replyUserId = it.author?.id ?: it.author_id,
                                                    replyUserName = it.author?.nameShow.takeIf { name -> !name.isNullOrEmpty() }
                                                        ?: it.author?.name,
                                                    replyUserPortrait = it.author?.portrait,
                                                    replyFloor = it.floor,
                                                )
                                            )
                                        }
                                    },
                                    onMenuCopyClick = {
                                        navigator.navigate(
                                            CopyTextDialogPageDestination(it)
                                        )
                                    },
                                ) {
                                    deleteSubPost = null
                                    confirmDeleteDialogState.show()
                                }
                            }
                        }
                        }
                    }
                    stickyHeader(key = "SubPostsHeader") {
                        CenteredWidthBox(
                            maxWidth = ContentWidth.Reading,
                            modifier = Modifier.background(ExtendedTheme.colors.background),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                            Text(
                                text = stringResource(
                                    id = R.string.title_sub_posts_header,
                                    totalCount
                                ),
                                style = MaterialTheme.typography.subtitle1
                            )
                        }
                        }
                    }
                    itemsIndexed(
                        items = subPosts,
                        key = { _, subPost -> subPost.id }
                    ) { index, item ->
                        CenteredWidthBox(maxWidth = ContentWidth.Reading) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                SubPostItem(
                                    item = item,
                                    canDelete = { it.author_id == account?.uid?.toLongOrNull() || it.author?.id == account?.uid?.toLongOrNull() || thread?.get { author?.id } ==  account?.uid?.toLongOrNull() },
                                    threadAuthorId = thread?.get { author?.id },
                                    levelFilterTarget = subPostId,
                                    onUserClick = {
                                        navigator.navigate(UserProfilePageDestination(it.id))
                                    },
                                    onAgree = {
                                        val hasAgreed = it.agree?.hasAgree != 0
                                        viewModel.send(
                                            SubPostsUiIntent.Agree(
                                                forumId,
                                                threadId,
                                                post?.get { id } ?: postId,
                                                subPostId = it.id,
                                                agree = !hasAgreed
                                            )
                                        )
                                    },
                                    onReplyClick = {
                                        val fid = forum?.get { id }?.takeIf { id -> id > 0L } ?: forumId
                                        val targetPid = post?.get { id }?.takeIf { id -> id > 0L } ?: postId
                                        if (fid != 0L && targetPid != 0L) {
                                            showReplyDialog(
                                                ReplyArgs(
                                                    forumId = fid,
                                                    forumName = forum?.get { name } ?: "",
                                                    threadId = threadId,
                                                    postId = targetPid,
                                                    subPostId = it.id,
                                                    replyUserId = it.author?.id ?: it.author_id,
                                                    replyUserName = it.author?.nameShow.takeIf { name -> !name.isNullOrEmpty() }
                                                        ?: it.author?.name,
                                                    replyUserPortrait = it.author?.portrait,
                                                    replyFloor = post?.get { floor } ?: 0,
                                                )
                                            )
                                        }
                                    },
                                    onMenuCopyClick = {
                                        navigator.navigate(
                                            CopyTextDialogPageDestination(it)
                                        )
                                    },
                                    onMenuDeleteClick = {
                                        deleteSubPost = it.wrapImmutable()
                                        confirmDeleteDialogState.show()
                                    },
                                )
                                if (index < subPosts.lastIndex) {
                                    // 扁平列表用发丝线分隔:高密度,替代卡片分块
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 24.dp)
                                            .height(0.5.dp)
                                            .background(ExtendedTheme.colors.divider.copy(alpha = 0.6f))
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }
        }
    }
}

private fun getDescText(
    time: Long?,
    ipAddress: String?
): String {
    val texts = listOfNotNull(
        time?.let { DateTimeUtils.getRelativeTimeString(App.INSTANCE, it) },
        ipAddress?.takeIf { it.isNotBlank() }?.let { App.INSTANCE.getString(R.string.text_ip_location, it) }
    )
    if (texts.isEmpty()) return ""
    return texts.joinToString(" · ")
}

@Composable
private fun SubPostItem(
    item: SubPostItemData,
    threadAuthorId: Long? = null,
    levelFilterTarget: Long = 0L,
    canDelete: (SubPostList) -> Boolean = { false },
    onUserClick: (User) -> Unit = {},
    onAgree: (SubPostList) -> Unit = {},
    onReplyClick: (SubPostList) -> Unit = {},
    onMenuCopyClick: ((String) -> Unit)? = null,
    onMenuDeleteClick: ((SubPostList) -> Unit)? = null,
) {
    val (subPost, contentRenders, blocked) = item
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val account = LocalAccount.current
    val coroutineScope = rememberCoroutineScope()
    val author = remember(subPost) { subPost.get { author }?.wrapImmutable() }
    val filters = LocalContentFilters.current
    val foldByLevel = subPost.get {
        filters.foldsReply(this, threadAuthorId ?: 0L, account?.uid?.toLongOrNull(), levelFilterTarget)
    }
    val hasAgreed = remember(subPost) {
        subPost.get { agree?.hasAgree == 1 }
    }
    val agreeNum = remember(subPost) {
        subPost.get { agree?.diffAgreeNum ?: 0L }
    }
    val menuState = rememberMenuState()
    BlockableContent(
        blocked = blocked || foldByLevel,
        hideBlockedContent = blocked && context.appPreferences.hideBlockedContent,
        expandable = foldByLevel && !blocked,
        blockedTip = {
            if (foldByLevel && !blocked) Text(stringResource(R.string.filter_reply_level_hit, filters.minReplyLevel))
            else BlockTip { Text(stringResource(R.string.tip_blocked_sub_post)) }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        LongClickMenu(
            menuState = menuState,
            indication = null,
            menuContent = {
                val imageUrls = contentRenders.filterIsInstance<PicContentRender>().map { it.originUrl.ifBlank { it.picUrl } }
                if (imageUrls.isNotEmpty()) {
                    DropdownMenuItem(onClick = {
                        menuState.dismiss()
                        ImageUtil.downloadAll(context, imageUrls)
                    }) { Text(stringResource(R.string.media_save_floor_images)) }
                }
                if (onMenuCopyClick != null) {
                    DropdownMenuItem(
                        onClick = {
                            onMenuCopyClick(contentRenders.joinToString("\n") { it.toString() })
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = R.string.menu_copy))
                    }
                }
                if (account != null) {
                    if (!context.appPreferences.hideReply) {
                        DropdownMenuItem(
                            onClick = {
                                onReplyClick(subPost.get())
                                menuState.expanded = false
                            }
                        ) {
                            Text(text = stringResource(id = R.string.btn_reply))
                        }
                    }
                    DropdownMenuItem(
                        onClick = {
                            coroutineScope.launch {
                                TiebaUtil.reportPost(
                                    context,
                                    navigator,
                                    subPost.get { id }.toString()
                                )
                            }
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = R.string.title_report))
                    }
                }
                if (canDelete(subPost.get()) && onMenuDeleteClick != null) {
                    DropdownMenuItem(
                        onClick = {
                            onMenuDeleteClick(subPost.get())
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = R.string.title_delete))
                    }
                }
            },
            onClick = { onReplyClick(subPost.get()) }.takeUnless { context.appPreferences.hideReply || account == null }
        ) {
            // 扁平回复行:无卡片底,发丝线分隔(由列表项之间绘制),高密度对话流
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                author?.let {
                    UserHeader(
                        avatar = {
                            Avatar(
                                data = StringUtil.getAvatarUrl(it.get { portrait }),
                                size = Sizes.Small,
                                contentDescription = null
                            )
                        },
                        name = {
                            UserNameText(
                                userName = StringUtil.getUsernameAnnotatedString(
                                    LocalContext.current,
                                    it.get { name },
                                    it.get { nameShow }
                                ),
                                userLevel = it.get { level_id },
                                isLz = it.get { id } == threadAuthorId,
                                bawuType = it.get { bawuType },
                            )
                        },
                        desc = {
                            Text(
                                text = getDescText(
                                    subPost.get { time }.toLong(),
                                    it.get { ip_address })
                            )
                        },
                        onClick = {
                            onUserClick(it.get())
                        }
                    ) {
                        PostAgreeBtn(
                            hasAgreed = hasAgreed,
                            agreeNum = agreeNum,
                            onClick = { onAgree(subPost.get()) }
                        )
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .padding(top = 8.dp, start = Sizes.Small + 8.dp)
                        .fillMaxWidth()
                ) {
                    val gallery = remember(subPost, contentRenders) {
                        contentRenders.withPostGallery(subPost.get { id })
                    }
                    gallery.fastForEach { it.Render() }
                }
            }
        }
    }
}
