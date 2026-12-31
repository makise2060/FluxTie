package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.OfflineThreadReaderPageDestination
import androidx.compose.foundation.layout.widthIn
import com.huanchengfly.tieba.post.ui.page.main.adaptive.AdaptiveFeedLayout
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsibleSearchBar
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIsland
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIslandButton
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.ThreeDotsLoading
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Destination
@Composable
fun OfflineThreadListPage(
    navigator: DestinationsNavigator,
) {
    val context = LocalContext.current
    val accountsLoaded by AccountUtil.accountsLoaded.collectAsState()
    val accountUid = LocalAccount.current?.uid
    val ownerKey = remember(accountsLoaded, accountUid) {
        if (accountsLoaded) OfflineThreadOwnerScope.keyFor(accountUid) else null
    }
    val store = remember(context) { OfflineThreadStore(context.applicationContext.filesDir) }
    val scope = rememberCoroutineScope()
    val deleteDialogState = rememberDialogState()
    var snapshots by remember { mutableStateOf<List<OfflineThreadSnapshot>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var deleteTarget by remember { mutableStateOf<OfflineThreadSnapshot?>(null) }
    var query by rememberSaveable(ownerKey) { mutableStateOf("") }
    var searchExpanded by rememberSaveable(ownerKey) { mutableStateOf(false) }
    val visibleSnapshots = remember(snapshots, query) { snapshots.filter { matchesOfflineThread(it, query) } }

    LaunchedEffect(ownerKey) {
        isLoading = true
        val key = ownerKey
        if (key == null) {
            snapshots = emptyList()
            return@LaunchedEffect
        }
        snapshots = withContext(Dispatchers.IO) { store.list(key) }
        isLoading = false
    }

    ConfirmDialog(
        dialogState = deleteDialogState,
        onConfirm = {
            val target = deleteTarget
            val scopeKey = ownerKey
            deleteTarget = null
            if (target != null && scopeKey != null) {
                scope.launch {
                    val deleted = withContext(Dispatchers.IO) {
                        store.delete(scopeKey, target.entryId)
                    }
                    if (deleted) {
                        snapshots = snapshots.filterNot { it.entryId == target.entryId }
                        context.toastShort(R.string.offline_thread_delete_done)
                    } else {
                        context.toastShort(R.string.offline_thread_delete_failed)
                    }
                }
            }
        },
        onCancel = { deleteTarget = null },
        onDismiss = { deleteTarget = null },
        title = { Text(text = stringResource(R.string.offline_thread_delete_title)) },
    ) {
        Text(text = stringResource(R.string.offline_thread_delete_confirm, deleteTarget?.title.orEmpty()))
    }

    MyScaffold(
        topBar = {
            TitleCentredToolbar(
                title = {
                    Text(
                        text = stringResource(R.string.offline_thread_title),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.h6,
                    )
                },
                navigationIcon = {
                    BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                },
                actions = {
                    if (snapshots.isNotEmpty() || query.isNotBlank()) {
                        TopActionIsland(modifier = Modifier.padding(end = 12.dp)) {
                            TopActionIslandButton(
                                icon = Icons.Rounded.Search,
                                description = stringResource(R.string.personal_offline_search),
                                active = searchExpanded || query.isNotBlank(),
                                onClick = {
                                    if (searchExpanded && query.isBlank()) {
                                        searchExpanded = false
                                    } else {
                                        searchExpanded = !searchExpanded
                                    }
                                },
                            )
                        }
                    }
                },
            )
        },
    ) { paddingValues ->
        val lazyListState = rememberLazyListState()
        val staggeredGridState = rememberLazyStaggeredGridState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (snapshots.isNotEmpty() || query.isNotBlank()) {
                CollapsibleSearchBar(
                    expanded = searchExpanded || query.isNotBlank(),
                    value = query,
                    onValueChange = { query = it },
                    placeholder = stringResource(R.string.personal_offline_search),
                    onClose = {
                        query = ""
                        searchExpanded = false
                    },
                )
            }
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        ThreeDotsLoading()
                    }
                }

                visibleSnapshots.isEmpty() -> {
                    EmptyState(
                        title = stringResource(if (query.isBlank()) R.string.offline_thread_empty_title else R.string.personal_search_empty),
                        subtitle = stringResource(if (query.isBlank()) R.string.offline_thread_empty_subtitle else R.string.personal_search_empty_summary),
                        illustration = EmptyIllustration.Box,
                        scrollable = false,
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        actions = {
                            if (query.isNotBlank()) com.huanchengfly.tieba.post.ui.widgets.compose.Button(onClick = {
                                query = ""
                                searchExpanded = false
                            }) { Text(stringResource(R.string.button_clear)) }
                        },
                    )
                }

                else -> {
                    AdaptiveFeedLayout(
                        lazyListState = lazyListState,
                        staggeredGridState = staggeredGridState,
                        modifier = Modifier.fillMaxSize().weight(1f),
                        singleColumnContent = { activeListState ->
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                                LazyColumn(
                                    state = activeListState,
                                    modifier = Modifier
                                        .widthIn(max = ContentWidth.FeedSingle)
                                        .fillMaxSize(),
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp + navBarBottom),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(
                                        items = visibleSnapshots,
                                        key = { it.entryId },
                                    ) { snapshot ->
                                        OfflineThreadListItem(
                                            snapshot = snapshot,
                                            onClick = {
                                                navigator.navigate(
                                                    OfflineThreadReaderPageDestination(entryId = snapshot.entryId)
                                                )
                                            },
                                            onDelete = {
                                                deleteTarget = snapshot
                                                deleteDialogState.show()
                                            },
                                        )
                                    }
                                }
                            }
                        },
                        staggeredGridContent = { columns, gridState ->
                            val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(columns),
                                state = gridState,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalItemSpacing = 12.dp,
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp + navBarBottom),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                staggeredItems(
                                    items = visibleSnapshots,
                                    key = { it.entryId },
                                ) { snapshot ->
                                    Box(modifier = Modifier.animateItem()) {
                                        OfflineThreadListItem(
                                            snapshot = snapshot,
                                            onClick = {
                                                navigator.navigate(
                                                    OfflineThreadReaderPageDestination(entryId = snapshot.entryId)
                                                )
                                            },
                                            onDelete = {
                                                deleteTarget = snapshot
                                                deleteDialogState.show()
                                            },
                                        )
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

internal fun matchesOfflineThread(snapshot: OfflineThreadSnapshot, query: String): Boolean {
    val keyword = query.trim()
    return keyword.isEmpty() || sequenceOf(snapshot.title, snapshot.forumName, snapshot.authorName).any { it.contains(keyword, ignoreCase = true) }
}

@Composable
private fun OfflineThreadListItem(
    snapshot: OfflineThreadSnapshot,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val fallbackTitle = stringResource(R.string.offline_thread_reader_title)
    val subtitle = listOf(snapshot.forumName, snapshot.authorName)
        .filter { it.isNotBlank() }
        .joinToString(" · ")
    val colors = ExtendedTheme.colors
    val borderColor = colors.divider.copy(alpha = if (colors.isNightMode) 0.35f else 0.42f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.card)
            .border(0.5.dp, borderColor, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = snapshot.title.ifBlank { fallbackTitle },
                    color = ExtendedTheme.colors.text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = ExtendedTheme.colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.offline_thread_delete_title),
                    tint = ExtendedTheme.colors.textSecondary,
                )
            }
        }
        Text(
            text = stringResource(
                R.string.offline_thread_saved_at,
                formatOfflineTimestamp(snapshot.savedAtMillis),
            ),
            color = ExtendedTheme.colors.textSecondary,
            fontSize = 12.sp,
        )
        Text(
            text = stringResource(
                R.string.offline_thread_counts,
                snapshot.firstPostCount,
                snapshot.replyCount,
                snapshot.subPostCount,
            ),
            color = ExtendedTheme.colors.text,
            fontSize = 12.sp,
        )
        Text(
            text = stringResource(
                R.string.offline_thread_images_saved,
                snapshot.savedImageCount,
                snapshot.totalImageCount,
            ),
            color = ExtendedTheme.colors.textSecondary,
            fontSize = 12.sp,
        )
    }
}
