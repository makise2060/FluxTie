package com.huanchengfly.tieba.post.ui.page.settings.sync

import android.content.Context
import android.util.AtomicFile
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.ui.page.settings.meme.LocalStickerRepository
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolderRepository
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

internal sealed interface WebDavStatus {
    data object Syncing : WebDavStatus
    data object Complete : WebDavStatus
    data object Connected : WebDavStatus
    data class Partial(val failure: WebDavError) : WebDavStatus
    data class Failed(val failure: WebDavError) : WebDavStatus
    data class SettingsBackedUp(val summary: WebDavSettingsSummary) : WebDavStatus
    data class SettingsRestored(val summary: WebDavSettingsSummary) : WebDavStatus
}

internal data class WebDavActionState(
    val running: Boolean = false,
    val result: WebDavStatus? = null,
)

internal object WebDavSyncCoordinator {
    private val lock = Mutex()
    private val status = MutableStateFlow<Map<String, WebDavStatus>>(emptyMap())
    val statuses = status.asStateFlow()
    private val action = MutableStateFlow<Map<String, WebDavActionState>>(emptyMap())
    val actions = action.asStateFlow()
    private val lastSuccess = MutableStateFlow<Map<String, Long>>(emptyMap())
    val lastSyncTimes = lastSuccess.asStateFlow()

    suspend fun sync(context: Context, uid: String) = lock.withLock {
        status.update { it + (uid to WebDavStatus.Syncing) }
        val outcome = try {
            syncFavorites(context, uid)
        } catch (error: CancellationException) {
            status.update { current -> if (current[uid] == WebDavStatus.Syncing) current - uid else current }
            throw error
        } catch (error: WebDavException) {
            WebDavStatus.Failed(error.failure)
        } catch (_: Exception) {
            WebDavStatus.Failed(WebDavError.LOCAL_STORAGE)
        }
        status.update { it + (uid to outcome) }
    }

    fun forgetStatus(uid: String) {
        status.update { it - uid }
    }

    suspend fun testConnection(
        context: Context, uid: String, profile: WebDavProfile,
        transportFactory: (WebDavEndpoint) -> WebDavTransport = { HttpWebDavTransport(it) },
    ) {
        runAction(context, "$uid/connection", uid, profile.wifiOnly) { checkTarget ->
            val endpoint = profile.endpoint() ?: throw WebDavException(WebDavError.INVALID_CONFIGURATION)
            currentCoroutineContext().ensureActive()
            checkTarget()
            transportFactory(endpoint).checkConnection()
            currentCoroutineContext().ensureActive()
            checkTarget()
            WebDavStatus.Connected
        }
    }

    suspend fun backupSettings(
        context: Context, uid: String, profile: WebDavProfile,
        transportFactory: (WebDavEndpoint) -> WebDavTransport = { HttpWebDavTransport(it) },
    ) {
        runAction(context, "$uid/settings-backup", uid, profile.wifiOnly) { checkTarget ->
            checkTarget()
            val endpoint = profile.endpoint() ?: throw WebDavException(WebDavError.INVALID_CONFIGURATION)
            val (preferences, rules, pinnedForums) = withContext(Dispatchers.IO) {
                val prefs = context.dataStore.data.first()
                val blocks = DatabaseUtil.getAllBlocks()
                val pinned = DatabaseUtil.getTopForums().map { it.forumId }
                Triple(prefs, blocks, pinned)
            }
            currentCoroutineContext().ensureActive()
            val prepared = WebDavSettingsBackup.encode(preferences, rules, pinnedForums)
            val transport = transportFactory(endpoint)
            WebDavSettingsBackup.backup(
                transport,
                webDavFileName(uid, WebDavCollection.SETTINGS),
                prepared.payload,
                checkTarget,
            )
            WebDavStatus.SettingsBackedUp(prepared.summary)
        }
    }

