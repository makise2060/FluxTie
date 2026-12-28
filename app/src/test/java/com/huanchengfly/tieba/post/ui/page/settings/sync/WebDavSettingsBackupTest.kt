package com.huanchengfly.tieba.post.ui.page.settings.sync

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.models.database.Draft
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.utils.ClientBackup
import com.huanchengfly.tieba.post.utils.sameRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebDavSettingsBackupTest {
    private val compactKey = booleanPreferencesKey("compact_feed_card")
    private val credentialKey = stringPreferencesKey("BDUSS")
    private val secretColorKey = stringPreferencesKey("custom_primary_color")

    private val rule = Block(
        category = Block.CATEGORY_BLACK_LIST,
        type = Block.TYPE_KEYWORD,
        keywords = Json.encodeToString(listOf("屏蔽词")),
    )

    @Test
    fun backupContainsOnlyWhitelistedSettingsRulesAndPinnedForums() {
        val preferences = mutablePreferencesOf(
            compactKey to true,
            secretColorKey to "#FF3173FF",
            credentialKey to "bduss-secret-value",
            stringPreferencesKey("favorite_folders_v1_12345") to "account-folders",
            stringPreferencesKey("webdav_password") to "webdav-secret-value",
        )
        val prepared = WebDavSettingsBackup.encode(preferences, listOf(rule), listOf("123", "456", "123"))
        val text = prepared.payload.decodeToString()
        assertFalse("account-folders" in text)
        assertFalse("bduss-secret-value" in text)
        assertFalse("webdav-secret-value" in text)
        val decoded = WebDavSettingsBackup.decode(prepared.payload)
        assertEquals(setOf("compact_feed_card", "custom_primary_color"), decoded.settings.keys)
        assertEquals(1, decoded.rules.size)
        assertTrue(rule.sameRule(decoded.rules.single()))
        assertEquals(listOf("123", "456"), decoded.pinnedForums)
        assertEquals(2, prepared.summary.settings)

        val localOnly = ClientBackup.encode(
            preferences,
            listOf(rule),
            listOf("123"),
            listOf(Draft(hash = "a".repeat(32), content = "私密草稿")),
            listOf(History(type = 2, data = "999", title = "私密历史", timestamp = 1L, count = 1)),
        )
        assertTrue(runCatching { WebDavSettingsBackup.decode(localOnly) }.isFailure)
    }

    @Test
    fun decoderRejectsWrongVersionOrNonEmptyForbiddenSections() {
        val bytes = WebDavSettingsBackup.encode(mutablePreferencesOf(compactKey to false), listOf(rule), listOf("12")).payload
        val text = bytes.decodeToString()
        val parsed = Json.parseToJsonElement(text).let { it as kotlinx.serialization.json.JsonObject }
        assertFailure(WebDavError.INVALID_DOCUMENT) {
            WebDavSettingsBackup.decode(
                buildJsonObject {
                    parsed.forEach { (key, value) -> put(key, value) }
                    put("version", 1)
                }.toString().encodeToByteArray()
            )
        }
        assertFailure(WebDavError.INVALID_DOCUMENT) {
            WebDavSettingsBackup.decode(
                buildJsonObject {
                    parsed.forEach { (key, value) -> put(key, value) }
                    putJsonArray("drafts") {
                        add(buildJsonObject { put("key", "a".repeat(32)); put("text", "草稿") })
                    }
                }.toString().encodeToByteArray()
            )
        }
        assertFailure(WebDavError.INVALID_DOCUMENT) {
            WebDavSettingsBackup.decode(
                buildJsonObject {
                    parsed.forEach { (key, value) -> put(key, value) }
                    put("compact_feed_card", "false")
                }.toString().encodeToByteArray()
            )
        }
        assertFailure(WebDavError.INVALID_DOCUMENT) { WebDavSettingsBackup.decode(ByteArray(WEB_DAV_SETTINGS_MAX_BYTES + 1)) }
        assertFailure(WebDavError.INVALID_DOCUMENT) { WebDavSettingsBackup.decode("not json".encodeToByteArray()) }
    }

    @Test
    fun applyingSettingsKeepsCredentialsAndOtherLocalPreferencesUntouched() {
        val snapshot = WebDavSettingsBackup.decode(
            WebDavSettingsBackup.encode(mutablePreferencesOf(compactKey to true), listOf(rule), listOf("77")).payload,
        )
        val target = mutablePreferencesOf(compactKey to false, credentialKey to "keep-me")
        applyWebDavSettings(target, snapshot, currentUid = "100", expectedUid = "100")
        assertEquals(true, target[compactKey])
        assertEquals("keep-me", target[credentialKey])
        assertTrue(runCatching {
            applyWebDavSettings(target, snapshot, currentUid = "200", expectedUid = "100")
        }.isFailure)
    }

    @Test
    fun remoteBackupUsesConditionalWriteAndAtMostOneConflictRetry() = runBlocking {
        val payload = WebDavSettingsBackup.encode(mutablePreferencesOf(compactKey to true), emptyList(), emptyList()).payload
        val storeConditions = mutableListOf<WebDavRemoteFile>()
        var fetches = 0
        val transport = object : WebDavTransport {
            override suspend fun fetch(fileName: String, maxBytes: Int): WebDavRemoteFile {
                assertEquals(webDavFileName("101", WebDavCollection.SETTINGS), fileName)
                fetches++
                return WebDavRemoteFile(if (fetches == 1) null else "{}".encodeToByteArray(), "\"remote-v2\"")
            }

            override suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray) {
                storeConditions.add(previous)
                if (storeConditions.size == 1) throw WebDavException(WebDavError.CONFLICT)
            }
        }
        WebDavSettingsBackup.backup(transport, webDavFileName("101", WebDavCollection.SETTINGS), payload) {}
        assertEquals(2, fetches)
        assertEquals(2, storeConditions.size)
        assertNull(storeConditions[0].bytes)
        assertEquals("\"remote-v2\"", storeConditions[1].entityTag)

        val alwaysConflict = object : WebDavTransport {
            var conflictFetches = 0
            override suspend fun fetch(fileName: String, maxBytes: Int): WebDavRemoteFile {
                conflictFetches++
                return WebDavRemoteFile(null, null)
            }
            override suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray) {
                throw WebDavException(WebDavError.CONFLICT)
            }
        }
        val failure = runCatching {
            WebDavSettingsBackup.backup(alwaysConflict, webDavFileName("101", WebDavCollection.SETTINGS), payload) {}
        }.exceptionOrNull() as? WebDavException
        assertEquals(WebDavError.CONFLICT, failure?.failure)
        assertEquals(2, alwaysConflict.conflictFetches)

        val cancelledStore = object : WebDavTransport {
            var writes = 0
            override suspend fun fetch(fileName: String, maxBytes: Int) = WebDavRemoteFile(null, null)
            override suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray) { writes++ }
        }
        val cancelled = runCatching {
            WebDavSettingsBackup.backup(cancelledStore, webDavFileName("101", WebDavCollection.SETTINGS), payload) {
                throw CancellationException("cancelled")
            }
        }.exceptionOrNull()
        assertTrue(cancelled is CancellationException)
        assertEquals(0, cancelledStore.writes)
    }

    @Test
    fun fetchRejectsMissingBackupOrInvalidDocumentBeforeReturningSnapshot() = runBlocking {
        val missing = object : WebDavTransport {
            override suspend fun fetch(fileName: String, maxBytes: Int) = WebDavRemoteFile(null, null)
            override suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray) = Unit
        }
        assertFailure(WebDavError.REMOTE_BACKUP_MISSING) {
            WebDavSettingsBackup.fetch(missing, "settings.json") {}
        }
        val corrupt = object : WebDavTransport {
            override suspend fun fetch(fileName: String, maxBytes: Int) = WebDavRemoteFile("{\"version\":1}".encodeToByteArray(), null)
            override suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray) = Unit
        }
        assertFailure(WebDavError.INVALID_DOCUMENT) {
            WebDavSettingsBackup.fetch(corrupt, "settings.json") {}
        }
    }

    private inline fun assertFailure(reason: WebDavError, block: () -> Unit) {
        val error = runCatching(block).exceptionOrNull() as? WebDavException
        assertEquals(reason, error?.failure)
    }
}
