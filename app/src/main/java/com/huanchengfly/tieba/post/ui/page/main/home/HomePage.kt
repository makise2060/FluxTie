package com.huanchengfly.tieba.post.ui.page.main.home

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Alignment.Companion.CenterVertically
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalRootWindowSizeClass
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.OKSignSettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SearchPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.SettingsPageDestination
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.page.main.adaptive.resolveAdaptiveSpec
import com.huanchengfly.tieba.post.ui.page.settings.search.SettingsDestination
import com.huanchengfly.tieba.post.ui.page.main.LocalMainBottomInsets
import com.huanchengfly.tieba.post.ui.page.main.LocalShowMainPageSearch
import com.huanchengfly.tieba.post.ui.page.main.LocalUsesNavigationRail
import com.huanchengfly.tieba.post.ui.widgets.compose.AccountNavIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyVerticalGrid
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.TextButton
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIsland
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIslandButton
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TiebaUtil
import androidx.compose.ui.platform.LocalDensity
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.huanchengfly.tieba.post.rememberPreferenceAsState
import com.huanchengfly.tieba.post.utils.appPreferences

private fun getGridCells(
    listSingle: Boolean,
    largeText: Boolean = false,
): GridCells {
    return if (listSingle || largeText) {
        GridCells.Fixed(1)
    } else {
        GridCells.Adaptive(172.dp)
    }
}

@Composable
private fun homeCardSurfaceColor(): Color {
    val colors = ExtendedTheme.colors
    return if (colors.card == colors.background) colors.floorCard else colors.card
}

@Preview("SearchBoxPreview")
@Composable
fun SearchBoxPreview() {
    SearchBox(
        backgroundColor = Color(0xFFF8F8F8),
        contentColor = Color(0xFFBFBFBF),
        onClick = {}
    )
}

@Composable
fun SearchBox(
    modifier: Modifier = Modifier,
    backgroundColor: Color = homeCardSurfaceColor(),
    contentColor: Color = ExtendedTheme.colors.textSecondary,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Surface(
            color = backgroundColor,
            contentColor = contentColor,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .debounceClickable(onClick = onClick)
        ) {
            Row(
                verticalAlignment = CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(id = R.string.hint_search),
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    trailingText: String? = null,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
) {
    val colors = ExtendedTheme.colors
    Row(
        verticalAlignment = CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onClick,
                    )
                } else Modifier
            )
            .padding(horizontal = 4.dp, vertical = 3.dp),
    ) {
        Text(
            text = title,
            color = colors.textSecondary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        if (trailingText != null) {
            Text(
                text = trailingText,
                color = colors.textSecondary.copy(alpha = 0.78f),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Normal,
            )
        }
        trailingContent?.invoke()
    }
}

@Composable
private fun ForumItemMenuContent(
    menuState: MenuState,
    isTopForum: Boolean,
    onDeleteTopForum: () -> Unit,
    onAddTopForum: () -> Unit,
    onCopyName: () -> Unit,
    onUnfollow: () -> Unit,
) {
    DropdownMenuItem(
        onClick = {
            if (isTopForum) {
                onDeleteTopForum()
            } else {
                onAddTopForum()
            }
            menuState.expanded = false
        }
    ) {
        if (isTopForum) {
            Text(text = stringResource(id = R.string.menu_top_del))
        } else {
            Text(text = stringResource(id = R.string.menu_top))
        }
    }
    DropdownMenuItem(
        onClick = {
            onCopyName()
            menuState.expanded = false
        }
    ) {
        Text(text = stringResource(id = R.string.title_copy_forum_name))
    }
    DropdownMenuItem(
        onClick = {
            onUnfollow()
            menuState.expanded = false
        }
    ) {
        Text(text = stringResource(id = R.string.button_unfollow))
    }
}

