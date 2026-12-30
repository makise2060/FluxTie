package com.huanchengfly.tieba.post.ui.page.reply

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class RecentMemeEntry(
    val sharpText: String,
    val previewUrl: String,
    val pkgId: String = "",
    val picId: String = "",
    val width: Int = 0,
    val height: Int = 0,
)

@Serializable
data class MentionCandidate(
    val uid: Long = 0L,
    val name: String,
    val showName: String,
    val portrait: String = "",
    val intro: String = "",
) {
    val displayName: String get() = showName.ifBlank { name }
    val insertName: String get() = name.ifBlank { showName }
}

/**
 * 回复表情本地状态仓库：最近黄豆（16）、收藏黄豆（50）、最近云/商店表情（24）。
 * 持久化于 SharedPreferences，变化立即驱动 Compose 重组。
 */
internal object ReplyEmoticonStore {
    private const val PREF_NAME = "reply_emoticon_store"
    private const val KEY_RECENT_CLASSIC = "recent_classic"
    private const val KEY_FAV_CLASSIC = "fav_classic"
    private const val KEY_RECENT_MEMES = "recent_memes"
    private const val MAX_RECENT_CLASSIC = 16
    private const val MAX_FAV_CLASSIC = 50
    private const val MAX_RECENT_MEMES = 24
    private const val SEP = "\u001F"

    private val json = Json { ignoreUnknownKeys = true }
    @Volatile
    private var initialized = false
    private var prefs: SharedPreferences? = null

    private val _recentClassic = MutableStateFlow<List<String>>(emptyList())
    val recentClassic: StateFlow<List<String>> = _recentClassic.asStateFlow()

    private val _favoriteClassic = MutableStateFlow<List<String>>(emptyList())
    val favoriteClassic: StateFlow<List<String>> = _favoriteClassic.asStateFlow()

    private val _recentMemes = MutableStateFlow<List<RecentMemeEntry>>(emptyList())
    val recentMemes: StateFlow<List<RecentMemeEntry>> = _recentMemes.asStateFlow()

    fun ensureInit(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val sp = context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            prefs = sp
            _recentClassic.value = decodeList(sp.getString(KEY_RECENT_CLASSIC, null))
            _favoriteClassic.value = decodeList(sp.getString(KEY_FAV_CLASSIC, null))
            _recentMemes.value = decodeMemes(sp.getString(KEY_RECENT_MEMES, null))
            initialized = true
        }
    }

    fun recordClassic(context: Context, name: String) {
        if (name.isBlank()) return
        ensureInit(context)
        val updated = (listOf(name) + _recentClassic.value.filterNot { it == name }).take(MAX_RECENT_CLASSIC)
        _recentClassic.value = updated
        prefs?.edit()?.putString(KEY_RECENT_CLASSIC, updated.joinToString(SEP))?.apply()
    }

    fun toggleFavoriteClassic(context: Context, name: String): Boolean {
        if (name.isBlank()) return false
        ensureInit(context)
        val current = _favoriteClassic.value
        val added: Boolean
        val updated = if (name in current) {
            added = false
            current.filterNot { it == name }
        } else {
            added = true
            (listOf(name) + current).take(MAX_FAV_CLASSIC)
        }
        _favoriteClassic.value = updated
        prefs?.edit()?.putString(KEY_FAV_CLASSIC, updated.joinToString(SEP))?.apply()
        return added
    }

    fun recordMeme(context: Context, entry: RecentMemeEntry) {
        if (entry.sharpText.isBlank() || entry.previewUrl.isBlank()) return
        ensureInit(context)
        val updated = (listOf(entry) + _recentMemes.value.filterNot { it.sharpText == entry.sharpText })
            .take(MAX_RECENT_MEMES)
        _recentMemes.value = updated
        val encoded = runCatching { json.encodeToString(updated) }.getOrNull() ?: return
        prefs?.edit()?.putString(KEY_RECENT_MEMES, encoded)?.apply()
    }

    private fun decodeList(raw: String?): List<String> =
        if (raw.isNullOrBlank()) emptyList() else raw.split(SEP).filter { it.isNotBlank() }

    private fun decodeMemes(raw: String?): List<RecentMemeEntry> =
        if (raw.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<RecentMemeEntry>>(raw) }.getOrDefault(emptyList())
}

/**
 * 轻量内存缓存：记录当前浏览帖子的参与者列表，供回复面板 @人 时零延迟展示「本帖参与」。
 */
internal object ThreadParticipantsCache {
    private const val MAX_THREADS = 12
    private val map = LinkedHashMap<Long, List<MentionCandidate>>(MAX_THREADS, 0.75f, true)

    fun put(threadId: Long, participants: List<MentionCandidate>) {
        if (threadId <= 0L || participants.isEmpty()) return
        synchronized(map) {
            map[threadId] = participants
            while (map.size > MAX_THREADS) {
                val eldest = map.entries.firstOrNull()?.key ?: break
                map.remove(eldest)
            }
        }
    }

    fun get(threadId: Long): List<MentionCandidate> {
        if (threadId <= 0L) return emptyList()
        synchronized(map) {
            return map[threadId].orEmpty()
        }
    }
}
