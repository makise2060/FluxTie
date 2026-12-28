package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Divider
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.Button as AppButton
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.TextButton as AppTextButton

@Composable
internal fun ThreadSearchDialog(
    dialogState: DialogState,
    document: ThreadToolDocument,
    onLocate: (ThreadSearchHit) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selectedIndex by remember { mutableStateOf(0) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(dialogState.show) {
        if (dialogState.show) {
            query = ""
            selectedIndex = 0
        }
    }

    val hits = remember(document, query) { document.search(query) }
    LaunchedEffect(query) { selectedIndex = 0 }
    val safeIndex = if (hits.isEmpty()) 0 else selectedIndex.coerceIn(0, hits.lastIndex)
    val currentHit = hits.getOrNull(safeIndex)

    fun move(step: Int) {
        if (hits.isEmpty()) return
        val next = ((safeIndex + step) % hits.size + hits.size) % hits.size
        selectedIndex = next
        onLocate(hits[next])
    }

    Dialog(
        dialogState = dialogState,
        title = { Text(stringResource(R.string.thread_tools_search_title)) },
        buttons = {
            AppTextButton(
                onClick = { dialogState.show = false },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.btn_close))
            }
        },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.thread_tools_scope_loaded),
                color = ExtendedTheme.colors.textSecondary,
                fontSize = 12.sp,
            )
            if (document.seeLz) {
                Text(
                    text = stringResource(R.string.thread_tools_scope_see_lz),
                    color = ExtendedTheme.colors.textSecondary,
                    fontSize = 12.sp,
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.thread_tools_search_hint)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    if (currentHit != null) onLocate(currentHit)
                }),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    cursorColor = ExtendedTheme.colors.primary,
                    focusedBorderColor = ExtendedTheme.colors.primary,
                    focusedLabelColor = ExtendedTheme.colors.primary,
                ),
                modifier = Modifier
                    .focusRequester(focusRequester)
                    .fillMaxWidth(),
            )
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
            when {
                query.isBlank() -> Text(
                    text = stringResource(R.string.thread_tools_search_idle),
                    color = ExtendedTheme.colors.textSecondary,
                    fontSize = 13.sp,
                )

                hits.isEmpty() -> Text(
                    text = stringResource(R.string.thread_tools_search_no_result, query.trim()),
                    color = ExtendedTheme.colors.textSecondary,
                    fontSize = 13.sp,
                )

                else -> {
                    Text(
                        text = stringResource(
                            R.string.thread_tools_search_count,
                            safeIndex + 1,
                            hits.size,
                            hits.size,
                        ),
                        color = ExtendedTheme.colors.textSecondary,
                        fontSize = 12.sp,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppTextButton(
                            onClick = { move(-1) },
                            enabled = hits.size > 1,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            Text(stringResource(R.string.thread_tools_search_prev))
                        }
                        AppTextButton(
                            onClick = { move(1) },
                            enabled = hits.size > 1,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            Text(stringResource(R.string.thread_tools_search_next))
                        }
                    }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        itemsIndexed(
                            items = hits,
                            key = { index, hit -> "${hit.key}-$index" },
                        ) { index, hit ->
                            val selected = index == safeIndex
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selected) {
                                            ExtendedTheme.colors.primary.copy(alpha = 0.12f)
                                        } else {
                                            ExtendedTheme.colors.chip.copy(alpha = 0.65f)
                                        }
                                    )
                                    .clickable {
                                        selectedIndex = index
                                        onLocate(hit)
                                    }
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = searchHitLabel(hit),
                                    color = ExtendedTheme.colors.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                                Text(
                                    text = hit.snippet,
                                    color = ExtendedTheme.colors.text,
                                    fontSize = 13.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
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
private fun searchHitLabel(hit: ThreadSearchHit): String {
    return when (hit.source) {
        ThreadToolSource.FIRST_POST -> stringResource(R.string.thread_tools_search_source_first)
        ThreadToolSource.REPLY -> if (hit.floor > 0) {
            stringResource(R.string.thread_tools_search_source_reply, hit.floor)
        } else {
            stringResource(R.string.thread_tools_unknown_floor)
        }

        ThreadToolSource.SUB_POST -> if (hit.floor > 0) {
            stringResource(R.string.thread_tools_search_source_sub, hit.floor)
        } else {
            stringResource(R.string.thread_tools_unknown_floor)
        }
    }
}

@Composable
internal fun ThreadLocateDialog(
    dialogState: DialogState,
    document: ThreadToolDocument,
    onLocated: (ThreadToolLocation) -> Unit,
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    var mode by remember { mutableStateOf(ThreadLocateMode.FLOOR) }
    var input by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(dialogState.show) {
        if (dialogState.show) {
            mode = ThreadLocateMode.FLOOR
            input = ""
            feedback = null
        }
    }

    fun submit() {
        val trimmed = input.trim()
        val location: ThreadToolLocation? = when (mode) {
            ThreadLocateMode.FLOOR -> {
                val floor = trimmed.toIntOrNull()
                if (floor == null || floor <= 0) {
                    feedback = context.getString(R.string.thread_tools_locate_invalid)
                    return
                }
                document.findFloor(floor).also {
                    if (it == null) {
                        feedback = context.getString(
                            R.string.thread_tools_locate_not_found_floor,
                            floor,
                        )
                    }
                }
            }

            ThreadLocateMode.POST_ID -> {
                val postId = trimmed.toLongOrNull()
                if (postId == null || postId <= 0L) {
                    feedback = context.getString(R.string.thread_tools_locate_invalid)
                    return
                }
                document.findPostId(postId).also {
                    if (it == null) {
                        feedback = context.getString(
                            R.string.thread_tools_locate_not_found_post,
                            postId.toString(),
                        )
                    }
                }
            }
        }

        if (location != null) {
            feedback = null
            dialogState.show = false
            onLocated(location)
        }
    }

    Dialog(
        dialogState = dialogState,
        title = { Text(stringResource(R.string.thread_tools_locate_title)) },
        buttons = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppTextButton(
                    onClick = { dialogState.show = false },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp),
                ) {
                    Text(stringResource(R.string.button_cancel))
                }
                AppButton(
                    onClick = { submit() },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp),
                ) {
                    Text(stringResource(R.string.button_sure_default))
                }
            }
        },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.thread_tools_scope_loaded),
                color = ExtendedTheme.colors.textSecondary,
                fontSize = 12.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ThreadToolModeButton(
                    selected = mode == ThreadLocateMode.FLOOR,
                    text = stringResource(R.string.thread_tools_locate_mode_floor),
                    onClick = {
                        mode = ThreadLocateMode.FLOOR
                        input = ""
                        feedback = null
                    },
                    modifier = Modifier.weight(1f),
                )
                ThreadToolModeButton(
                    selected = mode == ThreadLocateMode.POST_ID,
                    text = stringResource(R.string.thread_tools_locate_mode_post),
                    onClick = {
                        mode = ThreadLocateMode.POST_ID
                        input = ""
                        feedback = null
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            OutlinedTextField(
                value = input,
                onValueChange = { value ->
                    input = value.filter { it.isDigit() }
                    feedback = null
                },
                placeholder = {
                    Text(
                        stringResource(
                            if (mode == ThreadLocateMode.FLOOR) {
                                R.string.thread_tools_locate_hint_floor
                            } else {
                                R.string.thread_tools_locate_hint_post
                            }
                        )
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                colors = TextFieldDefaults.outlinedTextFieldColors(
                    cursorColor = ExtendedTheme.colors.primary,
                    focusedBorderColor = ExtendedTheme.colors.primary,
                    focusedLabelColor = ExtendedTheme.colors.primary,
                ),
                modifier = Modifier
                    .focusRequester(focusRequester)
                    .fillMaxWidth(),
            )
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
            feedback?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colors.error,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun ThreadToolModeButton(
    selected: Boolean,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppButton(
        onClick = onClick,
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(
            backgroundColor = if (selected) ExtendedTheme.colors.primary else ExtendedTheme.colors.chip,
            contentColor = if (selected) ExtendedTheme.colors.onAccent else ExtendedTheme.colors.text,
        ),
        contentPadding = PaddingValues(vertical = 8.dp),
    ) {
        Text(text = text, fontSize = 13.sp)
    }
}

@Composable
internal fun ThreadExportDialog(
    dialogState: DialogState,
    document: ThreadToolDocument,
    onExport: (ThreadExportScope) -> Unit,
) {
    val allSelection = remember(document) {
        document.exportSelection(ThreadExportScope.ALL_LOADED)
    }
    val authorSelection = remember(document) {
        document.exportSelection(ThreadExportScope.THREAD_AUTHOR_ONLY)
    }

    Dialog(
        dialogState = dialogState,
        title = { Text(stringResource(R.string.thread_tools_export_title)) },
        buttons = {
            AppTextButton(
                onClick = { dialogState.show = false },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.btn_close))
            }
        },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.thread_tools_scope_loaded),
                color = ExtendedTheme.colors.textSecondary,
                fontSize = 12.sp,
            )
            if (document.seeLz) {
                Text(
                    text = stringResource(R.string.thread_tools_scope_see_lz),
                    color = ExtendedTheme.colors.textSecondary,
                    fontSize = 12.sp,
                )
            }
            Text(
                text = stringResource(
                    R.string.thread_tools_export_summary,
                    allSelection.firstPostCount,
                    allSelection.replyCount,
                    allSelection.subPostCount,
                ),
                color = ExtendedTheme.colors.text,
                fontSize = 13.sp,
            )
            Text(
                text = stringResource(
                    R.string.thread_tools_export_author_summary,
                    authorSelection.firstPostCount,
                    authorSelection.replyCount,
                    authorSelection.subPostCount,
                ),
                color = ExtendedTheme.colors.textSecondary,
                fontSize = 13.sp,
            )
            Text(
                text = stringResource(R.string.thread_tools_export_hint),
                color = ExtendedTheme.colors.textSecondary,
                fontSize = 12.sp,
            )
            AppButton(
                onClick = {
                    dialogState.show = false
                    onExport(ThreadExportScope.ALL_LOADED)
                },
                enabled = !allSelection.isEmpty,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 10.dp),
            ) {
                Text(stringResource(R.string.thread_tools_export_all))
            }
            AppButton(
                onClick = {
                    dialogState.show = false
                    onExport(ThreadExportScope.THREAD_AUTHOR_ONLY)
                },
                enabled = !authorSelection.isEmpty,
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 10.dp),
            ) {
                Text(stringResource(R.string.thread_tools_export_author))
            }
        }
    }
}

