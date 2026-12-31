package com.huanchengfly.tieba.post.ui.page.forum

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.FloatingActionButton
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.zIndex
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.eygraber.compose.placeholder.PlaceholderHighlight
import com.eygraber.compose.placeholder.material.placeholder
import com.eygraber.compose.placeholder.material.shimmer
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.FrsTabInfo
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
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ForumDetailPageDestination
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
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIsland
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIslandButton
import com.huanchengfly.tieba.post.ui.widgets.compose.Toolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.isEnhancedForumBlocked
import com.huanchengfly.tieba.post.ui.widgets.compose.picker.ListSinglePicker
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.AdaptiveFeedSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.compose.calcStatusBarColor
import com.huanchengfly.tieba.post.utils.requestPinShortcut
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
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
    val configuration = LocalConfiguration.current
    val reducedMotion = LocalReducedMotion.current
    val isCompactToolbar = configuration.screenWidthDp < 600
    val canDockTabsInToolbar = true
    val toolbarHeight = 56.dp
    val expandedTabHeight = 48.dp
    val dockedTabHeight = 38.dp
    val toolbarHeightPx = with(density) { toolbarHeight.toPx() }
    val expandedTabHeightPx = with(density) { expandedTabHeight.toPx() }
    val dockedTabHeightPx = with(density) { dockedTabHeight.toPx() }

    var heightOffset by rememberSaveable { mutableFloatStateOf(0f) }
    var headerHeight by rememberSaveable {
        mutableFloatStateOf(
            with(density) {
                (Sizes.Large + 16.dp * 2).toPx()
            }
        )
    }

    val maxCollapsePx by remember(canDockTabsInToolbar, expandedTabHeightPx) {
        derivedStateOf {
            if (canDockTabsInToolbar) headerHeight + expandedTabHeightPx else headerHeight
        }
    }

    LaunchedEffect(maxCollapsePx) {
        val clamped = heightOffset.coerceIn(-maxCollapsePx, 0f)
        if (clamped != heightOffset) {
            heightOffset = clamped
        }
    }

    val isHeaderExpanded by remember {
        derivedStateOf { heightOffset >= -0.5f }
    }

    val headerProgress by remember {
        derivedStateOf {
            ((-heightOffset).coerceIn(0f, headerHeight) / headerHeight.coerceAtLeast(1f)).coerceIn(0f, 1f)
        }
    }

    val tabDockProgress by remember(canDockTabsInToolbar, expandedTabHeightPx) {
        derivedStateOf {
            if (!canDockTabsInToolbar) 0f
            else ((-heightOffset - headerHeight) / expandedTabHeightPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
        }
    }

    val titleProgress by remember {
        derivedStateOf {
            ((headerProgress - 0.52f) / 0.48f).coerceIn(0f, 1f)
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
            val hotGridState = rememberLazyStaggeredGridState()
            val latestGridState = rememberLazyStaggeredGridState()
            val goodGridState = rememberLazyStaggeredGridState()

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

            val currentGridState = when {
                hasHotTab && currentPage == hotIndex -> hotGridState
                currentPage == latestIndex -> latestGridState
                currentPage == goodIndex -> goodGridState
                else -> latestGridState
            }

            val currentThreadListType = when {
                hasHotTab && currentPage == hotIndex -> ForumThreadListType.Hot
                currentPage == goodIndex -> ForumThreadListType.Good
                else -> ForumThreadListType.Latest
            }

            val isListAtTop by remember {
                derivedStateOf {
                    currentListState.firstVisibleItemIndex == 0 &&
                        currentListState.firstVisibleItemScrollOffset == 0 &&
                        currentGridState.firstVisibleItemIndex == 0 &&
                        currentGridState.firstVisibleItemScrollOffset == 0
                }
            }

            val enablePullToRefresh by remember {
                derivedStateOf { currentPage < generalStart && isListAtTop && isHeaderExpanded }
            }

            val animateHeaderTo: (Float) -> Unit = { target ->
                coroutineScope.launch {
                    val anim = Animatable(heightOffset)
                    anim.animateTo(
                        targetValue = target.coerceIn(-maxCollapsePx, 0f),
                        animationSpec = tween(
                            durationMillis = if (reducedMotion) 0 else MotionTokens.DurationFast,
                            easing = MotionTokens.EasingStandard,
                        ),
                    ) {
                        heightOffset = value
                    }
                }
            }

            onGlobalEvent<GlobalEvent.AddThreadSuccess>() {
                coroutineScope.launch {
                    animateHeaderTo(0f)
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

            val forumMenuContent: @Composable MenuScope.() -> Unit = {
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
            }

            MyScaffold(
                scaffoldState = scaffoldState,
                backgroundColor = Color.Transparent,
                modifier = Modifier.fillMaxSize(),
                floatingActionButton = {
                    if (context.appPreferences.forumFabFunction != "hide" || (context.appPreferences.hideReply == true && context.appPreferences.forumFabFunction == "post")) {
                        FloatingActionButton(
                            onClick = {
                                when (context.appPreferences.forumFabFunction) {
                                    "refresh" -> {
                                        coroutineScope.launch {
                                            animateHeaderTo(0f)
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
                                            animateHeaderTo(0f)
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

                val headerNestedScrollConnection = remember(canDockTabsInToolbar) {
                    object : NestedScrollConnection {
                        override fun onPreScroll(
                            available: Offset,
                            source: NestedScrollSource,
                        ): Offset {
                            if (available.y < 0f) {
                                val prevHeightOffset = heightOffset
                                heightOffset = max(heightOffset + available.y, -maxCollapsePx)
                                if (prevHeightOffset != heightOffset) {
                                    return Offset(0f, heightOffset - prevHeightOffset)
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
                                val prevHeightOffset = heightOffset
                                heightOffset = min(heightOffset + available.y, 0f)
                                if (prevHeightOffset != heightOffset) {
                                    return Offset(0f, heightOffset - prevHeightOffset)
                                }
                            }
                            return Offset.Zero
                        }

                        override suspend fun onPostFling(
                            consumed: Velocity,
                            available: Velocity,
                        ): Velocity {
                            if (canDockTabsInToolbar && tabDockProgress in 0.02f..0.98f) {
                                val target = if (tabDockProgress >= 0.42f) -maxCollapsePx else -headerHeight
                                animateHeaderTo(target)
                            }
                            return Velocity.Zero
                        }
                    }
                }

                val forumTabs = remember(hasHotTab, generalTabs, context) {
                    buildList {
                        if (hasHotTab) {
                            add(
                                ForumTabSpec(
                                    index = hotIndex,
                                    title = context.getString(R.string.tab_forum_hot),
                                    isLatest = false,
                                )
                            )
                        }
                        add(
                            ForumTabSpec(
                                index = latestIndex,
                                title = context.getString(R.string.tab_forum_latest),
                                isLatest = true,
                            )
                        )
                        add(
                            ForumTabSpec(
                                index = goodIndex,
                                title = context.getString(R.string.tab_forum_good),
                                isLatest = false,
                            )
                        )
                        generalTabs.forEachIndexed { idx, tab ->
                            add(
                                ForumTabSpec(
                                    index = generalStart + idx,
                                    title = tab.tabName,
                                    isLatest = false,
                                    generalTab = tab,
                                )
                            )
                        }
                    }
                }
                var currentSortType by remember(forumName) {
                    mutableIntStateOf(getSortType(context, forumName))
                }
                val generalSortIndexMap = remember(forumName) { mutableStateMapOf<Int, Int>() }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding)
                        .nestedScroll(headerNestedScrollConnection),
                ) {
                    Spacer(
                        modifier = Modifier
                            .windowInsetsTopHeight(WindowInsets.statusBars)
                            .fillMaxWidth()
                            .background(ExtendedTheme.colors.topBar.calcStatusBarColor())
                    )
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        val containerWidthPx = with(density) { maxWidth.toPx() }
                        var leftSlotWidthPx by remember { mutableIntStateOf(0) }
                        var leftAvatarOnlyWidthPx by remember { mutableIntStateOf(0) }
                        var rightSlotWidthPx by remember { mutableIntStateOf(0) }
                        var primaryThreeWidthPx by remember { mutableFloatStateOf(0f) }

                        val headerVisiblePx = (headerHeight - (-heightOffset).coerceIn(0f, headerHeight)).coerceAtLeast(0f)
                        val headerVisibleDp = with(density) { headerVisiblePx.toDp() }
                        val tabSlotHeightDp = lerpDp(expandedTabHeight, 0.dp, tabDockProgress)

                        // Layer 1: 主体内容（头部 + 分类栏占位 + 帖子流）
                        Column(modifier = Modifier.fillMaxSize()) {
                            Spacer(modifier = Modifier.height(toolbarHeight))

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(headerVisibleDp)
                                    .clipToBounds()
                                    .alpha((1f - headerProgress * 0.85f).coerceIn(0f, 1f)),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .wrapContentHeight(
                                            align = Alignment.Bottom,
                                            unbounded = true
                                        )
                                        .onSizeChanged {
                                            if (it.height > 0) {
                                                headerHeight = it.height.toFloat()
                                            }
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

                            Spacer(modifier = Modifier.height(tabSlotHeightDp))

                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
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
                                                    lazyListState = hotListState,
                                                    staggeredGridState = hotGridState,
                                                )
                                                pageIndex == latestIndex -> ForumThreadListPage(
                                                    forum = currentForum,
                                                    type = ForumThreadListType.Latest,
                                                    lazyListState = latestListState,
                                                    staggeredGridState = latestGridState,
                                                )
                                                pageIndex == goodIndex -> ForumThreadListPage(
                                                    forum = currentForum,
                                                    type = ForumThreadListType.Good,
                                                    lazyListState = goodListState,
                                                    staggeredGridState = goodGridState,
                                                )
                                                else -> {
                                                    val tabIndex = pageIndex - generalStart
                                                    if (tabIndex in generalTabs.indices) {
                                                        GeneralTabListPage(
                                                            forum = currentForum,
                                                            navTabInfo = generalTabs[tabIndex],
                                                            viewModel = pageViewModel(key = "general_tab_$tabIndex"),
                                                            isHeaderExpanded = isHeaderExpanded,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Layer 2: 顶部导航栏（左返回+吧头像吧名，右搜索+更多）
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .fillMaxWidth()
                                .height(toolbarHeight)
                                .background(ExtendedTheme.colors.topBar)
                                .padding(horizontal = 4.dp)
                                .zIndex(1f),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.onSizeChanged { leftSlotWidthPx = it.width },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.onSizeChanged { leftAvatarOnlyWidthPx = it.width },
                                ) {
                                    BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                                    val forumAvatar = forumInfo?.get { avatar }
                                    if (!forumAvatar.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .alpha(titleProgress)
                                                .clip(CircleShape)
                                                .then(
                                                    if (titleProgress > 0.5f && forumInfo != null) {
                                                        Modifier.debounceClickable(onClick = {
                                                            navigator.navigate(
                                                                ForumDetailPageDestination(forumId = forumInfo!!.get { id })
                                                            )
                                                        })
                                                    } else Modifier
                                                )
                                                .padding(2.dp),
                                        ) {
                                            Avatar(
                                                data = forumAvatar,
                                                size = 26.dp,
                                                contentDescription = forumInfo?.get { name }?.takeIf { it.isNotBlank() } ?: forumName,
                                            )
                                        }
                                    }
                                }
                                val displayForumName = forumInfo?.get { name }?.takeIf { it.isNotBlank() } ?: forumName
                                val titleTextAlpha = if (isCompactToolbar) {
                                    (titleProgress * (1f - tabDockProgress * 1.4f)).coerceIn(0f, 1f)
                                } else {
                                    titleProgress
                                }
                                if (!isCompactToolbar || titleTextAlpha > 0.01f) {
                                    Text(
                                        text = stringResource(id = R.string.title_forum, displayForumName),
                                        color = ExtendedTheme.colors.onTopBar,
                                        fontSize = 16.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .alpha(titleTextAlpha)
                                            .padding(start = 6.dp, end = 4.dp)
                                            .widthIn(max = if (isCompactToolbar) 160.dp else 180.dp)
                                            .then(
                                                if (titleTextAlpha > 0.5f && forumInfo != null) {
                                                    Modifier.debounceClickable(onClick = {
                                                        navigator.navigate(
                                                            ForumDetailPageDestination(forumId = forumInfo!!.get { id })
                                                        )
                                                    })
                                                } else Modifier
                                            ),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .onSizeChanged { rightSlotWidthPx = it.width }
                                    .padding(end = 12.dp),
                            ) {
                                val forumId = forumInfo?.get { id }
                                TopActionIsland {
                                    if (forumId != null) {
                                        var lastClickTime by remember { mutableLongStateOf(0L) }
                                        TopActionIslandButton(
                                            icon = Icons.Rounded.Search,
                                            description = stringResource(id = R.string.btn_search_in_forum),
                                            onClick = {
                                                val currentTime = System.currentTimeMillis()
                                                if (currentTime - lastClickTime >= 500L) {
                                                    navigator.navigate(ForumSearchPostPageDestination(forumName, forumId))
                                                }
                                                lastClickTime = currentTime
                                            },
                                        )
                                    }
                                    Box {
                                        val menuState = rememberMenuState()
                                        ClickMenu(
                                            menuContent = forumMenuContent,
                                            menuState = menuState,
                                            triggerShape = CircleShape
                                        ) {
                                            Box(
                                                modifier = Modifier.size(36.dp).clip(CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.MoreVert,
                                                    contentDescription = stringResource(id = R.string.btn_more),
                                                    tint = ExtendedTheme.colors.text,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Layer 3: 一镜到底分类栏（宽屏与竖屏默认均支持随上滑丝滑滑入顶栏胶囊）
                        val expandedY = toolbarHeightPx + headerVisiblePx
                        val dockedY = (toolbarHeightPx - dockedTabHeightPx) / 2f
                        val currentYPx = expandedY + (dockedY - expandedY) * tabDockProgress
                        val expandedStartPx = with(density) { 4.dp.toPx() }
                        val dockedAnchorPx = if (isCompactToolbar) {
                            leftAvatarOnlyWidthPx + with(density) { 8.dp.toPx() }
                        } else {
                            leftSlotWidthPx + with(density) { 14.dp.toPx() }
                        }
                        val currentStartPx = expandedStartPx + (dockedAnchorPx - expandedStartPx) * tabDockProgress

                        val hasOverflowTabs = forumTabs.size > 3
                        val middleAvailablePx = (
                            containerWidthPx - dockedAnchorPx - rightSlotWidthPx - with(density) { (if (isCompactToolbar) 8.dp else 14.dp).toPx() }
                            ).coerceAtLeast(with(density) { 140.dp.toPx() })
                        val overflowButtonSlotPx = if (hasOverflowTabs) with(density) { (if (isCompactToolbar) 30.dp else 36.dp).toPx() } else 0f
                        val desiredThreeTabWidthPx = if (primaryThreeWidthPx > 0f) {
                            primaryThreeWidthPx + overflowButtonSlotPx + with(density) { (if (isCompactToolbar) 6.dp else 10.dp).toPx() }
                        } else {
                            with(density) { (if (isCompactToolbar) 188.dp else 228.dp).toPx() }
                        }
                        val dockedMaxWidthPx = if (hasOverflowTabs) {
                            desiredThreeTabWidthPx.coerceIn(with(density) { 140.dp.toPx() }, middleAvailablePx)
                        } else {
                            middleAvailablePx
                        }
                        val expandedMaxWidthPx = (containerWidthPx - with(density) { 8.dp.toPx() }).coerceAtLeast(160f)
                        val currentMaxWidthDp = with(density) {
                            (expandedMaxWidthPx + (dockedMaxWidthPx - expandedMaxWidthPx) * tabDockProgress).toDp()
                        }
                        val currentTabHeightDp = lerpDp(expandedTabHeight, dockedTabHeight, tabDockProgress)

                        ForumMorphingTabBar(
                            tabs = forumTabs,
                            selectedIndex = currentPage,
                            dockProgress = tabDockProgress,
                            compact = isCompactToolbar,
                            height = currentTabHeightDp,
                            maxWidth = currentMaxWidthDp,
                            currentSortType = currentSortType,
                            generalSortIndexMap = generalSortIndexMap,
                            onSelectTab = { idx ->
                                coroutineScope.launch {
                                    pagerState.animateScrollToPage(idx)
                                }
                            },
                            onSelectLatestSort = { value ->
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
                            },
                            onSelectGeneralSort = { tabId, position, value ->
                                generalSortIndexMap[tabId] = position
                                coroutineScope.launch {
                                    emitGlobalEvent(GeneralTabListUiEvent.Refresh(sortType = value))
                                }
                            },
                            onPrimaryThreeMeasured = { widthPx ->
                                if (widthPx > 0f && (primaryThreeWidthPx - widthPx).absoluteValue > 1f) {
                                    primaryThreeWidthPx = widthPx
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset {
                                    IntOffset(
                                        x = currentStartPx.roundToInt(),
                                        y = currentYPx.roundToInt(),
                                    )
                                }
                                .zIndex(2f),
                        )
                    }
                }
            }
        }
    }
}

private data class ForumTabSpec(
    val index: Int,
    val title: String,
    val isLatest: Boolean = false,
    val generalTab: FrsTabInfo? = null,
) {
    val hasSortMenu: Boolean
        get() = isLatest || !generalTab?.sort_menu.isNullOrEmpty()
}

@Composable
private fun ForumMorphingTabBar(
    tabs: List<ForumTabSpec>,
    selectedIndex: Int,
    dockProgress: Float,
    compact: Boolean,
    height: androidx.compose.ui.unit.Dp,
    maxWidth: androidx.compose.ui.unit.Dp,
    currentSortType: Int,
    generalSortIndexMap: Map<Int, Int>,
    onSelectTab: (Int) -> Unit,
    onSelectLatestSort: (Int) -> Unit,
    onSelectGeneralSort: (tabId: Int, position: Int, value: Int) -> Unit,
    onPrimaryThreeMeasured: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val scrollState = rememberScrollState()
    val tabBounds = remember { mutableStateMapOf<Int, Pair<Float, Float>>() }
    var overflowMenuExpanded by remember { mutableStateOf(false) }
    val hasOverflow = tabs.size > 3
    val isDocked = dockProgress > 0.55f
    val pillBaseColor = if (colors.card == colors.background) colors.floorCard else colors.card
    val containerBg = lerpColor(
        Color.Transparent,
        pillBaseColor.copy(alpha = if (colors.isNightMode) 0.90f else 0.94f),
        dockProgress,
    )
    val borderColor = lerpColor(
        Color.Transparent,
        colors.divider.copy(alpha = if (colors.isNightMode) 0.48f else 0.68f),
        dockProgress,
    )
    val activeRearTab = selectedIndex >= 3

    // 停靠态下：切到前三个主标签时自动回零（默认只展示三个主要标签），切到后排标签时自动滚动可见
    LaunchedEffect(selectedIndex, isDocked) {
        if (!isDocked) return@LaunchedEffect
        if (selectedIndex <= 2) {
            scrollState.animateScrollTo(0)
        } else {
            val bounds = tabBounds[selectedIndex] ?: return@LaunchedEffect
            val target = (bounds.first - 16f).coerceAtLeast(0f).roundToInt()
            scrollState.animateScrollTo(target)
        }
    }

    Row(
        modifier = modifier
            .widthIn(max = maxWidth)
            .height(height)
            .clip(RoundedCornerShape(lerpDp(0.dp, 100.dp, dockProgress)))
            .background(containerBg)
            .then(
                if (dockProgress > 0.05f) {
                    Modifier.border(0.5.dp, borderColor, RoundedCornerShape(100))
                } else Modifier
            )
            .padding(horizontal = lerpDp(0.dp, 4.dp, dockProgress)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxHeight(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .horizontalScroll(scrollState),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(lerpDp(2.dp, 2.dp, dockProgress)),
            ) {
                tabs.forEachIndexed { idx, tab ->
                    val isSelected = selectedIndex == tab.index
                    var sortMenuOpen by remember(tab.index) { mutableStateOf(false) }
                    val pillColor = if (isSelected) {
                        colors.primaryContainer.copy(alpha = dockProgress)
                    } else Color.Transparent
                    val textColor = when {
                        isSelected && dockProgress > 0.5f -> colors.onPrimaryContainer
                        isSelected -> colors.primary
                        else -> colors.textSecondary
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = lerpDp(4.dp, 3.dp, dockProgress))
                            .onGloballyPositioned { coords ->
                                val x = coords.positionInParent().x
                                val w = coords.size.width.toFloat()
                                tabBounds[tab.index] = x to w
                                if (idx == min(2, tabs.lastIndex)) {
                                    onPrimaryThreeMeasured(x + w)
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(100))
                                .background(pillColor)
                                .debounceClickable(onClick = {
                                    if (isSelected && tab.hasSortMenu) {
                                        sortMenuOpen = true
                                    } else {
                                        onSelectTab(tab.index)
                                    }
                                })
                                .padding(horizontal = lerpDp(14.dp, if (compact) 8.dp else 12.dp, dockProgress)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(1.dp),
                            ) {
                                Text(
                                    text = tab.title,
                                    color = textColor,
                                    fontSize = if (compact && dockProgress > 0.5f) 12.5.sp else 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                if (tab.hasSortMenu && isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.ArrowDropDown,
                                        contentDescription = null,
                                        tint = textColor,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            if (isSelected && dockProgress < 0.92f) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .width(20.dp)
                                        .height(2.5.dp)
                                        .alpha(1f - dockProgress)
                                        .clip(RoundedCornerShape(100))
                                        .background(colors.primary),
                                )
                            }
                        }

                        if (tab.hasSortMenu) {
                            DropdownMenu(
                                expanded = sortMenuOpen,
                                onDismissRequest = { sortMenuOpen = false },
                            ) {
                                if (tab.isLatest) {
                                    ListSinglePicker(
                                        itemTitles = persistentListOf(
                                            stringResource(id = R.string.title_sort_by_reply),
                                            stringResource(id = R.string.title_sort_by_send),
                                            stringResource(id = R.string.title_sort_only_followed)
                                        ),
                                        itemValues = persistentListOf(0, 1, 2),
                                        selectedPosition = currentSortType,
                                        onItemSelected = { _, _, value, changed ->
                                            if (changed) onSelectLatestSort(value)
                                            sortMenuOpen = false
                                        }
                                    )
                                } else {
                                    val gTab = tab.generalTab
                                    if (gTab != null && gTab.sort_menu.isNotEmpty()) {
                                        val selectedSortPos = generalSortIndexMap[gTab.tabId] ?: 0
                                        ListSinglePicker(
                                            itemTitles = gTab.sort_menu.map { it.text }.toImmutableList(),
                                            itemValues = gTab.sort_menu.map { it.source_id }.toImmutableList(),
                                            selectedPosition = selectedSortPos,
                                            onItemSelected = { position, _, value, changed ->
                                                if (changed) onSelectGeneralSort(gTab.tabId, position, value)
                                                sortMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 停靠态右缘柔和渐隐，提示可向右滑动查看后排分类
            if (dockProgress > 0.25f && hasOverflow && scrollState.canScrollForward) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(16.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    pillBaseColor.copy(alpha = (0.92f * dockProgress).coerceIn(0f, 1f)),
                                )
                            )
                        )
                )
            }
        }

        // 右侧「>」切换按钮：停靠态渐显，点击可快速切换全部后排分类
        if (hasOverflow && dockProgress > 0.05f) {
            Box(
                modifier = Modifier
                    .width(lerpDp(0.dp, 32.dp, dockProgress))
                    .fillMaxHeight()
                    .alpha(dockProgress),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .width(0.5.dp)
                            .height(16.dp)
                            .background(colors.divider.copy(alpha = 0.65f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (activeRearTab) colors.primaryContainer.copy(alpha = 0.55f)
                                else Color.Transparent
                            )
                            .debounceClickable(onClick = { overflowMenuExpanded = true }),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(id = R.string.btn_more),
                            tint = if (activeRearTab) colors.primary else colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                DropdownMenu(
                    expanded = overflowMenuExpanded,
                    onDismissRequest = { overflowMenuExpanded = false },
                ) {
                    tabs.forEach { tab ->
                        val isCurrent = tab.index == selectedIndex
                        DropdownMenuItem(
                            onClick = {
                                overflowMenuExpanded = false
                                onSelectTab(tab.index)
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.widthIn(min = 128.dp),
                            ) {
                                Text(
                                    text = tab.title,
                                    color = if (isCurrent) colors.primary else colors.text,
                                    fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                                    fontSize = 14.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isCurrent) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(16.dp),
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
            AdaptiveFeedSkeleton()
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
