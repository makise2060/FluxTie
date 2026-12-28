package com.huanchengfly.tieba.post.ui.page.chat

import androidx.annotation.StringRes
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.PermissionListBean
import com.huanchengfly.tieba.post.utils.BlockAddResult

internal data class ChatActionTarget(
    val accountUid: String,
    val peerUid: Long,
) {
    val isActionable: Boolean
        get() = accountUid.isNotBlank() && peerUid > 0L && accountUid != peerUid.toString()
}

internal data class ChatActionRequest(
    val id: Long,
    val target: ChatActionTarget,
)

internal data class ChatPermissionDialog(
    val requestId: Long,
    val target: ChatActionTarget,
    val permissions: PermissionListBean,
)

internal data class ChatPermissionSubmit(
    val request: ChatActionRequest,
    val permissions: PermissionListBean,
)

internal sealed interface ChatListActionEvent {
    data class Toast(@StringRes val messageRes: Int) : ChatListActionEvent
}

internal data class ChatListActionUiState(
    val accountUid: String = "",
    val nextRequestId: Long = 0L,
    val permissionDialog: ChatPermissionDialog? = null,
    val pendingPermissionQuery: ChatActionRequest? = null,
    val pendingPermissionSubmit: ChatPermissionSubmit? = null,
    val pendingLocalBlock: ChatActionRequest? = null,
)

/**
 * 会话长按操作的状态机。
 *
 * 每次网络/数据库请求都带请求 id 与目标（账号 uid + 对端 uid），结果回来时只有仍是当前目标的请求才会
 * 打开弹窗或提示；切账号、换会话、取消弹窗后，旧请求的结果一律丢弃，不会落到新目标上。
 */
internal class ChatListActionController {
    var state: ChatListActionUiState = ChatListActionUiState()
        private set

    fun onAccountChanged(uid: String) {
        if (uid == state.accountUid) return
        state = state.copy(
            accountUid = uid,
            pendingPermissionQuery = null,
            permissionDialog = null,
            pendingPermissionSubmit = null,
            pendingLocalBlock = null,
        )
    }

    fun onSessionSelected(peerUid: Long) {
        state = state.discardOtherTargets(peerUid)
    }

    fun beginPermissionQuery(peerUid: Long): ChatActionRequest? {
        val target = actionableTarget(peerUid) ?: return null
        state = state.discardOtherTargets(peerUid)
        if (state.permissionDialog != null) return null
        val request = newRequest(target)
        state = state.copy(pendingPermissionQuery = request)
        return request
    }

    fun completePermissionQuery(request: ChatActionRequest, permissions: PermissionListBean): Boolean {
        if (state.pendingPermissionQuery != request) return false
        state = state.copy(pendingPermissionQuery = null)
        val target = request.target
        if (!target.isActionable || target.accountUid != state.accountUid) return false
        state = state.copy(
            permissionDialog = ChatPermissionDialog(
                requestId = request.id,
                target = target,
                permissions = permissions.copy(),
            )
        )
        return true
    }

    @StringRes
    fun failPermissionQuery(request: ChatActionRequest): Int? {
        if (state.pendingPermissionQuery != request) return null
        state = state.copy(pendingPermissionQuery = null)
        return R.string.chat_action_block_query_failed
    }

    fun dismissPermissionDialog(dialogRequestId: Long) {
        val dialog = state.permissionDialog ?: return
        if (dialog.requestId != dialogRequestId) return
        state = state.copy(permissionDialog = null)
    }

    fun confirmPermission(dialogRequestId: Long, edited: PermissionListBean): ChatPermissionSubmit? {
        val dialog = state.permissionDialog ?: return null
        if (dialog.requestId != dialogRequestId) return null
        state = state.copy(permissionDialog = null)
        val target = dialog.target
        if (!target.isActionable || target.accountUid != state.accountUid) return null
        val submit = ChatPermissionSubmit(
            request = newRequest(target),
            permissions = edited.copy(),
        )
        state = state.copy(
            pendingPermissionSubmit = submit,
            pendingLocalBlock = state.pendingLocalBlock?.takeIf { it.target == target },
        )
        return submit
    }

    fun discardPermissionSubmit(submit: ChatPermissionSubmit) {
        if (state.pendingPermissionSubmit == submit) {
            state = state.copy(pendingPermissionSubmit = null)
        }
    }

    @StringRes
    fun completePermissionSubmit(submit: ChatPermissionSubmit, success: Boolean): Int? {
        if (state.pendingPermissionSubmit != submit) return null
        state = state.copy(pendingPermissionSubmit = null)
        return if (success) {
            R.string.chat_action_block_submit_success
        } else {
            R.string.chat_action_block_submit_failed
        }
    }

    fun beginLocalBlock(peerUid: Long): ChatActionRequest? {
        val target = actionableTarget(peerUid) ?: return null
        state = state.discardOtherTargets(peerUid)
        val request = newRequest(target)
        state = state.copy(pendingLocalBlock = request)
        return request
    }

    @StringRes
    fun completeLocalBlock(request: ChatActionRequest, result: BlockAddResult): Int? {
        if (state.pendingLocalBlock != request) return null
        state = state.copy(pendingLocalBlock = null)
        return localBlockResultMessage(result)
    }

    private fun actionableTarget(peerUid: Long): ChatActionTarget? =
        ChatActionTarget(state.accountUid, peerUid).takeIf { it.isActionable }

    private fun newRequest(target: ChatActionTarget): ChatActionRequest {
        val request = ChatActionRequest(state.nextRequestId + 1L, target)
        state = state.copy(nextRequestId = request.id)
        return request
    }

    private fun ChatListActionUiState.discardOtherTargets(peerUid: Long): ChatListActionUiState {
        val pendingQuery = pendingPermissionQuery?.takeIf { it.target.peerUid == peerUid }
        val dialog = permissionDialog?.takeIf { it.target.peerUid == peerUid }
        val pendingSubmit = pendingPermissionSubmit?.takeIf { it.request.target.peerUid == peerUid }
        val pendingLocal = pendingLocalBlock?.takeIf { it.target.peerUid == peerUid }
        if (pendingQuery == pendingPermissionQuery &&
            dialog == permissionDialog &&
            pendingSubmit == pendingPermissionSubmit &&
            pendingLocal == pendingLocalBlock
        ) {
            return this
        }
        return copy(
            pendingPermissionQuery = pendingQuery,
            permissionDialog = dialog,
            pendingPermissionSubmit = pendingSubmit,
            pendingLocalBlock = pendingLocal,
        )
    }
}

@StringRes
internal fun localBlockResultMessage(result: BlockAddResult): Int = when (result) {
    BlockAddResult.Added -> R.string.chat_action_local_block_added
    BlockAddResult.AlreadyExists -> R.string.chat_action_local_block_exists
    BlockAddResult.Failed -> R.string.chat_action_local_block_failed
}
