package com.huanchengfly.tieba.post.ui.page.settings.sync

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.ClientBackup
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.JsonPrimitive

internal const val WEB_DAV_SETTINGS_MAX_BYTES = 1024 * 1024

internal data class WebDavSettingsSnapshot(
    val settings: Map<String, JsonPrimitive>,
    val rules: List<Block>,
    val pinnedForums: List<String>,
) {
    val summary: WebDavSettingsSummary
        get() = WebDavSettingsSummary(settings.size, rules.size, pinnedForums.size)
}

internal data class WebDavSettingsSummary(val settings: Int, val rules: Int, val pinnedForums: Int)

internal data class WebDavPreparedBackup(val payload: ByteArray, val summary: WebDavSettingsSummary)

internal object WebDavSettingsBackup {
    fun encode(
        preferences: Preferences,
        rules: List<Block>,
        pinnedForums: List<String>,
    ): WebDavPreparedBackup {
        val bytes = try {
            ClientBackup.encode(
                preferences = preferences,
                rules = rules,
                pinnedForums = pinnedForums,
                drafts = emptyList(),
                history = emptyList(),
                favoriteFolders = null,
                settingsOnly = true,
            )
        } catch (error: IllegalArgumentException) {
            throw WebDavException(WebDavError.INVALID_DOCUMENT)
        }
        if (bytes.size > WEB_DAV_SETTINGS_MAX_BYTES) throw WebDavException(WebDavError.INVALID_DOCUMENT)
        val snapshot = decode(bytes)
        return WebDavPreparedBackup(bytes, snapshot.summary)
    }

    fun decode(bytes: ByteArray): WebDavSettingsSnapshot {
        if (bytes.isEmpty() || bytes.size > WEB_DAV_SETTINGS_MAX_BYTES) {
            throw WebDavException(WebDavError.INVALID_DOCUMENT)
        }
        val data = try {
            ClientBackup.decodeSettingsOnly(bytes.inputStream())
        } catch (error: Exception) {
            throw WebDavException(WebDavError.INVALID_DOCUMENT)
        }
        return WebDavSettingsSnapshot(data.settings, data.rules, data.pinnedForums)
    }

    suspend fun backup(
        transport: WebDavTransport,
        fileName: String,
        payload: ByteArray,
        checkTarget: suspend () -> Unit,
    ): Unit = webDavWithConflictRetry(canRetry = checkTarget) {
        currentCoroutineContext().ensureActive()
        checkTarget()
        val remote = transport.fetch(fileName, WEB_DAV_SETTINGS_MAX_BYTES)
        currentCoroutineContext().ensureActive()
        checkTarget()
        transport.store(fileName, remote, payload)
    }

    suspend fun fetch(transport: WebDavTransport, fileName: String, checkTarget: suspend () -> Unit): WebDavSettingsSnapshot {
        checkTarget()
        val remote = transport.fetch(fileName, WEB_DAV_SETTINGS_MAX_BYTES)
        checkTarget()
        val bytes = remote.bytes ?: throw WebDavException(WebDavError.REMOTE_BACKUP_MISSING)
        return decode(bytes)
    }
}

internal fun applyWebDavSettings(
    preferences: MutablePreferences,
    snapshot: WebDavSettingsSnapshot,
    currentUid: String?,
    expectedUid: String,
) {
    WebDavScope.requireSettingsOwner(expectedUid, currentUid)
    ClientBackup.applySettings(preferences, snapshot.settings)
}

internal suspend fun restoreWebDavSettingsLocal(
    context: android.content.Context,
    uid: String,
    snapshot: WebDavSettingsSnapshot,
    checkTarget: suspend () -> Unit,
) {
    checkTarget()
    WebDavScope.requireSettingsOwner(uid, AccountUtil.getUid())
    DatabaseUtil.restoreLocalData(snapshot.pinnedForums, emptyList(), emptyList())
    checkTarget()
    WebDavScope.requireSettingsOwner(uid, AccountUtil.getUid())
    BlockManager.mergeRules(snapshot.rules)
    checkTarget()
    WebDavScope.requireSettingsOwner(uid, AccountUtil.getUid())
    context.dataStore.edit {
        applyWebDavSettings(it, snapshot, AccountUtil.getUid(), uid)
    }
}
