package com.huanchengfly.tieba.post.ui.page.settings.sync

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import com.huanchengfly.tieba.post.utils.sameRule
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WebDavLocalBackupTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val fixtureProfile = WebDavProfile("https://backup.example.test/dav/", "fixture-user", "fixture-password", wifiOnly = false)

    @Test fun localConnectionIsEncryptedAndDoesNotOverwriteAccountProfiles() = runBlocking {
        val uid = "9700170001"
        val previousLocal = WebDavProfiles.read(context, WebDavScope.LOCAL)
        val previousAccount = WebDavProfiles.read(context, uid)
        val account = WebDavProfile("https://account.example.test/dav/", "account-user", "account-password")
        try {
            WebDavProfiles.write(context, uid, account)
            WebDavProfiles.write(context, WebDavScope.LOCAL, fixtureProfile)
            assertTrue(fixtureProfile.sameConfigurationAs(WebDavProfiles.read(context, WebDavScope.LOCAL)))
            assertTrue(account.sameConfigurationAs(WebDavProfiles.read(context, uid)))
            val encrypted = java.io.File(context.noBackupFilesDir, "webdav/profile-local").readBytes().decodeToString()
            assertFalse(encrypted.contains(fixtureProfile.password))
            assertFalse(encrypted.contains(fixtureProfile.address))
            WebDavProfiles.clear(context, WebDavScope.LOCAL)
            assertNull(WebDavProfiles.read(context, WebDavScope.LOCAL))
            assertTrue(account.sameConfigurationAs(WebDavProfiles.read(context, uid)))
        } finally {
            if (previousLocal == null) WebDavProfiles.clear(context, WebDavScope.LOCAL) else WebDavProfiles.write(context, WebDavScope.LOCAL, previousLocal)
            if (previousAccount == null) WebDavProfiles.clear(context, uid) else WebDavProfiles.write(context, uid, previousAccount)
        }
    }

    @Test fun signedOutSettingsAndRulesCompleteAConditionalHttpBackupAndLocalRestore() = runBlocking {
        AccountUtil.awaitAccountsLoaded()
        assertNull("测试不应登录或退出真实账号", AccountUtil.getUid())
        val key = booleanPreferencesKey("compact_feed_card")
        val secretKey = stringPreferencesKey("BDUSS")
        val previous = context.dataStore.data.first()
        val token = "webdav-local-" + UUID.randomUUID()
        val rule = Block(category = Block.CATEGORY_BLACK_LIST, type = Block.TYPE_KEYWORD, keywords = Json.encodeToString(listOf(token)))
        var remote: ByteArray? = null
        val requests = mutableListOf<Request>()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            requests.add(request)
            when (request.method) {
                "PROPFIND" -> request.reply(207, "<d:multistatus xmlns:d='DAV:'/>")
                "GET" -> {
                    assertEquals("fluxtie-local-settings-v1.json", request.url.pathSegments.last())
                    if (remote == null) request.reply(404) else request.reply(200, checkNotNull(remote).decodeToString(), "\"fixture-v1\"")
                }
                "PUT" -> {
                    assertEquals("*", request.header("If-None-Match"))
                    val buffer = okio.Buffer()
                    checkNotNull(request.body).writeTo(buffer)
                    remote = buffer.readByteArray()
                    request.reply(201)
                }
                else -> error("不允许其他服务请求")
            }
        }.build()
        val transport = { endpoint: WebDavEndpoint -> HttpWebDavTransport(endpoint, client) }
        try {
            BlockManager.addRule(rule)
            context.dataStore.edit { it[key] = true; it[secretKey] = "private-credential-" + token }
            WebDavSyncCoordinator.testConnection(context, WebDavScope.LOCAL, fixtureProfile, transport)
            assertEquals(WebDavStatus.Connected, WebDavSyncCoordinator.actions.value["local/connection"]?.result)
            WebDavSyncCoordinator.backupSettings(context, WebDavScope.LOCAL, fixtureProfile, transport)
            assertTrue(WebDavSyncCoordinator.actions.value["local/settings-backup"]?.result is WebDavStatus.SettingsBackedUp)
            val payload = checkNotNull(remote).decodeToString()
            assertTrue(payload.contains(token))
            assertFalse(payload.contains("private-credential-"))
            assertFalse(payload.contains(fixtureProfile.password))
            val snapshot = WebDavSyncCoordinator.loadSettingsForRestore(context, WebDavScope.LOCAL, fixtureProfile, transport)
            val savedRule = DatabaseUtil.getAllBlocks().first { it.sameRule(rule) }
            BlockManager.removeBlock(savedRule.id)
            context.dataStore.edit { it[key] = false }
            WebDavSyncCoordinator.restoreSettings(context, WebDavScope.LOCAL, fixtureProfile, snapshot)
            assertTrue(WebDavSyncCoordinator.actions.value["local/settings-restore"]?.result is WebDavStatus.SettingsRestored)
            assertEquals(true, context.dataStore.data.first()[key])
            assertTrue(DatabaseUtil.getAllBlocks().any { it.sameRule(rule) })
            assertEquals("private-credential-" + token, context.dataStore.data.first()[secretKey])
            assertEquals(listOf("PROPFIND", "GET", "PUT", "GET"), requests.map { it.method })
        } finally {
            DatabaseUtil.getAllBlocks().filter { it.sameRule(rule) }.forEach { BlockManager.removeBlock(it.id) }
            context.dataStore.edit { preferences ->
                previous[key]?.let { preferences[key] = it } ?: preferences.remove(key)
                previous[secretKey]?.let { preferences[secretKey] = it } ?: preferences.remove(secretKey)
            }
            WebDavSyncCoordinator.forgetStatus(WebDavScope.LOCAL)
        }
    }

    @Test fun signedOutAccountCollectionsAreRejectedBeforeAnyRemoteReadOrWrite() = runBlocking {
        AccountUtil.awaitAccountsLoaded()
        assertNull(AccountUtil.getUid())
        var calls = 0
        val transport = object : WebDavTransport {
            override suspend fun fetch(fileName: String, maxBytes: Int): WebDavRemoteFile { calls++; return WebDavRemoteFile(null, null) }
            override suspend fun store(fileName: String, previous: WebDavRemoteFile, payload: ByteArray) { calls++ }
        }
        val uid = "9700170002"
        WebDavSyncCoordinator.backupSettings(context, uid, fixtureProfile) { transport }
        assertEquals(WebDavStatus.Failed(WebDavError.ACCOUNT_CHANGED), WebDavSyncCoordinator.actions.value[uid + "/settings-backup"]?.result)
        val failure = runCatching { WebDavSyncCoordinator.loadSettingsForRestore(context, uid, fixtureProfile) { transport } }.exceptionOrNull()
        assertEquals(WebDavError.ACCOUNT_CHANGED, (failure as WebDavException).failure)
        WebDavSyncCoordinator.sync(context, WebDavScope.LOCAL)
        assertEquals(WebDavStatus.Failed(WebDavError.ACCOUNT_CHANGED), WebDavSyncCoordinator.statuses.value[WebDavScope.LOCAL])
        assertEquals(0, calls)
        WebDavSyncCoordinator.forgetStatus(WebDavScope.LOCAL)
    }

    private fun Request.reply(code: Int, body: String = "", tag: String? = null): Response = Response.Builder()
        .request(this).protocol(Protocol.HTTP_1_1).code(code).message("fixture").body(body.toResponseBody())
        .apply { tag?.let { header("ETag", it) } }.build()
}
