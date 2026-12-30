package com.huanchengfly.tieba.post.ui.page.forum

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.FloatingActionButton
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Tab
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.eygraber.compose.placeholder.PlaceholderHighlight
import com.eygraber.compose.placeholder.material.placeholder
import com.eygraber.compose.placeholder.material.shimmer
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.frsPage.ForumInfo
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEventSuspend
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.getInt
import com.huanchengfly.tieba.post.models.ForumHistoryExtra
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ForumDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.main.adaptive.AdaptiveThreadSplitHost
import com.huanchengfly.tieba.post.ui.page.destinations.ForumSearchPostPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ReplyPageDestination
import com.huanchengfly.tieba.post.ui.page.forum.generaltablist.GeneralTabListPage
import com.huanchengfly.tieba.post.ui.page.forum.generaltablist.GeneralTabListUiEvent
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListPage
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListType
import com.huanchengfly.tieba.post.ui.page.forum.threadlist.ForumThreadListUiEvent
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.AvatarPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.EnhancedForumBlockedScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.FeedCardPlaceholder
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.MenuScope
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PagerTabIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.ScrollableTabRow
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TabClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.Toolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.isEnhancedForumBlocked
import com.huanchengfly.tieba.post.ui.widgets.compose.picker.ListSinglePicker
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.requestPinShortcut
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.min
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json


private val LoadDistance = 70.dp

/**
 * `FrsTabInfo.tab_type` 的取值，来自服务端 `nav_tab_info.tab`。
 *
 * 这两个数字是贴吧接口的既有约定，不是本地魔数：
 * - [TAB_TYPE_HOT] = 13：热门分区。**不是每个吧都有**（抗压背锅吧/孙笑川吧有，李毅吧/原神吧没有，
 *   后者的首个 tab 是 `tab_type = 14` 的「最新」），所以只能按「有没有」判断，不能假定存在。
 * - [TAB_TYPE_GENERAL] = 15：通用自定义分区，配合 `is_general_tab == 1` 才是可渲染的普通页。
 */
private const val TAB_TYPE_HOT = 13
private const val TAB_TYPE_GENERAL = 15

fun getSortType(
    context: Context,
    forumName: String,
): Int {
    val defaultSortType = context.appPreferences.defaultSortType?.toIntOrNull() ?: 0
    return context.dataStore.getInt("${forumName}_sort_type", defaultSortType)
}

suspend fun setSortType(
    context: Context,
    forumName: String,
    sortType: Int,
) {
    context.dataStore.edit {
        it[intPreferencesKey("${forumName}_sort_type")] = sortType
    }
}

fun getLastTabIndex(context: Context, forumName: String): Int =
    context.dataStore.getInt("${forumName}_tab_index", -1)

suspend fun setLastTabIndex(context: Context, forumName: String, tabIndex: Int) {
    context.dataStore.edit {
        it[intPreferencesKey("${forumName}_tab_index")] = tabIndex
    }
}

/**
 * 解析进吧首次落地 tab：
 * - 有有效记忆（在 `[0, totalPageCount)` 范围内）时恢复上次浏览的 tab；
 * - 无记忆（`-1`）或记忆越界时默认落到「最新」（有热门 tab 时为 1，无热门 tab 时为 0）。
 */
internal fun resolveInitialForumTab(
    lastTab: Int,
    latestIndex: Int,
    totalPageCount: Int,
): Int = when {
    lastTab in 0 until totalPageCount -> lastTab
    else -> latestIndex.coerceIn(0, (totalPageCount - 1).coerceAtLeast(0))
}