@Composable
private fun ForumLevelBadge(levelId: String, isSign: Boolean, compact: Boolean = false) {
    val colors = ExtendedTheme.colors
    val badgeBg = if (isSign) colors.primaryContainer else colors.floorCard
    val badgeFg = if (isSign) colors.onPrimaryContainer else colors.textSecondary
    Surface(
        color = badgeBg,
        shape = RoundedCornerShape(100),
    ) {
        Row(
            verticalAlignment = CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(
                horizontal = if (compact) 5.5.dp else 8.dp,
                vertical = if (compact) 1.5.dp else 3.dp,
            ),
        ) {
            Text(
                text = "Lv.$levelId",
                color = badgeFg,
                fontSize = if (compact) 10.sp else 11.sp,
                lineHeight = if (compact) 12.sp else 13.sp,
                fontWeight = FontWeight.Medium,
            )
            if (isSign) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = stringResource(id = R.string.tip_signed),
                    modifier = Modifier.size(if (compact) 10.dp else 11.dp),
                    tint = badgeFg,
                )
            }
        }
    }
}

@Composable
private fun PinnedForumBadge() {
    val colors = ExtendedTheme.colors
    Surface(
        color = colors.secondaryContainer,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = stringResource(id = R.string.title_top_forum),
            color = colors.onSecondaryContainer,
            fontSize = 9.5.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
        )
    }
}

