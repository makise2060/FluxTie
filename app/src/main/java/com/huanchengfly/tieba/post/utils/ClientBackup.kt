package com.huanchengfly.tieba.post.utils

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.models.ThreadHistoryInfoBean
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.models.database.Draft
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.ui.common.anim.KEY_REDUCED_MOTION
import com.huanchengfly.tieba.post.ui.common.REPLY_LEVEL_KEY
import com.huanchengfly.tieba.post.ui.common.ThreadFilterKind
import com.huanchengfly.tieba.post.ui.common.replyLevelChoices
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolderData
import com.huanchengfly.tieba.post.ui.page.threadstore.FavoriteFolders
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer

internal object ClientBackup {
    private const val BASE_VERSION = 1
    private const val FAVORITES_VERSION = 2
    private const val SETTINGS_ONLY_VERSION = 3
    private const val MAX_BYTES = 4 * 1024 * 1024
    const val DRAFT_LIMIT = 500
    const val HISTORY_LIMIT_PER_TYPE = 1_000
    private const val FORUM_LIMIT = 2_000
    private val json = Json { prettyPrint = true }
    private val booleanKeys = setOf(
        "use_seed_theme", "follow_system_night", "useDynamicColorTheme",
        "floatingBottomNav", "liftUpBottomBar", "status_bar_darker", "compact_feed_card",
        "auto_hide_bottom_bar", "hideExplore", "listSingle", "use_webview", "use_custom_tabs",
        "hideMedia", "imageDarkenWhenNightMode", "hideBlockedContent", "blockVideo", "showFollowedOnly",
        "collect_thread_see_lz", "collect_thread_desc_sort", "incognitoMode", "hideReply",
        "show_both_username_and_nickname", "show_hot_reply_badge", "hide_chat_entry",
        "postOrReplyWarning", "predictive_back", KEY_REDUCED_MOTION,
    ) + ThreadFilterKind.entries.map { it.preferenceKey }
    private val textChoices = mapOf(
        "dark_theme" to setOf("grey_dark", "amoled_dark"),
        "theme_scheme_variant" to setOf(
            "TonalSpot", "Neutral", "Vibrant", "Expressive", "Fidelity",
            "Content", "Monochrome", "Rainbow", "FruitSalad",
        ),
        "reply_send_interval_seconds" to setOf("0", "8", "15"),
        REPLY_LEVEL_KEY to replyLevelChoices.map(Int::toString).toSet(),
    )
    private val color = Regex("(?:#|0[xX])(?:[0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})")
    private val draftId = Regex("[a-fA-F0-9]{32}")

    @Serializable
    private data class FileContents(
        val version: Int,
        val settings: Map<String, JsonPrimitive>,
        val rules: JsonObject,
        val pinnedForums: List<String>,
        val drafts: List<DraftRecord> = emptyList(),
        val history: List<VisitRecord> = emptyList(),
        val favoriteFolders: JsonObject? = null,
    )

    @Serializable
    private data class DraftRecord(val key: String, val text: String)

    @Serializable
    private data class VisitRecord(
        val type: Int,
        val target: String,
        val title: String,
        val timestamp: Long,
        val count: Int,
        val position: Long? = null,
        val forumName: String? = null,
        val authorOnly: Boolean = false,
    )

    data class Data(
        val settings: Map<String, JsonPrimitive>,
        val rules: List<Block>,
        val pinnedForums: List<String>,
        val drafts: List<Draft>,
        val history: List<History>,
        val favoriteFolders: FavoriteFolderData?,
    )

    fun encode(
        preferences: Preferences,
        rules: List<Block>,
        pinnedForums: List<String>,
        drafts: List<Draft>,
        history: List<History>,
        favoriteFolders: FavoriteFolderData? = null,
        settingsOnly: Boolean = false,
    ): ByteArray {
        val settings = buildMap {
            preferences.asMap().forEach { (key, value) ->
                val primitive = when (value) {
                    is Boolean -> JsonPrimitive(value)
                    is Float -> JsonPrimitive(value)
                    is String -> JsonPrimitive(value)
                    else -> return@forEach
                }
                if (validSetting(key.name, primitive)) put(key.name, primitive)
            }
        }
        val file = FileContents(
            version = when {
                favoriteFolders != null -> FAVORITES_VERSION
                settingsOnly -> SETTINGS_ONLY_VERSION
                else -> BASE_VERSION
            },
            settings = settings,
            rules = Json.parseToJsonElement(BlockBackup.encode(rules.filter(Block::isValidRule)).decodeToString()).jsonObject,
            pinnedForums = pinnedForums.distinct().filter(::isPositiveId).take(FORUM_LIMIT),
            drafts = if (settingsOnly) emptyList() else {
                drafts.asSequence().map { DraftRecord(it.hash, it.content) }.filter(::validDraft).take(DRAFT_LIMIT).toList()
            },
            history = if (settingsOnly) emptyList() else {
                history.asSequence().map(::toVisit).filter(::validVisit).take(HISTORY_LIMIT_PER_TYPE * 2).toList()
            },
            favoriteFolders = favoriteFolders?.let {
                val encoded = FavoriteFolders.encode(it)
                decodeFavoriteFolders(encoded)
                Json.parseToJsonElement(encoded).jsonObject
            },
        )
        return json.encodeToString(file).encodeToByteArray().also { require(it.size <= MAX_BYTES) }
    }

