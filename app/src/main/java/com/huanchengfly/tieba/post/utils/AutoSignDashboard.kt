package com.huanchengfly.tieba.post.utils

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import com.huanchengfly.tieba.post.dataStore
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Immutable
internal data class SignCounts(val signed: Int, val pending: Int, val failed: Int) {
    companion object {
        fun normalized(total: Int, signed: Int, failed: Int): SignCounts {
            val count = total.coerceAtLeast(0)
            val successes = signed.coerceIn(0, count)
            val failures = failed.coerceIn(0, count - successes)
            return SignCounts(successes, count - successes - failures, failures)
        }
    }
}

@Serializable
internal enum class AutoSignPhase { IDLE, WAITING, RUNNING, FINISHED, INTERRUPTED }

@Immutable
@Serializable
internal data class AutoSignSnapshot(
    val uid: String = "",
    val date: Int = 0,
    val signed: Int = 0,
    val pending: Int = 0,
    val failed: Int = 0,
    val phase: AutoSignPhase = AutoSignPhase.IDLE,
    val automatic: Boolean = true,
    val message: String = "",
) {
    val isRunning: Boolean get() = phase == AutoSignPhase.WAITING || phase == AutoSignPhase.RUNNING
    val completed: Boolean get() = phase == AutoSignPhase.FINISHED && pending == 0 && failed == 0 && message.isBlank()
    fun withCounts(counts: SignCounts): AutoSignSnapshot = copy(signed = counts.signed, pending = counts.pending, failed = counts.failed)
}

internal object AutoSignDashboard {
    private val json = Json { ignoreUnknownKeys = true }
    private val live = MutableStateFlow(persistentMapOf<String, AutoSignSnapshot>())
    private val persistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val persistenceMutex = Mutex()

    fun storageKey(uid: String) = stringPreferencesKey("auto_sign_status_" + uid)
    fun encode(snapshot: AutoSignSnapshot): String = json.encodeToString(snapshot)

    private fun decode(value: String?, uid: String, date: Int): AutoSignSnapshot =
        value?.let { runCatching { json.decodeFromString<AutoSignSnapshot>(it) }.getOrNull() }
            ?.takeIf { it.uid == uid && it.date == date && it.signed >= 0 && it.pending >= 0 && it.failed >= 0 }
            ?: AutoSignSnapshot(uid = uid, date = date)

    fun observe(context: Context, uid: String): Flow<AutoSignSnapshot> = context.dataStore.data
        .map { preferences -> decode(preferences[storageKey(uid)], uid, AutoSignScheduler.todayDateKey()) }
        .combine(live) { stored, current -> current[uid]?.takeIf { it.date == stored.date } ?: stored }

    suspend fun current(context: Context, uid: String): AutoSignSnapshot = observe(context, uid).first()

    suspend fun recordKnownCounts(context: Context, uid: String, counts: SignCounts) {
        val stored = current(context, uid)
        live.update { values ->
            val snapshot = values[uid]?.takeIf { it.date == stored.date } ?: stored
            when (snapshot.phase) {
                AutoSignPhase.IDLE -> values.put(uid, snapshot.withCounts(counts))
                AutoSignPhase.INTERRUPTED -> {
                    val current = SignCounts.normalized(counts.signed + counts.pending + counts.failed, counts.signed, snapshot.failed)
                    val recovered = snapshot.withCounts(current)
                    values.put(uid, if (current.pending == 0 && current.failed == 0) recovered.copy(phase = AutoSignPhase.FINISHED, message = "") else recovered)
                }
                else -> values
            }
        }
        persistCurrent(context, uid)
    }

    fun publish(snapshot: AutoSignSnapshot) {
        live.update { it.put(snapshot.uid, snapshot) }
    }

    fun publish(context: Context, snapshot: AutoSignSnapshot) {
        publish(snapshot)
        persistCurrent(context, snapshot.uid)
    }

    private fun persistCurrent(context: Context, uid: String) {
        val appContext = context.applicationContext
        persistenceScope.launch {
            persistenceMutex.withLock {
                val current = live.value[uid] ?: return@withLock
                runCatching { appContext.dataStore.edit { it[storageKey(uid)] = encode(current) } }
                    .onFailure { android.util.Log.w("AutoSignDashboard", "persist progress failed", it) }
            }
        }
    }

    suspend fun save(context: Context, snapshot: AutoSignSnapshot) {
        publish(snapshot)
        persistenceMutex.withLock { context.dataStore.edit { it[storageKey(snapshot.uid)] = encode(snapshot) } }
    }
}
