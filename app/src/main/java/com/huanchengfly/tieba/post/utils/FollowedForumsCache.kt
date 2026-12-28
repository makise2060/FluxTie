package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.api.models.ForumGuideBean.LikeForum
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

object FollowedForumsCache {
    internal data class Snapshot(val uid: String? = null, val forums: Map<Long, LikeForum> = emptyMap())

    private val current = MutableStateFlow(Snapshot())
    internal val snapshots = current.asStateFlow()
    private val forumMap get() = current.value.let { snapshot ->
        snapshot.forums.takeIf { snapshot.uid == AccountUtil.getUid() }.orEmpty()
    }

    fun updateAll(uid: String, forums: List<LikeForum>) {
        current.update { snapshot ->
            if (uid == AccountUtil.getUid()) Snapshot(uid, forums.associateBy { it.forumId }) else snapshot
        }
    }

    fun clear() {
        current.value = Snapshot()
    }

    fun isFollowed(id: Long?): Boolean {
        if (id == null || id == 0L) return false
        return forumMap.containsKey(id)
    }

    fun updateOrAddFollowedForum(forum: LikeForum?) {
        if (forum == null || forum.forumId == 0L) return
        val uid = AccountUtil.getUid() ?: return
        current.update { snapshot ->
            Snapshot(uid, snapshot.forums.takeIf { snapshot.uid == uid }.orEmpty() + (forum.forumId to forum))
        }
    }

    fun removeFollowedForum(id: Long?) {
        if (id == null || id == 0L) return
        val uid = AccountUtil.getUid() ?: return
        current.update { snapshot ->
            if (snapshot.uid == uid) snapshot.copy(forums = snapshot.forums - id) else snapshot
        }
    }

    fun getFollowedForum(id: Long?): LikeForum? {
        if (id == null || id == 0L) return null
        return forumMap[id]
    }

    internal fun getForumAvatar(name: String): String? {
        val trimmedName = name.trim()
        return forumMap.values.firstOrNull { it.forumName.equals(trimmedName, ignoreCase = true) }
            ?.avatar?.takeIf(String::isNotBlank)
    }

    fun getAllFollowedForums(): List<LikeForum> = forumMap.values.toList()
}
