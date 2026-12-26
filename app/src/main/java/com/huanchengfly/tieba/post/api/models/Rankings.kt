package com.huanchengfly.tieba.post.api.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull

@Serializable
data class RankingResponse(val data: RankingData? = null) {
    internal fun tab(code: String): RankingTab =
        requireNotNull(data?.tabs?.firstOrNull { it.code == code })
}

@Serializable
data class RankingData(@SerialName("tab_list") val tabs: List<RankingTab> = emptyList())

@Serializable
data class RankingTab(
    @SerialName("tab_code") val code: String,
    @SerialName("sort_rule") val sortRule: String? = null,
    @SerialName("label_list") val labels: List<String> = emptyList(),
    @SerialName("thread_list") val threads: List<RankingThreadDto>? = null,
    @SerialName("forum_list") val forums: List<RankingForumDto>? = null,
) {
    internal fun rankedThreads(): List<RankedThread> = threads.orEmpty().mapIndexedNotNull { index, item ->
        val id = item.tid.idOrNull() ?: item.id.idOrNull() ?: return@mapIndexedNotNull null
        RankedThread(
            rank = index + 1,
            id = id,
            title = item.title.orEmpty(),
            forumName = item.forum?.name.orEmpty().ifBlank { item.forumName.orEmpty() },
            forumAvatar = item.forum?.avatar?.takeIf(String::isNotBlank),
            firstPostId = item.firstPostId.idOrNull() ?: 0,
            replies = item.replies?.longOrNull,
            likes = item.likes?.longOrNull ?: item.agree?.count?.longOrNull,
            agreed = item.agree?.agreed?.contentOrNull.toFlag(),
            reason = labels.getOrNull(index).orEmpty().ifBlank {
                item.recommendations.firstOrNull()?.reason.orEmpty().ifBlank {
                    item.reason.displayText().ifBlank { item.score.displayText() }
                }
            },
            topicId = item.topicId.idOrNull()
                ?: item.recommendations.firstNotNullOfOrNull { it.topicId.idOrNull() },
        )
    }.distinctBy { it.id }

    internal fun rankedForums(): List<RankedForum> = forums.orEmpty().mapIndexedNotNull { index, item ->
        val id = item.id.idOrNull() ?: return@mapIndexedNotNull null
        val name = item.name?.trim()?.takeIf(String::isNotEmpty) ?: return@mapIndexedNotNull null
        RankedForum(
            rank = index + 1,
            id = id,
            name = name,
            avatar = item.avatar,
            members = item.members?.longOrNull,
            followed = item.followed?.contentOrNull.toFlag(),
            reason = item.score.displayText(),
        )
    }.distinctBy { it.id }
}

@Serializable
data class RankingThreadDto(
    val tid: JsonPrimitive? = null,
    val id: JsonPrimitive? = null,
    val title: String? = null,
    @SerialName("fname") val forumName: String? = null,
    @SerialName("forum_info") val forum: RankingThreadForumDto? = null,
    @SerialName("first_post_id") val firstPostId: JsonPrimitive? = null,
    @SerialName("reply_num") val replies: JsonPrimitive? = null,
    @SerialName("agree_num") val likes: JsonPrimitive? = null,
    val agree: RankingAgreeDto? = null,
    @SerialName("recommend_reason") val reason: JsonElement? = null,
    @SerialName("score_desc") val score: JsonElement? = null,
    @SerialName("topic_id") val topicId: JsonPrimitive? = null,
    @SerialName("thread_recommend_infos") val recommendations: List<RankingReasonDto> = emptyList(),
)

@Serializable
data class RankingReasonDto(
    @SerialName("recommend_reason") val reason: String = "",
    @SerialName("topic_id") val topicId: JsonPrimitive? = null,
)

@Serializable
data class RankingThreadForumDto(val name: String? = null, val avatar: String? = null)

@Serializable
data class RankingAgreeDto(
    @SerialName("has_agree") val agreed: JsonPrimitive? = null,
    @SerialName("agree_num") val count: JsonPrimitive? = null,
)

@Serializable
data class RankingForumDto(
    @SerialName("forum_id") val id: JsonPrimitive? = null,
    @SerialName("forum_name") val name: String? = null,
    val avatar: String? = null,
    @SerialName("member_count") val members: JsonPrimitive? = null,
    @SerialName("is_like") val followed: JsonPrimitive? = null,
    @SerialName("score_desc") val score: JsonElement? = null,
)

internal data class RankedThread(
    val rank: Int,
    val id: Long,
    val title: String,
    val forumName: String,
    val forumAvatar: String?,
    val firstPostId: Long,
    val replies: Long?,
    val likes: Long?,
    val agreed: Boolean,
    val reason: String,
    val topicId: Long?,
)

internal data class RankedForum(
    val rank: Int,
    val id: Long,
    val name: String,
    val avatar: String?,
    val members: Long?,
    val followed: Boolean,
    val reason: String,
)

private fun JsonPrimitive?.idOrNull(): Long? = this?.longOrNull?.takeIf { it > 0 }

private fun String?.toFlag(): Boolean = this == "1" || this == "true"

private fun JsonElement?.displayText(): String = (this as? JsonPrimitive)?.contentOrNull.orEmpty()
