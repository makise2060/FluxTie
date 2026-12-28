package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.api.models.protos.PbContent
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SubPostList
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.pbPage.PbPageResponse
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal enum class ThreadToolSource {
    FIRST_POST,
    REPLY,
    SUB_POST,
}

internal data class ThreadToolImage(
    val url: String,
    val alt: String = "图片",
)

internal data class ThreadToolRichContent(
    val plainText: String,
    val markdown: String,
    val images: List<ThreadToolImage> = emptyList(),
)

internal data class ThreadToolSubPost(
    val id: Long,
    val authorId: Long,
    val authorName: String,
    val timeSeconds: Long,
    val content: ThreadToolRichContent,
)

internal data class ThreadToolPost(
    val postId: Long,
    val floor: Int,
    val authorId: Long,
    val authorName: String,
    val timeSeconds: Long,
    val content: ThreadToolRichContent,
    val agreeCount: Long,
    val serverHot: Boolean,
    val serverTopAgree: Boolean,
    val serverWonderful: Boolean,
    val subPosts: List<ThreadToolSubPost>,
    val isFirstPost: Boolean = false,
) {
    val loadedSubPostCount: Int
        get() = subPosts.size
}

internal data class ThreadToolDocument(
    val threadId: Long,
    val title: String,
    val forumName: String,
    val threadAuthorId: Long,
    val threadAuthorName: String,
    val seeLz: Boolean,
    val firstPost: ThreadToolPost?,
    val replies: List<ThreadToolPost>,
    val forumAvatar: String = "",
) {
    val allLoadedPosts: List<ThreadToolPost>
        get() = listOfNotNull(firstPost) + replies

    val loadedFirstPostCount: Int
        get() = if (firstPost != null) 1 else 0

    val loadedReplyCount: Int
        get() = replies.size

    val loadedSubPostCount: Int
        get() = allLoadedPosts.sumOf { it.subPosts.size }

    fun isThreadAuthor(authorId: Long, authorName: String): Boolean {
        if (threadAuthorId > 0L) {
            if (authorId > 0L) return authorId == threadAuthorId
            return threadAuthorName.isNotBlank() && authorName.trim() == threadAuthorName.trim()
        }
        return threadAuthorName.isNotBlank() && authorName.trim() == threadAuthorName.trim()
    }
}

internal data class ThreadToolLocation(
    val postId: Long,
    val floor: Int,
    val isFirstPost: Boolean,
    val subPostId: Long? = null,
)

internal data class ThreadSearchHit(
    val key: String,
    val source: ThreadToolSource,
    val floor: Int,
    val postId: Long,
    val isFirstPost: Boolean,
    val subPostId: Long? = null,
    val authorName: String,
    val snippet: String,
)

internal enum class ThreadExportScope {
    ALL_LOADED,
    THREAD_AUTHOR_ONLY,
}

internal data class ThreadToolExportSelection(
    val firstPost: ThreadToolPost?,
    val replies: List<ThreadToolPost>,
) {
    val firstPostCount: Int
        get() = if (firstPost != null) 1 else 0

    val replyCount: Int
        get() = replies.size

    val subPostCount: Int
        get() = (firstPost?.subPosts?.size ?: 0) + replies.sumOf { it.subPosts.size }

    val isEmpty: Boolean
        get() = firstPost == null && replies.isEmpty()
}

internal data class ThreadToolHotFloor(
    val postId: Long,
    val floor: Int,
    val authorName: String,
    val agreeCount: Long,
    val loadedSubPostCount: Int,
    val serverHot: Boolean,
    val serverTopAgree: Boolean,
    val serverWonderful: Boolean,
)

internal data class ThreadToolStats(
    val firstPostCount: Int,
    val replyCount: Int,
    val subPostCount: Int,
    val participantCount: Int,
    val missingAuthorCount: Int,
    val hourlyCounts: List<Int>,
    val missingTimeCount: Int,
    val hotFloors: List<ThreadToolHotFloor>,
    val serverHotCount: Int,
    val serverTopAgreeCount: Int,
    val serverWonderfulCount: Int,
) {
    val peakHour: Int?
        get() {
            val max = hourlyCounts.maxOrNull() ?: 0
            if (max <= 0) return null
            return hourlyCounts.indexOfFirst { it == max }
        }

    val peakCount: Int
        get() = peakHour?.let { hourlyCounts[it] } ?: 0
}

