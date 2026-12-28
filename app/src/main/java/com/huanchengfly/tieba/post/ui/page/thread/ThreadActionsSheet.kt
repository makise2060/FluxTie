package com.huanchengfly.tieba.post.ui.page.thread

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ChromeReaderMode
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme

internal enum class ThreadAction(@StringRes val title: Int, val icon: () -> ImageVector) {
    FLOOR(R.string.thread_tools_menu_locate, { Icons.Rounded.FormatListNumbered }),
    SEARCH(R.string.thread_tools_menu_search, { Icons.Rounded.Search }),
    SHARE_IMAGE(R.string.title_share_pic, { Icons.Rounded.Image }),
    COLLECT(R.string.thread_actions_collect, { Icons.Rounded.StarBorder }),
    ONLY_AUTHOR(R.string.title_see_lz, { Icons.Rounded.PersonOutline }),
    DESCENDING(R.string.title_sort, { Icons.AutoMirrored.Rounded.Sort }),
    IMMERSIVE(R.string.title_pure_read, { Icons.AutoMirrored.Rounded.ChromeReaderMode }),
    AUTHOR_READER(R.string.thread_author_reader, { Icons.Rounded.AutoStories }),
    FLOOR_DOCK(R.string.thread_actions_floor_dock, { Icons.Rounded.UnfoldMore }),
    SHARE_LINK(R.string.thread_actions_share_link, { Icons.Rounded.Share }),
    COPY_LINK(R.string.title_copy_link, { Icons.Rounded.ContentCopy }),
    SAVE_OFFLINE(R.string.offline_thread_save_title, { Icons.Rounded.DownloadForOffline }),
    EXPORT_MARKDOWN(R.string.thread_tools_menu_export, { Icons.Rounded.Description }),
    STATS(R.string.thread_tools_menu_stats, { Icons.Rounded.BarChart }),
    REPORT(R.string.title_report, { Icons.Rounded.Flag }),
    DELETE(R.string.title_delete, { Icons.Rounded.DeleteOutline }),
}

@Composable
internal fun ThreadActionsSheet(
    isSeeLz: Boolean,
    isCollected: Boolean,
    isImmersiveMode: Boolean,
    isDesc: Boolean,
    floorDockEnabled: Boolean,
    signedIn: Boolean,
    canDelete: Boolean,
    threadReady: Boolean,
    onAction: (ThreadAction) -> Unit,
) {
    val colors = ExtendedTheme.colors
    val haptics = LocalHapticFeedback.current

    fun perform(action: ThreadAction) {
        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onAction(action)
    }

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.align(Alignment.CenterHorizontally).size(width = 32.dp, height = 4.dp)
                .clip(CircleShape).background(colors.divider),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.thread_actions_title),
                Modifier.weight(1f).padding(start = 4.dp),
                color = colors.text,
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.SemiBold,
            )
            if (signedIn) {
                ThreadActionLine(
                    action = ThreadAction.COLLECT,
                    label = stringResource(if (isCollected) R.string.title_collected else R.string.thread_actions_collect),
                    icon = if (isCollected) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    checked = isCollected,
                    enabled = threadReady,
                    perform = ::perform,
                )
            }
        }
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThreadActionTile(ThreadAction.FLOOR, Modifier.weight(1f).fillMaxHeight(), enabled = threadReady, perform = ::perform)
            ThreadActionTile(ThreadAction.SEARCH, Modifier.weight(1f).fillMaxHeight(), enabled = threadReady, perform = ::perform)
            ThreadActionTile(ThreadAction.SHARE_IMAGE, Modifier.weight(1f).fillMaxHeight(), enabled = threadReady, accented = true, perform = ::perform)
        }
        ThreadActionSection(R.string.thread_actions_reading) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThreadActionTile(ThreadAction.ONLY_AUTHOR, Modifier.weight(1f).fillMaxHeight(), checked = isSeeLz, enabled = threadReady, perform = ::perform)
                ThreadActionTile(ThreadAction.DESCENDING, Modifier.weight(1f).fillMaxHeight(), checked = isDesc, enabled = threadReady, perform = ::perform)
                ThreadActionTile(ThreadAction.IMMERSIVE, Modifier.weight(1f).fillMaxHeight(), checked = isImmersiveMode, enabled = threadReady, perform = ::perform)
            }
            ThreadActionPair {
                ThreadActionLine(ThreadAction.AUTHOR_READER, Modifier.weight(1f), enabled = threadReady, perform = ::perform)
                ThreadActionLine(ThreadAction.FLOOR_DOCK, Modifier.weight(1f), checked = floorDockEnabled, enabled = threadReady, perform = ::perform)
            }
        }
        ThreadActionSection(R.string.thread_actions_sharing) {
            ThreadActionPair {
                ThreadActionLine(ThreadAction.SHARE_LINK, Modifier.weight(1f), perform = ::perform)
                ThreadActionLine(ThreadAction.COPY_LINK, Modifier.weight(1f), perform = ::perform)
            }
            ThreadActionPair {
                ThreadActionLine(ThreadAction.SAVE_OFFLINE, Modifier.weight(1f), enabled = threadReady, perform = ::perform)
                ThreadActionLine(ThreadAction.EXPORT_MARKDOWN, Modifier.weight(1f), enabled = threadReady, perform = ::perform)
            }
        }
        Divider(color = colors.divider)
        ThreadActionPair {
            ThreadActionLine(ThreadAction.STATS, Modifier.weight(1f), enabled = threadReady, perform = ::perform)
            if (signedIn) ThreadActionLine(ThreadAction.REPORT, enabled = threadReady, perform = ::perform)
            if (canDelete) ThreadActionLine(ThreadAction.DELETE, enabled = threadReady, destructive = true, perform = ::perform)
        }
    }
}

