package com.huanchengfly.tieba.post.ui.page.settings.meme

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.github.panpf.sketch.compose.AsyncImage
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.models.database.MemeEmoticon
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.LocalStickerPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.LoginPageDestination
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalInSplitDetailPane
import com.huanchengfly.tieba.post.ui.page.settings.components.settingsListContentPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PageSegments
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIsland
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIslandButton
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.selectPage
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Destination
@Composable
fun MemeEmoticonPage(
    viewModel: MemeEmoticonViewModel = pageViewModel<MemeEmoticonUiIntent, MemeEmoticonViewModel>(
        listOf(MemeEmoticonUiIntent.Load),
        key = "meme_emoticon_" + AccountUtil.LocalAccount.current?.uid.orEmpty(),
    ),
    navigator: DestinationsNavigator,
) {
    val isLoggedIn by viewModel.uiState.collectPartialAsState(
        prop1 = MemeEmoticonUiState::isLoggedIn,
        initial = false
    )
    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = MemeEmoticonUiState::isLoading,
        initial = true
    )
    val isSyncing by viewModel.uiState.collectPartialAsState(
        prop1 = MemeEmoticonUiState::isSyncing,
        initial = false
    )
    val memes by viewModel.uiState.collectPartialAsState(
        prop1 = MemeEmoticonUiState::memes,
        initial = persistentListOf()
    )

    var pendingDelete by remember { mutableStateOf<MemeEmoticon?>(null) }
    val deleteDialogState = rememberDialogState()

    val collectList = remember(memes) {
        memes.filter { it.type == MemeEmoticon.TYPE_COLLECT }
    }
    val diyList = remember(memes) {
        memes.filter { it.type == MemeEmoticon.TYPE_DIY }
    }
    val reducedMotion = LocalReducedMotion.current

    ConfirmDialog(
        dialogState = deleteDialogState,
        onConfirm = {
            pendingDelete?.let { viewModel.send(MemeEmoticonUiIntent.Remove(it.picId, it.type)) }
            pendingDelete = null
        },
        onCancel = { pendingDelete = null },
        onDismiss = { pendingDelete = null },
        title = { Text(text = stringResource(id = R.string.title_delete_meme)) },
    ) {
        Text(text = stringResource(id = R.string.tip_delete_meme))
    }

    val inSplitDetail = LocalInSplitDetailPane.current
    val memeActionsIsland: @Composable (Modifier) -> Unit = { islandModifier ->
        TopActionIsland(modifier = islandModifier) {
            TopActionIslandButton(
                icon = Icons.Rounded.PhotoLibrary,
                description = stringResource(R.string.local_sticker_title),
                onClick = { navigator.navigate(LocalStickerPageDestination) },
            )
            if (isLoggedIn) {
                if (isSyncing) {
                    Box(
                        modifier = Modifier.size(36.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = ExtendedTheme.colors.primary,
                        )
                    }
                } else {
                    TopActionIslandButton(
                        icon = Icons.Rounded.Refresh,
                        description = stringResource(id = R.string.desc_sync),
                        onClick = { viewModel.send(MemeEmoticonUiIntent.Sync) },
                    )
                }
            }
        }
    }

    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            if (!inSplitDetail) {
                TitleCentredToolbar(
                    title = {
                        Text(
                            text = stringResource(id = R.string.title_meme_emoticon),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.h6
                        )
                    },
                    navigationIcon = {
                        BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                    },
                    actions = {
                        memeActionsIsland(Modifier.padding(end = 12.dp))
                    }
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .then(if (inSplitDetail) Modifier.statusBarsPadding() else Modifier)
                .fillMaxSize()
        ) {
            if (!isLoggedIn) {
                if (inSplitDetail) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        memeActionsIsland(Modifier)
                    }
                }
                MemeSignedOut(onLogin = { navigator.navigate(LoginPageDestination) }, onLocalStickers = { navigator.navigate(LocalStickerPageDestination) })
            } else {
                val coroutineScope = rememberCoroutineScope()
                val pagerState = rememberPagerState { 2 }
                if (inSplitDetail) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            PageSegments(
                                labels = persistentListOf(stringResource(R.string.title_meme_collect), stringResource(R.string.title_meme_diy)),
                                selectedIndex = pagerState.currentPage,
                                onSelect = { index -> coroutineScope.launch { pagerState.selectPage(index, reducedMotion) } },
                                pagerState = pagerState,
                                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                            )
                        }
                        memeActionsIsland(Modifier)
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        PageSegments(
                            labels = persistentListOf(stringResource(R.string.title_meme_collect), stringResource(R.string.title_meme_diy)),
                            selectedIndex = pagerState.currentPage,
                            onSelect = { index -> coroutineScope.launch { pagerState.selectPage(index, reducedMotion) } },
                            pagerState = pagerState,
                            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                        )
                    }
                }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f),
                    key = { it },
                ) { page ->
                    val list = if (page == 0) collectList else diyList
                    StateScreen(
                        isEmpty = list.isEmpty(),
                        isError = false,
                        isLoading = isLoading,
                        modifier = Modifier.fillMaxSize(),
                        onReload = { viewModel.send(MemeEmoticonUiIntent.Sync) },
                        clickToReload = true,
                    ) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(88.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            contentPadding = settingsListContentPadding(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(list, key = { it.id }) { item ->
                                MemeEmoticonItem(
                                    item = item,
                                    onLongClick = {
                                        pendingDelete = item
                                        deleteDialogState.show = true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MemeEmoticonItem(
    item: MemeEmoticon,
    onLongClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(ExtendedTheme.colors.card)
            .combinedClickable(
                onClick = {},
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            imageUri = item.thumbnail?.takeIf { it.isNotEmpty() } ?: item.picUrl,
            contentDescription = stringResource(id = R.string.emoticon, ""),
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
        )
    }
}

@Composable
internal fun MemeSignedOut(onLogin: () -> Unit, onLocalStickers: () -> Unit) {
    EmptyState(
        title = stringResource(R.string.title_empty_login),
        subtitle = stringResource(R.string.personal_meme_login_summary),
        modifier = Modifier.fillMaxSize(),
        actions = {
            com.huanchengfly.tieba.post.ui.widgets.compose.Button(onClick = onLogin) { Text(stringResource(R.string.button_login)) }
            TextButton(onClick = onLocalStickers) { Text(stringResource(R.string.local_sticker_title)) }
        },
    )
}
