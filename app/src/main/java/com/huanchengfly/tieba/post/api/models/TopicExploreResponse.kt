package com.huanchengfly.tieba.post.api.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TopicExploreResponse(
    @SerialName("area_card_list") val areas: List<TopicExploreArea> = emptyList(),
) {
    internal fun relatedForums(): List<RelateForumBean> = areas
        .asSequence()
        .flatMap { it.cards.asSequence() }
        .filter { it.type == "relate_forum" }
        .flatMap { it.data?.forums.orEmpty().asSequence() }
        .mapNotNull { forum ->
            val name = forum.name.trim().takeIf(String::isNotEmpty) ?: return@mapNotNull null
            RelateForumBean(
                forumId = forum.id,
                forumName = name,
                avatar = forum.avatar,
                memberNum = forum.members,
            )
        }
        .distinctBy { if (it.forumId > 0) "id:${it.forumId}" else "name:${it.forumName.lowercase()}" }
        .toList()
}

@Serializable
data class TopicExploreArea(
    @SerialName("card_data") val cards: List<TopicExploreCard> = emptyList(),
)

@Serializable
data class TopicExploreCard(
    @SerialName("card_type") val type: String = "",
    val data: TopicExploreCardData? = null,
)

@Serializable
data class TopicExploreCardData(
    @SerialName("forum_list") val forums: List<TopicExploreForum> = emptyList(),
)

@Serializable
data class TopicExploreForum(
    val id: Long = 0,
    val name: String = "",
    val avatar: String = "",
    @SerialName("member_num") val members: Long = 0,
)
