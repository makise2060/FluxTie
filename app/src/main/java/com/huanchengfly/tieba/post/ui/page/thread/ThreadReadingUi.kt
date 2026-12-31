package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.runtime.CompositionLocalProvider
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalFeedCardGridMode
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalInSplitDetailPane
import com.huanchengfly.tieba.post.ui.page.main.adaptive.adaptiveThreadSplitLayout
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberAdaptiveThreadReplySingleColumn
import com.huanchengfly.tieba.post.ui.page.main.adaptive.rememberAdaptiveThreadSplitMode
import com.huanchengfly.tieba.post.ui.widgets.compose.states.PostSkeletonCard
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import com.huanchengfly.tieba.post.ui.widgets.compose.TopActionIslandButton
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.abstractText
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.dockShell
import com.huanchengfly.tieba.post.ui.widgets.compose.states.ThreadPageSkeleton
import com.huanchengfly.tieba.post.utils.compose.calcStatusBarColor
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported

internal data class ThreadEntryPreview(
    val title: String,
    val author: String,
    val forum: String,
    val summary: String,
    val forumAvatar: String = "",
)

internal fun ThreadInfo.entryPreview(expectedId: Long): ThreadEntryPreview? {
    if (expectedId <= 0L || (threadId.takeIf { it > 0L } ?: id) != expectedId) return null
    val summary = sequenceOf(richAbstract, firstPostContent).map { blocks ->
        blocks.asSequence().filter { it.type == 0 || it.type == 40 }
            .map { it.text }.joinToString("").trim()
    }.firstOrNull { it.isNotBlank() } ?: _abstract.abstractText.trim()
    if (title.isBlank() && summary.isBlank()) return null
    return ThreadEntryPreview(
        title = title.trim().take(200),
        author = author?.let { it.nameShow.ifBlank { it.name } }.orEmpty(),
        forum = forumInfo?.name.orEmpty().ifBlank { forumName },
        summary = summary.take(360),
        forumAvatar = forumInfo?.avatar.orEmpty(),
    )
}

@Composable
internal fun ThreadTopBarRow(
    forumName: String?,
    forumAvatar: String?,
    onBack: () -> Unit,
    onForumClick: (() -> Unit)? = null,
    showPlaceholderChip: Boolean = false,
    actions: @Composable () -> Unit = {},
) {
    val colors = ExtendedTheme.colors
    val cleanName = forumName?.trim().orEmpty()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(colors.topBar),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BackNavigationIcon(onBack)
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (showPlaceholderChip && cleanName.isEmpty()) {
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .width(108.dp)
                        .clip(RoundedCornerShape(100))
                        .background(colors.chip.copy(alpha = 0.6f))
                )
            }
            androidx.compose.animation.AnimatedVisibility(
                visible = cleanName.isNotEmpty(),
                enter = fadeIn(tween(MotionTokens.DurationFast, easing = MotionTokens.EasingEnter)),
                exit = fadeOut(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)),
            ) {
                Row(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(100))
                        .background(colors.chip)
                        .then(if (onForumClick != null) Modifier.debounceClickable(onClick = onForumClick) else Modifier)
                        .padding(start = if (!forumAvatar.isNullOrBlank()) 5.dp else 11.dp, end = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (!forumAvatar.isNullOrBlank()) {
                        Avatar(
                            data = forumAvatar,
                            contentDescription = cleanName,
                            size = 24.dp,
                        )
                    }
                    Text(
                        text = stringResource(id = R.string.title_forum, cleanName),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        actions()
    }
}

@Composable
internal fun ThreadLoadingSkeletonScreen(onBack: () -> Unit) {
    val threadSplitMode = rememberAdaptiveThreadSplitMode()
    val replySingleColumn = rememberAdaptiveThreadReplySingleColumn()
    val inSplitDetailPane = LocalInSplitDetailPane.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val plan = adaptiveThreadSplitLayout(
            availableWidthDp = maxWidth.value,
            availableHeightDp = maxHeight.value,
            fold = null,
            mode = threadSplitMode,
            replySingleColumn = replySingleColumn,
            inSplitDetailPane = inSplitDetailPane,
        )
        if (plan.split) {
            val colors = ExtendedTheme.colors
            val ambient = Color.Black.copy(alpha = if (colors.isNightMode) 0.34f else 0.14f)
            val spot = Color.Black.copy(alpha = if (colors.isNightMode) 0.46f else 0.22f)
            ThreadPageSkeleton(topPadding = statusBarTop + 60.dp)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 12.dp, top = 8.dp)
                    .height(44.dp)
                    .shadow(elevation = 8.dp, shape = CircleShape, ambientColor = ambient, spotColor = spot)
                    .clip(CircleShape)
                    .background(colors.card.copy(alpha = if (colors.isNightMode) 0.90f else 0.94f))
                    .border(0.5.dp, colors.divider.copy(alpha = if (colors.isNightMode) 0.45f else 0.65f), CircleShape)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TopActionIslandButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    description = stringResource(id = R.string.button_back),
                    onClick = onBack,
                )
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(ExtendedTheme.colors.topBar.calcStatusBarColor())
                )
                ThreadTopBarRow(
                    forumName = null,
                    forumAvatar = null,
                    onBack = onBack,
                    showPlaceholderChip = true,
                )
                ThreadPageSkeleton()
            }
        }
    }
}

