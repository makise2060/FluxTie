package com.huanchengfly.tieba.post.ui.page.thread

import kotlinx.serialization.Serializable
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal object OfflineThreadOwnerScope {
    const val GUEST = "guest"
    private val SAFE_KEY = Regex("^[A-Za-z0-9_-]{1,64}$")

    fun keyFor(uid: String?): String {
        val normalized = uid?.trim().orEmpty()
        if (normalized.isEmpty()) return GUEST
        return "user-" + sha256Hex(normalized).take(16)
    }

    fun isValidKey(key: String): Boolean = SAFE_KEY.matches(key)

    private fun sha256Hex(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { byte ->
            (byte.toInt() and 0xFF).toString(16).padStart(2, '0')
        }
    }
}

@Serializable
internal data class OfflineThreadImage(
    val alt: String = "图片",
    val localFile: String? = null,
)

@Serializable
internal data class OfflineThreadSubPost(
    val id: Long,
    val authorId: Long = 0L,
    val authorName: String = "",
    val timeSeconds: Long = 0L,
    val text: String = "",
    val images: List<OfflineThreadImage> = emptyList(),
)

@Serializable
internal data class OfflineThreadPost(
    val postId: Long,
    val floor: Int,
    val authorId: Long = 0L,
    val authorName: String = "",
    val timeSeconds: Long = 0L,
    val text: String = "",
    val images: List<OfflineThreadImage> = emptyList(),
    val subPosts: List<OfflineThreadSubPost> = emptyList(),
    val isFirstPost: Boolean = false,
)

@Serializable
internal data class OfflineThreadSnapshot(
    val version: Int = 1,
    val entryId: String,
    val threadId: Long,
    val title: String,
    val forumName: String = "",
    val authorName: String = "",
    val savedAtMillis: Long,
    val seeLz: Boolean = false,
    val firstPost: OfflineThreadPost? = null,
    val replies: List<OfflineThreadPost> = emptyList(),
    val totalImageCount: Int = 0,
    val savedImageCount: Int = 0,
) {
    val allPosts: List<OfflineThreadPost>
        get() = listOfNotNull(firstPost) + replies

    val firstPostCount: Int
        get() = if (firstPost != null) 1 else 0

    val replyCount: Int
        get() = replies.size

    val subPostCount: Int
        get() = allPosts.sumOf { it.subPosts.size }
}

internal data class OfflineThreadDocumentSummary(
    val firstPostCount: Int,
    val replyCount: Int,
    val subPostCount: Int,
    val imageCount: Int,
) {
    val hasContent: Boolean
        get() = firstPostCount > 0 || replyCount > 0 || subPostCount > 0
}

internal fun offlineThreadEntryId(threadId: Long): String = "thread-$threadId"

internal fun formatOfflineTimestamp(epochMillis: Long): String {
    if (epochMillis <= 0L) return ""
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        .format(Date(epochMillis))
}

internal fun ThreadToolDocument.offlineSummary(): OfflineThreadDocumentSummary {
    val posts = allLoadedPosts
    val imageCount = posts.sumOf { post ->
        post.content.images.size + post.subPosts.sumOf { it.content.images.size }
    }
    return OfflineThreadDocumentSummary(
        firstPostCount = loadedFirstPostCount,
        replyCount = loadedReplyCount,
        subPostCount = loadedSubPostCount,
        imageCount = imageCount,
    )
}

internal fun ThreadToolDocument.collectOfflineImageUrls(): List<String> {
    val urls = LinkedHashSet<String>()
    fun addContent(content: ThreadToolRichContent) {
        content.images.forEach { image -> urls += image.url }
    }

    firstPost?.let { post ->
        addContent(post.content)
        post.subPosts.forEach { addContent(it.content) }
    }
    replies.forEach { post ->
        addContent(post.content)
        post.subPosts.forEach { addContent(it.content) }
    }
    return urls.toList()
}

internal fun ThreadToolDocument.toOfflineThreadSnapshot(
    savedAtMillis: Long,
    localImages: Map<String, String?> = emptyMap(),
): OfflineThreadSnapshot {
    val offlineFirst = firstPost?.toOfflinePost(localImages)
    val offlineReplies = replies.map { it.toOfflinePost(localImages) }
    val allImages = (listOfNotNull(offlineFirst) + offlineReplies).flatMap { post ->
        post.images + post.subPosts.flatMap { it.images }
    }
    return OfflineThreadSnapshot(
        entryId = offlineThreadEntryId(threadId),
        threadId = threadId,
        title = title.ifBlank { "帖子 $threadId" },
        forumName = forumName,
        authorName = threadAuthorName,
        savedAtMillis = savedAtMillis,
        seeLz = seeLz,
        firstPost = offlineFirst,
        replies = offlineReplies,
        totalImageCount = allImages.size,
        savedImageCount = allImages.count { !it.localFile.isNullOrBlank() },
    )
}

private fun ThreadToolPost.toOfflinePost(
    localImages: Map<String, String?>,
): OfflineThreadPost = OfflineThreadPost(
    postId = postId,
    floor = if (isFirstPost) 1 else floor,
    authorId = authorId,
    authorName = authorName,
    timeSeconds = timeSeconds,
    text = content.plainText,
    images = content.images.toOfflineImages(localImages),
    subPosts = subPosts.map { sub ->
        OfflineThreadSubPost(
            id = sub.id,
            authorId = sub.authorId,
            authorName = sub.authorName,
            timeSeconds = sub.timeSeconds,
            text = sub.content.plainText,
            images = sub.content.images.toOfflineImages(localImages),
        )
    },
    isFirstPost = isFirstPost,
)

private fun List<ThreadToolImage>.toOfflineImages(
    localImages: Map<String, String?>,
): List<OfflineThreadImage> = map { image ->
    OfflineThreadImage(
        alt = image.alt,
        localFile = localImages[image.url]
            ?.takeIf { OfflineThreadMediaPolicy.isSafeMediaFileName(it) },
    )
}