@Composable
internal fun ThreadStatsDialog(
    dialogState: DialogState,
    document: ThreadToolDocument,
    onFloorClick: (Int) -> Unit,
) {
    val stats = remember(document) { document.calculateThreadStats() }
    val peakHour = stats.peakHour

    Dialog(
        dialogState = dialogState,
        title = { Text(stringResource(R.string.thread_tools_stats_title)) },
        buttons = {
            AppTextButton(
                onClick = { dialogState.show = false },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.btn_close))
            }
        },
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .heightIn(max = 440.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(
                    R.string.thread_tools_stats_scope,
                    stats.firstPostCount,
                    stats.replyCount,
                    stats.subPostCount,
                ),
                color = ExtendedTheme.colors.textSecondary,
                fontSize = 12.sp,
            )
            if (document.seeLz) {
                Text(
                    text = stringResource(R.string.thread_tools_scope_see_lz),
                    color = ExtendedTheme.colors.textSecondary,
                    fontSize = 12.sp,
                )
            }
            Text(
                text = stringResource(
                    R.string.thread_tools_stats_participants,
                    stats.participantCount,
                ),
                color = ExtendedTheme.colors.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
            if (stats.missingAuthorCount > 0) {
                Text(
                    text = stringResource(
                        R.string.thread_tools_stats_missing_author,
                        stats.missingAuthorCount,
                    ),
                    color = ExtendedTheme.colors.textSecondary,
                    fontSize = 12.sp,
                )
            }
            Divider(color = ExtendedTheme.colors.divider)
            Text(
                text = stringResource(R.string.thread_tools_stats_hourly),
                color = ExtendedTheme.colors.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
            HourlyDistributionChart(stats.hourlyCounts)
            if (peakHour != null) {
                Text(
                    text = stringResource(
                        R.string.thread_tools_stats_hourly_peak,
                        peakHour,
                        stats.peakCount,
                    ),
                    color = ExtendedTheme.colors.textSecondary,
                    fontSize = 12.sp,
                )
            } else {
                Text(
                    text = stringResource(R.string.thread_tools_stats_no_time),
                    color = ExtendedTheme.colors.textSecondary,
                    fontSize = 12.sp,
                )
            }
            if (stats.missingTimeCount > 0) {
                Text(
                    text = stringResource(
                        R.string.thread_tools_stats_missing_time,
                        stats.missingTimeCount,
                    ),
                    color = ExtendedTheme.colors.textSecondary,
                    fontSize = 12.sp,
                )
            }
            Divider(color = ExtendedTheme.colors.divider)
            Text(
                text = stringResource(R.string.thread_tools_stats_hot),
                color = ExtendedTheme.colors.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.thread_tools_stats_hot_rule),
                color = ExtendedTheme.colors.textSecondary,
                fontSize = 12.sp,
            )
            if (stats.hotFloors.isEmpty()) {
                Text(
                    text = stringResource(R.string.thread_tools_stats_empty),
                    color = ExtendedTheme.colors.textSecondary,
                    fontSize = 13.sp,
                )
            } else {
                stats.hotFloors.forEach { hot ->
                    val label = if (hot.floor > 0) {
                        stringResource(
                            R.string.thread_tools_stats_hot_item,
                            hot.floor,
                            hot.agreeCount,
                            hot.loadedSubPostCount,
                        )
                    } else {
                        stringResource(
                            R.string.thread_tools_stats_hot_unknown_item,
                            hot.agreeCount,
                            hot.loadedSubPostCount,
                        )
                    }
                    val hotLabel = if (hot.serverHot) {
                        stringResource(R.string.tag_hot_reply)
                    } else {
                        null
                    }
                    val topAgreeLabel = if (hot.serverTopAgree) {
                        stringResource(R.string.tag_top_agree_reply)
                    } else {
                        null
                    }
                    val wonderfulLabel = if (hot.serverWonderful) {
                        stringResource(R.string.tag_wonderful_reply)
                    } else {
                        null
                    }
                    val marks = listOfNotNull(hotLabel, topAgreeLabel, wonderfulLabel)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ExtendedTheme.colors.chip.copy(alpha = 0.65f))
                            .clickable(enabled = hot.floor > 0) { onFloorClick(hot.floor) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = label,
                            color = ExtendedTheme.colors.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                        )
                        if (marks.isNotEmpty()) {
                            Text(
                                text = marks.joinToString(" · "),
                                color = ExtendedTheme.colors.primary,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
            Text(
                text = stringResource(
                    R.string.thread_tools_stats_server_marks,
                    stats.serverHotCount,
                    stats.serverTopAgreeCount,
                    stats.serverWonderfulCount,
                ),
                color = ExtendedTheme.colors.textSecondary,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun HourlyDistributionChart(hourlyCounts: List<Int>) {
    val maxCount = hourlyCounts.maxOrNull() ?: 0
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            hourlyCounts.forEach { count ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    val barHeight = when {
                        count <= 0 || maxCount <= 0 -> 2.dp
                        else -> maxOf(4.dp, 80.dp * (count.toFloat() / maxCount))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(barHeight)
                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                            .background(
                                if (count > 0) {
                                    ExtendedTheme.colors.primary
                                } else {
                                    ExtendedTheme.colors.divider
                                }
                            )
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            listOf("0", "6", "12", "18", "23").forEach { hour ->
                Text(
                    text = hour,
                    color = ExtendedTheme.colors.textSecondary,
                    fontSize = 10.sp,
                )
            }
        }
    }
}
