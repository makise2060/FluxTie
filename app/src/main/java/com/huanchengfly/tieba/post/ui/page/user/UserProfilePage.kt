package com.huanchengfly.tieba.post.ui.page.user

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Divider
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.PermissionListBean
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.arch.BaseComposeActivity.Companion.LocalWindowSizeClass
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.getOrNull
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.goToActivity
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.models.PicItem
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.toastShort
import androidx.compose.foundation.layout.widthIn
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.ChatPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.FollowListPageDestination
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingRow
import com.huanchengfly.tieba.post.ui.page.user.edit.EditProfileActivity
import com.huanchengfly.tieba.post.ui.page.user.likeforum.UserLikeForumPage
import com.huanchengfly.tieba.post.ui.page.user.post.UserPostPage
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.ClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoadHorizontalPager
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.NetworkImage
import com.huanchengfly.tieba.post.ui.widgets.compose.ProvideContentColor
import com.huanchengfly.tieba.post.ui.widgets.compose.PullToRefreshLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.ui.widgets.compose.Toolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIsland
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIslandButton
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.selectPage
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.BlockAddResult
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlin.math.absoluteValue
import kotlin.math.max
import kotlin.math.min
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@ExperimentalMaterialApi
@Destination
@Composable
fun UserProfilePage(
    uid: Long,
    navigator: DestinationsNavigator,
    viewModel: UserProfileViewModel = pageViewModel(),
) {
    val account = LocalAccount.current

    val isSelf = remember(account, uid) {
        account?.uid == uid.toString()
    }

    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(UserProfileUiIntent.Refresh(uid))
        viewModel.initialized = true
    }

    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = UserProfileUiState::isRefreshing,
        initial = true
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = UserProfileUiState::error,
        initial = null
    )
    val user by viewModel.uiState.collectPartialAsState(
        prop1 = UserProfileUiState::user,
        initial = null
    )
    val disableButton by viewModel.uiState.collectPartialAsState(
        prop1 = UserProfileUiState::disableButton,
        initial = false
    )

    val isError by remember {
        derivedStateOf { error != null }
    }
    val isEmpty by remember {
        derivedStateOf { user == null }
    }
    val permissionSettingDialogDialogState = rememberDialogState()
    var dialogPermissionList by remember {
        mutableStateOf(PermissionListBean())
    }
    viewModel.onEvent<UserProfileUiEvent.ShowPermissionSettingDialog> {
        dialogPermissionList = it.permList
        permissionSettingDialogDialogState.show()
    }
    PermissionSettingDialogM2(
        dialogState = permissionSettingDialogDialogState,
        initialPermissionList = dialogPermissionList,
        onConfirm = { updatedBean ->
            viewModel.send(UserProfileUiIntent.SetUserBlack(uid, account!!.tbs, updatedBean))
        }
    )

    ProvideNavigator(navigator = navigator) {
        StateScreen(
            modifier = Modifier.fillMaxSize(),
            isEmpty = isEmpty,
            isError = isError,
            isLoading = isRefreshing,
            onReload = { viewModel.send(UserProfileUiIntent.Refresh(uid)) },
            errorScreen = { ErrorScreen(error = error.getOrNull()) }
        ) {
            user?.let {
                UserProfileContent(
                    user = it,
                    showActionBtn = account != null,
                    disableButton = disableButton,
                    isSelf = isSelf,
                    onBack = { navigator.navigateUp() },
                    onFollow = {
                        viewModel.send(
                            UserProfileUiIntent.Follow(
                                it.get { portrait },
                                account!!.tbs,
                            )
                        )
                    },
                    onUnfollow = {
                        viewModel.send(
                            UserProfileUiIntent.Unfollow(
                                it.get { portrait },
                                account!!.tbs,
                            )
                        )
                    },
                    onSetUserBlack = { viewModel.send(UserProfileUiIntent.GetUserBlackInfo(uid)) },
                )
            }
        }
    }
}

