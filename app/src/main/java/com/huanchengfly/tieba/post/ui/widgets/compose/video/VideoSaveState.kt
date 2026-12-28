package com.huanchengfly.tieba.post.ui.widgets.compose.video

import androidx.compose.runtime.Immutable
import com.huanchengfly.tieba.post.utils.VideoSaveFailure

sealed interface VideoSaveState {
    data object Idle : VideoSaveState

    @Immutable
    data class Downloading(
        val bytesRead: Long = 0L,
        val totalBytes: Long = -1L,
    ) : VideoSaveState

    @Immutable
    data class Failed(
        val reason: VideoSaveFailure,
        val httpCode: Int? = null,
    ) : VideoSaveState
}