@Composable
internal fun ThreadEntryPreviewContent(preview: ThreadEntryPreview, onBack: () -> Unit) {
    val threadSplitMode = rememberAdaptiveThreadSplitMode()
    val replySingleColumn = rememberAdaptiveThreadReplySingleColumn()
    val inSplitDetailPane = LocalInSplitDetailPane.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val plan = adaptiveThreadSplitLayout(
            availableWidthDp = maxWidth.value,
            availableHeightDp = maxHeight.value,
            fold = null,
            mode = threadSplitMode,
            replySingleColumn = replySingleColumn,
            inSplitDetailPane = inSplitDetailPane,
        )
        if (plan.split) {
            val topPad = statusBarTop + 60.dp
            CompositionLocalProvider(LocalFeedCardGridMode provides true) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topPad),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .width(plan.leftWidthDp.dp)
                            .fillMaxHeight()
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(ExtendedTheme.colors.card)
                                .border(0.5.dp, ExtendedTheme.colors.divider.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (preview.author.isNotBlank()) Text(preview.author, color = ExtendedTheme.colors.textSecondary, style = MaterialTheme.typography.caption)
                            if (preview.title.isNotBlank()) Text(preview.title, style = MaterialTheme.typography.subtitle1, fontWeight = FontWeight.Bold, color = ExtendedTheme.colors.text)
                            if (preview.summary.isNotBlank()) Text(preview.summary, style = MaterialTheme.typography.body2, color = ExtendedTheme.colors.textSecondary)
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(stringResource(R.string.thread_entry_loading), style = MaterialTheme.typography.caption, color = ExtendedTheme.colors.textSecondary)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(start = 4.dp, end = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PostSkeletonCard(textLines = 3)
                            PostSkeletonCard(textLines = 2, withImage = true, imageHeight = 128.dp)
                        }
                        if (plan.replyColumns >= 2) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                PostSkeletonCard(textLines = 2, withImage = true, imageHeight = 116.dp)
                                PostSkeletonCard(textLines = 3)
                            }
                        }
                    }
                }
            }
            val colors = ExtendedTheme.colors
            val ambient = Color.Black.copy(alpha = if (colors.isNightMode) 0.34f else 0.14f)
            val spot = Color.Black.copy(alpha = if (colors.isNightMode) 0.46f else 0.22f)
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(start = 12.dp, top = 8.dp)
                    .widthIn(max = 280.dp)
                    .height(44.dp)
                    .shadow(elevation = 8.dp, shape = CircleShape, ambientColor = ambient, spotColor = spot)
                    .clip(CircleShape)
                    .background(colors.card.copy(alpha = if (colors.isNightMode) 0.90f else 0.94f))
                    .border(0.5.dp, colors.divider.copy(alpha = if (colors.isNightMode) 0.45f else 0.65f), CircleShape)
                    .padding(start = 4.dp, end = if (preview.forum.isNotBlank()) 14.dp else 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TopActionIslandButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    description = stringResource(id = R.string.button_back),
                    onClick = onBack,
                )
                if (preview.forum.isNotBlank()) {
                    Text(
                        text = stringResource(id = R.string.title_forum, preview.forum),
                        color = colors.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Spacer(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(ExtendedTheme.colors.topBar.calcStatusBarColor())
                )
                ThreadTopBarRow(
                    forumName = preview.forum,
                    forumAvatar = preview.forumAvatar,
                    onBack = onBack,
                    showPlaceholderChip = preview.forum.isBlank(),
                )
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        Modifier
                            .widthIn(max = ContentWidth.Reading)
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (preview.title.isNotBlank()) Text(preview.title, style = MaterialTheme.typography.h6, fontWeight = FontWeight.Bold)
                        if (preview.author.isNotBlank()) Text(preview.author, color = ExtendedTheme.colors.textSecondary)
                        if (preview.summary.isNotBlank()) Text(preview.summary, style = MaterialTheme.typography.body1)
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(stringResource(R.string.thread_entry_loading), style = MaterialTheme.typography.caption)
                    }
                }
            }
        }
    }
}

