package com.huanchengfly.tieba.post.ui.widgets.compose

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.thread.ThreadShareDialog
import com.huanchengfly.tieba.post.ui.page.thread.ThreadToolDocument
import com.huanchengfly.tieba.post.ui.page.thread.threadShareUrl
import com.huanchengfly.tieba.post.utils.FollowedForumsCache
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TiebaUtil

@Composable
internal fun ThreadCardActionRow(
    threadId: Long,
    forumName: String,
    onForumClick: (() -> Unit)?,
    onReply: (() -> Unit)?,
    shareCount: Long? = null,
    replyCount: Long? = null,
    agreeCount: Long? = null,
    agreed: Boolean = false,
    onAgree: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    forumAvatar: String? = null,
    shareTitle: String = "",
    shareDocumentProvider: (() -> ThreadToolDocument)? = null,
) {
    val context = LocalContext.current
    var shareMenuExpanded by remember(threadId) { mutableStateOf(false) }
    var sharePosterDocument by remember(threadId) { mutableStateOf<ThreadToolDocument?>(null) }

    sharePosterDocument?.let { document ->
        ThreadShareDialog(
            document = document,
            onDismiss = { sharePosterDocument = null },
            onShare = { intent ->
                context.startActivity(Intent.createChooser(intent, context.getString(R.string.title_share_pic)))
            },
        )
    }

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val showCounts = maxWidth >= 272.dp && LocalDensity.current.fontScale < 1.35f
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                if (forumName.isNotBlank()) {
                    val shape = RoundedCornerShape(100)
                    Row(
                        modifier = Modifier.clip(shape)
                            .then(if (onForumClick == null) Modifier else Modifier.debounceClickable(onClick = onForumClick))
                            .defaultMinSize(minHeight = 40.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.padding(end = 4.dp)
                                .background(ExtendedTheme.colors.floorCard, shape)
                                .padding(start = 4.dp, end = 9.dp, top = 3.dp, bottom = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(
                                data = forumAvatar?.takeIf(String::isNotBlank)
                                    ?: FollowedForumsCache.getForumAvatar(forumName),
                                contentDescription = null,
                                modifier = Modifier.size(17.dp),
                                placeholderIcon = Icons.Rounded.Forum,
                            )
                            Text(
                                text = stringResource(R.string.title_forum_name, forumName),
                                style = MaterialTheme.typography.caption,
                                color = ExtendedTheme.colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            if (threadId > 0) {
                Box {
                    SmallThreadAction(Icons.Rounded.Share, stringResource(R.string.title_share), shareCount, showCounts) {
                        shareMenuExpanded = true
                    }
                    DropdownMenu(
                        expanded = shareMenuExpanded,
                        onDismissRequest = { shareMenuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            onClick = {
                                shareMenuExpanded = false
                                TiebaUtil.shareText(
                                    context,
                                    threadShareUrl(threadId),
                                    shareTitle.takeIf { it.isNotBlank() },
                                )
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.Share, null, Modifier.size(18.dp), tint = ExtendedTheme.colors.text)
                                Text(stringResource(R.string.thread_actions_share_link), color = ExtendedTheme.colors.text)
                            }
                        }
                        if (shareDocumentProvider != null) {
                            DropdownMenuItem(
                                onClick = {
                                    shareMenuExpanded = false
                                    sharePosterDocument = shareDocumentProvider()
                                }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Rounded.Image, null, Modifier.size(18.dp), tint = ExtendedTheme.colors.text)
                                    Text(stringResource(R.string.title_share_pic), color = ExtendedTheme.colors.text)
                                }
                            }
                        }
                        DropdownMenuItem(
                            onClick = {
                                shareMenuExpanded = false
                                TiebaUtil.copyText(context, threadShareUrl(threadId))
                            }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.ContentCopy, null, Modifier.size(18.dp), tint = ExtendedTheme.colors.text)
                                Text(stringResource(R.string.title_copy_link), color = ExtendedTheme.colors.text)
                            }
                        }
                    }
                }
            }
            if (onReply != null) {
                SmallThreadAction(
                    Icons.Rounded.ChatBubbleOutline,
                    stringResource(R.string.title_reply), replyCount, showCounts, onReply,
                )
            }
            if (onAgree != null) {
                ThreadAgreeBtn(
                    hasAgree = agreed,
                    agreeNum = agreeCount?.toString().orEmpty(),
                    onClick = onAgree,
                    compact = true,
                    showCount = showCounts && agreeCount != null && agreeCount > 0,
                )
            } else if (agreeCount != null) {
                SmallThreadAction(Icons.Rounded.FavoriteBorder, stringResource(R.string.title_agree), agreeCount, showCounts)
            }
        }
    }
}

@Composable
private fun SmallThreadAction(icon: ImageVector, label: String, count: Long?, showCount: Boolean, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.clip(RoundedCornerShape(100))
            .then(if (onClick == null) Modifier else Modifier.debounceClickable(onClick = onClick))
            .defaultMinSize(minWidth = 42.dp, minHeight = 40.dp)
            .semantics { contentDescription = count?.let { "$label $it" } ?: label }
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = ExtendedTheme.colors.textSecondary, modifier = Modifier.size(17.dp))
        if (showCount && count != null && count > 0) {
            Text(count.getShortNumString(), style = MaterialTheme.typography.caption, color = ExtendedTheme.colors.textSecondary, maxLines = 1)
        }
    }
}