internal fun buildThreadToolDocument(
    threadId: Long,
    title: String,
    forumName: String?,
    threadAuthor: User?,
    firstPost: Post?,
    posts: List<Post>,
    latestPosts: List<Post> = emptyList(),
    seeLz: Boolean = false,
    forumAvatar: String = "",
): ThreadToolDocument {
    val first = firstPost?.toThreadToolPost(isFirstPost = true)
    val seenKeys = mutableSetOf<String>()
    first?.let { seenKeys += it.dedupKey() }

    val replies = buildList {
        (posts + latestPosts).forEach { rawPost ->
            if (rawPost.floor == 1) return@forEach
            val converted = rawPost.toThreadToolPost(isFirstPost = false)
            if (seenKeys.add(converted.dedupKey())) add(converted)
        }
    }

    val authorId = threadAuthor?.id?.takeIf { it > 0L }
        ?: first?.authorId
        ?: 0L
    val authorName = threadAuthor?.displayName().orEmpty()
        .ifBlank { first?.authorName.orEmpty() }

    return ThreadToolDocument(
        threadId = threadId,
        title = title,
        forumName = forumName.orEmpty(),
        threadAuthorId = authorId,
        threadAuthorName = authorName,
        seeLz = seeLz,
        firstPost = first,
        replies = replies,
        forumAvatar = forumAvatar,
    )
}

internal fun ThreadToolDocument.findFloor(floor: Int): ThreadToolLocation? {
    if (floor <= 0) return null
    if (floor == 1) {
        firstPost?.let { return ThreadToolLocation(it.postId, 1, isFirstPost = true) }
    }
    replies.firstOrNull { it.floor == floor }?.let {
        return ThreadToolLocation(it.postId, it.floor, isFirstPost = false)
    }
    return null
}

internal fun PbPageResponse.postIdAtFloor(floor: Int): Long? {
    val data = data_ ?: return null
    return data.first_floor_post?.id?.takeIf { floor == 1 && it > 0L }
        ?: data.post_list.firstOrNull { it.floor == floor && it.id > 0L }?.id
}

internal fun PbPageResponse.lastReturnedFloor(): Int =
    data_?.post_list?.asSequence()?.filter { it.id > 0L && it.floor > 1 }?.maxOfOrNull(Post::floor) ?: 1

private const val MAX_FLOOR_PAGE_PROBES = 12

internal suspend fun findAscendingFloorPage(
    floor: Int,
    totalPages: Int,
    loadPage: suspend (Int) -> PbPageResponse?,
): PbPageResponse? {
    var low = 1
    var high = totalPages
    repeat(MAX_FLOOR_PAGE_PROBES) {
        if (low > high) return null
        val index = low + (high - low) / 2
        val response = loadPage(index)
        if (response?.postIdAtFloor(floor) != null) return response
        val floors = response?.data_?.post_list.orEmpty().filter { it.floor > 1 && it.id > 0L }
        val firstFloor = floors.minOfOrNull(Post::floor)
        val lastFloor = floors.maxOfOrNull(Post::floor)
        when {
            firstFloor == null || floor < firstFloor -> high = index - 1
            lastFloor != null && floor > lastFloor -> low = index + 1
            else -> return null
        }
    }
    return null
}

internal fun ThreadToolDocument.findPostId(postId: Long): ThreadToolLocation? {
    if (postId <= 0L) return null
    firstPost?.takeIf { it.postId == postId }?.let {
        return ThreadToolLocation(it.postId, 1, isFirstPost = true)
    }
    replies.firstOrNull { it.postId == postId }?.let {
        return ThreadToolLocation(it.postId, it.floor, isFirstPost = false)
    }
    allLoadedPosts.forEach { post ->
        post.subPosts.firstOrNull { it.id == postId }?.let {
            return ThreadToolLocation(
                postId = post.postId,
                floor = post.floor,
                isFirstPost = post.isFirstPost,
                subPostId = it.id,
            )
        }
    }
    return null
}