    suspend fun loadSettingsForRestore(
        context: Context,
        uid: String,
        profile: WebDavProfile,
        transportFactory: (WebDavEndpoint) -> WebDavTransport = { HttpWebDavTransport(it) },
    ): WebDavSettingsSnapshot {
        val endpoint = profile.endpoint() ?: throw WebDavException(WebDavError.INVALID_CONFIGURATION)
        val checkTarget: suspend () -> Unit = {
            currentCoroutineContext().ensureActive()
            ensureTarget(context, uid, null, profile.wifiOnly)
        }
        return WebDavSettingsBackup.fetch(transportFactory(endpoint), webDavFileName(uid, WebDavCollection.SETTINGS), checkTarget)
    }

    suspend fun restoreSettings(
        context: Context,
        uid: String,
        profile: WebDavProfile,
        snapshot: WebDavSettingsSnapshot,
    ) {
        runAction(context, "$uid/settings-restore", uid, profile.wifiOnly) { checkTarget ->
            checkTarget()
            restoreWebDavSettingsLocal(context, uid, snapshot) {
                currentCoroutineContext().ensureActive()
                ensureTarget(context, uid, null, profile.wifiOnly)
            }
            WebDavStatus.SettingsRestored(snapshot.summary)
        }
    }

    private suspend fun runAction(
        context: Context,
        key: String,
        uid: String,
        wifiOnly: Boolean,
        block: suspend (checkTarget: suspend () -> Unit) -> WebDavStatus,
    ) {
        val checkTarget: suspend () -> Unit = {
            currentCoroutineContext().ensureActive()
            ensureTarget(context, uid, null, wifiOnly)
        }
        currentCoroutineContext().ensureActive()
        lock.withLock {
            action.update { it + (key to WebDavActionState(running = true, result = null)) }
            try {
                currentCoroutineContext().ensureActive()
            } catch (error: CancellationException) {
                action.update { current -> current - key }
                throw error
            }
            val result = try {
                block(checkTarget)
            } catch (error: CancellationException) {
                action.update { current ->
                    val existing = current[key]
                    if (existing?.running == true) current + (key to existing.copy(running = false)) else current
                }
                throw error
            } catch (error: WebDavException) {
                WebDavStatus.Failed(error.failure)
            } catch (error: IllegalStateException) {
                WebDavStatus.Failed(WebDavError.ACCOUNT_CHANGED)
            } catch (_: Exception) {
                WebDavStatus.Failed(WebDavError.LOCAL_STORAGE)
            }
            action.update { current ->
                val existing = current[key] ?: WebDavActionState()
                current + (key to existing.copy(running = false, result = result))
            }
        }
    }

    private fun ensureAccountOnly(uid: String) {
        if (AccountUtil.getUid() != uid) throw WebDavException(WebDavError.ACCOUNT_CHANGED)
    }

    private fun lastSyncFile(context: Context, uid: String): AtomicFile {
        require(uid.length in 1..24 && uid.all { it in '0'..'9' })
        return AtomicFile(File(context.noBackupFilesDir, "webdav/last-sync-$uid"))
    }

    private suspend fun recordLastSync(context: Context, uid: String) {
        val timestamp = System.currentTimeMillis()
        lastSuccess.update { it + (uid to timestamp) }
        withContext(Dispatchers.IO) {
            try {
                val file = lastSyncFile(context, uid)
                val stream = file.startWrite()
                try {
                    stream.write(timestamp.toString().encodeToByteArray())
                    file.finishWrite(stream)
                } catch (error: IOException) {
                    file.failWrite(stream)
                    throw error
                }
            } catch (_: IOException) {
                currentCoroutineContext().ensureActive()
            }
        }
    }

    fun readLastSync(context: Context, uid: String): Long? {
        val file = lastSyncFile(context, uid)
        if (!file.baseFile.exists()) return null
        return runCatching { file.readFully().decodeToString().trim().toLongOrNull()?.takeIf { it > 0L } }.getOrNull()
    }

