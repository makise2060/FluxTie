package com.dawn.aurora.ui.models

import androidx.compose.runtime.Immutable
import com.dawn.aurora.App
import com.dawn.aurora.api.models.protos.ThreadInfo
import com.dawn.aurora.api.models.protos.personalized.ThreadPersonalized
import com.dawn.aurora.arch.ImmutableHolder
import com.dawn.aurora.utils.BlockManager.shouldBlock
import com.dawn.aurora.utils.appPreferences
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@Immutable
data class ThreadItemData(
    val thread: ImmutableHolder<ThreadInfo>,
    val blocked: Boolean = thread.get { shouldBlock() },
    val personalized: ImmutableHolder<ThreadPersonalized>? = null,
    val hidden: Boolean = blocked && App.INSTANCE.appPreferences.hideBlockedContent,
)

fun List<ThreadItemData>.distinctById(): ImmutableList<ThreadItemData> {
    return distinctBy {
        it.thread.get {
            id
        }
    }.toImmutableList()
}