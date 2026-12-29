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

internal val BUILTIN_CHAT_SPAM_KEYWORDS: List<String> = listOf(
    "加微",
    "加v",
    "威信",
    "徽信",
    "扣扣",
    "裙聊",
    "进群",
    "领福利",
    "免费看",
    "高清资源",
    "同城约",
    "兼职日结",
    "刷单",
    "代练",
    "低价充值",
    "点击链接",
)

internal data class BuiltinKeywordMergeResult(
    val mergedText: String,
    val addedCount: Int,
)

internal fun mergeBuiltinChatKeywords(currentDraft: String): BuiltinKeywordMergeResult {
    val existing = currentDraft.lineSequence()
        .map(String::trim)
        .filter(String::isNotEmpty)
        .distinctBy { it.lowercase(Locale.ROOT) }
        .toMutableList()
    val seen = existing.map { it.lowercase(Locale.ROOT) }.toMutableSet()
    var added = 0
    for (keyword in BUILTIN_CHAT_SPAM_KEYWORDS) {
        if (existing.size >= CHAT_KEYWORD_MAX_COUNT) break
        if (seen.add(keyword.lowercase(Locale.ROOT))) {
            existing.add(keyword)
            added++
        }
    }
    return BuiltinKeywordMergeResult(
        mergedText = existing.joinToString("\n"),
        addedCount = added,
    )
}

internal fun isFilteredChatText(content: String, fromMe: Boolean, rules: BlockRules?, keywords: List<String>): Boolean =
    !fromMe && (rules?.keywordMatch(content) != null || keywords.any { content.contains(it, ignoreCase = true) })
