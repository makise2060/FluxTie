package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.runtime.Immutable
import com.huanchengfly.tieba.post.api.models.protos.PollInfo
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.addPollPost.AddPollPostReponse
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

enum class ThreadPollSource {
    ORIGIN_THREAD,
    FIRST_POST_ORIGIN,
    OUTER_THREAD,
}

enum class ThreadPollDisplayState {
    VOTED,
    EXPIRED,
    CLOSED,
    NEED_LOGIN,
    VOTING,
    READY,
}

@Immutable
data class ThreadPollTarget(
    val threadId: Long,
    val forumId: Long?,
)

@Immutable
data class ThreadPollOption(
    val id: Int,
    val num: Long,
    val text: String,
    val image: String,
)

@Immutable
data class ThreadPoll(
    val hostThreadId: Long,
    val target: ThreadPollTarget,
    val title: String,
    val tips: String,
    val isMulti: Boolean,
    val isPolled: Boolean,
    val polledValue: String,
    val endTime: Int,
    val status: Int,
    val totalNum: Long,
    val totalPoll: Long,
    val options: ImmutableList<ThreadPollOption>,
    val source: ThreadPollSource,
) {
    val optionIds: Set<Int>
        get() = options.map { it.id }.toSet()

    val selectedOptionIds: Set<Int>
        get() = parsePollOptionIds(polledValue).intersect(optionIds)

    fun ratioOf(option: ThreadPollOption): Float {
        val total = totalPoll.coerceAtLeast(0L)
        if (total <= 0L) return 0f
        return (option.num.coerceAtLeast(0L).toDouble() / total.toDouble())
            .toFloat()
            .coerceIn(0f, 1f)
    }

    fun percentOf(option: ThreadPollOption): Int = (ratioOf(option) * 100).toInt()

    fun toggleSelection(current: Set<Int>, optionId: Int): Set<Int> {
        val validSelection = current.intersect(optionIds)
        if (optionId !in optionIds) return validSelection
        if (!isMulti) return setOf(optionId)
        return if (optionId in validSelection) validSelection - optionId else validSelection + optionId
    }

    fun applyConfirmedVote(selectedIds: Set<Int>): ThreadPoll {
        if (isPolled) return this
        val validIds = selectedIds.filter { it in optionIds }
        val confirmedIds = if (isMulti) validIds.toSet() else validIds.take(1).toSet()
        if (confirmedIds.isEmpty()) return this

        val updatedOptions = options.map { option ->
            if (confirmedIds.contains(option.id)) {
                option.copy(num = option.num.coerceAtLeast(0L) + 1L)
            } else {
                option.copy(num = option.num.coerceAtLeast(0L))
            }
        }
        return copy(
            isPolled = true,
            polledValue = confirmedIds.sorted().joinToString(","),
            totalNum = totalNum.coerceAtLeast(0L) + 1L,
            totalPoll = updatedOptions.sumOf { it.num },
            options = updatedOptions.toImmutableList(),
        )
    }

    fun displayState(
        currentTimeSeconds: Int,
        isLoggedIn: Boolean,
        isVoting: Boolean,
    ): ThreadPollDisplayState = when {
        isPolled -> ThreadPollDisplayState.VOTED
        endTime > 0 && endTime <= currentTimeSeconds -> ThreadPollDisplayState.EXPIRED
        status != 0 -> ThreadPollDisplayState.CLOSED
        !isLoggedIn -> ThreadPollDisplayState.NEED_LOGIN
        isVoting -> ThreadPollDisplayState.VOTING
        else -> ThreadPollDisplayState.READY
    }
}

internal sealed interface ThreadPollVoteResponse {
    data object Success : ThreadPollVoteResponse

    data class Failure(
        val errorCode: Int,
        val errorMessage: String,
    ) : ThreadPollVoteResponse
}

internal fun parsePollVoteResponse(response: AddPollPostReponse?): ThreadPollVoteResponse {
    if (response == null) {
        return ThreadPollVoteResponse.Failure(ERROR_INVALID_RESPONSE, "")
    }
    val outerError = response.error
    if (outerError != null && outerError.error_code != 0) {
        return ThreadPollVoteResponse.Failure(
            errorCode = outerError.error_code,
            errorMessage = outerError.error_msg.ifBlank { outerError.user_msg },
        )
    }
    val data = response.data_
        ?: return ThreadPollVoteResponse.Failure(
            errorCode = outerError?.error_code?.takeIf { it != 0 } ?: ERROR_INVALID_RESPONSE,
            errorMessage = outerError?.error_msg.orEmpty(),
        )
    if (data.error_code != 0) {
        return ThreadPollVoteResponse.Failure(data.error_code, data.error_msg)
    }
    return ThreadPollVoteResponse.Success
}

