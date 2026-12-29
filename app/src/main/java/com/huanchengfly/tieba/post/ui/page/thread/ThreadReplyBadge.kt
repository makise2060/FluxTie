package com.huanchengfly.tieba.post.ui.page.thread

import androidx.annotation.StringRes
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.Post

@StringRes
internal fun replyBadgeLabel(
    post: Post,
    showHotReplyBadge: Boolean = true,
): Int? = when {
    !showHotReplyBadge || post.floor <= 1 -> null
    post.is_hot_post == 1 -> R.string.tag_hot_reply
    post.is_top_agree_post == 1 -> R.string.tag_top_agree_reply
    post.is_wonderful_post == 1 -> R.string.tag_wonderful_reply
    else -> null
}