internal fun ThreadToolDocument.exportSelection(scope: ThreadExportScope): ThreadToolExportSelection {
    if (scope == ThreadExportScope.ALL_LOADED) {
        return ThreadToolExportSelection(firstPost, replies)
    }

    val first = firstPost?.let { post ->
        post.copy(
            subPosts = post.subPosts.filter {
                isThreadAuthor(it.authorId, it.authorName)
            }
        )
    }
    val authorReplies = replies
        .filter { isThreadAuthor(it.authorId, it.authorName) }
        .map { post ->
            post.copy(
                subPosts = post.subPosts.filter {
                    isThreadAuthor(it.authorId, it.authorName)
                }
            )
        }
    return ThreadToolExportSelection(first, authorReplies)
}

internal fun ThreadToolDocument.search(
    query: String,
    onlyAuthor: Boolean = false,
): List<ThreadSearchHit> {
    val needle = normalizeSearchText(query)
    if (needle.isEmpty()) return emptyList()

    val selection = exportSelection(
        if (onlyAuthor) ThreadExportScope.THREAD_AUTHOR_ONLY else ThreadExportScope.ALL_LOADED
    )
    val hits = mutableListOf<ThreadSearchHit>()

    fun addHit(
        post: ThreadToolPost,
        subPost: ThreadToolSubPost?,
        source: ThreadToolSource,
        text: String,
    ) {
        val normalized = normalizeSearchText(text)
        val matchStart = normalized.indexOf(needle, ignoreCase = true)
        if (matchStart < 0) return
        val authorName = subPost?.authorName ?: post.authorName
        val suffix = if (subPost == null) {
            post.dedupKey()
        } else {
            "${post.dedupKey()}-sub-${subPost.dedupKey()}"
        }
        hits += ThreadSearchHit(
            key = "${source.name}-$suffix",
            source = source,
            floor = post.floor,
            postId = post.postId,
            isFirstPost = post.isFirstPost,
            subPostId = subPost?.id,
            authorName = authorName,
            snippet = buildSearchSnippet(normalized, matchStart, needle.length),
        )
    }

    selection.firstPost?.let { post ->
        addHit(post, null, ThreadToolSource.FIRST_POST, post.content.plainText)
        post.subPosts.forEach { sub ->
            addHit(post, sub, ThreadToolSource.SUB_POST, sub.content.plainText)
        }
    }
    selection.replies.forEach { post ->
        addHit(post, null, ThreadToolSource.REPLY, post.content.plainText)
        post.subPosts.forEach { sub ->
            addHit(post, sub, ThreadToolSource.SUB_POST, sub.content.plainText)
        }
    }
    return hits
}