@Composable
private fun ForumHeaderPlaceholder(
    forumName: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarPlaceholder(size = Sizes.Large)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.title_forum, forumName),
                    style = MaterialTheme.typography.h6,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (LocalAccount.current != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(100))
                        .placeholder(
                            visible = true,
                            color = MaterialTheme.colors.onSurface.copy(alpha = 0.08f),
                            highlight = PlaceholderHighlight.shimmer(),
                        )
                        .padding(horizontal = 18.dp, vertical = 6.dp)
                ) {
                    Text(text = stringResource(id = R.string.button_sign_in), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun ForumHeader(
    forumInfoImmutableHolder: ImmutableHolder<ForumInfo>,
    onOpenForumInfo: () -> Unit,
    onBtnClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (forum) = forumInfoImmutableHolder
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(
                data = forum.avatar,
                size = 56.dp,
                shape = RoundedCornerShape(16.dp),
                contentDescription = null
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.debounceClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenForumInfo
                    )
                ) {
                    Text(
                        text = stringResource(id = R.string.title_forum, forum.name),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ExtendedTheme.colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                AnimatedVisibility(visible = forum.is_like == 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        LinearProgressIndicator(
                            progress = max(
                                0F,
                                min(
                                    1F,
                                    forum.cur_score * 1.0F / (max(1.0F, forum.levelup_score * 1.0F))
                                )
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(100))
                                .height(6.dp),
                            color = ExtendedTheme.colors.primary,
                            backgroundColor = ExtendedTheme.colors.primaryContainer
                        )
                        Text(
                            text = stringResource(
                                id = R.string.tip_forum_header_liked,
                                forum.user_level.toString(),
                                forum.level_name
                            ),
                            style = MaterialTheme.typography.caption,
                            color = ExtendedTheme.colors.textSecondary,
                            fontSize = 11.sp,
                        )
                    }
                }
            }
            val btnEnabled =
                (forum.is_like != 1) || (forum.sign_in_info?.user_info?.is_sign_in != 1)
            if (LocalAccount.current != null) {
                Button(
                    onClick = onBtnClick,
                    elevation = null,
                    shape = RoundedCornerShape(100),
                    colors = ButtonDefaults.buttonColors(
                        backgroundColor = ExtendedTheme.colors.primary,
                        contentColor = ExtendedTheme.colors.onPrimary,
                        disabledBackgroundColor = ExtendedTheme.colors.primaryContainer,
                        disabledContentColor = ExtendedTheme.colors.onPrimaryContainer,
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    enabled = btnEnabled
                ) {
                    val text = when {
                        forum.is_like != 1 -> stringResource(id = R.string.button_follow)
                        forum.sign_in_info?.user_info?.is_sign_in == 1 -> stringResource(
                            id = R.string.button_signed_in,
                            forum.sign_in_info.user_info.cont_sign_num
                        )

                        else -> stringResource(id = R.string.button_sign_in)
                    }
                    Text(text = text, fontSize = 13.sp)
                }
            }
        }
//        Row(
//            modifier = Modifier
//                .clip(RoundedCornerShape(8.dp))
//                .background(color = ExtendedTheme.colors.chip)
//                .padding(vertical = 20.dp),
//            verticalAlignment = Alignment.CenterVertically,
//        ) {
//            StatCardItem(
//                statNum = forum.member_num,
//                statText = stringResource(id = R.string.text_stat_follow)
//            )
//            HorizontalDivider(color = Color(if (ExtendedTheme.colors.isNightMode) 0xFF808080 else 0xFFDEDEDE))
//            StatCardItem(
//                statNum = forum.thread_num,
//                statText = stringResource(id = R.string.text_stat_threads)
//            )
//            HorizontalDivider(color = Color(if (ExtendedTheme.colors.isNightMode) 0xFF808080 else 0xFFDEDEDE))
//            StatCardItem(
//                statNum = forum.post_num,
//                statText = stringResource(id = R.string.title_stat_posts_num)
//            )
//        }
    }
}

private fun shareForum(context: Context, forumName: String) {
    TiebaUtil.shareText(
        context,
        "https://tieba.baidu.com/f?kw=$forumName",
        context.getString(R.string.title_forum, forumName)
    )
}