    fun seedLastSync(uid: String, timestamp: Long) {
        if (timestamp <= 0L) return
        lastSuccess.update { current -> current + (uid to (current[uid] ?: timestamp)) }
    }

    private suspend fun syncFavorites(context: Context, uid: String): WebDavStatus {
        ensureAccountOnly(uid)
        val revision = WebDavProfiles.revisions.value
        val profile = WebDavProfiles.read(context, uid) ?: throw WebDavException(WebDavError.INVALID_CONFIGURATION)
        val endpoint = profile.endpoint() ?: throw WebDavException(WebDavError.INVALID_CONFIGURATION)
        val repository = FavoriteFolderRepository(context)
        val local = repository.dataFlow(uid).first()
        val transport = HttpWebDavTransport(endpoint)
        currentCoroutineContext().ensureActive()
        ensureTarget(context, uid, revision, profile.wifiOnly)
        val merged = FavoriteSync.sync(local, transport, webDavFileName(uid, WebDavCollection.FAVORITES)) {
            ensureTarget(context, uid, revision, profile.wifiOnly)
            true
        }
        currentCoroutineContext().ensureActive()
        repository.edit(uid) { latest ->
            ensureTarget(context, uid, revision, profile.wifiOnly)
            FavoriteSync.merge(latest, merged).takeIf { it != latest }?.also { FavoriteSync.checkedPayload(it) }
        }
        if (profile.syncStickers) {
            try {
                val stickers = LocalStickerRepository(context)
                val checkTarget = { ensureTarget(context, uid, revision, profile.wifiOnly) }
                checkTarget()
                val synced = StickerSync.sync(
                    stickers.current(uid), transport, webDavFileName(uid, WebDavCollection.STICKERS), stickers::validMedia, checkTarget,
                )
                currentCoroutineContext().ensureActive()
                stickers.merge(uid, synced) { checkTarget(); true }
            } catch (error: CancellationException) {
                throw error
            } catch (error: WebDavException) {
                if (error.failure == WebDavError.ACCOUNT_CHANGED || error.failure == WebDavError.WIFI_REQUIRED) throw error
                recordLastSync(context, uid)
                return WebDavStatus.Partial(error.failure)
            } catch (_: Exception) {
                currentCoroutineContext().ensureActive()
                recordLastSync(context, uid)
                return WebDavStatus.Partial(WebDavError.LOCAL_STORAGE)
            }
        }
        recordLastSync(context, uid)
        return WebDavStatus.Complete
    }

    private fun ensureTarget(context: Context, uid: String, revision: Long?, wifiOnly: Boolean) {
        WebDavScope.requireSettingsOwner(uid, AccountUtil.getUid())
        if (revision != null && revision != WebDavProfiles.revisions.value) {
            throw WebDavException(WebDavError.ACCOUNT_CHANGED)
        }
        if (wifiOnly) {
            val manager = context.getSystemService(ConnectivityManager::class.java)
            val capabilities = manager?.let { it.getNetworkCapabilities(it.activeNetwork) }
            if (capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) != true) {
                throw WebDavException(WebDavError.WIFI_REQUIRED)
            }
        }
    }
}

@OptIn(FlowPreview::class)
@Composable
internal fun WebDavAutomaticSync(lifecycle: Lifecycle) {
    val uid = LocalAccount.current?.uid ?: return
    val context = LocalContext.current.applicationContext
    LaunchedEffect(uid, lifecycle, context) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            WebDavProfiles.revisions.collectLatest {
                val profile = try {
                    WebDavProfiles.read(context, uid)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
                if (profile?.automatic == true) {
                    val favorites = FavoriteFolderRepository(context).dataFlow(uid)
                    val changes = if (profile.syncStickers) {
                        combine(favorites, LocalStickerRepository(context).dataFlow(uid)) { folders, stickers -> folders to stickers }
                    } else favorites
                    changes.debounce(120_000L).collect {
                        WebDavSyncCoordinator.sync(context, uid)
                    }
                }
            }
        }
    }
}