internal fun floorStep(floors: List<Int>, current: Int, forward: Boolean): Int? =
    if (forward) floors.filter { it > current }.minOrNull() else floors.filter { it < current }.maxOrNull()

@Composable
internal fun ThreadFloorNavigator(
    listState: LazyListState,
    document: ThreadToolDocument,
    backdrop: Backdrop,
    onLocate: (ThreadToolLocation) -> Unit,
    onOpenPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val loadedPosts = remember(document) {
        document.allLoadedPosts.filter { it.floor > 0 }.associateBy { it.postId }
    }
    val currentFloor by remember(listState, loadedPosts) {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.firstNotNullOfOrNull { item ->
                val key = item.key as? String ?: return@firstNotNullOfOrNull null
                if (!key.startsWith("Post_") && !key.startsWith("LatestPost_")) return@firstNotNullOfOrNull null
                key.substringAfter('_').toLongOrNull()?.let { loadedPosts[it]?.floor }
            } ?: 1
        }
    }
    val floors = remember(loadedPosts) { loadedPosts.values.map { it.floor } }
    val previous = remember(floors, currentFloor) { floorStep(floors, currentFloor, false) }
    val next = remember(floors, currentFloor) { floorStep(floors, currentFloor, true) }
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = modifier.dockShell(backdrop, ExtendedTheme.colors, isRuntimeShaderSupported()).clip(CircleShape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(enabled = previous != null, onClick = {
            previous?.let(document::findFloor)?.let {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onLocate(it)
            }
        }) {
            Icon(Icons.Rounded.KeyboardArrowUp, stringResource(R.string.thread_previous_floor))
        }
        TextButton(onClick = onOpenPicker) {
            Text(stringResource(R.string.tip_post_floor, currentFloor), style = MaterialTheme.typography.caption)
        }
        IconButton(enabled = next != null, onClick = {
            next?.let(document::findFloor)?.let {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onLocate(it)
            }
        }) {
            Icon(Icons.Rounded.KeyboardArrowDown, stringResource(R.string.thread_next_floor))
        }
    }
}

