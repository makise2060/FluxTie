package com.huanchengfly.tieba.post.ui.page.chat

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.lifecycle.viewModelScope
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.PermissionListBean
import com.huanchengfly.tieba.post.arch.BaseViewModel
import com.huanchengfly.tieba.post.arch.PartialChange
import com.huanchengfly.tieba.post.arch.PartialChangeProducer
import com.huanchengfly.tieba.post.arch.UiIntent
import com.huanchengfly.tieba.post.arch.UiState
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.models.database.ImSession
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.BlockAddResult
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

    private val actionController = ChatListActionController()

    private val _actionState = MutableStateFlow(actionController.state)
    internal val actionState: StateFlow<ChatListActionUiState> = _actionState.asStateFlow()

    private val _actionEvents = MutableSharedFlow<ChatListActionEvent>(extraBufferCapacity = 1)
    internal val actionEvents: SharedFlow<ChatListActionEvent> = _actionEvents.asSharedFlow()

    override fun createInitialState(): ChatListUiState = ChatListUiState()

    override fun createPartialChangeProducer(): PartialChangeProducer<ChatListUiIntent, ChatListPartialChange, ChatListUiState> =
        ChatListPartialChangeProducer

    internal fun onAccountChanged(uid: String) {
        actionController.onAccountChanged(uid)
        publishActionState()
    }

    internal fun onSessionSelected(peerUid: Long) {
        actionController.onSessionSelected(peerUid)
        publishActionState()
    }

    internal fun requestBlockUser(peerUid: Long) {
        val account = AccountUtil.getLoginInfo() ?: return
        if (account.uid != actionController.state.accountUid) return
        val request = actionController.beginPermissionQuery(peerUid) ?: return
        publishActionState()
        viewModelScope.launch {
            val permissions = queryUserBlackPermissions(request.target.peerUid)
            if (permissions != null) {
                actionController.completePermissionQuery(request, permissions)
            } else {
                emitToast(actionController.failPermissionQuery(request))
            }
            publishActionState()
        }
    }

    internal fun confirmBlockUser(dialogRequestId: Long, permissions: PermissionListBean) {
        val submit = actionController.confirmPermission(dialogRequestId, permissions) ?: return
        publishActionState()
        val account = AccountUtil.getLoginInfo()
        if (account == null || account.uid != submit.request.target.accountUid) {
            actionController.discardPermissionSubmit(submit)
            publishActionState()
            return
        }
        val tbs = account.tbs
        if (tbs.isBlank()) {
            emitToast(actionController.completePermissionSubmit(submit, success = false))
            publishActionState()
            return
        }
        viewModelScope.launch {
            val success = submitUserBlack(submit, tbs)
            emitToast(actionController.completePermissionSubmit(submit, success))
            publishActionState()
        }
    }

    internal fun dismissPermissionDialog(dialogRequestId: Long) {
        actionController.dismissPermissionDialog(dialogRequestId)
        publishActionState()
    }

    internal fun addLocalBlock(peerUid: Long, peerName: String) {
        val request = actionController.beginLocalBlock(peerUid) ?: return
        publishActionState()
        viewModelScope.launch {
            val result = addLocalBlockRule(request.target.peerUid, peerName)
            emitToast(actionController.completeLocalBlock(request, result))
            publishActionState()
        }
    }

    private fun publishActionState() {
        _actionState.value = actionController.state
    }

    private fun emitToast(@StringRes messageRes: Int?) {
        if (messageRes != null) {
            _actionEvents.tryEmit(ChatListActionEvent.Toast(messageRes))
        }
    }

    private suspend fun queryUserBlackPermissions(peerUid: Long): PermissionListBean? =
        try {
            withContext(Dispatchers.IO) {
                TiebaApi.getInstance()
                    .getUserBlackInfoFlow(peerUid)
                    .first()
                    .permList
                    ?.copy()
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }

    private suspend fun submitUserBlack(submit: ChatPermissionSubmit, tbs: String): Boolean =
        try {
            withContext(Dispatchers.IO) {
                if (AccountUtil.getLoginInfo()?.uid != submit.request.target.accountUid) return@withContext false
                TiebaApi.getInstance()
                    .setUserBlackFlow(
                        blackUid = submit.request.target.peerUid,
                        tbs = tbs,
                        permList = submit.permissions,
                    )
                    .first().errorCode == 0
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        }

    private suspend fun addLocalBlockRule(peerUid: Long, peerName: String): BlockAddResult =
        try {
            withContext(Dispatchers.IO) {
                BlockManager.addRule(
                    Block(
                        category = Block.CATEGORY_BLACK_LIST,
                        type = Block.TYPE_USER,
                        username = peerName.takeIf(String::isNotBlank),
                        uid = peerUid.toString(),
                    )
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            BlockAddResult.Failed
        }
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
