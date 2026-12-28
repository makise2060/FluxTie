package com.huanchengfly.tieba.post.ui.page.chat

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.im.ImRichContent
import com.huanchengfly.tieba.post.im.ImRichKind
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.widgets.compose.NetworkImage
import com.huanchengfly.tieba.post.ui.widgets.compose.VoicePlayer

@Composable
internal fun ChatRichBubble(content: ImRichContent, textColor: Color, modifier: Modifier) {
    val context = LocalContext.current
    val label = stringResource(content.kind.label)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = textColor, fontWeight = FontWeight.Medium)
        if (content.kind == ImRichKind.Voice) {
            val voice = content.audio
            if (voice != null) {
                VoicePlayer(url = voice, duration = content.duration, modifier = Modifier.fillMaxWidth())
            } else {
                Text(stringResource(R.string.chat_media_unavailable), color = textColor)
            }
        } else if (content.items.isEmpty()) {
            Text(stringResource(R.string.chat_media_unavailable), color = textColor)
        }
        content.items.forEach { item ->
            if (item.title.isNotBlank()) Text(item.title, color = textColor, fontWeight = FontWeight.SemiBold)
            if (item.body.isNotBlank()) Text(item.body, color = textColor)
            item.image?.let { url ->
                var load by remember(url) { mutableStateOf(false) }
                if (load) {
                    NetworkImage(
                        imageUri = url,
                        contentDescription = label,
                        modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                        enablePreview = true,
                    )
                } else {
                    TextButton(onClick = { load = true }) { Text(stringResource(R.string.chat_media_load_image), color = textColor) }
                }
            }
            item.link?.let { url ->
                TextButton(onClick = {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE)
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        context.toastShort(R.string.chat_media_unavailable)
                    }
                }) { Text(stringResource(R.string.chat_media_open_link, Uri.parse(url).host.orEmpty()), color = textColor) }
            }
        }
    }
}