@Composable
internal fun ThreadAuthorReader(document: ThreadToolDocument, onClose: () -> Unit) {
    val posts = remember(document) {
        val selection = document.exportSelection(ThreadExportScope.THREAD_AUTHOR_ONLY)
        (listOfNotNull(selection.firstPost) + selection.replies).sortedBy { it.floor }
    }
    var directory by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = ExtendedTheme.colors.background) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val twoPaneReader = maxWidth >= 840.dp && maxHeight >= 480.dp && posts.isNotEmpty()
                Column(modifier = Modifier.fillMaxSize()) {
                    TitleCentredToolbar(
                        title = { Text(stringResource(R.string.thread_author_reader)) },
                        navigationIcon = { BackNavigationIcon(onBackPressed = onClose) },
                        actions = {
                            if (!twoPaneReader) {
                                TextButton(onClick = { directory = !directory }, enabled = posts.isNotEmpty()) {
                                    Text(stringResource(if (directory) R.string.thread_reader_text else R.string.thread_reader_directory))
                                }
                            }
                        },
                    )
                    if (posts.isEmpty()) {
                        EmptyState(title = stringResource(R.string.thread_reader_empty), illustration = EmptyIllustration.Box)
                    } else if (twoPaneReader) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            // 大屏左侧常驻章节/楼层目录（300dp）
                            LazyColumn(
                                modifier = Modifier
                                    .width(300.dp)
                                    .fillMaxHeight()
                                    .navigationBarsPadding(),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                itemsIndexed(posts) { index, post ->
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                scope.launch { listState.animateScrollToItem(index + 1) }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            stringResource(R.string.tip_post_floor, post.floor),
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp,
                                            color = ExtendedTheme.colors.primary,
                                        )
                                        Text(
                                            post.content.plainText.take(60).ifEmpty { stringResource(R.string.thread_reader_no_text) },
                                            color = ExtendedTheme.colors.textSecondary,
                                            fontSize = 12.5.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                contentAlignment = Alignment.TopCenter,
                            ) {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .widthIn(max = ContentWidth.Reading)
                                        .fillMaxSize()
                                        .navigationBarsPadding(),
                                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(24.dp),
                                ) {
                                    item {
                                        Text(document.title, style = MaterialTheme.typography.h6, fontWeight = FontWeight.Bold)
                                        Text(stringResource(R.string.thread_reader_scope), color = ExtendedTheme.colors.textSecondary)
                                    }
                                    itemsIndexed(posts) { _, post ->
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(stringResource(R.string.tip_post_floor, post.floor), fontWeight = FontWeight.Medium)
                                            Text(post.content.plainText.ifEmpty { stringResource(R.string.thread_reader_no_text) })
                                        }
                                    }
                                }
                            }
                        }
                    } else if (directory) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            LazyColumn(
                                modifier = Modifier
                                    .widthIn(max = ContentWidth.Reading)
                                    .fillMaxSize()
                                    .navigationBarsPadding(),
                                contentPadding = PaddingValues(16.dp),
                            ) {
                                itemsIndexed(posts) { index, post ->
                                    Column(Modifier.fillMaxWidth().clickable {
                                        directory = false
                                        scope.launch { listState.scrollToItem(index + 1) }
                                    }.padding(vertical = 14.dp)) {
                                        Text(stringResource(R.string.tip_post_floor, post.floor), fontWeight = FontWeight.Medium)
                                        Text(post.content.plainText.take(60), color = ExtendedTheme.colors.textSecondary, maxLines = 2)
                                    }
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .widthIn(max = ContentWidth.Reading)
                                    .fillMaxSize()
                                    .navigationBarsPadding(),
                                contentPadding = PaddingValues(20.dp),
                                verticalArrangement = Arrangement.spacedBy(24.dp),
                            ) {
                                item {
                                    Text(document.title, style = MaterialTheme.typography.h6, fontWeight = FontWeight.Bold)
                                    Text(stringResource(R.string.thread_reader_scope), color = ExtendedTheme.colors.textSecondary)
                                }
                                itemsIndexed(posts) { _, post ->
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(stringResource(R.string.tip_post_floor, post.floor), fontWeight = FontWeight.Medium)
                                        Text(post.content.plainText.ifEmpty { stringResource(R.string.thread_reader_no_text) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
