package com.huanchengfly.tieba.post.ui.page.chat

import androidx.datastore.preferences.core.stringPreferencesKey
import com.huanchengfly.tieba.post.utils.BlockRules
import java.util.Locale

internal const val CHAT_KEYWORD_MAX_COUNT = 50
internal const val CHAT_KEYWORD_MAX_LENGTH = 80
internal const val CHAT_KEYWORD_INPUT_LIMIT = CHAT_KEYWORD_MAX_COUNT * (CHAT_KEYWORD_MAX_LENGTH + 2)

internal fun chatKeywordKey(uid: String) = stringPreferencesKey("chat_keywords_v1_$uid")

internal fun parseChatKeywords(input: String): List<String>? {
    if (input.length > CHAT_KEYWORD_INPUT_LIMIT) return null
    val keywords = input.lineSequence().map(String::trim).filter(String::isNotEmpty)
        .distinctBy { it.lowercase(Locale.ROOT) }.toList()
    return keywords.takeIf { entries ->
        entries.size <= CHAT_KEYWORD_MAX_COUNT && entries.all { it.length <= CHAT_KEYWORD_MAX_LENGTH }
    }
}

internal fun isFilteredChatText(content: String, fromMe: Boolean, rules: BlockRules?, keywords: List<String>): Boolean =
    !fromMe && (rules?.keywordMatch(content) != null || keywords.any { content.contains(it, ignoreCase = true) })
