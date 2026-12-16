package com.huanchengfly.tieba.post.ui.page.chat

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.huanchengfly.tieba.post.arch.BaseViewModel
import com.huanchengfly.tieba.post.arch.PartialChange
import com.huanchengfly.tieba.post.arch.PartialChangeProducer
import com.huanchengfly.tieba.post.arch.UiIntent
import com.huanchengfly.tieba.post.arch.UiState
import com.huanchengfly.tieba.post.models.database.ImSession
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import javax.inject.Inject

sealed interface ChatListUiIntent : UiIntent {
    data class Subscribe(val uid: String) : ChatListUiIntent
    data object PullNow : ChatListUiIntent
}

sealed interface ChatListPartialChange : PartialChange<ChatListUiState> {
    data object Pulling : ChatListPartialChange {
        override fun reduce(oldState: ChatListUiState): ChatListUiState =
            oldState.copy(refreshing = true)
    }

    data object PullFinished : ChatListPartialChange {
        override fun reduce(oldState: ChatListUiState): ChatListUiState =
            oldState.copy(refreshing = false)
    }

    data class Success(val sessions: List<ImSession>) : ChatListPartialChange {
        override fun reduce(oldState: ChatListUiState): ChatListUiState =
            oldState.copy(sessions = sessions.toImmutableList(), refreshing = false)
    }
}

@Immutable
data class ChatListUiState(
    val sessions: ImmutableList<ImSession> = persistentListOf(),
    val refreshing: Boolean = false,
) : UiState

@Stable
@HiltViewModel
class ChatListViewModel @Inject constructor() :
    BaseViewModel<ChatListUiIntent, ChatListPartialChange, ChatListUiState, Nothing>() {

    override fun createInitialState(): ChatListUiState = ChatListUiState()

    override fun createPartialChangeProducer(): PartialChangeProducer<ChatListUiIntent, ChatListPartialChange, ChatListUiState> =
        ChatListPartialChangeProducer
}

/**
 * 按 uid 持续收集 Room 流，切号时通过新的 [ChatListUiIntent.Subscribe] 自动切换订阅；
 * [ChatListUiIntent.PullNow] 主动拉取最新私信（断连时触发重连）而不打断 Room 流订阅。
 */
@OptIn(ExperimentalCoroutinesApi::class)
private object ChatListPartialChangeProducer :
    PartialChangeProducer<ChatListUiIntent, ChatListPartialChange, ChatListUiState> {

    override fun toPartialChangeFlow(intentFlow: Flow<ChatListUiIntent>): Flow<ChatListPartialChange> {
        val subscribeFlow = intentFlow
            .filterIsInstance<ChatListUiIntent.Subscribe>()
            .flatMapLatest { produceSubscribePartialChange(it.uid) }
        val pullFlow = intentFlow
            .filterIsInstance<ChatListUiIntent.PullNow>()
            .flatMapLatest { producePullNowPartialChange() }
        return merge(subscribeFlow, pullFlow)
    }

    private fun produceSubscribePartialChange(uid: String): Flow<ChatListPartialChange> = flow {
        if (uid.isEmpty()) {
            emit(ChatListPartialChange.Success(emptyList()))
            return@flow
        }
        DatabaseUtil.getImSessionFlow(uid).collect { sessions ->
            emit(ChatListPartialChange.Success(sessions))
        }
    }

    private fun producePullNowPartialChange(): Flow<ChatListPartialChange> = flow {
        emit(ChatListPartialChange.Pulling)
        if (com.huanchengfly.tieba.post.im.ImManager.imStatus.value == com.huanchengfly.tieba.post.im.ImStatus.Ready) {
            runCatching { com.huanchengfly.tieba.post.im.ImManager.pullMessages() }
        } else {
            com.huanchengfly.tieba.post.im.ImManager.reconnect()
        }
        emit(ChatListPartialChange.PullFinished)
    }
}