@Composable
private fun ThreadActionSection(@StringRes title: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(title),
            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
            color = ExtendedTheme.colors.textSecondary,
            style = MaterialTheme.typography.caption,
            fontWeight = FontWeight.SemiBold,
        )
        content()
    }
}

@Composable
private fun ThreadActionPair(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), content = content)
}

@Composable
private fun ThreadActionTile(
    action: ThreadAction,
    modifier: Modifier,
    enabled: Boolean,
    checked: Boolean? = null,
    accented: Boolean = false,
    perform: (ThreadAction) -> Unit,
) {
    val colors = ExtendedTheme.colors
    val tonal = accented || checked == true
    val background = if (tonal) colors.primaryContainer.takeOrElse { colors.primary.copy(alpha = 0.14f) } else colors.chip
    val ink = when {
        !enabled -> colors.textDisabled
        tonal -> colors.onPrimaryContainer.takeOrElse { colors.primary }
        else -> colors.text
    }
    Column(
        modifier.heightIn(min = 60.dp).clip(RoundedCornerShape(14.dp)).background(background)
            .threadActionClick(checked, enabled) { perform(action) }.padding(horizontal = 4.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon(action.icon(), contentDescription = null, modifier = Modifier.size(20.dp), tint = ink)
        Text(stringResource(action.title), color = ink, style = MaterialTheme.typography.body2, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ThreadActionLine(
    action: ThreadAction,
    modifier: Modifier = Modifier,
    label: String = stringResource(action.title),
    icon: ImageVector = action.icon(),
    enabled: Boolean = true,
    checked: Boolean? = null,
    destructive: Boolean = false,
    perform: (ThreadAction) -> Unit,
) {
    val colors = ExtendedTheme.colors
    val ink = when {
        !enabled -> colors.textDisabled
        destructive -> MaterialTheme.colors.error
        checked == true -> colors.primary
        else -> colors.text
    }
    Row(
        modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
            .threadActionClick(checked, enabled) { perform(action) }.padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = ink)
        Text(label, color = ink, style = MaterialTheme.typography.body2)
    }
}

private fun Modifier.threadActionClick(checked: Boolean?, enabled: Boolean, action: () -> Unit): Modifier =
    if (checked != null) toggleable(checked, enabled = enabled, role = Role.Switch) { action() }
    else clickable(enabled = enabled, role = Role.Button, onClick = action)
