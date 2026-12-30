package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.panpf.sketch.compose.AsyncImage
import com.github.panpf.sketch.fetch.newFileUri
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import androidx.compose.foundation.layout.widthIn
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Destination
@Composable
fun OfflineThreadReaderPage(
    entryId: String,
    navigator: DestinationsNavigator,
    initialFloor: Int = 0,
) {
    val context = LocalContext.current
    val accountsLoaded by AccountUtil.accountsLoaded.collectAsState()
    val accountUid = LocalAccount.current?.uid
    val ownerKey = remember(accountsLoaded, accountUid) {
        if (accountsLoaded) OfflineThreadOwnerScope.keyFor(accountUid) else null
    }
    val store = remember(context) { OfflineThreadStore(context.applicationContext.filesDir) }
    var snapshot by remember { mutableStateOf<OfflineThreadSnapshot?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(ownerKey, entryId) {
        isLoading = true
        val key = ownerKey
        if (key == null) {
            snapshot = null
            return@LaunchedEffect
        }
        snapshot = withContext(Dispatchers.IO) { store.load(key, entryId) }
        isLoading = false
    }

    val fallbackTitle = stringResource(R.string.offline_thread_reader_title)
    MyScaffold(
        topBar = {
            TitleCentredToolbar(
                title = {
                    Text(
                        text = snapshot?.title?.ifBlank { fallbackTitle } ?: fallbackTitle,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.h6,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                },
            )
        },
    ) { paddingValues ->
        when {
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            snapshot == null || ownerKey == null -> {
                EmptyState(
                    title = stringResource(R.string.offline_thread_missing_title),
                    subtitle = stringResource(R.string.offline_thread_missing_subtitle),
                    illustration = EmptyIllustration.Hide,
                    scrollable = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                )
            }

            else -> {
                OfflineThreadReaderContent(
                    snapshot = snapshot!!,
                    ownerKey = ownerKey!!,
                    entryId = entryId,
                    store = store,
                    initialFloor = initialFloor,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                )
            }
        }
    }
}

@Composable
private fun OfflineThreadReaderContent(
    snapshot: OfflineThreadSnapshot,
    ownerKey: String,
    entryId: String,
    store: OfflineThreadStore,
    initialFloor: Int,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val firstPostIndex = if (snapshot.firstPost != null) 1 else 0
    val repliesStartIndex = 1 + firstPostIndex
    val targetFloorIndex = when {
        initialFloor <= 0 -> -1
        snapshot.firstPost?.floor == initialFloor -> 1
        else -> snapshot.replies.indexOfFirst { it.floor == initialFloor }
            .takeIf { it >= 0 }
            ?.let { repliesStartIndex + it }
            ?: -1
    }
    var floorMissing by remember(snapshot.entryId, initialFloor) { mutableStateOf(false) }
    LaunchedEffect(snapshot.entryId, initialFloor, targetFloorIndex) {
        floorMissing = initialFloor > 0 && targetFloorIndex < 0
        if (targetFloorIndex >= 0) listState.scrollToItem(targetFloorIndex)
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = ContentWidth.Reading)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
        item(key = "OfflineMeta") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ExtendedTheme.colors.floorCard)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val metaParts = listOf(
                    snapshot.forumName,
                    snapshot.authorName,
                    formatOfflineTimestamp(snapshot.savedAtMillis),
                ).filter { it.isNotBlank() }.joinToString(" · ")
                if (metaParts.isNotBlank()) {
                    Text(
                        text = metaParts,
                        color = ExtendedTheme.colors.textSecondary,
                        fontSize = 12.sp,
                    )
                }
                Text(
                    text = stringResource(
                        R.string.offline_thread_counts,
                        snapshot.firstPostCount,
                        snapshot.replyCount,
                        snapshot.subPostCount,
                    ),
                    color = ExtendedTheme.colors.textSecondary,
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
                if (floorMissing) {
                    Text(
                        text = stringResource(R.string.offline_thread_floor_missing, initialFloor),
                        color = MaterialTheme.colors.error,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        snapshot.firstPost?.let { post ->
            item(key = "OfflineFirstPost") {
                OfflinePostCard(
                    post = post,
                    ownerKey = ownerKey,
                    entryId = entryId,
                    store = store,
                )
            }
        }

        itemsIndexed(
            items = snapshot.replies,
            key = { index, reply -> "Reply_${index}_${reply.postId}_${reply.floor}" },
        ) { _, post ->
            OfflinePostCard(
                post = post,
                ownerKey = ownerKey,
                entryId = entryId,
                store = store,
            )
        }
    }
    }
}

@Composable
private fun OfflinePostCard(
    post: OfflineThreadPost,
    ownerKey: String,
    entryId: String,
    store: OfflineThreadStore,
) {
    val savedImageCount = post.images.count { !it.localFile.isNullOrBlank() }
    val totalImageCount = post.images.size
    val hasMedia = totalImageCount > 0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(ExtendedTheme.colors.floorCard)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = post.authorName.ifBlank { stringResource(R.string.offline_thread_anonymous) },
                color = ExtendedTheme.colors.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (post.floor > 0) {
                Text(
                    text = if (post.isFirstPost) {
                        stringResource(R.string.offline_thread_main_floor)
                    } else {
                        stringResource(R.string.offline_thread_floor, post.floor)
                    },
                    color = ExtendedTheme.colors.textSecondary,
                    fontSize = 12.sp,
                )
            }
        }
        if (post.text.isNotBlank()) {
            Text(
                text = post.text,
                color = ExtendedTheme.colors.text,
                fontSize = 15.sp,
            )
        }

        if (hasMedia) {
            post.images.forEachIndexed { index, image ->
                val path = image.localFile
                val file = path?.let { store.mediaFile(ownerKey, entryId, it) }
                if (file != null && file.isFile && file.length() > 0L) {
                    AsyncImage(
                        imageUri = remember(file.absolutePath) { newFileUri(file.absolutePath) },
                        contentDescription = image.alt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    OfflineImagePlaceholder(
                        index = index,
                        savedImageCount = savedImageCount,
                        totalImageCount = totalImageCount,
                    )
                }
            }
        }

        if (post.subPosts.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ExtendedTheme.colors.chip.copy(alpha = 0.55f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                post.subPosts.forEach { sub ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = sub.authorName.ifBlank {
                                    stringResource(R.string.offline_thread_anonymous)
                                },
                                color = ExtendedTheme.colors.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (sub.text.isNotBlank()) {
                            Text(
                                text = sub.text,
                                color = ExtendedTheme.colors.text,
                                fontSize = 13.sp,
                            )
                        }
                        sub.images.forEach { image ->
                            val path = image.localFile
                            val file = path?.let { store.mediaFile(ownerKey, entryId, it) }
                            if (file != null && file.isFile && file.length() > 0L) {
                                AsyncImage(
                                    imageUri = remember(file.absolutePath) {
                                        newFileUri(file.absolutePath)
                                    },
                                    contentDescription = image.alt,
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(96.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop,
                                )
                            } else {
                                OfflineImagePlaceholder(
                                    index = -1,
                                    savedImageCount = sub.images.count {
                                        !it.localFile.isNullOrBlank()
                                    },
                                    totalImageCount = sub.images.size,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineImagePlaceholder(
    index: Int,
    savedImageCount: Int,
    totalImageCount: Int,
) {
    val label = if (index >= 0) {
        stringResource(R.string.offline_thread_image_missing, index + 1)
    } else {
        stringResource(
            R.string.offline_thread_images_saved,
            savedImageCount.coerceAtLeast(0),
            totalImageCount.coerceAtLeast(0),
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ExtendedTheme.colors.chip.copy(alpha = 0.55f))
            .clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Image,
                contentDescription = null,
                tint = ExtendedTheme.colors.textSecondary,
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = label,
                color = ExtendedTheme.colors.textSecondary,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
            )
        }
    }
}
