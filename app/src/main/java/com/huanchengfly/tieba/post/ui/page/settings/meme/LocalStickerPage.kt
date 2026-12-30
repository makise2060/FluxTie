package com.huanchengfly.tieba.post.ui.page.settings.meme

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.github.panpf.sketch.compose.AsyncImage
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Destination
@Composable
fun LocalStickerPage(navigator: DestinationsNavigator) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uid = LocalAccount.current?.uid
    val repository = remember(context) { LocalStickerRepository(context.applicationContext) }
    var pendingRemove by remember(uid) { mutableStateOf<LocalSticker?>(null) }
    var importingFor by rememberSaveable { mutableStateOf<String?>(null) }
    var busy by remember(uid) { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val target = importingFor
        importingFor = null
        if (target != null && uri != null && AccountUtil.getUid() == target) {
            busy = true
            scope.launch {
                try {
                    repository.import(target, uri, "") { AccountUtil.getUid() == target }
                    context.toastShort(R.string.local_sticker_added)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    context.toastShort(R.string.local_sticker_invalid)
                } finally {
                    busy = false
                }
            }
        }
    }
    MyScaffold(
        backgroundColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
        TitleCentredToolbar(
            title = { Text(stringResource(R.string.local_sticker_title)) },
            navigationIcon = { BackNavigationIcon { navigator.navigateUp() } },
            actions = {
                TextButton(enabled = uid != null && !busy, onClick = {
                    importingFor = uid
                    picker.launch("image/*")
                }) { Text(stringResource(R.string.desc_add_image)) }
            },
        )
    }) { padding ->
        if (uid == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(title = stringResource(R.string.tip_login), illustration = EmptyIllustration.Hide, scrollable = false)
            }
        } else {
            Column(Modifier.fillMaxSize().padding(padding)) {
                Text(
                    stringResource(R.string.local_sticker_summary, LocalStickers.MAX_ITEMS, LocalStickers.MAX_IMAGE_BYTES / 1024),
                    color = ExtendedTheme.colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
                LocalStickerGrid(uid, Modifier.weight(1f), onClick = { item, _ -> pendingRemove = item })
            }
        }
    }
    if (uid != null && pendingRemove != null) {
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            shape = RoundedCornerShape(28.dp),
            backgroundColor = ExtendedTheme.colors.card,
            title = { Text(stringResource(R.string.title_delete_meme)) },
            text = { Text(stringResource(R.string.local_sticker_remove_hint)) },
            confirmButton = {
                TextButton(onClick = {
                    val target = pendingRemove ?: return@TextButton
                    pendingRemove = null
                    scope.launch {
                        try {
                            repository.remove(uid, target.id) { AccountUtil.getUid() == uid }
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            context.toastShort(R.string.local_sticker_storage_failure)
                        }
                    }
                }) { Text(stringResource(R.string.button_sure_default)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) { Text(stringResource(R.string.button_cancel)) }
            },
        )
    }
}

@Composable
internal fun LocalStickerGrid(
    uid: String,
    modifier: Modifier = Modifier,
    compactEmpty: Boolean = false,
    onClick: (LocalSticker, Uri) -> Unit,
) {
    val context = LocalContext.current
    val repository = remember(context) { LocalStickerRepository(context.applicationContext) }
    var failed by remember(uid) { mutableStateOf(false) }
    val data by key(uid) {
        produceState<LocalStickerData?>(null, repository, uid) {
            try {
                repository.dataFlow(uid).collect { value = it }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed = true
            }
        }
    }
    val dataSnapshot = data
    if (failed || dataSnapshot == null || dataSnapshot.stickers.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when {
                failed -> Text(stringResource(R.string.local_sticker_storage_failure))
                dataSnapshot == null -> CircularProgressIndicator()
                compactEmpty -> Text(
                    text = stringResource(R.string.local_sticker_empty),
                    style = MaterialTheme.typography.body2,
                    color = ExtendedTheme.colors.textSecondary,
                )
                else -> EmptyState(title = stringResource(R.string.local_sticker_empty), illustration = EmptyIllustration.Hide, scrollable = false)
            }
        }
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(74.dp), modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(dataSnapshot.stickers, key = { it.id }) { item ->
            val uri by produceState<Uri?>(null, uid, item.id) {
                value = try {
                    repository.localFile(uid, item)?.let(Uri::fromFile)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
            }
            val label = item.name.ifBlank { stringResource(R.string.local_sticker_title) }
            Surface(color = ExtendedTheme.colors.card, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.clickable(enabled = uri != null) { uri?.let { onClick(item, it) } }.padding(6.dp)) {
                    val preview = uri
                    if (preview != null) {
                        AsyncImage(
                            imageUri = preview.toString(), contentDescription = label,
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f), contentScale = ContentScale.Fit,
                        )
                    }
                    if (item.name.isNotBlank()) Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
