package com.huanchengfly.tieba.post.ui.page.threadstore

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoriteFoldersTest {
    @Test
    fun createFolderRejectsBlankTooLongAndDuplicateNames() {
        assertEquals(
            FavoriteFolders.Error.EMPTY_NAME,
            failure(FavoriteFolders.createFolder(FavoriteFolderData(), "   ", 1L, "f1"))
        )
        assertEquals(
            FavoriteFolders.Error.NAME_TOO_LONG,
            failure(
                FavoriteFolders.createFolder(
                    FavoriteFolderData(),
                    "x".repeat(FavoriteFolders.MAX_NAME_LENGTH + 1),
                    1L,
                    "f1",
                )
            )
        )

        val data = success(FavoriteFolders.createFolder(FavoriteFolderData(), " 学习 资料 ", 10L, "f1"))
        assertEquals("学习 资料", data.folders.single().name)
        assertEquals(10L, data.folders.single().createdAt)

        assertEquals(
            FavoriteFolders.Error.DUPLICATE_NAME,
            failure(FavoriteFolders.createFolder(data, "学习 资料", 20L, "f2"))
        )
        val english = data.copy(folders = data.folders.map { it.copy(name = "Study") })
        assertEquals(
            FavoriteFolders.Error.DUPLICATE_NAME,
            failure(FavoriteFolders.createFolder(english, "study", 20L, "f2"))
        )
    }

    @Test
    fun renameFolderValidatesAndKeepsOtherFolders() {
        val data = create(create(FavoriteFolderData(), "A", "f1"), "B", "f2")
        val renamed = success(FavoriteFolders.renameFolder(data, "f2", " B2 ", 30L))
        assertEquals(listOf("A", "B2"), renamed.folders.map { it.name })
        assertEquals(30L, renamed.folders[1].updatedAt)

        assertEquals(
            FavoriteFolders.Error.DUPLICATE_NAME,
            failure(FavoriteFolders.renameFolder(data, "f2", "a", 40L))
        )
        val self = success(FavoriteFolders.renameFolder(data, "f1", "a", 40L))
        assertEquals("a", self.folders[0].name)
        assertEquals(
            FavoriteFolders.Error.FOLDER_NOT_FOUND,
            failure(FavoriteFolders.renameFolder(data, "missing", "C", 40L))
        )
        assertEquals(
            FavoriteFolders.Error.EMPTY_NAME,
            failure(FavoriteFolders.renameFolder(data, "f1", " ", 40L))
        )
    }

    @Test
    fun deleteFolderOnlyRemovesItsOwnEntries() {
        val base = create(create(FavoriteFolderData(), "A", "f1"), "B", "f2")
        val data = assign(assign(base, "101", "f1"), "202", "f2")
        val deleted = success(FavoriteFolders.deleteFolder(data, "f1"))
        assertEquals(listOf("f2"), deleted.folders.map { it.id })
        assertEquals("B", deleted.folders.single().name)
        assertEquals(listOf("202"), deleted.entries.map { it.threadId })
        assertEquals("f2", deleted.entries.single().folderId)
        assertEquals(
            FavoriteFolders.Error.FOLDER_NOT_FOUND,
            failure(FavoriteFolders.deleteFolder(data, "missing"))
        )
    }

    @Test
    fun pinMovesFolderToFrontAndMoveReordersFolders() {
        val data = create(create(create(FavoriteFolderData(), "A", "f1"), "B", "f2"), "C", "f3")
        val pinned = success(FavoriteFolders.setFolderPinned(data, "f3", true, 10L))
        assertEquals(listOf("f3", "f1", "f2"), pinned.folders.map { it.id })
        assertTrue(pinned.folders.first().pinned)

        val moved = success(FavoriteFolders.moveFolder(pinned, "f3", 2, 11L))
        assertEquals(listOf("f1", "f2", "f3"), moved.folders.map { it.id })
        val movedBack = success(FavoriteFolders.moveFolder(moved, "f3", 0, 12L))
        assertEquals(listOf("f3", "f1", "f2"), movedBack.folders.map { it.id })

        val unpinned = success(FavoriteFolders.setFolderPinned(movedBack, "f3", false, 13L))
        assertEquals(listOf("f3", "f1", "f2"), unpinned.folders.map { it.id })
        assertFalse(unpinned.folders.first().pinned)

        val clamped = success(FavoriteFolders.moveFolder(data, "f1", 99, 14L))
        assertEquals(listOf("f2", "f3", "f1"), clamped.folders.map { it.id })
    }

    @Test
    fun assignThreadMovesBetweenFoldersAndUncategorizes() {
        val base = create(create(FavoriteFolderData(), "A", "f1"), "B", "f2")
        val inA = assign(base, "101", "f1")
        val inBoth = assign(inA, "202", "f2")
        assertEquals("f1", FavoriteFolders.folderIdOfThread(inBoth, "101"))
        assertEquals("f2", FavoriteFolders.folderIdOfThread(inBoth, "202"))
        assertEquals(2, inBoth.entries.size)

        val moved = assign(inBoth, "101", "f2")
        assertEquals("f2", FavoriteFolders.folderIdOfThread(moved, "101"))
        assertEquals("f2", FavoriteFolders.folderIdOfThread(moved, "202"))
        assertEquals(2, moved.entries.size)
        assertEquals(0, FavoriteFolders.countInFolder(moved, "f1"))
        assertEquals(2, FavoriteFolders.countInFolder(moved, "f2"))
        assertEquals(
            inBoth.entries.first { it.threadId == "101" }.id,
            moved.entries.first { it.threadId == "101" }.id
        )

        val cleared = success(FavoriteFolders.assignThread(moved, "101", null, 50L, "new-entry"))
        assertNull(FavoriteFolders.folderIdOfThread(cleared, "101"))
        assertEquals("f2", FavoriteFolders.folderIdOfThread(cleared, "202"))
        assertEquals(1, cleared.entries.size)

        assertEquals(
            FavoriteFolders.Error.FOLDER_NOT_FOUND,
            failure(FavoriteFolders.assignThread(cleared, "303", "missing", 60L, "e3"))
        )
        assertEquals(
            FavoriteFolders.Error.INVALID_THREAD_ID,
            failure(FavoriteFolders.assignThread(cleared, "abc", "f1", 60L, "e4"))
        )
    }

    @Test
    fun filterMatchesByFolderAndTitleOrForumName() {
        val base = create(create(FavoriteFolderData(), "算法", "f1"), "生活", "f2")
        val data = assign(assign(base, "101", "f1"), "202", "f2")
        assertTrue(FavoriteFolders.matches(data, "101", "Java 并发", "Java吧", null, ""))
        assertTrue(FavoriteFolders.matches(data, "101", "Java 并发", "Java吧", "f1", ""))
        assertFalse(FavoriteFolders.matches(data, "202", "周末游记", "旅行吧", "f1", ""))
        assertTrue(FavoriteFolders.matches(data, "202", "周末游记", "旅行吧", "f2", "旅行"))
        assertTrue(FavoriteFolders.matches(data, "101", "Java 并发", "Java吧", null, "java"))
        assertTrue(FavoriteFolders.matches(data, "101", "Java 并发", "Java吧", null, "并发"))
        assertFalse(FavoriteFolders.matches(data, "101", "Java 并发", "Java吧", "f2", "并发"))
        assertFalse(FavoriteFolders.matches(data, "101", "Java 并发", "Java吧", null, "python"))
        assertTrue(FavoriteFolders.matches(data, "303", "未归类帖子", "吧", null, ""))
        assertFalse(FavoriteFolders.matches(data, "303", "未归类帖子", "吧", "f1", ""))
    }

    @Test
    fun encodeDecodeRoundTripAndMergeDeduplicates() {
        val base = create(create(FavoriteFolderData(), "A", "f1"), "B", "f2")
        val original = assign(assign(base, "101", "f1"), "202", "f2")
        val text = FavoriteFolders.encode(original)
        assertFalse(text.contains("bduss", ignoreCase = true))
        assertFalse(text.contains("cookie", ignoreCase = true))
        val decoded = success(FavoriteFolders.decode(text.toByteArray()))
        assertEquals(original, decoded)

        val first = FavoriteFolders.merge(original, decoded, 200L)
        assertEquals(0, first.addedFolders)
        assertEquals(0, first.addedEntries)
        assertEquals(original, first.data)

        val merged = FavoriteFolders.merge(FavoriteFolderData(), decoded, 200L)
        assertEquals(2, merged.addedFolders)
        assertEquals(2, merged.addedEntries)
        val mergedAgain = FavoriteFolders.merge(merged.data, decoded, 300L)
        assertEquals(0, mergedAgain.addedFolders)
        assertEquals(0, mergedAgain.addedEntries)
        assertEquals(merged.data, mergedAgain.data)

        val renamedIds = decoded.copy(
            folders = decoded.folders.map { it.copy(id = "other-${it.id}") },
            entries = decoded.entries.map { it.copy(id = "other-${it.id}", folderId = "other-${it.folderId}") },
        )
        val mergedByName = FavoriteFolders.merge(original, renamedIds, 400L)
        assertEquals(0, mergedByName.addedFolders)
        assertEquals(0, mergedByName.addedEntries)
        assertEquals(original, mergedByName.data)
    }

    @Test
    fun decodeRejectsInvalidBackups() {
        val wrongVersion = """{"version":2,"folders":[],"entries":[]}"""
        val blankName = """{"version":1,"folders":[{"id":"f1","name":"  "}],"entries":[]}"""
        val duplicateName = """{"version":1,"folders":[{"id":"f1","name":"A"},{"id":"f2","name":"a"}],"entries":[]}"""
        val invalidThread = """{"version":1,"folders":[{"id":"f1","name":"A"}],"entries":[{"id":"e1","folderId":"f1","threadId":"abc"}]}"""
        val orphanEntry = """{"version":1,"folders":[],"entries":[{"id":"e1","folderId":"f1","threadId":"101"}]}"""
        val duplicateThread = """{"version":1,"folders":[{"id":"f1","name":"A"},{"id":"f2","name":"B"}],"entries":[{"id":"e1","folderId":"f1","threadId":"101"},{"id":"e2","folderId":"f2","threadId":"101"}]}"""
        val duplicateEntryId = """{"version":1,"folders":[{"id":"f1","name":"A"},{"id":"f2","name":"B"}],"entries":[{"id":"e1","folderId":"f1","threadId":"101"},{"id":"e1","folderId":"f2","threadId":"202"}]}"""
        val unknownField = """{"version":1,"folders":[],"entries":[],"bduss":"secret"}"""
        listOf(
            wrongVersion,
            blankName,
            duplicateName,
            invalidThread,
            orphanEntry,
            duplicateThread,
            duplicateEntryId,
            unknownField,
        ).forEach { text ->
            assertTrue(
                "expected invalid: $text",
                FavoriteFolders.decode(text.toByteArray()) is FavoriteFolders.FolderResult.Failure
            )
        }
        assertTrue(FavoriteFolders.decode("not json".toByteArray()) is FavoriteFolders.FolderResult.Failure)
        assertTrue(
            FavoriteFolders.decode(ByteArray(FavoriteFolders.MAX_BACKUP_BYTES + 1))
                is FavoriteFolders.FolderResult.Failure
        )
        val tooManyFolders = buildString {
            append("{\"version\":1,\"folders\":[")
            repeat(FavoriteFolders.MAX_FOLDERS + 1) { index ->
                if (index > 0) append(',')
                append("{\"id\":\"f$index\",\"name\":\"n$index\"}")
            }
            append("],\"entries\":[]}")
        }
        assertTrue(
            FavoriteFolders.decode(tooManyFolders.toByteArray()) is FavoriteFolders.FolderResult.Failure
        )
    }

    private fun create(data: FavoriteFolderData, name: String, id: String): FavoriteFolderData =
        success(FavoriteFolders.createFolder(data, name, 1L, id))

    private fun assign(data: FavoriteFolderData, threadId: String, folderId: String?): FavoriteFolderData =
        success(FavoriteFolders.assignThread(data, threadId, folderId, 2L, "entry-$threadId"))

    private fun success(result: FavoriteFolders.FolderResult): FavoriteFolderData = when (result) {
        is FavoriteFolders.FolderResult.Success -> result.data
        is FavoriteFolders.FolderResult.Failure -> error("unexpected failure: ${result.error}")
    }

    private fun failure(result: FavoriteFolders.FolderResult): FavoriteFolders.Error = when (result) {
        is FavoriteFolders.FolderResult.Failure -> result.error
        is FavoriteFolders.FolderResult.Success -> error("unexpected success")
    }
}
