package com.huanchengfly.tieba.post.ui.page.threadstore

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkRemove
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.ThreadStoreBean
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.feedback.AppFeedback
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPageFrom
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPageFromStoreExtra
import com.huanchengfly.tieba.post.ui.page.thread.ThreadSortType
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import androidx.compose.foundation.layout.widthIn
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadStorePageDestination
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.page.main.adaptive.SplitThreadRequest
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberOpenSplitThreadRequest
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsibleSearchBar
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorTipScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PageMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.PageSearchField
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadCardActionRow
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIsland
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIslandButton
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.ThreeDotsLoading
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getUsernameAnnotatedString
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

@Composable
internal fun FavoriteSignedOut(onLogin: () -> Unit) {
    EmptyState(
        title = stringResource(R.string.personal_favorites_login),
        subtitle = stringResource(R.string.personal_favorites_login_summary),
        modifier = Modifier.fillMaxSize(),
        actions = { Button(onClick = onLogin) { Text(stringResource(R.string.button_login)) } },
    )
}

@OptIn(ExperimentalMaterialApi::class)
@Destination(
    deepLinks = [
        DeepLink(uriPattern = "tblite://favorite")
    ]
)
@Composable
fun ThreadStorePage(
    navigator: DestinationsNavigator,
    viewModel: ThreadStoreViewModel = pageViewModel(key = "thread_store_" + LocalAccount.current?.uid.orEmpty())
) {
    val account = LocalAccount.current
    val accountsLoaded by AccountUtil.accountsLoaded.collectAsState()
    LaunchedEffect(account?.uid, accountsLoaded) {
        if (accountsLoaded) {
            viewModel.bindAccount(account?.uid)
            if (account != null) {
                viewModel.send(ThreadStoreUiIntent.Refresh)
                viewModel.initialized = true
            }
        }
    }
    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadStoreUiState::isRefreshing,
        initial = false
    )
    val isLoadingMore by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadStoreUiState::isLoadingMore,
        initial = false
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadStoreUiState::hasMore,
        initial = true
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadStoreUiState::currentPage,
        initial = 0
    )
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadStoreUiState::data,
        initial = emptyList()
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = ThreadStoreUiState::error,
        initial = null
    )
    val folderState by viewModel.folderState.collectAsState()

    val context = LocalContext.current
    val scaffoldState = rememberScaffoldState()
    val coroutineScope = rememberCoroutineScope()
    var showFolderManager by remember(account?.uid) { mutableStateOf(false) }
    var assignTarget by remember(account?.uid) { mutableStateOf<ThreadStoreBean.ThreadStoreInfo?>(null) }
    var pendingImport by remember(account?.uid) { mutableStateOf<FavoriteFolderData?>(null) }
    var searchExpanded by rememberSaveable(account?.uid) { mutableStateOf(false) }

    viewModel.onEvent<ThreadStoreUiEvent.Delete.Failure> {
        scaffoldState.snackbarHostState.showSnackbar(
            context.getString(
                R.string.delete_store_failure,
                it.errorMsg
            )
        )
    }
    viewModel.onEvent<ThreadStoreUiEvent.Delete.Success> {
        scaffoldState.snackbarHostState.showSnackbar(context.getString(R.string.delete_store_success))
    }

    LaunchedEffect(Unit) {
        viewModel.folderMessages.collect { message ->
            scaffoldState.snackbarHostState.showSnackbar(
                context.getString(message.resId, *message.args.toTypedArray())
            )
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val exported = viewModel.exportBackup(uri)
                AppFeedback.short(
                    context,
                    if (exported) R.string.favorite_folders_export_success else R.string.favorite_folders_export_failed
                )
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                when (val result = viewModel.readImportBackup(uri)) {
                    is FavoriteFolders.FolderResult.Success -> pendingImport = result.data
                    is FavoriteFolders.FolderResult.Failure ->
                        AppFeedback.showLong(context, context.getString(R.string.favorite_folders_import_invalid))
                }
            }
        }
    }

    val visibleThreads = remember(data, folderState) {
        val selectedFolderId = folderState.selectedFolderId
        val query = folderState.query
        if (selectedFolderId == null && query.isBlank()) {
            data
        } else {
            data.filter { info ->
                FavoriteFolders.matches(
                    data = folderState.data,
                    threadId = info.threadId,
                    title = info.title,
                    forumName = info.forumName,
                    selectedFolderId = selectedFolderId,
                    query = query,
                )
            }
        }
    }

    val openSplitThread = rememberOpenSplitThreadRequest(navigator)
    MyScaffold(
        backgroundColor = Color.Transparent,
        scaffoldState = scaffoldState,
        topBar = {
            TitleCentredToolbar(
                title = {
                    Text(
                        text = stringResource(id = R.string.title_my_collect),
                        fontWeight = FontWeight.Bold, style = MaterialTheme.typography.h6
                    )
                },
                navigationIcon = {
                    BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                },
                actions = {
                    if (account != null) {
                        TopActionIsland(modifier = Modifier.padding(end = 12.dp)) {
                            TopActionIslandButton(
                                icon = Icons.Rounded.Search,
                                description = stringResource(R.string.personal_favorites_search),
                                active = searchExpanded || folderState.query.isNotBlank(),
                                onClick = {
                                    if (searchExpanded && folderState.query.isBlank()) {
                                        searchExpanded = false
                                    } else {
                                        searchExpanded = !searchExpanded
                                    }
                                },
                            )
                            TopActionIslandButton(
                                icon = Icons.Rounded.Folder,
                                description = stringResource(R.string.favorite_folders_manage),
                                onClick = { showFolderManager = true },
                            )
                        }
                    }
                }
            )
        }
    ) { contentPaddings ->
        val pullRefreshState = rememberPullRefreshState(
            refreshing = isRefreshing,
            onRefresh = { viewModel.send(ThreadStoreUiIntent.Refresh) }
        )
        val lazyListState = rememberLazyListState()
        val staggeredGridState = androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState()
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPaddings)
                .pullRefresh(pullRefreshState),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (account != null) {
                    CollapsibleSearchBar(
                        expanded = searchExpanded || folderState.query.isNotBlank(),
                        value = folderState.query,
                        onValueChange = viewModel::setQuery,
                        placeholder = stringResource(R.string.personal_favorites_search),
                        onClose = {
                            viewModel.setQuery("")
                            searchExpanded = false
                        },
                    )
                    FavoriteFolderFilterBar(
                        folders = folderState.data.folders,
                        selectedFolderId = folderState.selectedFolderId,
                        onSelect = viewModel::selectFolder,
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    val errorHolder = error
                    when {
                        !accountsLoaded -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ThreeDotsLoading() }
                        account == null -> FavoriteSignedOut { navigator.navigate(LoginPageDestination) }
                        data.isEmpty() && isRefreshing -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                ThreeDotsLoading()
                            }
                        }
                        data.isEmpty() && errorHolder != null && !isRefreshing -> {
                            ErrorTipScreen(
                                error = errorHolder.item,
                                modifier = Modifier.fillMaxSize(),
                                actions = {
                                    Button(onClick = {
                                        if (errorHolder.item is com.huanchengfly.tieba.post.api.retrofit.exception.TiebaNotLoggedInException) navigator.navigate(LoginPageDestination)
                                        else viewModel.send(ThreadStoreUiIntent.Refresh)
                                    }) {
                                        Text(stringResource(if (errorHolder.item is com.huanchengfly.tieba.post.api.retrofit.exception.TiebaNotLoggedInException) R.string.button_login else R.string.btn_reload))
                                    }
                                },
                            )
                        }
                        else -> {
                            val filteredEmpty = visibleThreads.isEmpty()
                            LoadMoreLayout(
                                isLoading = isLoadingMore,
                                onLoadMore = { viewModel.send(ThreadStoreUiIntent.LoadMore(currentPage + 1)) },
                                loadEnd = !hasMore,
                                lazyListState = lazyListState,
                                staggeredGridState = staggeredGridState,
                                isEmpty = filteredEmpty,
                            ) {
                                com.huanchengfly.tieba.post.ui.page.main.adaptive.AdaptiveFeedLayout(
                                    lazyListState = lazyListState,
                                    staggeredGridState = staggeredGridState,
                                    singleColumnContent = { activeListState ->
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.TopCenter,
                                        ) {
                                            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                                            MyLazyColumn(
                                                state = activeListState,
                                                modifier = Modifier
                                                    .widthIn(max = ContentWidth.FeedSingle)
                                                    .fillMaxSize(),
                                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp + navBarBottom),
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                if (filteredEmpty) {
                                                    item(key = "favorite_empty_hint") {
                                                        EmptyState(
                                                            title = stringResource(if (data.isEmpty() && folderState.query.isBlank() && folderState.selectedFolderId == null) R.string.personal_favorites_empty else R.string.personal_search_empty),
                                                            subtitle = stringResource(when {
                                                                data.isEmpty() && folderState.query.isBlank() && folderState.selectedFolderId == null -> R.string.personal_favorites_empty_summary
                                                                hasMore -> R.string.favorite_folders_empty_loading
                                                                else -> R.string.favorite_folders_empty
                                                            }),
                                                            illustration = EmptyIllustration.Box,
                                                            modifier = Modifier.fillParentMaxSize(),
                                                            scrollable = false,
                                                            actions = {
                                                                if (hasMore) {
                                                                    Button(
                                                                        onClick = { viewModel.send(ThreadStoreUiIntent.LoadMore(currentPage + 1)) },
                                                                        enabled = !isLoadingMore,
                                                                    ) { Text(stringResource(R.string.favorite_folders_load_more)) }
                                                                }
                                                                if (folderState.query.isNotBlank() || folderState.selectedFolderId != null) {
                                                                    TextButton(onClick = { viewModel.setQuery(""); viewModel.selectFolder(null) }) {
                                                                        Text(stringResource(R.string.personal_filter_clear))
                                                                    }
                                                                }
                                                            },
                                                        )
                                                    }
                                                }
                                                items(
                                                    items = visibleThreads,
                                                    key = { it.threadId }
                                                ) { info ->
                                                    StoreItem(
                                                        info = info,
                                                        folderName = folderState.data.folderOfThread(info.threadId)?.name,
                                                        onForumClick = { navigator.navigate(ForumPageDestination(info.forumName)) },
                                                        onReply = {
                                                            info.threadId.toLongOrNull()?.let {
                                                                openSplitThread(SplitThreadRequest(threadId = it, scrollToReply = true))
                                                            }
                                                        },
                                                        onUserClick = {
                                                            info.author.lzUid?.let {
                                                                navigator.navigate(UserProfilePageDestination(it.toLong()))
                                                            }
                                                        },
                                                        onClick = {
                                                            val tid = info.threadId.toLongOrNull() ?: return@StoreItem
                                                            val pid = info.markPid.toLongOrNull() ?: 0L
                                                            openSplitThread(
                                                                SplitThreadRequest(
                                                                    threadId = tid,
                                                                    postId = pid,
                                                                    seeLz = context.appPreferences.collectThreadSeeLz,
                                                                    sortType = if (context.appPreferences.collectThreadDescSort) ThreadSortType.SORT_TYPE_DESC else ThreadSortType.SORT_TYPE_DEFAULT,
                                                                )
                                                            )
                                                        },
                                                        onAssignFolder = { assignTarget = info },
                                                        onDelete = {
                                                            viewModel.send(
                                                                ThreadStoreUiIntent.Delete(
                                                                    info.threadId
                                                                )
                                                            )
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    staggeredGridContent = { columns, gridState ->
                                        if (filteredEmpty) {
                                            EmptyState(
                                                title = stringResource(if (data.isEmpty() && folderState.query.isBlank() && folderState.selectedFolderId == null) R.string.personal_favorites_empty else R.string.personal_search_empty),
                                                subtitle = stringResource(when {
                                                    data.isEmpty() && folderState.query.isBlank() && folderState.selectedFolderId == null -> R.string.personal_favorites_empty_summary
                                                    hasMore -> R.string.favorite_folders_empty_loading
                                                    else -> R.string.favorite_folders_empty
                                                }),
                                                illustration = EmptyIllustration.Box,
                                                modifier = Modifier.fillMaxSize(),
                                                scrollable = false,
                                                actions = {
                                                    if (hasMore) {
                                                        Button(
                                                            onClick = { viewModel.send(ThreadStoreUiIntent.LoadMore(currentPage + 1)) },
                                                            enabled = !isLoadingMore,
                                                        ) { Text(stringResource(R.string.favorite_folders_load_more)) }
                                                    }
                                                    if (folderState.query.isNotBlank() || folderState.selectedFolderId != null) {
                                                        TextButton(onClick = { viewModel.setQuery(""); viewModel.selectFolder(null) }) {
                                                            Text(stringResource(R.string.personal_filter_clear))
                                                        }
                                                    }
                                                },
                                            )
                                        } else {
                                            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                                            androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid(
                                                columns = androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells.Fixed(columns),
                                                state = gridState,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalItemSpacing = 12.dp,
                                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp + navBarBottom),
                                                modifier = Modifier.fillMaxSize(),
                                            ) {
                                                items(
                                                    count = visibleThreads.size,
                                                    key = { visibleThreads[it].threadId }
                                                ) { idx ->
                                                    val info = visibleThreads[idx]
                                                    Box(modifier = Modifier.animateItem()) {
                                                        StoreItem(
                                                            info = info,
                                                            folderName = folderState.data.folderOfThread(info.threadId)?.name,
                                                            onForumClick = { navigator.navigate(ForumPageDestination(info.forumName)) },
                                                            onReply = {
                                                                info.threadId.toLongOrNull()?.let {
                                                                    openSplitThread(SplitThreadRequest(threadId = it, scrollToReply = true))
                                                                }
                                                            },
                                                            onUserClick = {
                                                                info.author.lzUid?.let {
                                                                    navigator.navigate(UserProfilePageDestination(it.toLong()))
                                                                }
                                                            },
                                                            onClick = {
                                                                val tid = info.threadId.toLongOrNull() ?: return@StoreItem
                                                                val pid = info.markPid.toLongOrNull() ?: 0L
                                                                openSplitThread(
                                                                    SplitThreadRequest(
                                                                        threadId = tid,
                                                                        postId = pid,
                                                                        seeLz = context.appPreferences.collectThreadSeeLz,
                                                                        sortType = if (context.appPreferences.collectThreadDescSort) ThreadSortType.SORT_TYPE_DESC else ThreadSortType.SORT_TYPE_DEFAULT,
                                                                    )
                                                                )
                                                            },
                                                            onAssignFolder = { assignTarget = info },
                                                            onDelete = {
                                                                viewModel.send(
                                                                    ThreadStoreUiIntent.Delete(
                                                                        info.threadId
                                                                    )
                                                                )
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            PullRefreshLogoIndicator(
                refreshing = isRefreshing,
                state = pullRefreshState,
                modifier = Modifier.align(Alignment.TopCenter),
                backgroundColor = ExtendedTheme.colors.pullRefreshIndicator,
                contentColor = ExtendedTheme.colors.onPrimary,
            )
        }
    }

    if (showFolderManager) {
        val entryCounts = remember(folderState.data) {
            folderState.data.folders.associate { folder ->
                folder.id to FavoriteFolders.countInFolder(folderState.data, folder.id)
            }
        }
        FavoriteFolderManagerDialog(
            folders = folderState.data.folders,
            entryCounts = entryCounts,
            onDismiss = { showFolderManager = false },
            onCreate = viewModel::createFolder,
            onRename = viewModel::renameFolder,
            onDelete = viewModel::deleteFolder,
            onSetPinned = viewModel::setFolderPinned,
            onMove = viewModel::moveFolder,
            onExport = {
                showFolderManager = false
                exportLauncher.launch("FluxTie-favorite-folders.json")
            },
            onImport = {
                showFolderManager = false
                importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            },
        )
    }

    assignTarget?.let { info ->
        FavoriteFolderAssignDialog(
            threadTitle = info.title,
            folders = folderState.data.folders,
            currentFolderId = folderState.data.folderOfThread(info.threadId)?.id,
            onSelect = { folderId ->
                viewModel.assignThread(info.threadId, folderId)
                assignTarget = null
            },
            onDismiss = { assignTarget = null },
        )
    }

    pendingImport?.let { incoming ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            shape = RoundedCornerShape(28.dp),
            backgroundColor = ExtendedTheme.colors.card,
            title = { Text(text = stringResource(R.string.favorite_folders_import)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.favorite_folders_import_confirm,
                        incoming.folders.size,
                        incoming.entries.size,
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    viewModel.importFolders(incoming)
                }) {
                    Text(text = stringResource(R.string.button_sure_default))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) {
                    Text(text = stringResource(R.string.button_cancel))
                }
            },
        )
    }
}

@Composable
private fun StoreItem(
    info: ThreadStoreBean.ThreadStoreInfo, folderName: String?, onForumClick: () -> Unit,
    onReply: () -> Unit, onUserClick: () -> Unit, onAssignFolder: () -> Unit, onDelete: () -> Unit,
    onClick: () -> Unit, modifier: Modifier = Modifier,
) {
    val hasUpdate = info.count != "0" && info.postNo != "0"
    val deleted = info.isDeleted == "1"
    val colors = ExtendedTheme.colors
    val borderColor = colors.divider.copy(alpha = if (colors.isNightMode) 0.35f else 0.42f)
    val menu = rememberMenuState()
    LongClickMenu(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(0.5.dp, borderColor, RoundedCornerShape(18.dp)),
        menuState = menu, onClick = onClick,
        menuContent = {
            PageMenuItem(Icons.Rounded.CreateNewFolder, stringResource(R.string.favorite_folders_assign), { menu.dismiss(); onAssignFolder() })
            PageMenuItem(Icons.Rounded.BookmarkRemove, stringResource(R.string.title_collect_on), { menu.dismiss(); onDelete() }, destructive = true)
        },
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            UserHeader(
                avatar = { Avatar(StringUtil.getAvatarUrl(info.author.userPortrait), Sizes.Small, null) },
                name = { Text(getUsernameAnnotatedString(LocalContext.current, info.author.name.orEmpty(), info.author.nameShow, colors.text)) },
                onClick = onUserClick,
            )
            Text(info.title, color = if (deleted) colors.textDisabled else colors.text, style = MaterialTheme.typography.subtitle1)
            if (hasUpdate && !deleted) Row(
                Modifier.background(colors.primaryContainer, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.NewReleases, null, Modifier.size(16.dp), tint = colors.onPrimaryContainer)
                Text(stringResource(R.string.tip_thread_store_update, info.postNo), color = colors.onPrimaryContainer, style = MaterialTheme.typography.caption)
            }
            folderName?.let { Text(stringResource(R.string.favorite_folders_in_folder, it), color = colors.textSecondary, style = MaterialTheme.typography.caption) }
            if (deleted) Text(stringResource(R.string.tip_thread_store_deleted), color = colors.textDisabled, style = MaterialTheme.typography.caption)
            else ThreadCardActionRow(info.threadId.toLongOrNull() ?: 0L, info.forumName, onForumClick, onReply)
        }
    }
}
