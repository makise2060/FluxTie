package com.huanchengfly.tieba.post.ui.page.thread

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class OfflineThreadMediaTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var filesDir: File
    private lateinit var store: OfflineThreadStore

    @Before
    fun setUp() {
        filesDir = temporaryFolder.newFolder("files")
        store = OfflineThreadStore(filesDir)
    }

    @Test
    fun mediaPolicyRejectsNonHttpsCredentialsAndUnsafePaths() {
        assertTrue(OfflineThreadMediaPolicy.isAllowedImageUrl("https://example.com/a.jpg"))
        assertTrue(OfflineThreadMediaPolicy.isAllowedImageUrl("https://example.com/a.jpg?x=1"))
        assertFalse(OfflineThreadMediaPolicy.isAllowedImageUrl("http://example.com/a.jpg"))
        assertFalse(OfflineThreadMediaPolicy.isAllowedImageUrl("file:///tmp/a.jpg"))
        assertFalse(OfflineThreadMediaPolicy.isAllowedImageUrl("https://user:pass@example.com/a.jpg"))
        assertFalse(OfflineThreadMediaPolicy.isAllowedImageUrl("https:///no-host.jpg"))
        assertFalse(OfflineThreadMediaPolicy.isAllowedImageUrl(""))

        assertTrue(OfflineThreadMediaPolicy.isSafeMediaFileName("image_0001.jpg"))
        assertTrue(OfflineThreadMediaPolicy.isSafeMediaFileName("image_0001.png"))
        assertFalse(OfflineThreadMediaPolicy.isSafeMediaFileName("../escape.jpg"))
        assertFalse(OfflineThreadMediaPolicy.isSafeMediaFileName("sub/escape.jpg"))
        assertFalse(OfflineThreadMediaPolicy.isSafeMediaFileName("sub\\escape.jpg"))
        assertFalse(OfflineThreadMediaPolicy.isSafeMediaFileName("manifest.json"))
        assertFalse(OfflineThreadMediaPolicy.isSafeMediaFileName(".."))
        assertFalse(OfflineThreadMediaPolicy.isSafeMediaFileName(""))
        assertEquals("image_0002.jpg", OfflineThreadMediaPolicy.safeMediaFileName(2))
        assertEquals("image_0002.png", OfflineThreadMediaPolicy.safeMediaFileName(2, "image/png"))

        val entryDir = temporaryFolder.newFolder("entry")
        assertNull(OfflineThreadMediaPolicy.resolveSafeMediaFile(entryDir, "../escape.jpg"))
        assertNull(OfflineThreadMediaPolicy.resolveSafeMediaFile(entryDir, "/tmp/escape.jpg"))
        assertNotNull(OfflineThreadMediaPolicy.resolveSafeMediaFile(entryDir, "image_0001.jpg"))
    }

    @Test
    fun saverUsesExplicitOwnerAndOnlyCallsHttpsImageDownloader() {
        val document = sampleDocument(
            images = listOf(
                ThreadToolImage("https://example.com/a.jpg", "图一"),
                ThreadToolImage("http://example.com/b.jpg", "图二"),
            )
        )
        val requested = mutableListOf<String>()
        val downloader = object : OfflineThreadMediaDownloader {
            override fun download(url: String, destination: File, maxBytes: Long): Boolean {
                requested += url
                if (url == "https://example.com/a.jpg" && maxBytes > 0L) {
                    destination.writeBytes(byteArrayOf(1, 2, 3))
                    return true
                }
                return false
            }
        }
        val owner = OfflineThreadOwnerScope.keyFor("10086")
        val other = OfflineThreadOwnerScope.keyFor("10087")
        val result = OfflineThreadSaver(store, downloader).save(
            document = document,
            ownerKey = owner,
            savedAtMillis = 1234L,
        )

        val saved = result as OfflineThreadSaveResult.Saved
        assertEquals(listOf("https://example.com/a.jpg"), requested)
        assertEquals(2, saved.snapshot.totalImageCount)
        assertEquals(1, saved.snapshot.savedImageCount)
        assertEquals("image_0000.jpg", saved.snapshot.firstPost?.images?.first()?.localFile)
        assertNull(saved.snapshot.firstPost?.images?.last()?.localFile)
        assertNotNull(store.mediaFile(owner, saved.snapshot.entryId, "image_0000.jpg")?.takeIf { it.isFile })
        assertEquals(listOf(saved.snapshot), store.list(owner))
        assertTrue(store.list(other).isEmpty())
        assertTrue(store.list(OfflineThreadOwnerScope.keyFor(null)).isEmpty())
    }

    private fun sampleDocument(images: List<ThreadToolImage>): ThreadToolDocument {
        val firstPost = ThreadToolPost(
            postId = 101L,
            floor = 1,
            authorId = 1L,
            authorName = "楼主",
            timeSeconds = 60L,
            content = ThreadToolRichContent(
                plainText = "主楼",
                markdown = "主楼",
                images = images,
            ),
            agreeCount = 0L,
            serverHot = false,
            serverTopAgree = false,
            serverWonderful = false,
            subPosts = emptyList(),
            isFirstPost = true,
        )
        return ThreadToolDocument(
            threadId = 42L,
            title = "标题",
            forumName = "测试吧",
            threadAuthorId = 1L,
            threadAuthorName = "楼主",
            seeLz = false,
            firstPost = firstPost,
            replies = emptyList(),
        )
    }
}
