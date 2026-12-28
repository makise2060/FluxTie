package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Slider
import androidx.compose.material.SliderDefaults
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogPositiveButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlin.math.roundToInt

internal class ThreadFloorRange(maxFloor: Int, private val availableFloors: ImmutableList<Int>? = null) {
    val lastIndex = if (availableFloors.isNullOrEmpty()) maxFloor.coerceAtLeast(1) - 1 else availableFloors.lastIndex

    fun floorAt(index: Int): Int {
        val bounded = index.coerceIn(0, lastIndex)
        return availableFloors?.getOrNull(bounded) ?: bounded + 1
    }

    fun indexOf(floor: Int): Int {
        val found = availableFloors?.binarySearch(floor) ?: return (floor.coerceAtLeast(1) - 1).coerceIn(0, lastIndex)
        return (if (found >= 0) found else -found - 2).coerceIn(0, lastIndex)
    }
}

sealed interface ThreadFloorTarget {
    data class Numbered(val floor: Int) : ThreadFloorTarget
    data object Last : ThreadFloorTarget
}

@Composable
internal fun ThreadFloorPicker(
    dialogState: DialogState,
    document: ThreadToolDocument,
    currentFloor: Int,
    reportedFloorCount: Int,
    loadedOnly: Boolean,
    onJump: (ThreadFloorTarget) -> Unit,
) {
    if (!dialogState.show) return
    val colors = ExtendedTheme.colors
    val haptics = LocalHapticFeedback.current
    val posts = remember(document) {
        document.allLoadedPosts.filter { it.floor > 0 }.associateBy { it.floor }
    }
    val range = remember(posts, reportedFloorCount, loadedOnly) {
        ThreadFloorRange(
            maxFloor = maxOf(reportedFloorCount, posts.keys.maxOrNull() ?: 1),
            availableFloors = if (loadedOnly) posts.keys.sorted().toImmutableList() else null,
        )
    }
    var thumb by remember(range) { mutableFloatStateOf(range.indexOf(currentFloor).toFloat()) }
    val lastIndex = range.lastIndex + if (loadedOnly) 0 else 1
    val selectedIndex = thumb.roundToInt()
    val floor = range.floorAt(selectedIndex)
    val goesToLast = selectedIndex > range.lastIndex
    val target = if (goesToLast) ThreadFloorTarget.Last else ThreadFloorTarget.Numbered(floor)
    val preview = posts[floor].takeUnless { goesToLast }
    val targetLabel = if (goesToLast) stringResource(R.string.thread_floor_last_target) else stringResource(R.string.tip_post_floor, floor)
    val trackLabel = stringResource(R.string.thread_floor_adjust)

    fun select(index: Int) {
        thumb = index.coerceIn(0, lastIndex).toFloat()
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Dialog(
        dialogState = dialogState,
        title = { Text(stringResource(R.string.thread_tools_menu_locate)) },
        buttons = {
            DialogNegativeButton(text = stringResource(R.string.button_cancel))
            DialogPositiveButton(text = stringResource(R.string.thread_floor_go), onClick = { onJump(target) })
        },
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.thread_floor_current, currentFloor),
                style = MaterialTheme.typography.caption,
                color = colors.textSecondary,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(targetLabel, style = MaterialTheme.typography.h4, color = colors.primary, fontWeight = FontWeight.Bold)
                    preview?.authorName?.takeIf { it.isNotBlank() }?.let { author ->
                        Text(author, style = MaterialTheme.typography.subtitle2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Text(
                        text = when {
                            goesToLast -> stringResource(R.string.thread_floor_last_fetch)
                            preview == null -> stringResource(R.string.thread_floor_not_loaded)
                            else -> preview.content.plainText.ifBlank { stringResource(R.string.thread_reader_no_text) }
                        },
                        style = MaterialTheme.typography.body2,
                        color = colors.textSecondary,
                        minLines = 3,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row {
                        IconButton(enabled = selectedIndex > 0, onClick = { select(selectedIndex - 1) }) {
                            Icon(Icons.Rounded.KeyboardArrowUp, stringResource(if (loadedOnly) R.string.thread_previous_floor else R.string.thread_floor_previous))
                        }
                        IconButton(enabled = selectedIndex < lastIndex, onClick = { select(selectedIndex + 1) }) {
                            Icon(Icons.Rounded.KeyboardArrowDown, stringResource(if (loadedOnly) R.string.thread_next_floor else R.string.thread_floor_next))
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TextButton(onClick = { select(0) }, enabled = selectedIndex > 0) {
                        Text(stringResource(if (loadedOnly) R.string.thread_floor_first_loaded else R.string.thread_floor_first))
                    }
                    Layout(
                        modifier = Modifier.width(48.dp).height(148.dp),
                        content = {
                            Slider(
                                value = thumb,
                                onValueChange = { thumb = it },
                                onValueChangeFinished = { select(thumb.roundToInt()) },
                                valueRange = 0f..lastIndex.coerceAtLeast(1).toFloat(),
                                enabled = lastIndex > 0,
                                modifier = Modifier.graphicsLayer(rotationZ = 90f).semantics {
                                    contentDescription = trackLabel
                                    stateDescription = targetLabel
                                },
                                colors = SliderDefaults.colors(thumbColor = colors.primary, activeTrackColor = colors.primary),
                            )
                        },
                    ) { children, constraints ->
                        val width = constraints.maxWidth
                        val height = constraints.maxHeight
                        val track = children.single().measure(Constraints.fixed(height, width))
                        layout(width, height) { track.place((width - height) / 2, (height - width) / 2) }
                    }
                    TextButton(onClick = { select(lastIndex) }, enabled = selectedIndex < lastIndex) {
                        Text(stringResource(if (loadedOnly) R.string.thread_floor_last_loaded else R.string.thread_floor_last))
                    }
                }
            }
            Text(
                stringResource(if (loadedOnly) R.string.thread_floor_filtered else R.string.thread_floor_adjust),
                style = MaterialTheme.typography.caption,
                color = colors.textSecondary,
            )
        }
    }
}
