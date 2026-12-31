package com.huanchengfly.tieba.post.ui.page.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.page.history.list.HistoryListPage
import com.huanchengfly.tieba.post.ui.page.history.list.HistoryListUiEvent
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.CollapsibleSearchBar
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PageActionIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.PageConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.PageSegments
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.selectPage
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Destination(deepLinks = [DeepLink(uriPattern = "tblite://history")])
@Composable
fun HistoryPage(navigator: DestinationsNavigator) {
    val pagerState = rememberPagerState { 2 }
    val scope = rememberCoroutineScope()
    val scaffoldState = rememberScaffoldState()
    val context = LocalContext.current
    val reducedMotion = LocalReducedMotion.current
    var query by rememberSaveable { mutableStateOf("") }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var confirming by rememberSaveable { mutableStateOf(false) }
    var clearing by rememberSaveable { mutableStateOf(false) }
    if (confirming) HistoryClearDialog(
        onDismiss = { confirming = false },
        busy = clearing,
        onConfirm = {
            clearing = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) { HistoryUtil.deleteAll() }
                    emitGlobalEvent(HistoryListUiEvent.DeleteAll)
                    confirming = false
                    scaffoldState.snackbarHostState.showSnackbar(context.getString(R.string.toast_clear_success))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    scaffoldState.snackbarHostState.showSnackbar(context.getString(R.string.personal_history_clear_failed))
                } finally { clearing = false }
            }
        },
    )
    MyScaffold(
        backgroundColor = Color.Transparent,
        scaffoldState = scaffoldState,
        topBar = {
            TitleCentredToolbar(
                title = { Text(stringResource(R.string.title_history)) },
                navigationIcon = { BackNavigationIcon(navigator::navigateUp) },
                actions = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 12.dp),
                    ) {
                        PageActionIcon(
                            icon = Icons.Rounded.Search,
                            description = stringResource(R.string.hint_history_search),
                            active = searchExpanded || query.isNotBlank(),
                            onClick = {
                                if (searchExpanded && query.isBlank()) {
                                    searchExpanded = false
                                } else {
                                    searchExpanded = !searchExpanded
                                }
                            },
                        )
                        PageActionIcon(
                            icon = Icons.Rounded.DeleteOutline,
                            description = stringResource(R.string.title_history_delete),
                            onClick = { confirming = true },
                            enabled = !clearing,
                        )
                    }
                },
            ) {
                CollapsibleSearchBar(
                    expanded = searchExpanded || query.isNotBlank(),
                    value = query,
                    onValueChange = { query = it },
                    placeholder = stringResource(R.string.hint_history_search),
                    onClose = {
                        query = ""
                        searchExpanded = false
                    },
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    PageSegments(
                        labels = persistentListOf(stringResource(R.string.title_history_thread), stringResource(R.string.title_history_forum)),
                        selectedIndex = pagerState.currentPage,
                        onSelect = { index -> scope.launch { pagerState.selectPage(index, reducedMotion) } },
                        pagerState = pagerState,
                        modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                    )
                }
            }
        },
    ) { padding ->
        ProvideNavigator(navigator) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize().padding(padding), key = { it }, verticalAlignment = Alignment.Top) { page ->
                HistoryListPage(type = if (page == 0) HistoryUtil.TYPE_THREAD else HistoryUtil.TYPE_FORUM, searchQuery = query, onClearSearch = { query = "" })
            }
        }
    }
}

@Composable
internal fun HistoryClearDialog(onConfirm: () -> Unit, onDismiss: () -> Unit, busy: Boolean = false) {
    PageConfirmDialog(
        title = stringResource(R.string.title_history_delete),
        message = stringResource(R.string.personal_history_clear_summary),
        icon = Icons.Rounded.DeleteOutline,
        confirmText = stringResource(R.string.title_history_delete),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        busy = busy,
    )
}