internal fun ThreadToolDocument.calculateThreadStats(
    onlyAuthor: Boolean = false,
    timeZone: TimeZone = TimeZone.getDefault(),
    hotLimit: Int = 5,
): ThreadToolStats {
    val selection = exportSelection(
        if (onlyAuthor) ThreadExportScope.THREAD_AUTHOR_ONLY else ThreadExportScope.ALL_LOADED
    )
    val participants = mutableSetOf<String>()
    var missingAuthorCount = 0

    fun recordAuthor(authorId: Long, authorName: String) {
        val key = when {
            authorId > 0L -> "id:$authorId"
            authorName.isNotBlank() -> "name:${authorName.trim()}"
            else -> null
        }
        if (key == null) {
            missingAuthorCount++
        } else {
            participants += key
        }
    }

    fun recordPostAuthor(post: ThreadToolPost) {
        val effectiveId = if (post.isFirstPost && threadAuthorId > 0L) {
            threadAuthorId
        } else {
            post.authorId
        }
        val effectiveName = post.authorName.ifBlank {
            if (post.isFirstPost) threadAuthorName else ""
        }
        recordAuthor(effectiveId, effectiveName)
    }

    selection.firstPost?.let { post ->
        recordPostAuthor(post)
        post.subPosts.forEach { recordAuthor(it.authorId, it.authorName) }
    }
    selection.replies.forEach { post ->
        recordPostAuthor(post)
        post.subPosts.forEach { recordAuthor(it.authorId, it.authorName) }
    }

    val hourlyCounts = IntArray(24)
    var missingTimeCount = 0

    fun recordReplyTime(timeSeconds: Long) {
        val hour = threadReplyHour(timeSeconds, timeZone)
        if (hour == null) {
            missingTimeCount++
        } else {
            hourlyCounts[hour]++
        }
    }

    selection.firstPost?.let { post ->
        post.subPosts.forEach { recordReplyTime(it.timeSeconds) }
    }
    selection.replies.forEach { post ->
        recordReplyTime(post.timeSeconds)
        post.subPosts.forEach { recordReplyTime(it.timeSeconds) }
    }

    val hotFloors = selection.replies
        .asSequence()
        .filter {
            it.agreeCount > 0L || it.subPosts.isNotEmpty() ||
                it.serverHot || it.serverTopAgree || it.serverWonderful
        }
        .sortedWith(
            compareByDescending<ThreadToolPost> { it.agreeCount }
                .thenByDescending { it.subPosts.size }
                .thenBy { it.floor.takeIf { floor -> floor > 0 } ?: Int.MAX_VALUE }
                .thenBy { it.postId }
        )
        .take(hotLimit.coerceAtLeast(0))
        .map {
            ThreadToolHotFloor(
                postId = it.postId,
                floor = it.floor,
                authorName = it.authorName,
                agreeCount = it.agreeCount,
                loadedSubPostCount = it.subPosts.size,
                serverHot = it.serverHot,
                serverTopAgree = it.serverTopAgree,
                serverWonderful = it.serverWonderful,
            )
        }
        .toList()

    return ThreadToolStats(
        firstPostCount = selection.firstPostCount,
        replyCount = selection.replyCount,
        subPostCount = selection.subPostCount,
        participantCount = participants.size,
        missingAuthorCount = missingAuthorCount,
        hourlyCounts = hourlyCounts.toList(),
        missingTimeCount = missingTimeCount,
        hotFloors = hotFloors,
        serverHotCount = selection.replies.count { it.serverHot },
        serverTopAgreeCount = selection.replies.count { it.serverTopAgree },
        serverWonderfulCount = selection.replies.count { it.serverWonderful },
    )
}

internal fun ThreadToolDocument.buildMarkdown(
    scope: ThreadExportScope,
    timeZone: TimeZone = TimeZone.getDefault(),
): String {
    val selection = exportSelection(scope)
    val builder = StringBuilder()
    val safeTitle = title.ifBlank { "帖子 $threadId" }

    builder.append("# ").append(escapeThreadMarkdownLine(safeTitle)).append("\n\n")
    builder.append("- 帖子链接：https://tieba.baidu.com/p/").append(threadId).append('\n')
    if (forumName.isNotBlank()) {
        builder.append("- 贴吧：").append(escapeThreadMarkdownLine(forumName)).append('\n')
    }
    if (threadAuthorName.isNotBlank()) {
        builder.append("- 楼主：").append(escapeThreadMarkdownLine(threadAuthorName)).append('\n')
    }
    builder.append("- 导出范围：")
        .append(
            if (scope == ThreadExportScope.ALL_LOADED) {
                "当前已加载整帖"
            } else {
                "当前已加载的楼主内容"
            }
        )
        .append('\n')
    builder.append("- 说明：仅导出当前已加载内容，未加载或已删除内容不包含；图片使用原链。\n")
    if (seeLz) {
        builder.append("- 当前列表：只看楼主。\n")
    }
    builder.append('\n')

    selection.firstPost?.let { post ->
        builder.append("## 主楼\n\n")
        appendPostMeta(builder, post, timeZone)
        appendPostContent(builder, post)
    }

    if (selection.replies.isNotEmpty()) {
        builder.append("## 回复\n\n")
        selection.replies.forEach { post ->
            builder.append("### ").append(post.floorLabel()).append("\n\n")
            appendPostMeta(builder, post, timeZone)
            appendPostContent(builder, post)
        }
    } else {
        builder.append("_当前已加载内容中没有符合条件的回复。_\n")
    }

    return builder.toString().trimEnd() + "\n"
}

