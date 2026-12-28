package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.api.models.protos.Error
import com.huanchengfly.tieba.post.api.models.protos.OriginThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.PollInfo
import com.huanchengfly.tieba.post.api.models.protos.PollOption
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.addPollPost.AddPollPostReponse
import com.huanchengfly.tieba.post.api.models.protos.addPollPost.AddPollPostReponseData
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadPollTest {
    @Test
    fun prefersOriginThenOuterThenFirstPostOriginAndKeepsDisplayableFallback() {
        val outer = pollInfo(options = listOf(option(1, 3)))
        val thread = ThreadInfo(
            threadId = 42L,
            forumId = 7L,
            poll_info = outer,
            origin_thread_info = OriginThreadInfo(
                tid = "99",
                fid = 8L,
                poll_info = pollInfo(options = listOf(option(2, 5))),
            ),
        )
        val firstPost = Post(
            origin_thread_info = OriginThreadInfo(
                tid = "77",
                fid = 9L,
                poll_info = pollInfo(options = listOf(option(3, 0))),
            ),
        )

        val resolved = resolveThreadPoll(thread, firstPost, hostThreadId = 42L, hostForumId = 7L)
        assertEquals(99L, resolved?.target?.threadId)
        assertEquals(8L, resolved?.target?.forumId)
        assertEquals(ThreadPollSource.ORIGIN_THREAD, resolved?.source)

        val fromOuter = resolveThreadPoll(
            threadInfo = thread.copy(origin_thread_info = null),
            firstPost = firstPost,
            hostThreadId = 42L,
            hostForumId = 7L,
        )
        assertEquals(42L, fromOuter?.target?.threadId)
        assertEquals(ThreadPollSource.OUTER_THREAD, fromOuter?.source)

        val fromFirstPost = resolveThreadPoll(
            threadInfo = thread.copy(origin_thread_info = null, poll_info = null),
            firstPost = firstPost,
            hostThreadId = 42L,
            hostForumId = 7L,
        )
        assertEquals(77L, fromFirstPost?.target?.threadId)
        assertEquals(9L, fromFirstPost?.target?.forumId)
        assertEquals(ThreadPollSource.FIRST_POST_ORIGIN, fromFirstPost?.source)
    }

    @Test
    fun invalidOptionsDoNotOverwriteDisplayableFallback() {
        val stale = ThreadPoll(
            hostThreadId = 42L,
            target = ThreadPollTarget(42L, 7L),
            title = "旧投票",
            tips = "",
            isMulti = false,
            isPolled = true,
            polledValue = "1",
            endTime = 0,
            status = 0,
            totalNum = 1L,
            totalPoll = 1L,
            options = toPollOptions(listOf(option(1, 1))),
            source = ThreadPollSource.OUTER_THREAD,
        )
        val empty = ThreadInfo(threadId = 42L, poll_info = PollInfo())

        assertNull(resolveThreadPoll(empty, null, 42L, 7L))
        assertEquals(stale, resolveThreadPoll(empty, null, 42L, 7L, fallback = stale))
    }

    @Test
    fun responseRequiresOuterAndDataSuccess() {
        assertTrue(
            parsePollVoteResponse(
                AddPollPostReponse(
                    data_ = AddPollPostReponseData(error_code = 0),
                    error = null,
                )
            ) is ThreadPollVoteResponse.Success
        )
        assertFailure(
            AddPollPostReponse(
                error = Error(error_code = 4, error_msg = "外层错误"),
                data_ = AddPollPostReponseData(error_code = 0),
            ),
            4,
            "外层错误",
        )
        assertFailure(
            AddPollPostReponse(
                data_ = AddPollPostReponseData(error_code = 7, error_msg = "内层错误"),
            ),
            7,
            "内层错误",
        )
        assertFailure(AddPollPostReponse(), -1, "")
        assertFailure(null, -1, "")
    }

    @Test
    fun confirmedVoteUpdatesCountsRatioAndSelectionWithoutNan() {
        val poll = ThreadPoll(
            hostThreadId = 42L,
            target = ThreadPollTarget(42L, 7L),
            title = "投票",
            tips = "",
            isMulti = false,
            isPolled = false,
            polledValue = "",
            endTime = 0,
            status = 0,
            totalNum = 0L,
            totalPoll = 0L,
            options = toPollOptions(listOf(option(1, 0), option(2, 0))),
            source = ThreadPollSource.OUTER_THREAD,
        )

        val voted = poll.applyConfirmedVote(setOf(2, 999))
        assertTrue(voted.isPolled)
        assertEquals("2", voted.polledValue)
        assertEquals(1L, voted.totalNum)
        assertEquals(1L, voted.totalPoll)
        assertEquals(1f, voted.ratioOf(voted.options.first { it.id == 2 }), 0f)
        assertEquals(0f, voted.ratioOf(voted.options.first { it.id == 1 }), 0f)
        assertEquals(setOf(2), voted.selectedOptionIds)
        assertFalse(voted.options.any { it.num < 0 })

        val multi = poll.copy(isMulti = true).applyConfirmedVote(setOf(1, 2, 999))
        assertEquals(setOf(1, 2), multi.selectedOptionIds)
        assertEquals(1L, multi.totalNum)
        assertEquals(2L, multi.totalPoll)
    }

    @Test
    fun displayStateSeparatesVoteableAndBlockedCases() {
        val poll = ThreadPoll(
            hostThreadId = 42L,
            target = ThreadPollTarget(42L, 7L),
            title = "",
            tips = "",
            isMulti = false,
            isPolled = false,
            polledValue = "",
            endTime = 100,
            status = 0,
            totalNum = 0L,
            totalPoll = 0L,
            options = toPollOptions(listOf(option(1, 0))),
            source = ThreadPollSource.OUTER_THREAD,
        )

        assertEquals(ThreadPollDisplayState.EXPIRED, poll.displayState(101, true, false))
        assertEquals(ThreadPollDisplayState.CLOSED, poll.copy(endTime = 0, status = 2).displayState(0, true, false))
        assertEquals(ThreadPollDisplayState.NEED_LOGIN, poll.copy(endTime = 0).displayState(0, false, false))
        assertEquals(ThreadPollDisplayState.VOTING, poll.copy(endTime = 0).displayState(0, true, true))
        assertEquals(ThreadPollDisplayState.READY, poll.copy(endTime = 0).displayState(0, true, false))
        assertEquals(
            ThreadPollDisplayState.VOTED,
            poll.copy(endTime = 0, isPolled = true).displayState(0, true, false)
        )
    }

    @Test
    fun voteGatePreventsParallelAndRepeatedTargets() {
        val gate = ThreadPollVoteGate()
        val target = ThreadPollTarget(42L, 7L)

        assertTrue(gate.tryStart(target))
        assertFalse(gate.tryStart(target))
        assertFalse(gate.tryStart(ThreadPollTarget(43L, 7L)))
        gate.markConfirmed(target)
        gate.finish()
        assertFalse(gate.tryStart(target))

        val newTarget = ThreadPollTarget(44L, 7L)
        assertTrue(gate.tryStart(newTarget))
        gate.finish()
        assertTrue(gate.tryStart(ThreadPollTarget(44L, 8L)))
        gate.finish()
        assertFalse(gate.tryStart(ThreadPollTarget(0L, 7L)))
    }

    @Test
    fun selectionRulesRespectSingleMultiAndOptionIds() {
        val poll = ThreadPoll(
            hostThreadId = 42L,
            target = ThreadPollTarget(42L, 7L),
            title = "",
            tips = "",
            isMulti = false,
            isPolled = false,
            polledValue = "",
            endTime = 0,
            status = 0,
            totalNum = 0L,
            totalPoll = 0L,
            options = toPollOptions(listOf(option(1, 0), option(2, 0))),
            source = ThreadPollSource.OUTER_THREAD,
        )

        assertEquals(setOf(1), poll.toggleSelection(emptySet(), 1))
        assertEquals(setOf(2), poll.toggleSelection(setOf(1), 2))
        assertEquals(setOf(1), poll.toggleSelection(setOf(1, 998), 999))

        val multi = poll.copy(isMulti = true)
        assertEquals(setOf(1), multi.toggleSelection(emptySet(), 1))
        assertEquals(setOf(1, 2), multi.toggleSelection(setOf(1, 999), 2))
        assertEquals(setOf(2), multi.toggleSelection(setOf(1, 2), 1))
        assertEquals(setOf(1, 2), parsePollOptionIds(" 1, 2, 0, x, 2 "))
    }

    private fun assertFailure(response: AddPollPostReponse?, code: Int, message: String) {
        val failure = parsePollVoteResponse(response) as ThreadPollVoteResponse.Failure
        assertEquals(code, failure.errorCode)
        assertEquals(message, failure.errorMessage)
    }

    private fun option(id: Int, num: Long) = PollOption(id = id, num = num, text = "选项$id")

    private fun pollInfo(options: List<PollOption>) = PollInfo(
        is_multi = 0,
        total_num = options.sumOf { it.num },
        is_polled = 0,
        polled_value = "",
        end_time = 0,
        status = 0,
        total_poll = options.sumOf { it.num },
        options = options,
    )

    private fun toPollOption(option: PollOption) = ThreadPollOption(
        id = option.id,
        num = option.num,
        text = option.text,
        image = option.image,
    )

    private fun toPollOptions(options: List<PollOption>): ImmutableList<ThreadPollOption> =
        options.map(::toPollOption).toImmutableList()
}