@ExperimentalMaterialApi
@Preview(showBackground = true)
@Composable
fun PreviewPermissionDialog() {
    val permissionSettingDialogDialogState = rememberDialogState()
    permissionSettingDialogDialogState.show()
    TiebaLiteTheme {
        PermissionSettingDialogM2(
            dialogState = permissionSettingDialogDialogState,
            initialPermissionList = PermissionListBean(1, 1, 1),
            onDismissRequest = {},
            onConfirm = {}
        )
    }
}

@ExperimentalMaterialApi
@Composable
fun PermissionSettingDialogM2(
    dialogState: DialogState,
    initialPermissionList: PermissionListBean,
    onDismissRequest: (() -> Unit)? = null,
    onConfirm: (PermissionListBean) -> Unit
) {
    var currentBean by remember(initialPermissionList) {
        mutableStateOf(initialPermissionList.copy())
    }
    ConfirmDialog(
        onConfirm = { onConfirm(currentBean) },
        dialogState = dialogState,
        onDismiss = onDismissRequest,
        title = {
            Text(
                stringResource(id = R.string.title_ban_interaction)
            )
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. 禁止关注
            val followChecked = currentBean.follow == 1
            SettingRow(
                icon = Icons.Outlined.Block,
                title = stringResource(id = R.string.text_ban_interaction_follow),
                onClick = {
                    val next = !followChecked
                    currentBean = currentBean.copy(follow = if (next) 1 else 0)
                },
                trailing = {
                    Switch(
                        checked = followChecked,
                        onCheckedChange = { isChecked ->
                            currentBean = currentBean.copy(follow = if (isChecked) 1 else 0)
                        }
                    )
                }
            )

            // 2. 禁止互动
            val interactChecked = currentBean.interact == 1
            SettingRow(
                icon = Icons.Outlined.Block,
                title = stringResource(id = R.string.text_ban_interaction_interact),
                summary = stringResource(id = R.string.tip_ban_interaction_interact),
                onClick = {
                    val next = !interactChecked
                    currentBean = currentBean.copy(interact = if (next) 1 else 0)
                },
                trailing = {
                    Switch(
                        checked = interactChecked,
                        onCheckedChange = { isChecked ->
                            currentBean = currentBean.copy(interact = if (isChecked) 1 else 0)
                        }
                    )
                }
            )

            // 3. 禁止私信
            val chatChecked = currentBean.chat == 1
            SettingRow(
                icon = Icons.Outlined.Block,
                title = stringResource(id = R.string.text_ban_interaction_chat),
                onClick = {
                    val next = !chatChecked
                    currentBean = currentBean.copy(chat = if (next) 1 else 0)
                },
                trailing = {
                    Switch(
                        checked = chatChecked,
                        onCheckedChange = { isChecked ->
                            currentBean = currentBean.copy(chat = if (isChecked) 1 else 0)
                        }
                    )
                }
            )
        }
    }
}

@Composable
private fun UserProfileContent(
    user: ImmutableHolder<User>,
    showActionBtn: Boolean,
    disableButton: Boolean,
    isSelf: Boolean,
    onBack: () -> Unit,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    onSetUserBlack: () -> Unit,
) {
    val sizeClass = LocalWindowSizeClass.current
    val useTwoPane = sizeClass.widthSizeClass == WindowWidthSizeClass.Expanded &&
        sizeClass.heightSizeClass != com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowHeightSizeClass.Compact
    if (useTwoPane) {
        UserProfileContentExpanded(
            user = user,
            showActionBtn = showActionBtn,
            disableButton = disableButton,
            isSelf = isSelf,
            onBack = onBack,
            onFollow = onFollow,
            onUnfollow = onUnfollow,
            onSetUserBlack = onSetUserBlack,
        )
    } else {
        UserProfileContentNormal(
            user = user,
            showActionBtn = showActionBtn,
            disableButton = disableButton,
            isSelf = isSelf,
            onBack = onBack,
            onFollow = onFollow,
            onUnfollow = onUnfollow,
            onSetUserBlack = onSetUserBlack,
        )
    }
}