internal fun threadReplyHour(timeSeconds: Long, timeZone: TimeZone): Int? {
    if (timeSeconds <= 0L) return null
    val millis = timeSeconds * 1000L
    val localMillis = millis + timeZone.getOffset(millis)
    val hour = ((localMillis / 3_600_000L) % 24L + 24L) % 24L
    return hour.toInt()
}

internal fun parseThreadRichContent(content: List<PbContent>): ThreadToolRichContent {
    val plain = StringBuilder()
    val markdown = StringBuilder()
    val images = mutableListOf<ThreadToolImage>()

    fun appendInlineText(raw: String) {
        if (raw.isEmpty()) return
        val decoded = decodeThreadHtmlEntities(raw)
        plain.append(decoded)
        markdown.append(escapeThreadMarkdown(decoded))
    }

    fun appendImage(rawUrl: String, alt: String) {
        val url = decodeThreadHtmlEntities(rawUrl).trim()
        if (url.isEmpty()) return
        images += ThreadToolImage(url, alt)
        if (plain.isNotEmpty() && !plain.endsWith('\n')) plain.append('\n')
        appendMarkdownBlock(markdown, "![${escapeThreadMarkdownLine(alt)}](${markdownUrl(url)})")
    }

    content.forEach { item ->
        when (item.type) {
            0, 9, 27, 35, 40 -> appendInlineText(item.text)
            1 -> {
                val text = item.text.ifBlank { item.link }
                if (text.isNotBlank()) {
                    val decodedText = decodeThreadHtmlEntities(text)
                    plain.append(decodedText)
                    val link = decodeThreadHtmlEntities(item.link).trim()
                    if (link.isNotBlank()) {
                        markdown.append("[${escapeThreadMarkdownLine(decodedText)}](${markdownUrl(link)})")
                    } else {
                        markdown.append(escapeThreadMarkdownLine(decodedText))
                    }
                }
            }

            2 -> {
                val emote = if (item.c.isNotBlank()) "#(${item.c})" else item.text
                if (emote.isNotBlank()) appendInlineText(emote)
            }

            3 -> appendImage(item.originalImageUrl(), "图片")
            4 -> appendInlineText(item.text)
            5 -> {
                val videoUrl = decodeThreadHtmlEntities(item.link.ifBlank { item.text }).trim()
                plain.append("[视频]")
                if (videoUrl.isNotBlank()) {
                    markdown.append("[视频](${markdownUrl(videoUrl)})")
                } else {
                    markdown.append("[视频]")
                }
            }

            10 -> {
                plain.append("[语音]")
                markdown.append("[语音]")
            }

            20 -> {
                val memeUrl = item.memeInfo?.picUrl?.takeIf { it.isNotBlank() }
                    ?: item.originalImageUrl()
                appendImage(memeUrl, "表情")
            }

            else -> appendInlineText(item.text)
        }
    }

    return ThreadToolRichContent(
        plainText = plain.toString().trim(),
        markdown = markdown.toString().trim(),
        images = images.toList(),
    )
}

internal fun decodeThreadHtmlEntities(text: String): String {
    if ('&' !in text) return text
    return HTML_ENTITY_REGEX.replace(text) { match ->
        val entity = match.groupValues[1]
        when {
            entity.startsWith("#x", ignoreCase = true) -> {
                val codePoint = entity.substring(2).toIntOrNull(16)
                codePointToText(codePoint) ?: match.value
            }

            entity.startsWith('#') -> {
                val codePoint = entity.substring(1).toIntOrNull()
                codePointToText(codePoint) ?: match.value
            }

            else -> HTML_ENTITIES[entity.lowercase(Locale.ROOT)] ?: match.value
        }
    }
}

internal fun escapeThreadMarkdown(text: String): String {
    val decoded = decodeThreadHtmlEntities(text)
        .replace("\r\n", "\n")
        .replace('\r', '\n')
    return decoded.split('\n').joinToString("\n") { escapeThreadMarkdownLine(it) }
}

