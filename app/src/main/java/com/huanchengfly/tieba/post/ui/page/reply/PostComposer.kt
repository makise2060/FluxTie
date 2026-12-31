package com.huanchengfly.tieba.post.ui.page.reply

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.ui.window.DialogProperties
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.panpf.sketch.compose.AsyncImage
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import kotlinx.collections.immutable.ImmutableList

@Composable
internal fun PostComposer(
    isTopicThread: Boolean,
    forumName: String,
    title: String,
    onTitleChange: (String) -> Unit,
    textLength: Int,
    images: ImmutableList<String>,
    panel: ReplyPanelType,
    isUploading: Boolean,
    isSending: Boolean,
    canSend: Boolean,
    maxHeight: Dp,
    onClose: () -> Unit,
    onClear: () -> Unit,
    onPanel: (ReplyPanelType) -> Unit,
    onRemoveImage: (Int) -> Unit,
    onSend: () -> Unit,
    headerTitle: String? = null,
    targetLabel: String? = null,
    body: @Composable () -> Unit,
) {
    val colors = ExtendedTheme.colors
    val busy = isUploading || isSending
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val resolvedHeaderTitle = headerTitle?.takeIf { it.isNotBlank() }
        ?: stringResource(if (isTopicThread) R.string.composer_new_thread else R.string.composer_reply_thread)
    val resolvedTargetLabel = targetLabel?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.composer_destination, forumName)
    Surface(color = colors.card, shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        Column(Modifier.fillMaxWidth().heightIn(max = maxHeight)) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    resolvedHeaderTitle,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.h6,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(enabled = !busy, onClick = onClose) {
                    Icon(Icons.Rounded.Close, stringResource(R.string.btn_close), tint = colors.textSecondary)
                }
            }
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.weight(1f, fill = false).clip(RoundedCornerShape(12.dp)).background(colors.primaryContainer)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.Forum, null, Modifier.size(18.dp), tint = colors.onPrimaryContainer)
                        Text(resolvedTargetLabel, color = colors.onPrimaryContainer, style = MaterialTheme.typography.caption, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (textLength > 0 || title.isNotBlank() || images.isNotEmpty()) {
                        TextButton(enabled = !busy, onClick = { confirmClear = true }, contentPadding = PaddingValues(horizontal = 8.dp), shape = RoundedCornerShape(20.dp)) {
                            Text(stringResource(R.string.button_clear_draft), style = MaterialTheme.typography.caption, color = colors.textSecondary)
                        }
                    }
                }
                if (isTopicThread) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = onTitleChange,
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.composer_title_label)) },
                            placeholder = { Text(stringResource(R.string.hint_thread_title)) },
                            textStyle = MaterialTheme.typography.subtitle1.copy(fontWeight = FontWeight.SemiBold),
                            singleLine = true,
                            enabled = !busy,
                            isError = title.length > 31,
                            shape = RoundedCornerShape(16.dp),
                            colors = TextFieldDefaults.outlinedTextFieldColors(
                                textColor = colors.text,
                                backgroundColor = colors.card,
                                cursorColor = colors.primary,
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = colors.divider,
                                focusedLabelColor = colors.primary,
                                unfocusedLabelColor = colors.textSecondary,
                            ),
                        )
                        Text(
                            stringResource(R.string.composer_title_count, title.length),
                            Modifier.align(Alignment.End).padding(end = 4.dp),
                            style = MaterialTheme.typography.caption,
                            color = if (title.length > 31) MaterialTheme.colors.error else colors.textSecondary,
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(16.dp), color = colors.chip) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.thread_reader_text), Modifier.weight(1f), style = MaterialTheme.typography.caption, color = colors.textSecondary)
                            Text(stringResource(R.string.composer_body_count, textLength), style = MaterialTheme.typography.caption, color = colors.textSecondary)
                        }
                        body()
                    }
                }
                if (images.isNotEmpty() && panel != ReplyPanelType.IMAGE) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(images) { index, image ->
                            Box(Modifier.size(72.dp).clip(RoundedCornerShape(12.dp))) {
                                AsyncImage(imageUri = image, contentDescription = stringResource(R.string.composer_attached_image, index + 1), contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(colors.card.copy(alpha = 0.92f))
                                        .clickable(enabled = !busy, role = Role.Button) { onRemoveImage(index) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Close, stringResource(R.string.composer_remove_image, index + 1), Modifier.size(16.dp), tint = colors.text)
                                }
                            }
                        }
                    }
                }
            }
            Divider(color = colors.divider.copy(alpha = 0.6f))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ComposerTool(Icons.Rounded.EmojiEmotions, stringResource(R.string.insert_emotions), panel == ReplyPanelType.EMOJI, !busy) { onPanel(ReplyPanelType.EMOJI) }
                ComposerTool(Icons.Rounded.AlternateEmail, stringResource(R.string.reply_insert_mention), panel == ReplyPanelType.MENTION, !busy) { onPanel(ReplyPanelType.MENTION) }
                ComposerTool(Icons.Rounded.AddPhotoAlternate, stringResource(R.string.insert_photo), panel == ReplyPanelType.IMAGE, !busy) { onPanel(ReplyPanelType.IMAGE) }
                Column(Modifier.weight(1f).padding(horizontal = 2.dp)) {
                    Text(stringResource(R.string.composer_draft_local), style = MaterialTheme.typography.caption, color = colors.textSecondary)
                    if (images.isNotEmpty()) Text(stringResource(R.string.composer_image_count, images.size), style = MaterialTheme.typography.caption, color = colors.textSecondary)
                }
                Button(
                    onClick = onSend,
                    enabled = canSend && !busy && (!isTopicThread || title.isNotBlank() && title.length <= 31),
                    shape = RoundedCornerShape(24.dp),
                    elevation = null,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(backgroundColor = colors.primary, contentColor = colors.onPrimary),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                ) {
                    if (busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                    else Icon(Icons.AutoMirrored.Rounded.Send, null, Modifier.size(18.dp))
                    Text(stringResource(when {
                        isUploading -> R.string.composer_uploading
                        isSending -> R.string.composer_sending
                        isTopicThread -> R.string.composer_publish
                        else -> R.string.composer_send
                    }), Modifier.padding(start = 6.dp))
                }
            }
        }
    }
    if (confirmClear) AlertDialog(
        onDismissRequest = { confirmClear = false },
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.padding(horizontal = 24.dp).widthIn(max = ContentWidth.OverlayDialog).fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        backgroundColor = colors.card,
        title = { Text(stringResource(R.string.composer_clear_title), color = colors.text) },
        text = { Text(stringResource(R.string.composer_clear_body), color = colors.textSecondary) },
        confirmButton = { TextButton(onClick = { confirmClear = false; onClear() }) { Text(stringResource(R.string.button_clear_draft)) } },
        dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.button_cancel)) } },
    )
}

@Composable
private fun ComposerTool(icon: ImageVector, description: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    val colors = ExtendedTheme.colors
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(16.dp))
            .background(if (selected) colors.primaryContainer else colors.chip)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, Modifier.size(24.dp), tint = if (selected) colors.onPrimaryContainer else colors.textSecondary)
    }
}
