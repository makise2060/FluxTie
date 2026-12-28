package com.huanchengfly.tieba.post.ui.page.chat

import com.huanchengfly.tieba.post.models.database.ImSession
import com.huanchengfly.tieba.post.utils.BlockRules
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

internal const val COLLAPSE_STRANGER_CHATS = "collapse_stranger_chats"

internal data class ChatSessionGroups(
    val visible: ImmutableList<ImSession>,
    val blocked: ImmutableList<ImSession>,
    val strangers: ImmutableList<ImSession>,
)

internal fun groupChatSessions(
    sessions: List<ImSession>,
    accountUid: String,
    rules: BlockRules?,
    contacted: Set<Long>?,
    collapseStrangers: Boolean,
    chatKeywords: List<String> = emptyList(),
): ChatSessionGroups {
    val visible = mutableListOf<ImSession>()
    val blocked = mutableListOf<ImSession>()
    val strangers = mutableListOf<ImSession>()
    for (session in sessions) {
        if (accountUid.isBlank() || session.uid != accountUid) continue
        when {
            rules?.userMatch(session.peerUid, session.peerName) != null ||
                isFilteredChatText(session.lastMsgPreview, session.lastMsgFromMe, rules, chatKeywords) -> blocked.add(session)
            collapseStrangers && contacted != null && !session.lastMsgFromMe && session.peerUid !in contacted -> strangers.add(session)
            else -> visible.add(session)
        }
    }
    return ChatSessionGroups(visible.toImmutableList(), blocked.toImmutableList(), strangers.toImmutableList())
}