internal fun escapeThreadMarkdownLine(line: String): String {
    val escaped = buildString(line.length + 8) {
        line.forEach { ch ->
            when (ch) {
                '\\', '`', '*', '_', '[', ']', '<', '>', '|' -> append('\\').append(ch)
                else -> append(ch)
            }
        }
    }
    val firstNonSpace = escaped.indexOfFirst { it != ' ' }
    if (firstNonSpace < 0) return escaped
    val firstChar = escaped[firstNonSpace]
    if (firstChar == '#' || firstChar == '-' || firstChar == '+') {
        return escaped.substring(0, firstNonSpace) + "\\" + escaped.substring(firstNonSpace)
    }
    val suffix = escaped.substring(firstNonSpace)
    val digits = suffix.takeWhile { it.isDigit() }
    val marker = suffix.getOrNull(digits.length)
    if (digits.isNotEmpty() && (marker == '.' || marker == ')')) {
        val markerIndex = firstNonSpace + digits.length
        return escaped.substring(0, markerIndex) + "\\" + escaped.substring(markerIndex)
    }
    return escaped
}

private fun ThreadToolPost.dedupKey(): String {
    if (postId != 0L) return "id:$postId"
    return "missing:${floor}:${authorId}:${timeSeconds}:${content.plainText}:${content.markdown}"
}

private fun ThreadToolSubPost.dedupKey(): String {
    if (id != 0L) return "id:$id"
    return "missing:${authorId}:${timeSeconds}:${content.plainText}:${content.markdown}"
}

private fun Post.toThreadToolPost(isFirstPost: Boolean): ThreadToolPost {
    val rawSubPosts = sub_post_list?.sub_post_list.orEmpty()
    val subPosts = rawSubPosts
        .map { it.toThreadToolSubPost() }
        .distinctBy { it.dedupKey() }
    val authorId = author?.id?.takeIf { it > 0L }
        ?: author_id.takeIf { it > 0L }
        ?: 0L
    val authorName = author?.displayName().orEmpty()
    val agreeCount = agree?.let {
        when {
            it.diffAgreeNum > 0L -> it.diffAgreeNum
            it.agreeNum > 0L -> it.agreeNum
            else -> 0L
        }
    } ?: 0L

    return ThreadToolPost(
        postId = id,
        floor = if (isFirstPost) 1 else floor,
        authorId = authorId,
        authorName = authorName,
        timeSeconds = time.toLong() and 0xFFFFFFFFL,
        content = parseThreadRichContent(content).withOptionalTitle(title),
        agreeCount = agreeCount,
        serverHot = is_hot_post == 1,
        serverTopAgree = is_top_agree_post == 1,
        serverWonderful = is_wonderful_post == 1,
        subPosts = subPosts,
        isFirstPost = isFirstPost,
    )
}

private fun SubPostList.toThreadToolSubPost(): ThreadToolSubPost {
    val authorId = author?.id?.takeIf { it > 0L }
        ?: author_id.takeIf { it > 0L }
        ?: 0L
    return ThreadToolSubPost(
        id = id,
        authorId = authorId,
        authorName = author?.displayName().orEmpty(),
        timeSeconds = time.toLong() and 0xFFFFFFFFL,
        content = parseThreadRichContent(content).withOptionalTitle(title),
    )
}

private fun User.displayName(): String = nameShow.ifBlank { name }.trim()

private fun ThreadToolRichContent.withOptionalTitle(rawTitle: String): ThreadToolRichContent {
    val decodedTitle = decodeThreadHtmlEntities(rawTitle).trim()
    if (decodedTitle.isEmpty()) return this
    val newPlain = if (plainText.isEmpty()) decodedTitle else "$decodedTitle\n$plainText"
    val escapedTitle = escapeThreadMarkdownLine(decodedTitle)
    val newMarkdown = if (markdown.isEmpty()) {
        "**$escapedTitle**"
    } else {
        "**$escapedTitle**\n\n$markdown"
    }
    return copy(plainText = newPlain, markdown = newMarkdown)
}

private fun PbContent.originalImageUrl(): String {
    return sequenceOf(originSrc, bigCdnSrc, bigSrc, cdnSrcActive, cdnSrc, src, dynamic_)
        .firstOrNull { it.isNotBlank() }
        .orEmpty()
        .trim()
}

