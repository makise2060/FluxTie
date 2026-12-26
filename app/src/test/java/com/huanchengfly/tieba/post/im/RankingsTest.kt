package com.huanchengfly.tieba.post.api.models

import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.agreeMe.AgreeItem
import com.huanchengfly.tieba.post.api.models.protos.agreeMe.AgreeMeResponseData
import com.huanchengfly.tieba.post.ui.page.main.notifications.list.visibleLikes
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RankingsTest {
    @Test
    fun threadLabelsAndReasonsKeepServerOrder() {
        val tab = RankingTab(
            code = "thread_uv_num",
            labels = listOf("浏览 1", "浏览 2"),
            threads = listOf(
                RankingThreadDto(tid = JsonPrimitive("12"), title = "一"),
                RankingThreadDto(tid = JsonPrimitive(13), title = "二"),
            ),
        )
        val result = tab.rankedThreads()
        assertEquals(listOf(12L, 13L), result.map { it.id })
        assertEquals(listOf("浏览 1", "浏览 2"), result.map { it.reason })
    }

    @Test
    fun invalidAndDuplicateThreadIdsAreDroppedWithoutRenumberingInput() {
        val tab = RankingTab(
            code = "thread_agree_num",
            threads = listOf(
                RankingThreadDto(tid = JsonPrimitive(0)),
                RankingThreadDto(tid = JsonPrimitive(9)),
                RankingThreadDto(tid = JsonPrimitive(9)),
            ),
        )
        val result = tab.rankedThreads()
        assertEquals(1, result.size)
        assertEquals(2, result.single().rank)
    }

    @Test
    fun rankedThreadKeepsItsForumAvatarWhenProvided() {
        val tab = kotlinx.serialization.json.Json.decodeFromString<RankingTab>(
            """
            {
              "tab_code": "thread_uv_num",
              "thread_list": [
                {"tid": "12", "forum_info": {"name": "吧甲", "avatar": "https://example.com/forum.png"}},
                {"tid": "13", "fname": "吧乙"}
              ]
            }
            """.trimIndent(),
        )
        val result = tab.rankedThreads()
        assertEquals("https://example.com/forum.png", result[0].forumAvatar)
        assertNull(result[1].forumAvatar)
    }

    @Test
    fun forumRequiresPositiveIdAndNonBlankName() {
        val tab = RankingTab(
            code = "forum_like_num",
            forums = listOf(
                RankingForumDto(id = JsonPrimitive(1), name = "  吧  "),
                RankingForumDto(id = JsonPrimitive(2), name = " "),
            ),
        )
        val result = tab.rankedForums()
        assertEquals(1, result.size)
        assertEquals("吧", result.single().name)
        assertTrue(result.single().rank == 1)
    }

    @Test
    fun likesFilterDropsInvalidTargets() {
        val valid = AgreeItem(id = 4, thread_info = ThreadInfo(id = 3), post_info = Post(id = 2), agreeer = User(id = 1))
        val invalid = AgreeItem(id = 5, thread_info = ThreadInfo(id = 3))
        assertEquals(listOf(valid), AgreeMeResponseData(has_more = 1, agree_list = listOf(valid, invalid)).visibleLikes())
    }

    @Test
    fun topicExploreForumsUseOnlyRelatedForumCardsAndDeduplicate() {
        val response = TopicExploreResponse(
            areas = listOf(
                TopicExploreArea(
                    cards = listOf(
                        TopicExploreCard(
                            type = "relate_forum",
                            data = TopicExploreCardData(
                                forums = listOf(
                                    TopicExploreForum(id = 7, name = "  吧甲  ", members = 120),
                                    TopicExploreForum(id = 7, name = "吧甲重复"),
                                    TopicExploreForum(id = 0, name = "吧乙"),
                                    TopicExploreForum(id = 8, name = " "),
                                ),
                            ),
                        ),
                        TopicExploreCard(
                            type = "relate_thread",
                            data = TopicExploreCardData(forums = listOf(TopicExploreForum(id = 9, name = "非关联吧"))),
                        ),
                    ),
                ),
            ),
        )

        val forums = response.relatedForums()

        assertEquals(listOf("吧甲", "吧乙"), forums.map { it.forumName })
        assertEquals(120L, forums.first().memberNum)
    }

    @Test
    fun topicExploreResponseReadsRelatedForumCard() {
        val response = kotlinx.serialization.json.Json.decodeFromString<TopicExploreResponse>(
            """
            {
              "area_card_list": [
                {
                  "card_data": [
                    {
                      "card_type": "relate_forum",
                      "data": {
                        "forum_list": [{"id": 42, "name": "吧甲", "avatar": "icon", "member_num": 1234}]
                      }
                    }
                  ]
                }
              ]
            }
            """.trimIndent(),
        )

        val forum = response.relatedForums().single()
        assertEquals(42L, forum.forumId)
        assertEquals("吧甲", forum.forumName)
        assertEquals(1234L, forum.memberNum)
    }
}
