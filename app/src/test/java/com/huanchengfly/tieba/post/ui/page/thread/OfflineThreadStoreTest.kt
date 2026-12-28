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

class OfflineThreadStoreTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private lateinit var filesDir: File
    private lateinit var store: OfflineThreadStore

    @Before
    fun setUp() {
        filesDir = temporaryFolder.newFolder("files")
        store = OfflineThreadStore(filesDir, OfflineThreadStorageLimits(maxEntriesPerOwner = 3))
    }

    @Test
    fun savesReadsAndDeletesSnapshotsAtomicallyWithoutLeftoverTemp() {
        val owner = OfflineThreadOwnerScope.keyFor("10086")
        val snapshot = sampleSnapshot(entryId = "thread-42", threadId = 42L)
        assertTrue(store.save(owner, snapshot) is OfflineThreadSaveResult.Saved)
        assertTrue(store.isSafeEntryId(snapshot.entryId))
        assertEquals(snapshot, store.load(owner, snapshot.entryId))
        assertEquals(listOf(snapshot), store.list(owner))
        assertEquals(1, store.entryCount(owner))
        assertTrue(store.entrySize(owner, snapshot.entryId) > 0L)
        assertTrue(store.totalSize(owner) >= store.entrySize(owner, snapshot.entryId))
        val entryDir = store.entryDirectory(owner, snapshot.entryId)
        assertFalse((entryDir!!.listFiles() ?: emptyArray()).any { it.name.endsWith(".tmp") })

        assertTrue(store.delete(owner, snapshot.entryId))
        assertNull(store.load(owner, snapshot.entryId))
        assertEquals(0, store.entryCount(owner))
        assertEquals(0L, store.totalSize(owner))
    }

    @Test
    fun isolatesOwnersAndKeepsGuestSeparate() {
        val guest = OfflineThreadOwnerScope.keyFor(null)
        val user = OfflineThreadOwnerScope.keyFor("10086")
        val another = OfflineThreadOwnerScope.keyFor("10087")
        val guestSnapshot = sampleSnapshot(entryId = "thread-1", threadId = 1L, title = "游客")
        val userSnapshot = sampleSnapshot(entryId = "thread-1", threadId = 1L, title = "用户")

        assertTrue(store.save(guest, guestSnapshot) is OfflineThreadSaveResult.Saved)
        assertTrue(store.save(user, userSnapshot) is OfflineThreadSaveResult.Saved)
        assertEquals("guest", guest)
        assertTrue(guest != user)
        assertEquals(listOf(guestSnapshot), store.list(guest))
        assertEquals(listOf(userSnapshot), store.list(user))
        assertTrue(store.list(another).isEmpty())
        assertTrue(store.delete(guest, guestSnapshot.entryId))
        assertNull(store.load(guest, guestSnapshot.entryId))
        assertEquals(listOf(userSnapshot), store.list(user))
        assertNull(store.load(another, guestSnapshot.entryId))
        assertTrue(store.ownerDirectory("../evil") == null)
        assertNotNull(store.ownerDirectory("guest"))
    }

    @Test
    fun rejectsUnsafeEntriesAndOversizedSnapshots() {
        val owner = OfflineThreadOwnerScope.keyFor("10086")
        val huge = sampleSnapshot(entryId = "thread-big", threadId = 99L).copy(
            title = "A".repeat(3 * 1024 * 1024),
        )
        assertEquals(
            OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.SNAPSHOT_TOO_LARGE),
            store.save(owner, huge),
        )
        assertEquals(
            OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.INVALID_ENTRY),
            store.save(owner, sampleSnapshot(entryId = "../evil", threadId = 100L)),
        )
        assertEquals(
            OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.INVALID_OWNER),
            store.save("../evil", sampleSnapshot(entryId = "thread-1", threadId = 1L)),
        )
    }

    @Test
    fun enforcesEntryAndOwnerLimits() {
        val owner = OfflineThreadOwnerScope.keyFor("10086")
        repeat(3) { index ->
            val number = index + 1
            val result = store.save(owner, sampleSnapshot(entryId = "thread-$number", threadId = number.toLong()))
            assertTrue(result is OfflineThreadSaveResult.Saved)
        }
        assertEquals(
            OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.TOO_MANY_ENTRIES),
            store.save(owner, sampleSnapshot(entryId = "thread-4", threadId = 4L)),
        )

        val tinyStore = OfflineThreadStore(
            filesDir,
            OfflineThreadStorageLimits(maxEntryBytes = 1L, maxEntriesPerOwner = 10),
        )
        assertEquals(
            OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.ENTRY_TOO_LARGE),
            tinyStore.save(owner, sampleSnapshot(entryId = "thread-tiny", threadId = 4L)),
        )

        val tinyTotalStore = OfflineThreadStore(
            filesDir,
            OfflineThreadStorageLimits(maxTotalBytesPerOwner = 1L, maxEntriesPerOwner = 10),
        )
        assertEquals(
            OfflineThreadSaveResult.Rejected(OfflineThreadStorageRejection.TOTAL_TOO_LARGE),
            tinyTotalStore.save(owner, sampleSnapshot(entryId = "thread-total", threadId = 5L)),
        )
    }

    @Test
    fun ignoresCorruptManifestsAndForeignFiles() {
        val owner = OfflineThreadOwnerScope.keyFor("10086")
        val good = sampleSnapshot(entryId = "thread-good", threadId = 42L)
        assertTrue(store.save(owner, good) is OfflineThreadSaveResult.Saved)
        val badEntry = store.ensureEntryDirectory(owner, "thread-bad")!!
        File(badEntry, "manifest.json").writeText("{not-json", Charsets.UTF_8)
        File(badEntry, "image_0001.jpg").writeBytes(byteArrayOf(1))
        val foreignOwner = store.ownerDirectory(owner)!!.resolve("evil").apply { mkdirs() }
        foreignOwner.resolve("manifest.json").writeText("{}", Charsets.UTF_8)

        assertEquals(listOf(good), store.list(owner))
        assertNull(store.load(owner, "thread-bad"))
        assertNull(store.load(owner, "../evil"))
        assertNull(store.load("../evil", "thread-good"))
        assertNull(store.mediaFile(owner, "thread-good", "../evil.jpg"))
        assertNull(store.mediaFile(owner, "thread-good", "sub/evil.jpg"))
        assertNull(store.mediaFile(owner, "thread-good", "manifest.json"))
        assertTrue(store.mediaFile(owner, "thread-good", "image_0001.jpg") != null)
    }

    @Test
    fun convertsDocumentAndFiltersUnsafeImagePaths() {
        val document = ThreadToolDocument(
            threadId = 42L,
            title = "标题",
            forumName = "测试吧",
            threadAuthorId = 1L,
            threadAuthorName = "楼主",
            seeLz = false,
            firstPost = ThreadToolPost(
                postId = 101L,
                floor = 1,
                authorId = 1L,
                authorName = "楼主",
                timeSeconds = 60L,
                content = ThreadToolRichContent(
                    plainText = "主楼文字",
                    markdown = "主楼文字",
                    images = listOf(ThreadToolImage("https://example.com/a.jpg")),
                ),
                agreeCount = 0L,
                serverHot = false,
                serverTopAgree = false,
                serverWonderful = false,
                subPosts = listOf(
                    ThreadToolSubPost(
                        id = 301L,
                        authorId = 2L,
                        authorName = "访客",
                        timeSeconds = 120L,
                        content = ThreadToolRichContent(
                            plainText = "楼中楼",
                            markdown = "楼中楼",
                            images = listOf(
                                ThreadToolImage("https://example.com/b.png"),
                                ThreadToolImage("not-a-url"),
                            ),
                        ),
                    ),
                ),
                isFirstPost = true,
            ),
            replies = listOf(
                ThreadToolPost(
                    postId = 201L,
                    floor = 2,
                    authorId = 3L,
                    authorName = "二楼",
                    timeSeconds = 180L,
                    content = ThreadToolRichContent(
                        plainText = "回复",
                        markdown = "回复",
                        images = listOf(ThreadToolImage("https://example.com/c.webp")),
                    ),
                    agreeCount = 0L,
                    serverHot = false,
                    serverTopAgree = false,
                    serverWonderful = false,
                    subPosts = emptyList(),
                ),
            ),
        )

        assertEquals(
            listOf(
                "https://example.com/a.jpg",
                "https://example.com/b.png",
                "not-a-url",
                "https://example.com/c.webp",
            ),
            document.collectOfflineImageUrls(),
        )
        val summary = document.offlineSummary()
        assertEquals(1, summary.firstPostCount)
        assertEquals(1, summary.replyCount)
        assertEquals(1, summary.subPostCount)
        assertEquals(4, summary.imageCount)
        assertTrue(summary.hasContent)

        val snapshot = document.toOfflineThreadSnapshot(
            savedAtMillis = 123456L,
            localImages = mapOf(
                "https://example.com/a.jpg" to "image_0000.jpg",
                "https://example.com/b.png" to "../evil.png",
                "https://example.com/c.webp" to "not-image.txt",
            ),
        )
        assertEquals(offlineThreadEntryId(42L), snapshot.entryId)
        assertEquals(4, snapshot.totalImageCount)
        assertEquals(1, snapshot.savedImageCount)
        assertEquals("image_0000.jpg", snapshot.firstPost?.images?.single()?.localFile)
        assertNull(snapshot.firstPost?.subPosts?.single()?.images?.first()?.localFile)
        assertNull(snapshot.firstPost?.subPosts?.single()?.images?.last()?.localFile)
        assertNull(snapshot.replies.single().images.single().localFile)
    }

    private fun sampleSnapshot(entryId: String, threadId: Long, title: String = "标题") =
        OfflineThreadSnapshot(
            entryId = entryId,
            threadId = threadId,
            title = title,
            forumName = "测试吧",
            authorName = "楼主",
            savedAtMillis = 1000L,
            firstPost = OfflineThreadPost(
                postId = 101L,
                floor = 1,
                authorId = 1L,
                authorName = "楼主",
                timeSeconds = 60L,
                text = "主楼文字",
                images = listOf(OfflineThreadImage("图片", "image_0000.jpg")),
                subPosts = listOf(
                    OfflineThreadSubPost(
                        id = 301L,
                        authorId = 2L,
                        authorName = "访客",
                        timeSeconds = 120L,
                        text = "楼中楼",
                    ),
                ),
                isFirstPost = true,
            ),
            replies = listOf(
                OfflineThreadPost(
                    postId = 201L,
                    floor = 2,
                    authorId = 3L,
                    authorName = "二楼",
                    timeSeconds = 180L,
                    text = "回复",
                ),
            ),
            totalImageCount = 1,
            savedImageCount = 1,
        )
}
