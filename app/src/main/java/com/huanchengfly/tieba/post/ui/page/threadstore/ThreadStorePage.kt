package com.huanchengfly.tieba.post.ui.page.threadstore

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.ThreadStoreBean
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.dpToPxFloat
import com.huanchengfly.tieba.post.pxToSp
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.UserProfilePageDestination
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPageFrom
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPageFromStoreExtra
import com.huanchengfly.tieba.post.ui.page.thread.ThreadSortType
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorTipScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PullRefreshLogoIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadCardActionRow
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getUsernameAnnotatedString
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

private val UpdateTipTextStyle = TextStyle(fontWeight = FontWeight.Bold, fontSize = 10.sp)

@OptIn(ExperimentalMaterialApi::class, ExperimentalTextApi::class)
@Destination(
    deepLinks = [
        DeepLink(uriPattern = "tblite://favorite")
    ]
)
@Composable
fun ThreadStorePage(
    navigator: DestinationsNavigator,
    viewModel: ThreadStoreViewModel = pageViewModel()
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(ThreadStoreUiIntent.Refresh)
        viewModel.initialized = true
    }
    val account = LocalAccount.current
    LaunchedEffect(account?.uid) {
        viewModel.bindAccount(account?.uid)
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
    var showFolderManager by remember { mutableStateOf(false) }
    var assignTarget by remember { mutableStateOf<ThreadStoreBean.ThreadStoreInfo?>(null) }
    var pendingImport by remember { mutableStateOf<FavoriteFolderData?>(null) }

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
                Toast.makeText(
                    context,
                    if (exported) R.string.favorite_folders_export_success else R.string.favorite_folders_export_failed,
                    Toast.LENGTH_SHORT
                ).show()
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
                        Toast.makeText(context, R.string.favorite_folders_import_invalid, Toast.LENGTH_LONG).show()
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
                    IconButton(onClick = { showFolderManager = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = stringResource(R.string.favorite_folders_manage),
                        )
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPaddings)
                .pullRefresh(pullRefreshState)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                FavoriteFolderFilterBar(
                    folders = folderState.data.folders,
                    selectedFolderId = folderState.selectedFolderId,
                    onSelect = viewModel::selectFolder,
                    onManage = { showFolderManager = true },
                )
                OutlinedTextField(
                    value = folderState.query,
                    onValueChange = viewModel::setQuery,
                    placeholder = { Text(text = stringResource(R.string.favorite_folders_search_hint)) },
                    singleLine = true,
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = if (folderState.query.isNotEmpty()) {
                        {
                            IconButton(onClick = { viewModel.setQuery("") }) {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = null)
                            }
                        }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                )
                Box(modifier = Modifier.weight(1f)) {
                    val errorHolder = error
                    when {
                        data.isEmpty() && isRefreshing -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(text = stringResource(R.string.text_loading))
                            }
                        }
                        data.isEmpty() && errorHolder != null && !isRefreshing -> {
                            ErrorTipScreen(
                                error = errorHolder.item,
                                actions = {
                                    Button(onClick = { viewModel.send(ThreadStoreUiIntent.Refresh) }) {
                                        Text(text = stringResource(R.string.btn_reload))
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
                                isEmpty = filteredEmpty,
                            ) {
                                MyLazyColumn(state = lazyListState) {
                                    if (filteredEmpty) {
                                        item(key = "favorite_empty_hint") {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 24.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Text(
                                                    text = stringResource(
                                                        when {
                                                            data.isEmpty() -> R.string.tip_empty
                                                            hasMore -> R.string.favorite_folders_empty_loading
                                                            else -> R.string.favorite_folders_empty
                                                        }
                                                    ),
                                                    fontSize = 13.sp,
                                                    color = ExtendedTheme.colors.textSecondary,
                                                )
                                                if (hasMore) {
                                                    TextButton(
                                                        onClick = {
                                                            viewModel.send(ThreadStoreUiIntent.LoadMore(currentPage + 1))
                                                        },
                                                        enabled = !isLoadingMore,
                                                    ) {
                                                        Text(text = stringResource(R.string.favorite_folders_load_more))
                                                    }
                                                }
                                            }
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
                                                    navigator.navigate(ThreadPageDestination(it, scrollToReply = true))
                                                }
                                            },
                                            onUserClick = {
                                                info.author.lzUid?.let {
                                                    navigator.navigate(UserProfilePageDestination(it.toLong()))
                                                }
                                            },
                                            onClick = {
                                                navigator.navigate(
                                                    ThreadPageDestination(
                                                        threadId = info.threadId.toLong(),
                                                        postId = info.markPid.toLong(),
                                                        seeLz = context.appPreferences.collectThreadSeeLz,
                                                        sortType = if (context.appPreferences.collectThreadDescSort) ThreadSortType.SORT_TYPE_DESC else ThreadSortType.SORT_TYPE_DEFAULT,
                                                        from = ThreadPageFrom.FROM_STORE,
                                                        extra = ThreadPageFromStoreExtra(
                                                            maxPid = info.maxPid.toLong(),
                                                            maxFloor = info.postNo.toInt()
                                                        )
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

@OptIn(ExperimentalTextApi::class)
@Composable
private fun StoreItem(
    info: ThreadStoreBean.ThreadStoreInfo,
    folderName: String?,
    onForumClick: () -> Unit,
    onReply: () -> Unit,
    onUserClick: () -> Unit,
    onAssignFolder: () -> Unit,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val hasUpdate = remember(info) { info.count != "0" && info.postNo != "0" }
    val isDeleted = remember(info) { info.isDeleted == "1" }
    val textMeasurer = rememberTextMeasurer()
    val menuState = rememberMenuState()
    LongClickMenu(
        menuState = menuState,
        menuContent = {
            DropdownMenuItem(onClick = {
                menuState.expanded = false
                onAssignFolder()
            }) {
                Text(text = stringResource(id = R.string.favorite_folders_assign))
            }
            DropdownMenuItem(onClick = {
                menuState.expanded = false
                onDelete()
            }) {
                Text(text = stringResource(id = R.string.title_collect_on))
            }
        },
        onClick = onClick
    ) {
        Column(
            modifier = modifier
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            UserHeader(
                avatar = {
                    Avatar(
                        data = StringUtil.getAvatarUrl(info.author.userPortrait),
                        size = Sizes.Small,
                        contentDescription = null
                    )
                },
                name = {
                    Text(
                        text = getUsernameAnnotatedString(
                            LocalContext.current,
                            info.author.name ?: "",
                            info.author.nameShow,
                            LocalContentColor.current
                        )
                    )
                },
                onClick = onUserClick,
            )
            val title = remember(info, hasUpdate) {
                buildAnnotatedString {
                    append(info.title)
                    if (hasUpdate) {
                        append(" ")
                        appendInlineContent("Update", info.postNo)
                    }
                }
            }
            val updateTip = stringResource(
                id = R.string.tip_thread_store_update,
                info.postNo
            )
            val result = remember {
                textMeasurer.measure(
                    AnnotatedString(updateTip),
                    style = UpdateTipTextStyle
                ).size
            }
            val width = result.width.pxToSp() + 12F.dpToPxFloat().pxToSp() * 2 + 1
            val height = result.height.pxToSp() + 4F.dpToPxFloat().pxToSp() * 2
            Text(
                text = title,
                fontSize = 15.sp,
                color = if (isDeleted) ExtendedTheme.colors.textDisabled else ExtendedTheme.colors.text,
                inlineContent = mapOf(
                    "Update" to InlineTextContent(
                        placeholder = Placeholder(
                            width = width.sp,
                            height = height.sp,
                            placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter
                        ),
                        children = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        color = ExtendedTheme.colors.chip,
                                        shape = RoundedCornerShape(3.dp)
                                    )
                                    .padding(vertical = 4.dp, horizontal = 12.dp)
                            ) {
                                Text(
                                    text = updateTip,
                                    style = UpdateTipTextStyle,
                                    color = ExtendedTheme.colors.onChip,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                    )
                )
            )
            if (folderName != null) {
                Text(
                    text = stringResource(id = R.string.favorite_folders_in_folder, folderName),
                    fontSize = 12.sp,
                    color = ExtendedTheme.colors.textSecondary
                )
            }
            if (isDeleted) {
                Text(
                    text = stringResource(id = R.string.tip_thread_store_deleted),
                    fontSize = 12.sp,
                    color = ExtendedTheme.colors.textDisabled
                )
            } else {
                ThreadCardActionRow(
                    threadId = info.threadId.toLongOrNull() ?: 0L,
                    forumName = info.forumName,
                    onForumClick = onForumClick,
                    onReply = onReply,
                )
            }
        }
    }
}
