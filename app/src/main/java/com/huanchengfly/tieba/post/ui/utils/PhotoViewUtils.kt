package com.huanchengfly.tieba.post.ui.utils

import com.huanchengfly.tieba.post.api.models.protos.Media
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.models.LoadPicPageData
import com.huanchengfly.tieba.post.models.PhotoViewData
import com.huanchengfly.tieba.post.models.PicItem
import com.huanchengfly.tieba.post.ui.common.PbContentRender
import com.huanchengfly.tieba.post.ui.common.PicContentRender
import com.huanchengfly.tieba.post.utils.ImageUtil
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

internal fun ImmutableList<PbContentRender>.withPostGallery(
    postId: Long,
    floor: Int = 0,
    threadId: Long = 0L,
    forumId: Long = 0L,
    forumName: String = "",
    seeLz: Boolean = false,
): ImmutableList<PbContentRender> {
    val pictures = filterIsInstance<PicContentRender>().filter { it.picUrl.isNotBlank() }
    if (pictures.isEmpty()) return this
    val entries = pictures.mapIndexed { index, image ->
        PicItem(
            picId = image.picId, picIndex = index + 1, url = image.picUrl,
            originUrl = image.originUrl.ifBlank { image.picUrl }, showOriginBtn = image.showOriginBtn,
            originSize = image.originSize, postId = postId.takeIf { it > 0L },
            width = image.width, height = image.height, floor = floor,
        )
    }.toImmutableList()
    var pictureIndex = 0
    return map { block ->
        if (block !is PicContentRender || block.picUrl.isBlank()) return@map block
        val index = pictureIndex++
        val selected = entries[index]
        val source = if (threadId > 0L && postId > 0L && forumId > 0L && forumName.isNotBlank()) {
            LoadPicPageData(
                forumId, forumName, seeLz, "pb", selected.picId, selected.picIndex, threadId, postId, selected.originUrl,
            )
        } else null
        block.copy(photoViewData = PhotoViewData(source, entries, index))
    }.toImmutableList()
}

fun getPhotoViewData(
    post: Post,
    picId: String,
    picUrl: String,
    originUrl: String,
    showOriginBtn: Boolean,
    originSize: Int,
    seeLz: Boolean = false,
    width: Int = 0,
    height: Int = 0,
): PhotoViewData? {
    if (post.from_forum == null) return null
    return PhotoViewData(
        data = LoadPicPageData(
            forumId = post.from_forum.id,
            forumName = post.from_forum.name,
            threadId = post.tid,
            postId = post.id,
            objType = "pb",
            picId = picId,
            picIndex = 1,
            seeLz = seeLz,
            originUrl = originUrl,
        ),
        picItems = persistentListOf(
            PicItem(
                picId = picId,
                picIndex = 1,
                url = picUrl,
                originUrl = originUrl,
                showOriginBtn = showOriginBtn,
                originSize = originSize,
                postId = post.id,
                width = width,
                height = height,
                floor = post.floor,
            )
        )
    )
}

fun getPhotoViewData(
    threadInfo: ThreadInfo,
    index: Int
): PhotoViewData {
    return getPhotoViewData(
        medias = threadInfo.media,
        forumId = threadInfo.forumId,
        forumName = threadInfo.forumName,
        threadId = threadInfo.threadId,
        index = index
    )
}

fun getPhotoViewData(
    medias: List<Media>,
    forumId: Long,
    forumName: String,
    threadId: Long,
    index: Int
): PhotoViewData {
    val media = medias[index]
    return PhotoViewData(
        data = LoadPicPageData(
            forumId = forumId,
            forumName = forumName,
            threadId = threadId,
            postId = media.postId,
            seeLz = false,
            objType = "index",
            picId = ImageUtil.getPicId(media.originPic),
            picIndex = index + 1,
            originUrl = media.originPic
        ),
        picItems = medias.mapIndexed { mediaIndex, mediaItem ->
            PicItem(
                picId = ImageUtil.getPicId(mediaItem.originPic),
                picIndex = mediaIndex + 1,
                url = mediaItem.bigPic,
                originUrl = mediaItem.originPic,
                showOriginBtn = mediaItem.showOriginalBtn == 1,
                originSize = mediaItem.originSize,
                postId = mediaItem.postId,
                width = mediaItem.width,
                height = mediaItem.height,
            )
        }.toImmutableList(),
        index = index
    )
}