@Composable
private fun UserProfileMoreMenuButton(
    user: ImmutableHolder<User>,
    onSetUserBlack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val account = LocalAccount.current
    val navigator = LocalNavigator.current
    val scope = rememberCoroutineScope()
    val menuState = rememberMenuState()
    fun addToLocalList(category: Int) {
        scope.launch {
            val result = BlockManager.addRule(
                Block(
                    category = category,
                    type = Block.TYPE_USER,
                    username = user.get { name }.ifEmpty { user.get { nameShow } },
                    uid = user.get { id }.toString(),
                )
            )
            context.toastShort(
                when (result) {
                    BlockAddResult.Added -> R.string.toast_add_success
                    BlockAddResult.AlreadyExists -> R.string.block_rule_exists
                    BlockAddResult.Failed -> R.string.block_rule_save_failed
                }
            )
        }
    }

    ClickMenu(
        menuState = menuState,
        menuContent = {
            DropdownMenuItem(
                onClick = {
                    dismiss()
                    addToLocalList(Block.CATEGORY_BLACK_LIST)
                }
            ) {
                Text(text = stringResource(id = R.string.menu_add_user_to_black_list))
            }
            DropdownMenuItem(
                onClick = {
                    dismiss()
                    addToLocalList(Block.CATEGORY_WHITE_LIST)
                }
            ) {
                Text(text = stringResource(id = R.string.menu_add_user_to_white_list))
            }
            if (account != null) {
                DropdownMenuItem(
                    onClick = {
                        dismiss()
                        navigator.navigate(
                            ChatPageDestination(
                                peerUid = user.get { id },
                                peerName = user.get { name }.ifEmpty { user.get { nameShow } },
                                peerPortrait = user.get { portrait },
                            )
                        )
                    }
                ) {
                    Text(text = stringResource(id = R.string.menu_send_chat))
                }
                DropdownMenuItem(
                    onClick = {
                        dismiss()
                        onSetUserBlack()
                    }
                ) {
                    Text(text = stringResource(id = R.string.ban_interact))
                }
            }
        },
        triggerShape = CircleShape,
        modifier = modifier,
    ) {
        TopActionIsland {
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center,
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

@Composable
private fun UserProfileToolbar(
    user: ImmutableHolder<User>,
    isSelf: Boolean,
    showTitle: Boolean,
    onSetUserBlack: () -> Unit,
    onBack: () -> Unit,
) {
    Toolbar(
        title = {
            AnimatedVisibility(
                visible = showTitle,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                ToolbarUserTitle(user = user)
            }
        },
        navigationIcon = {
            Box(modifier = Modifier.padding(start = 12.dp)) {
                TopActionIsland {
                    TopActionIslandButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        description = stringResource(id = R.string.button_back),
                        onClick = onBack,
                    )
                }
            }
        },
        actions = {
            if (!isSelf) {
                UserProfileMoreMenuButton(
                    user = user,
                    onSetUserBlack = onSetUserBlack,
                    modifier = Modifier.padding(end = 12.dp),
                )
            }
        },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UserProfileContentNormal(
    user: ImmutableHolder<User>,
    showActionBtn: Boolean,
    disableButton: Boolean,
    isSelf: Boolean,
    onBack: () -> Unit,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    onSetUserBlack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    var heightOffset by rememberSaveable { mutableFloatStateOf(0f) }
    var headerHeight by rememberSaveable {
        mutableFloatStateOf(
            with(density) {
                (96.dp + 16.dp).toPx()
            }
        )
    }

    val isShowHeaderArea by remember {
        derivedStateOf {
            heightOffset.absoluteValue < headerHeight
        }
    }

    MyScaffold(
        topBar = {
            UserProfileToolbar(
                user = user,
                isSelf = isSelf,
                showTitle = !isShowHeaderArea,
                onBack = onBack,
                onSetUserBlack = onSetUserBlack,
            )
        }
    ) { paddingValues ->
        var isFakeRefreshing by remember { mutableStateOf(false) }

        LaunchedEffect(isFakeRefreshing) {
            if (isFakeRefreshing) {
                delay(1000)
                isFakeRefreshing = false
            }
        }

        PullToRefreshLayout(
            refreshing = isFakeRefreshing,
            onRefresh = {
                coroutineScope.emitGlobalEvent(GlobalEvent.Refresh(key = "user_profile"))
                isFakeRefreshing = true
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

            ProvideContentColor(color = ExtendedTheme.colors.text) {
                Column(
                    modifier = Modifier
                        .padding(paddingValues)
                        .nestedScroll(headerNestedScrollConnection)
                ) {
                    val pages = remember {
                        listOfNotNull(
                            UserProfilePageData(
                                id = "threads",
                                title = {
                                    stringResource(
                                        id = R.string.title_profile_threads_tab,
                                        it.get { thread_num }.getShortNumString()
                                    )
                                },
                                content = { user, fluid ->
                                    UserPostPage(
                                        uid = user.get { id },
                                        isThread = true,
                                        fluid = fluid,
                                    )
                                }
                            ),
                            UserProfilePageData(
                                id = "posts",
                                title = {
                                    stringResource(
                                        id = R.string.title_profile_posts_tab,
                                        it.get { post_num }.getShortNumString()
                                    )
                                },
                                content = { user, fluid ->
                                    UserPostPage(
                                        uid = user.get { id },
                                        isThread = false,
                                        fluid = fluid,
                                    )
                                }
                            ).takeIf { isSelf },
                            UserProfilePageData(
                                id = "concern_forums",
                                title = {
                                    stringResource(
                                        id = R.string.title_profile_concern_forums_tab,
                                        it.get { my_like_num }.toString()
                                    )
                                },
                                content = { user, fluid ->
                                    UserLikeForumPage(
                                        uid = user.get { id },
                                        fluid = fluid,
                                    )
                                }
                            ),
                        ).toImmutableList()
                    }
                    val pagerState = rememberPagerState { pages.size }

                    val containerHeight by remember {
                        derivedStateOf {
                            with(density) {
                                (headerHeight + heightOffset).toDp()
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(containerHeight)
                            .clipToBounds(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth.FeedSingle)
                                .fillMaxWidth()
                                .wrapContentHeight(
                                    align = Alignment.Bottom,
                                    unbounded = true
                                )
                                .onSizeChanged {
                                    if (it.height > 0) headerHeight = it.height.toFloat()
                                }
                        ) {
                            UserProfileDetail(
                                user = user,
                                isExpanded = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(top = 6.dp, bottom = 10.dp),
                                showBtn = showActionBtn,
                                isSelf = isSelf,
                                onBtnClick = {
                                    if (disableButton || !showActionBtn) {
                                        return@UserProfileDetail
                                    }
                                    if (isSelf) {
                                        context.goToActivity<EditProfileActivity>()
                                    } else if (user.get { has_concerned } == 0) {
                                        onFollow()
                                    } else {
                                        onUnfollow()
                                    }
                                },
                                onCopyIdClick = {
                                    TiebaUtil.copyText(
                                        context,
                                        user.get { tieba_uid }.ifBlank { user.get { id }.toString() }
                                    )
                                }
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        UserProfileTabRow(
                            user = user,
                            pages = pages,
                            pagerState = pagerState,
                            modifier = Modifier
                                .widthIn(max = com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth.FeedSingle)
                                .fillMaxWidth(),
                        )
                    }

                    LazyLoadHorizontalPager(
                        state = pagerState,
                        key = { pages[it].id },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        pages[it].content(user, false)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UserProfileContentExpanded(
    user: ImmutableHolder<User>,
    showActionBtn: Boolean,
    disableButton: Boolean,
    isSelf: Boolean,
    onBack: () -> Unit,
    onFollow: () -> Unit,
    onUnfollow: () -> Unit,
    onSetUserBlack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    MyScaffold(backgroundColor = Color.Transparent) { paddingValues ->
        ProvideContentColor(color = ExtendedTheme.colors.text) {
            BoxWithConstraints(
                modifier = modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .statusBarsPadding()
            ) {
                val leftWidth = (maxWidth.value * 0.29f).coerceIn(300f, 360f).dp
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    val pages = remember {
                        listOfNotNull(
                            UserProfilePageData(
                                id = "threads",
                                title = {
                                    stringResource(
                                        id = R.string.title_profile_threads_tab,
                                        it.get { thread_num }.getShortNumString()
                                    )
                                },
                                content = { user, expanded ->
                                    UserPostPage(
                                        uid = user.get { id },
                                        isThread = true,
                                        fluid = expanded,
                                        enablePullRefresh = expanded,
                                    )
                                }
                            ),
                            UserProfilePageData(
                                id = "posts",
                                title = {
                                    stringResource(
                                        id = R.string.title_profile_posts_tab,
                                        it.get { post_num }.getShortNumString()
                                    )
                                },
                                content = { user, expanded ->
                                    UserPostPage(
                                        uid = user.get { id },
                                        isThread = false,
                                        fluid = expanded,
                                        enablePullRefresh = expanded,
                                    )
                                }
                            ).takeIf { isSelf },
                            UserProfilePageData(
                                id = "concern_forums",
                                title = {
                                    stringResource(
                                        id = R.string.title_profile_concern_forums_tab,
                                        it.get { my_like_num }.toString()
                                    )
                                },
                                content = { user, expanded ->
                                    UserLikeForumPage(
                                        uid = user.get { id },
                                        fluid = expanded,
                                        enablePullRefresh = expanded,
                                    )
                                }
                            ),
                        ).toImmutableList()
                    }
                    val pagerState = rememberPagerState { pages.size }

                    Column(
                        modifier = Modifier
                            .width(leftWidth)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(top = 10.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TopActionIsland {
                                TopActionIslandButton(
                                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                                    description = stringResource(id = R.string.button_back),
                                    onClick = onBack,
                                )
                            }
                            if (!isSelf) {
                                UserProfileMoreMenuButton(
                                    user = user,
                                    onSetUserBlack = onSetUserBlack,
                                )
                            }
                        }

                        UserProfileDetail(
                            user = user,
                            isExpanded = true,
                            modifier = Modifier.fillMaxWidth(),
                            showBtn = showActionBtn,
                            isSelf = isSelf,
                            onBtnClick = {
                                if (disableButton || !showActionBtn) {
                                    return@UserProfileDetail
                                }
                                if (isSelf) {
                                    context.goToActivity<EditProfileActivity>()
                                } else if (user.get { has_concerned } == 0) {
                                    onFollow()
                                } else {
                                    onUnfollow()
                                }
                            },
                            onCopyIdClick = {
                                TiebaUtil.copyText(
                                    context,
                                    user.get { tieba_uid }.ifBlank { user.get { id }.toString() }
                                )
                            }
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(top = 4.dp),
                    ) {
                        UserProfileTabRow(
                            user = user,
                            pages = pages,
                            pagerState = pagerState,
                            modifier = Modifier.widthIn(max = 460.dp),
                        )

                        LazyLoadHorizontalPager(
                            state = pagerState,
                            key = { pages[it].id },
                            modifier = Modifier.weight(1f)
                        ) {
                            pages[it].content(user, true)
                        }
                    }
                }
            }
        }
    }
}

@Immutable
data class UserProfilePageData(
    val id: String,
    val title: @Composable (ImmutableHolder<User>) -> String,
    val content: @Composable (ImmutableHolder<User>, Boolean) -> Unit,
)

@Composable
private fun UserProfileTabRow(user: ImmutableHolder<User>, pages: ImmutableList<UserProfilePageData>, pagerState: PagerState, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val reducedMotion = com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion.current
    com.huanchengfly.tieba.post.ui.widgets.compose.PageSegments(
        labels = pages.map { it.title(user) }.toImmutableList(),
        selectedIndex = pagerState.currentPage,
        onSelect = { index -> scope.launch { pagerState.selectPage(index, reducedMotion) } },
        pagerState = pagerState,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Composable
private fun ToolbarUserTitle(
    user: ImmutableHolder<User>,
    modifier: Modifier = Modifier,
) {
    UserHeader(
        avatar = {
            Avatar(
                data = StringUtil.getAvatarUrl(user.get { portrait }),
                size = Sizes.Small,
                contentDescription = null
            )
        },
        name = {
            Text(
                text = StringUtil.getUsernameAnnotatedString(
                    LocalContext.current,
                    user.get { name },
                    user.get { nameShow },
                    LocalContentColor.current
                )
            )
        },
        modifier = modifier
    )
}

private val ProfileHeroShape = RoundedCornerShape(26.dp)
private val ProfileTileShape = RoundedCornerShape(22.dp)

@Composable
private fun profileBentoRimBrush(): Brush {
    val colors = ExtendedTheme.colors
    return if (colors.isNightMode) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.13f),
                colors.divider.copy(alpha = 0.25f),
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.85f),
                colors.divider.copy(alpha = 0.34f),
            )
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UserProfileDetail(
    user: ImmutableHolder<User>,
    modifier: Modifier = Modifier,
    isExpanded: Boolean = false,
    showBtn: Boolean = true,
    isSelf: Boolean = false,
    onBtnClick: () -> Unit = {},
    onCopyIdClick: () -> Unit = {},
) {
    val navigator = LocalNavigator.current
    val context = LocalContext.current
    val account = LocalAccount.current
    val colors = ExtendedTheme.colors
    val cardSurface = if (colors.card == colors.background) colors.floorCard else colors.card
    val rimBrush = profileBentoRimBrush()

    val heroGradient = Brush.linearGradient(
        colors = listOf(
            lerp(cardSurface, colors.primary, if (colors.isNightMode) 0.20f else 0.11f),
            cardSurface,
        )
    )
    val glowColor = colors.primary.copy(alpha = if (colors.isNightMode) 0.26f else 0.15f)
    val avatarSize = if (isExpanded) 82.dp else 72.dp
    val sex = user.get { sex }
    val sexSymbol = when (sex) {
        1 -> "♂"
        2 -> "♀"
        else -> null
    }
    val sexBg = when (sex) {
        1 -> if (colors.isNightMode) Color(0xFF1E3A5F) else Color(0xFFDBEAFE)
        2 -> if (colors.isNightMode) Color(0xFF5B233D) else Color(0xFFFCE7F3)
        else -> colors.floorCard
    }
    val sexFg = when (sex) {
        1 -> if (colors.isNightMode) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
        2 -> if (colors.isNightMode) Color(0xFFF9A8D4) else Color(0xFFBE185D)
        else -> colors.textSecondary
    }
    val verifyText = user.getNullableImmutable { bazhu_grade }
        ?.takeIf { it.get { desc }.isNotBlank() }
        ?.get { desc }
        ?: user.getNullableImmutable { new_god_data }
            ?.takeIf { it.get { status } != 0 }
            ?.let { stringResource(id = R.string.text_god_verify, it.get { field_name }) }

    val openChat: (() -> Unit)? = if (!isSelf && account != null) {
        {
            navigator.navigate(
                ChatPageDestination(
                    peerUid = user.get { id },
                    peerName = user.get { name }.ifEmpty { user.get { nameShow } },
                    peerPortrait = user.get { portrait },
                )
            )
        }
    } else null

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(if (isExpanded) 12.dp else 10.dp),
    ) {
        // 1. 氛围感身份主卡（光晕 + 双环头像 + 性别角标 + 昵称/认证 + 简介 + 快捷操作）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ProfileHeroShape)
                .background(heroGradient)
                .drawBehind {
                    val radius = 120.dp.toPx()
                    val center = Offset(x = 58.dp.toPx(), y = 52.dp.toPx())
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowColor, Color.Transparent),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                }
                .border(1.dp, rimBrush, ProfileHeroShape)
                .padding(horizontal = 18.dp, vertical = if (isExpanded) 18.dp else 16.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // 双环光晕头像 + 贴合右下角的性别徽章
                    Box(modifier = Modifier.size(avatarSize)) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .shadow(
                                    elevation = if (colors.isNightMode) 12.dp else 8.dp,
                                    shape = CircleShape,
                                    ambientColor = colors.primary.copy(alpha = 0.28f),
                                    spotColor = colors.primary.copy(alpha = 0.24f),
                                )
                                .clip(CircleShape)
                                .border(2.dp, colors.primary.copy(alpha = 0.45f), CircleShape)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(cardSurface),
                        ) {
                            val imageUri = StringUtil.getBigAvatarUrl(user.get { portrait })
                            NetworkImage(
                                imageUri = imageUri,
                                contentDescription = stringResource(id = R.string.user_portrait),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .focusable(),
                                photoViewData = PhotoViewData(
                                    picItems = listOf(
                                        PicItem(
                                            picId = "0",
                                            picIndex = 0,
                                            url = imageUri,
                                            originUrl = imageUri,
                                            showOriginBtn = false,
                                            originSize = 960
                                        )
                                    ),
                                    index = 0,
                                ),
                                enablePreview = true,
                            )
                        }
                        if (sexSymbol != null) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(sexBg)
                                    .border(2.dp, cardSurface, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = sexSymbol,
                                    color = sexFg,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }

                    if (!isExpanded) {
                        Spacer(modifier = Modifier.weight(1f))
                        if (showBtn) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (openChat != null) {
                                    Surface(
                                        color = colors.primaryContainer.copy(alpha = if (colors.isNightMode) 0.55f else 0.72f),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .clickable(role = Role.Button, onClick = openChat),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                                contentDescription = stringResource(id = R.string.menu_send_chat),
                                                tint = colors.onPrimaryContainer,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                                ProfilePrimaryActionButton(
                                    isSelf = isSelf,
                                    hasConcerned = user.get { has_concerned } != 0,
                                    onClick = onBtnClick,
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = StringUtil.getUsernameAnnotatedString(
                                    context,
                                    user.get { name },
                                    user.get { nameShow },
                                    colors.text,
                                ),
                                color = colors.text,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.3).sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (verifyText != null) {
                                ProfileVerifyPill(text = verifyText)
                            }
                        }
                    }
                }

                if (!isExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = StringUtil.getUsernameAnnotatedString(
                                context,
                                user.get { name },
                                user.get { nameShow },
                                colors.text,
                            ),
                            color = colors.text,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (verifyText != null) {
                            ProfileVerifyPill(text = verifyText)
                        }
                    }
                }

                Text(
                    text = user.get { intro }.takeIf { it.isNotEmpty() }
                        ?: stringResource(id = R.string.tip_no_intro),
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    maxLines = if (isExpanded) 3 else 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (isExpanded && showBtn) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProfilePrimaryActionButton(
                            isSelf = isSelf,
                            hasConcerned = user.get { has_concerned } != 0,
                            onClick = onBtnClick,
                            modifier = Modifier.weight(1f),
                        )
                        if (openChat != null) {
                            Surface(
                                color = colors.primaryContainer.copy(alpha = if (colors.isNightMode) 0.52f else 0.72f),
                                shape = RoundedCornerShape(100),
                                modifier = Modifier
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(100))
                                    .clickable(role = Role.Button, onClick = openChat),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChatBubbleOutline,
                                        contentDescription = null,
                                        tint = colors.onPrimaryContainer,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = stringResource(id = R.string.menu_send_chat),
                                        color = colors.onPrimaryContainer,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. 三列 Bento 互动数据卡（关注 / 粉丝 / 获赞）
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ProfileTileShape)
                .background(cardSurface)
                .border(1.dp, rimBrush, ProfileTileShape)
                .padding(vertical = if (isExpanded) 14.dp else 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProfileStatColumn(
                value = user.get { concern_num }.getShortNumString(),
                label = stringResource(id = R.string.text_stat_follow),
                onClick = { navigator.navigate(FollowListPageDestination(user.get { id })) },
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .width(0.8.dp)
                    .height(24.dp)
                    .background(colors.divider.copy(alpha = 0.55f))
            )
            ProfileStatColumn(
                value = user.get { fans_num }.getShortNumString(),
                label = stringResource(id = R.string.text_stat_fans),
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .width(0.8.dp)
                    .height(24.dp)
                    .background(colors.divider.copy(alpha = 0.55f))
            )
            ProfileStatColumn(
                value = user.get { total_agree_num }.getShortNumString(),
                label = stringResource(id = R.string.text_stat_agrees),
                modifier = Modifier.weight(1f),
            )
        }

        // 3. 结构化档案信息卡（大屏列表卡 / 竖屏精致图标胶囊）
        val tiebaUid = user.get { tieba_uid }.ifBlank { user.get { id }.toString() }
        val ipAddress = user.get { ip_address }
        val tbAge = user.get { tb_age }
        if (isExpanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(ProfileTileShape)
                    .background(cardSurface)
                    .border(1.dp, rimBrush, ProfileTileShape)
                    .padding(vertical = 4.dp),
            ) {
                ProfileMetaRow(
                    icon = Icons.Rounded.Tag,
                    label = stringResource(id = R.string.text_profile_user_id, tiebaUid),
                    trailingIcon = Icons.Outlined.ContentCopy,
                    onClick = onCopyIdClick,
                )
                if (ipAddress.isNotEmpty()) {
                    Divider(
                        thickness = 0.6.dp,
                        color = colors.divider.copy(alpha = 0.45f),
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    ProfileMetaRow(
                        icon = Icons.Rounded.LocationOn,
                        label = stringResource(id = R.string.text_profile_ip_location, ipAddress),
                    )
                }
                Divider(
                    thickness = 0.6.dp,
                    color = colors.divider.copy(alpha = 0.45f),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                ProfileMetaRow(
                    icon = Icons.Rounded.CalendarToday,
                    label = stringResource(id = R.string.text_profile_tb_age, tbAge),
                )
            }
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ProfileMetaPill(
                    icon = Icons.Rounded.Tag,
                    text = stringResource(id = R.string.text_profile_user_id, tiebaUid),
                    trailingIcon = Icons.Outlined.ContentCopy,
                    onClick = onCopyIdClick,
                )
                if (ipAddress.isNotEmpty()) {
                    ProfileMetaPill(
                        icon = Icons.Rounded.LocationOn,
                        text = stringResource(id = R.string.text_profile_ip_location, ipAddress),
                    )
                }
                ProfileMetaPill(
                    icon = Icons.Rounded.CalendarToday,
                    text = stringResource(id = R.string.text_profile_tb_age, tbAge),
                )
            }
        }
    }
}

@Composable
private fun ProfilePrimaryActionButton(
    isSelf: Boolean,
    hasConcerned: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val filled = isSelf || !hasConcerned
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(100),
        elevation = ButtonDefaults.elevation(0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        colors = if (filled) {
            ButtonDefaults.buttonColors(
                backgroundColor = colors.primary,
                contentColor = colors.onPrimary,
            )
        } else {
            ButtonDefaults.buttonColors(
                backgroundColor = colors.floorCard,
                contentColor = colors.textSecondary,
            )
        },
        border = if (filled) null else BorderStroke(0.6.dp, colors.divider.copy(alpha = 0.7f)),
        modifier = modifier.height(40.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            when {
                isSelf -> {
                    Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp))
                    Text(
                        text = stringResource(id = R.string.menu_edit_info),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                !hasConcerned -> {
                    Icon(Icons.Rounded.Add, null, Modifier.size(17.dp))
                    Text(
                        text = stringResource(id = R.string.button_follow),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                else -> {
                    Icon(Icons.Rounded.Check, null, Modifier.size(16.dp))
                    Text(
                        text = stringResource(id = R.string.button_unfollow),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileVerifyPill(text: String) {
    val colors = ExtendedTheme.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(100))
            .background(colors.primaryContainer.copy(alpha = if (colors.isNightMode) 0.52f else 0.75f))
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Verified,
            contentDescription = null,
            tint = colors.onPrimaryContainer,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = text,
            color = colors.onPrimaryContainer,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ProfileStatColumn(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = ExtendedTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            color = colors.text,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 11.5.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun ProfileMetaRow(
    icon: ImageVector,
    label: String,
    trailingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = ExtendedTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.primary.copy(alpha = if (colors.isNightMode) 0.16f else 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(15.dp),
            )
        }
        Text(
            text = label,
            color = colors.text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun ProfileMetaPill(
    icon: ImageVector,
    text: String,
    trailingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = ExtendedTheme.colors
    val surface = if (colors.card == colors.background) colors.floorCard else colors.card
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(100))
            .background(surface)
            .border(0.6.dp, colors.divider.copy(alpha = 0.55f), RoundedCornerShape(100))
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(13.dp),
        )
        Text(
            text = text,
            color = colors.textSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = colors.textSecondary.copy(alpha = 0.8f),
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

@Composable
private fun HorizontalDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = Modifier
            .background(ExtendedTheme.colors.divider)
            .width(1.dp)
            .then(modifier)
    )
}