internal fun resolveThreadPoll(
    threadInfo: ThreadInfo?,
    firstPost: Post?,
    hostThreadId: Long,
    hostForumId: Long?,
    fallback: ThreadPoll? = null,
): ThreadPoll? {
    val effectiveHostThreadId = hostThreadId.takeIf { it > 0L }
        ?: threadInfo?.threadId?.takeIf { it > 0L }
        ?: threadInfo?.id?.takeIf { it > 0L }
        ?: 0L
    val effectiveHostForumId = hostForumId?.takeIf { it > 0L }
        ?: threadInfo?.forumId?.takeIf { it > 0L }
        ?: fallback?.target?.forumId?.takeIf { it > 0L }

    threadInfo?.origin_thread_info?.let { origin ->
        origin.toThreadPoll(
            hostThreadId = effectiveHostThreadId,
            hostForumId = effectiveHostForumId,
            source = ThreadPollSource.ORIGIN_THREAD,
        )?.let { return it }
    }
    if (effectiveHostThreadId > 0L) {
        threadInfo?.poll_info?.toThreadPoll(
            hostThreadId = effectiveHostThreadId,
            target = ThreadPollTarget(effectiveHostThreadId, effectiveHostForumId),
            source = ThreadPollSource.OUTER_THREAD,
        )?.let { return it }
    }
    firstPost?.origin_thread_info?.let { origin ->
        origin.toThreadPoll(
            hostThreadId = effectiveHostThreadId,
            hostForumId = effectiveHostForumId,
            source = ThreadPollSource.FIRST_POST_ORIGIN,
        )?.let { return it }
    }

    return fallback?.takeIf {
        effectiveHostThreadId <= 0L || it.hostThreadId == effectiveHostThreadId
    }
}

internal fun parsePollOptionIds(raw: String): Set<Int> {
    return raw.split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it > 0 }
        .toSet()
}

internal class ThreadPollVoteGate {
    private var inFlightTarget: ThreadPollTarget? = null
    private var confirmedTarget: ThreadPollTarget? = null

    @Synchronized
    fun tryStart(target: ThreadPollTarget): Boolean {
        if (target.threadId <= 0L) return false
        if (inFlightTarget != null) return false
        if (confirmedTarget == target) return false
        inFlightTarget = target
        return true
    }

    @Synchronized
    fun markConfirmed(target: ThreadPollTarget) {
        confirmedTarget = target
    }

    @Synchronized
    fun finish() {
        inFlightTarget = null
    }
}

private fun com.huanchengfly.tieba.post.api.models.protos.OriginThreadInfo.toThreadPoll(
    hostThreadId: Long,
    hostForumId: Long?,
    source: ThreadPollSource,
): ThreadPoll? {
    val targetThreadId = tid.trim().toLongOrNull()?.takeIf { it > 0L } ?: return null
    val targetForumId = fid.takeIf { it > 0L } ?: hostForumId
    return poll_info?.toThreadPoll(
        hostThreadId = hostThreadId,
        target = ThreadPollTarget(targetThreadId, targetForumId),
        source = source,
    )
}

private fun PollInfo.toThreadPoll(
    hostThreadId: Long,
    target: ThreadPollTarget,
    source: ThreadPollSource,
): ThreadPoll? {
    val validOptions = options
        .filter { it.id > 0 }
        .distinctBy { it.id }
        .map {
            ThreadPollOption(
                id = it.id,
                num = it.num.coerceAtLeast(0L),
                text = it.text,
                image = it.image,
            )
        }
    if (validOptions.isEmpty()) return null

    val totalPoll = total_poll.coerceAtLeast(0L).takeIf { it > 0L }
        ?: validOptions.sumOf { it.num }
    return ThreadPoll(
        hostThreadId = hostThreadId,
        target = target,
        title = title,
        tips = tips,
        isMulti = is_multi == 1,
        isPolled = is_polled == 1,
        polledValue = polled_value,
        endTime = end_time,
        status = status,
        totalNum = total_num.coerceAtLeast(0L),
        totalPoll = totalPoll,
        options = validOptions.toImmutableList(),
        source = source,
    )
}

private const val ERROR_INVALID_RESPONSE = -1
