package com.huanchengfly.tieba.post.utils

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.models.ThreadHistoryInfoBean
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.models.database.Draft
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolder
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolderData
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolderEntry
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClientBackupTest {
    @Test
    fun onlyAllowlistedSettingsAreExportedAndApplied() {
        val compact = booleanPreferencesKey("compact_feed_card")
        val credential = stringPreferencesKey("BDUSS")
        val preferences = mutablePreferencesOf(compact to true, credential to "example-account-secret")
        val file = ClientBackup.encode(preferences, emptyList(), emptyList(), emptyList(), emptyList())
        assertFalse(file.decodeToString().contains("example-account-secret"))
        val data = ClientBackup.decode(file.inputStream())
        assertEquals(setOf(compact.name), data.settings.keys)

        val target = mutablePreferencesOf(compact to false, credential to "target-secret")
        ClientBackup.applySettings(target, data.settings)
        assertEquals(true, target[compact])
        assertEquals("target-secret", target[credential])
    }

    @Test
    fun roundTripKeepsTargetsAndTextWithoutAttachedAvatarOrDatabaseIds() {
        val visit = History(
            id = 42, data = "701", type = HistoryUtil.TYPE_THREAD, title = "样例贴", timestamp = 2000, count = 2,
            avatar = "https://example.test/temporary-avatar",
            extras = Json.encodeToString(ThreadHistoryInfoBean(pid = "19", forumName = "示例", isSeeLz = true)),
        )
        val draft = Draft(id = 33, hash = "a".repeat(32), content = "草稿测试")
        val rule = Block(category = Block.CATEGORY_BLACK_LIST, type = Block.TYPE_FORUM_EXACT,
            keywords = Json.encodeToString(listOf("示例")))
        val file = ClientBackup.encode(mutablePreferencesOf(), listOf(rule), listOf("77", "77"), listOf(draft), listOf(visit))
        assertFalse(file.decodeToString().contains("temporary-avatar"))
        val data = ClientBackup.decode(file.inputStream())
        assertEquals(listOf("77"), data.pinnedForums)
        assertEquals(listOf(draft.copy(id = 0)), data.drafts)
        assertEquals(listOf(visit.copy(id = 0, avatar = null)), data.history)
        assertTrue(rule.sameRule(data.rules.single()))
    }

    @Test
    fun rejectsInvalidTypesUnknownFieldsInvalidTargetsAndOversize() {
        val base = """{"version":1,"settings":{},"rules":{"version":1,"rules":[]},"pinnedForums":[]}"""
        listOf(
            base.replace(""""settings":{}""", """"settings":{"compact_feed_card":"true"}"""),
            base.replace(""""settings":{}""", """"settings":{"auth_token":"fake"}"""),
            base.replace(""""pinnedForums":[]""", """"pinnedForums":["-1"]"""),
            base.replaceFirst(""""version":1""", """"version":2"""),
        ).forEach { input -> assertTrue(runCatching { ClientBackup.decode(input.byteInputStream()) }.isFailure) }
        assertTrue(runCatching { ClientBackup.decode(ByteArray(4 * 1024 * 1024 + 1).inputStream()) }.isFailure)
    }

    @Test
    fun favoriteFoldersRoundTripWithoutPersistingAccount() {
        val favorites = FavoriteFolderData(
            folders = listOf(FavoriteFolder(id = "folder", name = "备份分类", pinned = true)),
            entries = listOf(FavoriteFolderEntry(id = "entry", folderId = "folder", threadId = "701")),
        )
        val accountKey = stringPreferencesKey("favorite_folders_v1_12345678")
        val preferences = mutablePreferencesOf(accountKey to "another-account-state")
        val file = ClientBackup.encode(preferences, emptyList(), emptyList(), emptyList(), emptyList(), favorites)
        val text = file.decodeToString()
        assertFalse("12345678" in text)
        assertFalse("another-account-state" in text)
        assertEquals(favorites, ClientBackup.decode(file.inputStream()).favoriteFolders)
        assertTrue(runCatching { ClientBackup.decode(text.replace("701", "invalid").byteInputStream()) }.isFailure)
    }

    @Test
    fun legacyBackupOmitsFavoriteFolders() {
        val file = ClientBackup.encode(mutablePreferencesOf(), emptyList(), emptyList(), emptyList(), emptyList())
        assertFalse("favoriteFolders" in file.decodeToString())
        assertNull(ClientBackup.decode(file.inputStream()).favoriteFolders)
    }
}