@Composable
private fun ForumGridCardContent(
    item: HomeUiState.Forum,
    isTopForum: Boolean,
) {
    val colors = ExtendedTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(homeCardSurfaceColor())
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Avatar(
            data = item.avatar,
            size = 36.dp,
            contentDescription = stringResource(R.string.forum_portrait),
            shape = RoundedCornerShape(10.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    color = colors.text,
                    text = item.forumName,
                    fontSize = 13.5.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isTopForum) PinnedForumBadge()
            }
            Row(
                verticalAlignment = CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                ForumLevelBadge(levelId = item.levelId, isSign = item.isSign, compact = true)
                Text(
                    text = item.hotNum.getShortNumString(),
                    color = colors.textSecondary.copy(alpha = 0.85f),
                    fontSize = 10.5.sp,
                    lineHeight = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ForumSingleRowContent(
    item: HomeUiState.Forum,
    isTopForum: Boolean,
) {
    val colors = ExtendedTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(homeCardSurfaceColor())
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(11.dp),
    ) {
        Avatar(
            data = item.avatar,
            size = 36.dp,
            contentDescription = stringResource(R.string.forum_portrait),
            shape = RoundedCornerShape(10.dp),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    color = colors.text,
                    text = item.forumName,
                    fontSize = 14.5.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isTopForum) PinnedForumBadge()
            }
            Text(
                text = stringResource(R.string.hot_num, item.hotNum.getShortNumString()),
                color = colors.textSecondary,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ForumLevelBadge(levelId = item.levelId, isSign = item.isSign, compact = false)
    }
}

@Composable
private fun ForumItem(
    item: HomeUiState.Forum,
    listSingle: Boolean,
    onClick: (HomeUiState.Forum) -> Unit,
    onUnfollow: (HomeUiState.Forum) -> Unit,
    onAddTopForum: (HomeUiState.Forum) -> Unit,
    onDeleteTopForum: (HomeUiState.Forum) -> Unit,
    isTopForum: Boolean = false,
) {
    val context = LocalContext.current
    val menuState = rememberMenuState()
    LongClickMenu(
        menuContent = {
            ForumItemMenuContent(
                menuState = menuState,
                isTopForum = isTopForum,
                onDeleteTopForum = { onDeleteTopForum(item) },
                onAddTopForum = { onAddTopForum(item) },
                onCopyName = {
                    TiebaUtil.copyText(context, item.forumName)
                },
                onUnfollow = { onUnfollow(item) }
            )
        },
        menuState = menuState,
        shape = RoundedCornerShape(14.dp),
        onClick = {
            onClick(item)
        }
    ) {
        if (listSingle) {
            ForumSingleRowContent(item = item, isTopForum = isTopForum)
        } else {
            ForumGridCardContent(item = item, isTopForum = isTopForum)
        }
    }
}

@Composable
internal fun HomeForumSkeleton(listSingle: Boolean, largeText: Boolean = false) {
    val cardColor = homeCardSurfaceColor()
    val placeholder = ExtendedTheme.colors.chip
    val loading = stringResource(R.string.title_loading_data)
    val effectiveSingle = listSingle || largeText
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Canvas(
            Modifier
                .then(if (effectiveSingle) Modifier.widthIn(max = ContentWidth.FeedSingle) else Modifier)
                .fillMaxSize()
                .semantics { contentDescription = loading }
        ) {
            val hPad = 12.dp.toPx()
            val gap = if (effectiveSingle) 6.dp.toPx() else 8.dp.toPx()
            val usableWidth = (size.width - hPad * 2).coerceAtLeast(1f)
            val cardRadius = CornerRadius(14.dp.toPx())
            val avatarSize = 36.dp.toPx()
            val cardH = 54.dp.toPx()
            val columns = if (effectiveSingle) 1 else (usableWidth / 172.dp.toPx()).toInt().coerceAtLeast(2)
            val cardW = (usableWidth - gap * (columns - 1)) / columns
            val rows = ((size.height - 12.dp.toPx()) / (cardH + gap)).toInt().coerceIn(3, 12)
            repeat(rows) { row ->
                val top = 6.dp.toPx() + row * (cardH + gap)
                val center = top + cardH / 2f
                repeat(columns) { col ->
                    val left = hPad + col * (cardW + gap)
                    drawRoundRect(cardColor, Offset(left, top), Size(cardW, cardH), cardRadius)
                    val avLeft = left + 10.dp.toPx()
                    drawRoundRect(placeholder, Offset(avLeft, center - avatarSize / 2f), Size(avatarSize, avatarSize), CornerRadius(10.dp.toPx()))
                    val textLeft = avLeft + avatarSize + 9.dp.toPx()
                    val textW = (cardW - avatarSize - 32.dp.toPx()).coerceIn(40.dp.toPx(), 110.dp.toPx())
                    drawRoundRect(placeholder, Offset(textLeft, center - 11.dp.toPx()), Size(textW, 10.dp.toPx()), CornerRadius(5.dp.toPx()))
                    drawRoundRect(placeholder, Offset(textLeft, center + 4.dp.toPx()), Size(textW * 0.6f, 8.dp.toPx()), CornerRadius(4.dp.toPx()))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun HomePage(
    viewModel: HomeViewModel = pageViewModel(),
    canOpenExplore: Boolean = false,
    onOpenExplore: () -> Unit = {},
) {
    val account = LocalAccount.current
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val colors = ExtendedTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val usesRail = LocalUsesNavigationRail.current
    val viewState by viewModel.uiState.collectAsState()
    val currentAccountState = viewState.accountUid == account?.uid
    val state = if (currentAccountState) viewState else HomeUiState()
    val isLoading = state.isLoading
    val forums = state.forums
    val topForums = state.topForums
    val historyForums = state.historyForums
    val expandHistoryForum = state.expandHistoryForum
    val error = state.error
    val isLoggedIn = account != null
    val accountsLoaded by AccountUtil.accountsLoaded.collectAsState()
    val showEmptyState = forums.isEmpty()
    val hasTopForum = topForums.isNotEmpty()
    val showHistoryForum = context.appPreferences.homePageShowHistoryForum && historyForums.isNotEmpty()
    val listSinglePref by rememberPreferenceAsState(
        key = booleanPreferencesKey("listSingle"),
        defaultValue = context.appPreferences.listSingle,
    )
    var listSingle by remember(listSinglePref) { mutableStateOf(listSinglePref) }
    val largeText = LocalDensity.current.fontScale > 1.25f
    val isError = error != null && forums.isEmpty()
    val gridCells by remember(listSingle, largeText) { derivedStateOf { getGridCells(listSingle, largeText) } }

    onGlobalEvent<GlobalEvent.Refresh>(
        filter = { it.key == "home" }
    ) {
        if (isLoggedIn) viewModel.send(HomeUiIntent.Refresh)
    }

    var unfollowForum by remember(account?.uid) { mutableStateOf<HomeUiState.Forum?>(null) }
    val confirmUnfollowDialog = rememberDialogState()
    ConfirmDialog(
        dialogState = confirmUnfollowDialog,
        onConfirm = {
            unfollowForum?.let {
                viewModel.send(HomeUiIntent.Unfollow(it.forumId, it.forumName))
            }
        },
    ) {
        Text(
            text = stringResource(
                id = R.string.title_dialog_unfollow_forum,
                unfollowForum?.forumName.orEmpty()
            )
        )
    }

    val pullRefreshState = rememberPullRefreshState(
        refreshing = isLoading,
        onRefresh = { if (isLoggedIn) viewModel.send(HomeUiIntent.Refresh) }
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .pullRefresh(pullRefreshState)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sleek, cohesive TopBar matching Explore / Notifications / User tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
                verticalAlignment = CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (!usesRail) {
                        AccountNavIcon(spacer = false, size = 32.dp)
                    }
                    Text(
                        text = stringResource(id = R.string.title_main),
                        color = colors.text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                Row(
                    verticalAlignment = CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (account != null) {
                        val rootSizeClass = LocalRootWindowSizeClass.current
                        val allowSplitSettings = remember(rootSizeClass) {
                            resolveAdaptiveSpec(rootSizeClass).allowSplitPane
                        }
                        HomeAutoSignStatus(
                            uid = account.uid,
                            onManualSign = { TiebaUtil.startSign(context) },
                            onSettings = {
                                if (allowSplitSettings) {
                                    navigator.navigate(
                                        SettingsPageDestination(initialDest = SettingsDestination.OKSIGN.name)
                                    )
                                } else {
                                    navigator.navigate(OKSignSettingsPageDestination)
                                }
                            },
                        )
                    }
                    TopActionIsland {
                        TopActionIslandButton(
                            icon = if (listSingle) Icons.Outlined.GridView else Icons.Outlined.ViewAgenda,
                            description = stringResource(
                                if (listSingle) R.string.home_switch_to_grid else R.string.title_switch_list_single
                            ),
                            onClick = {
                                val next = !listSingle
                                context.appPreferences.listSingle = next
                                listSingle = next
                            },
                        )
                    }
                }
            }

            if (LocalShowMainPageSearch.current) {
                SearchBox {
                    navigator.navigate(SearchPageDestination)
                }
            }

            StateScreen(
                isEmpty = showEmptyState,
                isError = isError,
                isLoading = !accountsLoaded || !currentAccountState || (isLoading && !state.hasLoaded),
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f),
                onReload = {
                    if (isLoggedIn) viewModel.send(HomeUiIntent.Refresh)
                },
                emptyScreen = {
                    EmptyScreen(
                        loggedIn = isLoggedIn,
                        canOpenExplore = canOpenExplore,
                        onOpenExplore = onOpenExplore
                    )
                },
                errorScreen = {
                    error?.let { ErrorScreen(error = it) }
                },
                loadingScreen = {
                    HomeForumSkeleton(listSingle, largeText)
                }
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                MyLazyVerticalGrid(
                    columns = gridCells,
                    contentPadding = PaddingValues(
                        start = 12.dp,
                        end = 12.dp,
                        top = 2.dp,
                        bottom = 14.dp + LocalMainBottomInsets.current,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(if (listSingle) 0.dp else 8.dp),
                    verticalArrangement = Arrangement.spacedBy(if (listSingle) 6.dp else 8.dp),
                    modifier = Modifier
                        .then(if (listSingle || largeText) Modifier.widthIn(max = ContentWidth.FeedSingle) else Modifier)
                        .fillMaxSize(),
                ) {
                    if (showHistoryForum) {
                        item(key = "HistoryForums", span = { GridItemSpan(maxLineSpan) }) {
                            val rotate by animateFloatAsState(
                                targetValue = if (expandHistoryForum) 90f else 0f,
                                animationSpec = if (reducedMotion) snap() else tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard),
                                label = "HistoryChevronRotate",
                            )
                            Column {
                                HomeSectionHeader(
                                    title = stringResource(id = R.string.title_history_forum),
                                    onClick = {
                                        viewModel.send(HomeUiIntent.ToggleHistory(expandHistoryForum))
                                    },
                                    trailingContent = {
                                        Row(
                                            verticalAlignment = CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(1.dp),
                                        ) {
                                            Text(
                                                text = stringResource(
                                                    if (expandHistoryForum) R.string.action_show_less else R.string.title_topic_rank_expand
                                                ),
                                                color = colors.textSecondary.copy(alpha = 0.8f),
                                                fontSize = 11.5.sp,
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                contentDescription = stringResource(id = R.string.desc_show),
                                                tint = colors.textSecondary.copy(alpha = 0.8f),
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .rotate(rotate),
                                            )
                                        }
                                    },
                                )
                                AnimatedVisibility(
                                    visible = expandHistoryForum,
                                    enter = fadeIn(tween(MotionTokens.DurationFast)) + expandVertically(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingEnter)),
                                    exit = fadeOut(tween(MotionTokens.DurationExit)) + shrinkVertically(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingExit)),
                                ) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        contentPadding = PaddingValues(top = 3.dp, bottom = 4.dp),
                                    ) {
                                        items(
                                            historyForums,
                                            key = { it.data }
                                        ) { history ->
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(homeCardSurfaceColor())
                                                    .debounceClickable(onClick = {
                                                        navigator.navigate(ForumPageDestination(history.data))
                                                    })
                                                    .padding(start = 5.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                                                verticalAlignment = CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Avatar(
                                                    data = history.avatar,
                                                    contentDescription = null,
                                                    size = 22.dp,
                                                    shape = RoundedCornerShape(7.dp),
                                                )
                                                Text(
                                                    text = history.title,
                                                    color = colors.text,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (hasTopForum) {
                        item(key = "TopForumHeader", span = { GridItemSpan(maxLineSpan) }) {
                            HomeSectionHeader(
                                title = stringResource(id = R.string.title_top_forum),
                                trailingText = stringResource(R.string.home_forum_count, topForums.size),
                                modifier = Modifier.padding(top = if (showHistoryForum) 2.dp else 0.dp),
                            )
                        }
                        items(
                            items = topForums,
                            key = { "Top${it.forumId}" }
                        ) { item ->
                            ForumItem(
                                item = item,
                                listSingle = listSingle,
                                onClick = { navigator.navigate(ForumPageDestination(it.forumName)) },
                                onUnfollow = {
                                    unfollowForum = it
                                    confirmUnfollowDialog.show()
                                },
                                onAddTopForum = { viewModel.send(HomeUiIntent.TopForums.Add(it)) },
                                onDeleteTopForum = { viewModel.send(HomeUiIntent.TopForums.Delete(it.forumId)) },
                                isTopForum = true,
                            )
                        }
                    }

                    item(key = "ForumHeader", span = { GridItemSpan(maxLineSpan) }) {
                        HomeSectionHeader(
                            title = stringResource(id = R.string.forum_list_title),
                            trailingText = stringResource(R.string.home_forum_count, forums.size),
                            modifier = Modifier.padding(top = if (hasTopForum) 4.dp else 0.dp),
                        )
                    }

                    items(
                        items = forums,
                        key = { it.forumId }
                    ) { item ->
                        ForumItem(
                            item = item,
                            listSingle = listSingle,
                            onClick = { navigator.navigate(ForumPageDestination(it.forumName)) },
                            onUnfollow = {
                                unfollowForum = it
                                confirmUnfollowDialog.show()
                            },
                            onAddTopForum = { viewModel.send(HomeUiIntent.TopForums.Add(it)) },
                            onDeleteTopForum = { viewModel.send(HomeUiIntent.TopForums.Delete(it.forumId)) },
                        )
                    }
                }
                }
            }
        }

        PullRefreshLogoIndicator(
            refreshing = isLoading,
            state = pullRefreshState,
            modifier = Modifier.align(Alignment.TopCenter),
            backgroundColor = colors.pullRefreshIndicator,
            contentColor = colors.onPrimary,
        )
    }
}

@Composable
fun EmptyScreen(
    loggedIn: Boolean,
    canOpenExplore: Boolean,
    onOpenExplore: () -> Unit
) {
    val navigator = LocalNavigator.current
    EmptyState(
        title = stringResource(
            id = if (!loggedIn) R.string.title_empty_login else R.string.title_empty
        ),
        subtitle = if (!loggedIn) {
            stringResource(id = R.string.home_empty_login)
        } else null,
        illustration = EmptyIllustration.Astronaut,
        actions = {
            if (!loggedIn) {
                Button(
                    onClick = {
                        navigator.navigate(LoginPageDestination)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    Text(text = stringResource(id = R.string.button_login))
                }
            }
            if (canOpenExplore) {
                TextButton(
                    onClick = onOpenExplore,
                    modifier = Modifier
                        .fillMaxWidth()
                ) {
                    Text(text = stringResource(id = R.string.button_go_to_explore))
                }
            }
        },
    )
}