private fun markdownUrl(url: String): String {
    return url.trim()
        .replace(" ", "%20")
        .replace("(", "%28")
        .replace(")", "%29")
}

private fun appendMarkdownBlock(builder: StringBuilder, block: String) {
    if (builder.isNotEmpty() && !builder.endsWith("\n\n")) {
        if (!builder.endsWith('\n')) builder.append('\n')
        builder.append('\n')
    }
    builder.append(block).append("\n\n")
}

private fun normalizeSearchText(text: String): String {
    return text.replace(WHITESPACE_REGEX, " ").trim()
}

private fun buildSearchSnippet(
    normalizedText: String,
    matchStart: Int,
    matchLength: Int,
    contextChars: Int = 24,
): String {
    val start = (matchStart - contextChars).coerceAtLeast(0)
    val end = (matchStart + matchLength + contextChars).coerceAtMost(normalizedText.length)
    return buildString {
        if (start > 0) append('…')
        append(normalizedText.substring(start, end).trim())
        if (end < normalizedText.length) append('…')
    }
}

private fun ThreadToolPost.floorLabel(): String {
    return if (floor > 0) "第 $floor 楼" else "未知楼层"
}

private fun appendPostMeta(
    builder: StringBuilder,
    post: ThreadToolPost,
    timeZone: TimeZone,
) {
    val author = post.authorName.ifBlank { "匿名用户" }
    builder.append("**作者**：").append(escapeThreadMarkdownLine(author))
    if (post.authorId > 0L) {
        builder.append("（ID ").append(post.authorId).append("）")
    }
    builder.append(" · ").append(post.floorLabel())
    formatThreadTime(post.timeSeconds, timeZone)?.let {
        builder.append(" · ").append(it)
    }
    builder.append("\n\n")
}

private fun appendPostContent(
    builder: StringBuilder,
    post: ThreadToolPost,
) {
    if (post.content.markdown.isNotBlank()) {
        builder.append(post.content.markdown).append("\n\n")
    }

    if (post.subPosts.isNotEmpty()) {
        builder.append("#### 楼中楼\n\n")
        post.subPosts.forEach { sub ->
            val author = sub.authorName.ifBlank { "匿名用户" }
            builder.append("> **").append(escapeThreadMarkdownLine(author)).append("**")
            if (sub.id > 0L) {
                builder.append("（ID ").append(sub.id).append("）")
            }
            builder.append("：")
            val body = sub.content.markdown
            if (body.isBlank()) {
                builder.append("\n\n")
            } else {
                builder.append("\n>\n")
                builder.append(prefixMarkdownLines(body, "> ")).append("\n\n")
            }
        }
    }

    if (post.content.markdown.isBlank() && post.subPosts.isEmpty()) {
        builder.append("_（无正文）_\n\n")
    }
}

private fun prefixMarkdownLines(text: String, prefix: String): String {
    return text.split('\n').joinToString("\n") { line ->
        if (line.isEmpty()) ">" else prefix + line
    }
}

private fun formatThreadTime(timeSeconds: Long, timeZone: TimeZone): String? {
    if (timeSeconds <= 0L) return null
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).apply {
        this.timeZone = timeZone
    }.format(Date(timeSeconds * 1000L))
}

private fun codePointToText(codePoint: Int?): String? {
    if (codePoint == null || !Character.isValidCodePoint(codePoint)) return null
    return String(Character.toChars(codePoint))
}

private val HTML_ENTITY_REGEX = Regex("&(#x[0-9A-Fa-f]+|#\\d+|[A-Za-z][A-Za-z0-9]+);")

private val WHITESPACE_REGEX = Regex("\\s+")

private val HTML_ENTITIES = mapOf(
    "amp" to "&",
    "lt" to "<",
    "gt" to ">",
    "quot" to "\"",
    "apos" to "'",
    "nbsp" to " ",
    "mdash" to "—",
    "ndash" to "–",
    "hellip" to "…",
    "copy" to "©",
    "reg" to "®",
    "trade" to "™",
    "laquo" to "«",
    "raquo" to "»",
    "ldquo" to "“",
    "rdquo" to "”",
    "lsquo" to "‘",
    "rsquo" to "’",
)