    fun decode(input: InputStream): Data {
        val file = readContents(input)
        require(file.version == if (file.favoriteFolders == null) BASE_VERSION else FAVORITES_VERSION)
        return file.toData()
    }

    fun decodeSettingsOnly(input: InputStream): Data {
        val file = readContents(input)
        require(file.version == SETTINGS_ONLY_VERSION)
        require(file.drafts.isEmpty() && file.history.isEmpty() && file.favoriteFolders == null)
        return file.toData()
    }

    private fun readContents(input: InputStream): FileContents {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            require(bytes.size() + count <= MAX_BYTES)
            bytes.write(buffer, 0, count)
        }
        val text = Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes.toByteArray())).toString()
        val file = json.decodeFromString<FileContents>(text.removePrefix("﻿"))
        require(file.settings.all { (key, value) -> validSetting(key, value) })
        require(file.pinnedForums.size <= FORUM_LIMIT && file.pinnedForums.all(::isPositiveId))
        require(file.drafts.size <= DRAFT_LIMIT && file.drafts.all(::validDraft))
        require(file.history.size <= HISTORY_LIMIT_PER_TYPE * 2 && file.history.all(::validVisit))
        return file
    }

    private fun FileContents.toData(): Data {
        return Data(
            settings = settings,
            rules = BlockBackup.decode(rules.toString().byteInputStream()),
            pinnedForums = pinnedForums.distinct(),
            drafts = drafts.distinctBy { it.key }.map { Draft(hash = it.key, content = it.text) },
            history = history.map(::toHistory),
            favoriteFolders = favoriteFolders?.let { decodeFavoriteFolders(it.toString()) },
        )
    }

    private fun decodeFavoriteFolders(value: String): FavoriteFolderData {
        val result = FavoriteFolders.decode(value.encodeToByteArray())
        require(result is FavoriteFolders.FolderResult.Success)
        return result.data
    }

    fun applySettings(preferences: MutablePreferences, settings: Map<String, JsonPrimitive>) {
        require(settings.all { (key, value) -> validSetting(key, value) })
        settings.forEach { (key, value) ->
            when {
                key in booleanKeys -> preferences[booleanPreferencesKey(key)] = checkNotNull(value.booleanOrNull)
                key == "fontScale" -> preferences[floatPreferencesKey(key)] = checkNotNull(value.floatOrNull)
                else -> preferences[stringPreferencesKey(key)] = value.content
            }
        }
    }

    private fun validSetting(key: String, value: JsonPrimitive): Boolean = when {
        key in booleanKeys -> !value.isString && value.booleanOrNull != null
        key == "fontScale" -> !value.isString && (value.floatOrNull ?: 0f) in 0.5f..2f
        key == "custom_primary_color" -> value.isString && color.matches(value.content)
        key in textChoices -> value.isString && value.content in textChoices.getValue(key)
        else -> false
    }

    private fun validDraft(draft: DraftRecord): Boolean =
        draftId.matches(draft.key) && draft.text.isNotBlank() && draft.text.length <= 20_000

    private fun validVisit(visit: VisitRecord): Boolean =
        visit.title.length <= 2_000 && visit.timestamp >= 0L && visit.count >= 0 &&
            (visit.position == null || visit.position > 0L) && (visit.forumName?.length ?: 0) <= 128 &&
            when (visit.type) {
                HistoryUtil.TYPE_FORUM -> visit.target.isNotBlank() && visit.target.length <= 128
                HistoryUtil.TYPE_THREAD -> isPositiveId(visit.target)
                else -> false
            }

    private fun isPositiveId(value: String): Boolean = value.toLongOrNull()?.let { it > 0L && it.toString() == value } == true

    private fun toVisit(history: History): VisitRecord {
        val extra = if (history.type == HistoryUtil.TYPE_THREAD) {
            history.extras?.let { runCatching { Json.decodeFromString<ThreadHistoryInfoBean>(it) }.getOrNull() }
        } else null
        return VisitRecord(
            history.type, history.data, history.title, history.timestamp, history.count,
            position = extra?.pid?.toLongOrNull()?.takeIf { it > 0L },
            forumName = extra?.forumName,
            authorOnly = extra?.isSeeLz == true,
        )
    }

    private fun toHistory(visit: VisitRecord): History = History(
        type = visit.type,
        data = visit.target,
        title = visit.title,
        timestamp = visit.timestamp,
        count = visit.count,
        extras = if (visit.type == HistoryUtil.TYPE_THREAD) {
            Json.encodeToString(
                ThreadHistoryInfoBean(isSeeLz = visit.authorOnly, pid = visit.position?.toString(), forumName = visit.forumName),
            )
        } else null,
    )
}
