package com.dawn.aurora.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ForumHistoryExtra(
    @SerialName("forum_id")
    val forumId: Long,
)