private suspend fun sendToDesktop(
    context: Context,
    forum: ForumInfo,
    onSuccess: () -> Unit = {},
    onFailure: (String) -> Unit = {}
) {
    requestPinShortcut(
        context,
        "forum_${forum.id}",
        forum.avatar,
        context.getString(R.string.title_forum, forum.name),
        Intent(Intent.ACTION_VIEW).setData(Uri.parse("tblite://forum/${forum.name}")),
        onSuccess = onSuccess,
        onFailure = onFailure
    )
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
@Destination(
    deepLinks = [
        DeepLink(uriPattern = "tblite://forum/{forumName}")
    ]
)
@Composable
fun ForumPage(
    forumName: String,
    viewModel: ForumViewModel = pageViewModel(),
    navigator: DestinationsNavigator
) {
    if (isEnhancedForumBlocked(forumName)) {
        EnhancedForumBlockedScreen(forumName, navigator)
        return
    }
    val context = LocalContext.current
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(ForumUiIntent.Load(forumName, getSortType(context, forumName)))
        viewModel.initialized = true
    }

    val scaffoldState = rememberScaffoldState()
    val snackbarHostState = scaffoldState.snackbarHostState
    viewModel.onEvent<ForumUiEvent.SignIn.Success> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_sign_success,
                "${it.signBonusPoint}",
                "${it.userSignRank}"
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.SignIn.Failure> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_sign_failed,
                it.errorMsg
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Like.Success> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_like_success,
                it.memberSum,
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Like.Failure> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_like_failed,
                it.errorMsg
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Unlike.Success> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_unlike_success
            )
        )
    }
    viewModel.onEvent<ForumUiEvent.Unlike.Failure> {
        snackbarHostState.showSnackbar(
            message = context.getString(
                R.string.toast_unlike_failed,
                it.errorMsg
            )
        )
    }

    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::isLoading,
        initial = false
    )
    val isError by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::isError,
        initial = false
    )
    val forumInfo by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::forum,
        initial = null
    )
    val tbs by viewModel.uiState.collectPartialAsState(prop1 = ForumUiState::tbs, initial = null)
    val navTabInfo by viewModel.uiState.collectPartialAsState(
        prop1 = ForumUiState::navTabInfo,
        initial = null
    )
    val generalTabs by remember {
        derivedStateOf {
            navTabInfo?.tab?.filter { it.isGeneralTab == 1 }?.filter { it.tabType == TAB_TYPE_GENERAL } ?: emptyList()
        }
    }

    val hasHotTab by remember {
        derivedStateOf { navTabInfo?.tab?.any { it.tabType == TAB_TYPE_HOT } ?: false }
    }
    val hotIndex = 0
    val latestIndex = if (hasHotTab) 1 else 0
    val goodIndex = latestIndex + 1
    val generalStart = goodIndex + 1
    val totalPageCount = generalStart + generalTabs.size

    val account = LocalAccount.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    var heightOffset by rememberSaveable { mutableFloatStateOf(0f) }
    var headerHeight by rememberSaveable {
        mutableFloatStateOf(
            with(density) {
                (Sizes.Large + 16.dp * 2).toPx()
            }
        )
    }

    val isHeaderExpanded by remember {
        derivedStateOf { heightOffset == 0f }
    }

    val isShowTopBarArea by remember {
        derivedStateOf {
            heightOffset.absoluteValue < headerHeight
        }
    }

    val unlikeDialogState = rememberDialogState()

    LaunchedEffect(forumInfo) {
        if (forumInfo != null && !context.appPreferences.incognitoMode) {
            val (forum) = forumInfo as ImmutableHolder<ForumInfo>
            HistoryUtil.saveHistory(
                History(
                    title = context.getString(R.string.title_forum, forum.name),
                    timestamp = System.currentTimeMillis(),
                    avatar = forum.avatar,
                    type = HistoryUtil.TYPE_FORUM,
                    data = forum.name,
                    extras = Json.encodeToString(ForumHistoryExtra(forum.id))
                )
            )
        }
    }

    if (account != null && forumInfo != null) {
        ConfirmDialog(
            dialogState = unlikeDialogState,
            onConfirm = {
                viewModel.send(
                    ForumUiIntent.Unlike(forumInfo!!.get { id }, forumName, tbs ?: account.tbs)
                )
            },
            title = {
                Text(
                    text = stringResource(
                        id = R.string.title_dialog_unfollow_forum,
                        forumName
                    )
                )
            }
        )
    }

    onGlobalEvent<ForumThreadListUiEvent.AddThread>(
        filter = { it.forumName == forumName },
    ) {
        if (account == null) {
            context.toastShort(R.string.title_not_logged_in)
        } else if (forumInfo != null) {
            navigator.navigate(
                ReplyPageDestination(
                    forumId = forumInfo!!.get { id },
                    forumName = forumName,
                    threadId = 0L,
                )
            )
        } else context.toastShort(R.string.toast_add_thread_failed)
    }

    ProvideNavigator(navigator = navigator) {
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isEmpty = forumInfo == null,
            isError = isError,
            isLoading = isLoading,
            onReload = {
                viewModel.send(
                    ForumUiIntent.Load(
                        forumName,
                        getSortType(context, forumName)
                    )
                )
            },
            loadingScreen = {
                LoadingPlaceholder(forumName)
            }
        ) {
            // 仅在 forumInfo != null（navTabInfo 同源就绪）后才创建 PagerState，
            // 首帧 hasHotTab / latestIndex / totalPageCount 已是最终值，绝不提前钉死在 index 0（热门）。
            val initialTab = remember(forumName) {
                resolveInitialForumTab(
                    lastTab = getLastTabIndex(context, forumName),
                    latestIndex = latestIndex,
                    totalPageCount = totalPageCount
                )
            }
            val pagerState = rememberPagerState(
                initialPage = initialTab,
                pageCount = { totalPageCount }
            )
            var lastSavedTab by rememberSaveable(forumName) { mutableIntStateOf(initialTab) }
            val hotListState = rememberLazyListState()
            val latestListState = rememberLazyListState()
            val goodListState = rememberLazyListState()

            val currentPage by remember {
                derivedStateOf {
                    pagerState.currentPage
                }
            }

            // 记住上次浏览的 tab，下次进吧直接回到该 tab
            LaunchedEffect(currentPage) {
                if (currentPage != lastSavedTab) {
                    lastSavedTab = currentPage
                    setLastTabIndex(context, forumName, currentPage)
                }
            }

            val currentListState = when {
                hasHotTab && currentPage == hotIndex -> hotListState
                currentPage == latestIndex -> latestListState
                currentPage == goodIndex -> goodListState
                else -> latestListState
            }

            val currentThreadListType = when {
                hasHotTab && currentPage == hotIndex -> ForumThreadListType.Hot
                currentPage == goodIndex -> ForumThreadListType.Good
                else -> ForumThreadListType.Latest
            }

            val isListAtTop by remember {
                derivedStateOf {
                    currentListState.firstVisibleItemIndex == 0 && currentListState.firstVisibleItemScrollOffset == 0
                }
            }

            val enablePullToRefresh by remember {
                derivedStateOf { currentPage < generalStart && isListAtTop && isHeaderExpanded }
            }

            onGlobalEvent<GlobalEvent.AddThreadSuccess>() {
                coroutineScope.launch {
                    if (currentPage >= generalStart) {
                        emitGlobalEvent(GeneralTabListUiEvent.BackToTop)
                        emitGlobalEvent(GeneralTabListUiEvent.Refresh())
                    } else {
                        emitGlobalEventSuspend(
                            ForumThreadListUiEvent.BackToTop(
                                currentThreadListType
                            )
                        )
                        emitGlobalEventSuspend(
                            ForumThreadListUiEvent.Refresh(
                                currentThreadListType,
                                getSortType(
                                    context,
                                    forumName
                                )
                            )
                        )
                    }
                }
            }

            AdaptiveThreadSplitHost(
                navigator = navigator,
                currentRoute = ForumPageDestination,
            ) {
            MyScaffold(
                scaffoldState = scaffoldState,
                backgroundColor = Color.Transparent,
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    ForumToolbar(
                        forumName = forumName,
                        showTitle = !isShowTopBarArea,
                        menuContent = {
                            DropdownMenuItem(
                                onClick = {
                                    shareForum(context, forumName)
                                    dismiss()
                                }
                            ) {
                                Text(text = stringResource(id = R.string.title_share))
                            }
                            DropdownMenuItem(
                                onClick = {
                                    if (forumInfo != null) {
                                        val (forum) = forumInfo!!
                                        coroutineScope.launch {
                                            sendToDesktop(
                                                context,
                                                forum,
                                                onSuccess = {
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            message = context.getString(
                                                                R.string.toast_send_to_desktop_success
                                                            )
                                                        )
                                                    }
                                                },
                                                onFailure = {
                                                    coroutineScope.launch {
                                                        snackbarHostState.showSnackbar(
                                                            message = context.getString(
                                                                R.string.toast_send_to_desktop_failed,
                                                                it
                                                            )
                                                        )
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    dismiss()
                                }
                            ) {
                                Text(text = stringResource(id = R.string.title_send_to_desktop))
                            }
                            DropdownMenuItem(
                                onClick = {
                                    unlikeDialogState.show()
                                    dismiss()
                                }
                            ) {
                                Text(text = stringResource(id = R.string.title_unfollow))
                            }
                        },
                        forumId = forumInfo?.get { id }
                    )
                },
                floatingActionButton = {
                    if (context.appPreferences.forumFabFunction != "hide" || (context.appPreferences.hideReply == true && context.appPreferences.forumFabFunction == "post")) {
                        FloatingActionButton(
                            onClick = {
                                when (context.appPreferences.forumFabFunction) {
                                    "refresh" -> {
                                        coroutineScope.launch {
                                            if (currentPage >= generalStart) {
                                                emitGlobalEvent(GeneralTabListUiEvent.BackToTop)
                                                emitGlobalEvent(GeneralTabListUiEvent.Refresh())
                                            } else {
                                                emitGlobalEventSuspend(
                                                    ForumThreadListUiEvent.BackToTop(
                                                        currentThreadListType
                                                    )
                                                )
                                                emitGlobalEventSuspend(
                                                    ForumThreadListUiEvent.Refresh(
                                                        currentThreadListType,
                                                        getSortType(
                                                            context,
                                                            forumName
                                                        )
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    "back_to_top" -> {
                                        coroutineScope.launch {
                                            if (currentPage >= generalStart) {
                                                emitGlobalEvent(GeneralTabListUiEvent.BackToTop)
                                            } else {
                                                emitGlobalEvent(
                                                    ForumThreadListUiEvent.BackToTop(
                                                        currentThreadListType
                                                    )
                                                )
                                            }
                                        }
                                    }

                                    else -> {
                                        coroutineScope.launch {
                                            emitGlobalEvent(
                                                ForumThreadListUiEvent.AddThread(forumName)
                                            )
                                        }
                                    }
                                }
                            },
                            backgroundColor = ExtendedTheme.colors.primaryContainer,
                            contentColor = ExtendedTheme.colors.onPrimaryContainer,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            Icon(
                                imageVector = when (context.appPreferences.forumFabFunction) {
                                    "refresh" -> Icons.Rounded.Refresh
                                    "back_to_top" -> Icons.Rounded.VerticalAlignTop
                                    else -> Icons.Rounded.Add
                                },
                                contentDescription = null
                            )
                        }
                    }
                }
            ) { contentPadding ->
                var isFakeLoading by remember { mutableStateOf(false) }
                LaunchedEffect(isFakeLoading) {
                    if (isFakeLoading) {
                        delay(1000)
                        isFakeLoading = false
                    }
                }

                PullToRefreshLayout(
                    refreshing = isFakeLoading,
                    enabled = enablePullToRefresh,
                    onRefresh = {
                        coroutineScope.emitGlobalEvent(
                            ForumThreadListUiEvent.Refresh(
                                currentThreadListType,
                                getSortType(
                                    context,
                                    forumName
                                )
                            )
                        )
                        isFakeLoading = true
                    }
                ) {
                    val headerNestedScrollConnection = remember {
                        object : NestedScrollConnection {
                            override fun onPreScroll(
                                available: Offset,
                                source: NestedScrollSource,
                            ): Offset {
                                if (available.y < 0) {
                                    val prevHeightOffset = heightOffset
                                    heightOffset = max(heightOffset + available.y, -headerHeight)
                                    if (prevHeightOffset != heightOffset) {
                                        return available.copy(x = 0f)
                                    }
                                }

                                return Offset.Zero
                            }

                            override fun onPostScroll(
                                consumed: Offset,
                                available: Offset,
                                source: NestedScrollSource,
                            ): Offset {
                                if (available.y > 0f) {
                                    // Adjust the height offset in case the consumed delta Y is less than what was
                                    // recorded as available delta Y in the pre-scroll.
                                    val prevHeightOffset = heightOffset
                                    heightOffset = min(heightOffset + available.y, 0f)
                                    if (prevHeightOffset != heightOffset) {
                                        return available.copy(x = 0f)
                                    }
                                }

                                return Offset.Zero
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .padding(contentPadding)
                            .nestedScroll(headerNestedScrollConnection)
                    ) {
                        Column {
                            val containerHeight by remember {
                                derivedStateOf {
                                    with(density) {
                                        (headerHeight + heightOffset).toDp()
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .height(containerHeight)
                                    .clipToBounds()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .wrapContentHeight(
                                            align = Alignment.Bottom,
                                            unbounded = true
                                        )
                                        .onSizeChanged {
                                            headerHeight = it.height.toFloat()
                                        }
                                ) {
                                    forumInfo?.let { holder ->
                                        ForumHeader(
                                            forumInfoImmutableHolder = holder,
                                            onOpenForumInfo = {
                                                navigator.navigate(
                                                    ForumDetailPageDestination(
                                                        forumId = holder.get { this.id })
                                                )
                                            },
                                            onBtnClick = {
                                                val (forum) = holder
                                                when {
                                                    forum.is_like != 1 -> viewModel.send(
                                                        ForumUiIntent.Like(
                                                            forum.id,
                                                            forum.name,
                                                            tbs ?: account!!.tbs
                                                        )
                                                    )

                                                    forum.sign_in_info?.user_info?.is_sign_in != 1 -> {
                                                        viewModel.send(
                                                            ForumUiIntent.SignIn(
                                                                forum.id,
                                                                forum.name,
                                                                tbs ?: account!!.tbs
                                                            )
                                                        )
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(16.dp)
                                        )
                                    }
                                }
                            }

                            val tabTextStyle = MaterialTheme.typography.button.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 0.sp
                            )

                            ScrollableTabRow(
                                selectedTabIndex = currentPage,
                                indicator = { tabPositions ->
                                    PagerTabIndicator(
                                        pagerState = pagerState,
                                        tabPositions = tabPositions
                                    )
                                },
                                divider = {},
                                backgroundColor = Color.Transparent,
                                contentColor = ExtendedTheme.colors.primary,
                                edgePadding = 0.dp,
                                modifier = Modifier
                                    .wrapContentWidth(align = Alignment.Start)
                                    .align(Alignment.Start)
                            ) {
                                var currentSortType by remember {
                                    mutableIntStateOf(
                                        getSortType(
                                            context,
                                            forumName
                                        )
                                    )
                                }
                                if (hasHotTab) {
                                    Tab(
                                        selected = currentPage == hotIndex,
                                        onClick = {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(hotIndex)
                                            }
                                        },
                                        selectedContentColor = ExtendedTheme.colors.primary,
                                        unselectedContentColor = ExtendedTheme.colors.textSecondary
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .padding(horizontal = 16.dp)
                                        ) {
                                            Text(
                                                text = stringResource(id = R.string.tab_forum_hot),
                                                style = tabTextStyle
                                            )
                                        }
                                    }
                                }
                                TabClickMenu(
                                    selected = currentPage == latestIndex,
                                    onClick = {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(latestIndex)
                                        }
                                    },
                                    text = {
                                        Text(
                                            text = stringResource(id = R.string.tab_forum_latest),
                                            style = tabTextStyle
                                        )
                                    },
                                    menuContent = {
                                        ListSinglePicker(
                                            itemTitles = persistentListOf(
                                                stringResource(id = R.string.title_sort_by_reply),
                                                stringResource(id = R.string.title_sort_by_send),
                                                stringResource(id = R.string.title_sort_only_followed)
                                            ),
                                            itemValues = persistentListOf(0, 1, 2),
                                            selectedPosition = currentSortType,
                                            onItemSelected = { _, _, value, changed ->
                                                if (changed) {
                                                    currentSortType = value
                                                    coroutineScope.launch {
                                                        setSortType(context, forumName, value)
                                                        emitGlobalEvent(
                                                            ForumThreadListUiEvent.Refresh(
                                                                ForumThreadListType.Latest,
                                                                value
                                                            )
                                                        )
                                                    }
                                                }
                                                dismiss()
                                            }
                                        )
                                    },
                                    selectedContentColor = ExtendedTheme.colors.primary,
                                    unselectedContentColor = ExtendedTheme.colors.textSecondary
                                )
                                Tab(
                                    selected = currentPage == goodIndex,
                                    onClick = {
                                        coroutineScope.launch {
                                            pagerState.animateScrollToPage(goodIndex)
                                        }
                                    },
                                    selectedContentColor = ExtendedTheme.colors.primary,
                                    unselectedContentColor = ExtendedTheme.colors.textSecondary
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .padding(horizontal = 16.dp)
                                    ) {
                                        Text(
                                            text = stringResource(id = R.string.tab_forum_good),
                                            style = tabTextStyle
                                        )
                                    }
                                }
                                generalTabs.forEach { tab ->
                                    val tabIndex = generalStart + generalTabs.indexOf(tab)
                                    var currentSortIndex by remember(tab.tabId) {
                                        mutableIntStateOf(0)
                                    }
                                    if (tab.sort_menu.isNotEmpty()) {
                                        TabClickMenu(
                                            selected = currentPage == tabIndex,
                                            onClick = {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(tabIndex)
                                                }
                                            },
                                            text = {
                                                Text(
                                                    text = tab.tabName,
                                                    style = tabTextStyle
                                                )
                                            },
                                            menuContent = {
                                                ListSinglePicker(
                                                    itemTitles = tab.sort_menu.map { it.text }.toImmutableList(),
                                                    itemValues = tab.sort_menu.map { it.source_id }.toImmutableList(),
                                                    selectedPosition = currentSortIndex,
                                                    onItemSelected = { position, _, value, changed ->
                                                        if (changed) {
                                                            currentSortIndex = position
                                                            coroutineScope.launch {
                                                                emitGlobalEvent(GeneralTabListUiEvent.Refresh(sortType = value))
                                                            }
                                                        }
                                                        dismiss()
                                                    }
                                                )
                                            },
                                            selectedContentColor = ExtendedTheme.colors.primary,
                                            unselectedContentColor = ExtendedTheme.colors.textSecondary
                                        )
                                    } else {
                                        Tab(
                                            selected = currentPage == tabIndex,
                                            onClick = {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(tabIndex)
                                                }
                                            },
                                            selectedContentColor = ExtendedTheme.colors.primary,
                                            unselectedContentColor = ExtendedTheme.colors.textSecondary
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .padding(horizontal = 16.dp)
                                            ) {
                                                Text(
                                                    text = tab.tabName,
                                                    style = tabTextStyle
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val currentForum = forumInfo?.get { SimpleForum(id = id, name = name, avatar = avatar) }
                            if (currentForum != null) {
                                LazyLoadHorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxSize(),
                                    key = { it },
                                    verticalAlignment = Alignment.Top,
                                    userScrollEnabled = true,
                                ) { pageIndex ->
                                    when {
                                        hasHotTab && pageIndex == hotIndex -> ForumThreadListPage(
                                            forum = currentForum,
                                            type = ForumThreadListType.Hot,
                                            lazyListState = hotListState
                                        )
                                        pageIndex == latestIndex -> ForumThreadListPage(
                                            forum = currentForum,
                                            type = ForumThreadListType.Latest,
                                            lazyListState = latestListState
                                        )
                                        pageIndex == goodIndex -> ForumThreadListPage(
                                            forum = currentForum,
                                            type = ForumThreadListType.Good,
                                            lazyListState = goodListState
                                        )
                                        else -> {
                                            val tabIndex = pageIndex - generalStart
                                            if (tabIndex in generalTabs.indices) {
                                                GeneralTabListPage(
                                                    forum = currentForum,
                                                    navTabInfo = generalTabs[tabIndex],
                                                    viewModel = pageViewModel(key = "general_tab_$tabIndex"),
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
    }
}

@Composable
fun LoadingPlaceholder(
    forumName: String
) {
    val context = LocalContext.current

    MyScaffold(
        backgroundColor = Color.Transparent,
        modifier = Modifier
            .fillMaxSize(),
        topBar = {
            ForumToolbar(
                forumName = forumName,
                showTitle = false,
                menuContent = {
                    DropdownMenuItem(
                        onClick = {
                            shareForum(context, forumName)
                            dismiss()
                        }
                    ) {
                        Text(text = stringResource(id = R.string.title_share))
                    }
                }
            )
        }
    ) { contentPadding ->
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ForumHeaderPlaceholder(
                forumName = forumName,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            )
            Row(modifier = Modifier.height(48.dp)) {
                persistentListOf(
                    stringResource(id = R.string.tab_forum_latest),
                    stringResource(id = R.string.tab_forum_good),
                ).fastForEach {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = it,
                            modifier = Modifier.placeholder(
                                visible = true,
                                color = MaterialTheme.colors.onSurface.copy(alpha = 0.08f),
                                highlight = PlaceholderHighlight.shimmer(),
                            ),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.sp,
                            style = MaterialTheme.typography.button,
                        )
                    }
                }
            }
            repeat(4) {
                FeedCardPlaceholder()
            }
        }
    }
}

@Composable
private fun BackNavigationIconPlaceholder() {
    IconButton(
        onClick = {},
        enabled = false,
        modifier = Modifier.alpha(0f)
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = null
        )
    }
}

@Composable
private fun ForumToolbar(
    forumName: String,
    showTitle: Boolean,
    menuContent: @Composable (MenuScope.() -> Unit)? = null,
    forumId: Long? = null,
) {
    val navigator = LocalNavigator.current
    Toolbar(
        title = {
            if (showTitle) Text(
                text = stringResource(
                    id = R.string.title_forum,
                    forumName
                )
            )
        },
        navigationIcon = {
            BackNavigationIcon(onBackPressed = {
                val navigateUp =
                    navigator.navigateUp()
            })
        },
        actions = {
            if (forumId != null) {
                var lastClickTime by remember { mutableLongStateOf(0L) }
                IconButton(
                    onClick = {
                        val currentTime = System.currentTimeMillis()
                        if (currentTime - lastClickTime >= 500L) {
                            navigator.navigate(ForumSearchPostPageDestination(forumName, forumId))
                        }
                        lastClickTime = currentTime
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(id = R.string.btn_search_in_forum)
                    )
                }
            }
            Box {
                if (menuContent != null) {
                    val menuState = rememberMenuState()
                    ClickMenu(
                        menuContent = menuContent,
                        menuState = menuState,
                        triggerShape = CircleShape
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = stringResource(id = R.string.btn_more)
                            )
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun RowScope.StatCardItem(
    statNum: Int,
    statText: String
) {
    Column(
        modifier = Modifier.weight(1f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = statNum.getShortNumString(),
            style = MaterialTheme.typography.h5,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = statText,
            fontSize = 12.sp,
            color = ExtendedTheme.colors.textSecondary
        )
    }
}
