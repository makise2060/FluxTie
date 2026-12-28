package com.huanchengfly.tieba.post.utils

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.abstractText
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.models.database.Block.Companion.getKeywords

internal const val KEY_HIDE_BLOCKED_CONTENT = "hideBlockedContent"
internal val hideBlockedContentKey = booleanPreferencesKey(KEY_HIDE_BLOCKED_CONTENT)
private val forumBlockHintKey = booleanPreferencesKey("forum_block_hint_shown")

internal fun MutablePreferences.claimForumBlockHint(): Boolean {
    if (this[forumBlockHintKey] == true || this[hideBlockedContentKey] == true) return false
    this[forumBlockHintKey] = true
    return true
}

internal fun ThreadInfo.forumNameForBlock(): String = forumInfo?.name.orEmpty().ifBlank { forumName }

internal fun isForumDislikeReason(reason: String, forumName: String): Boolean {
    val name = forumName.trim()
    val label = reason.trim()
    if (name.isEmpty() || !label.startsWith("屏蔽")) return false
    val target = label.removePrefix("屏蔽").trimStart(' ', '：', ':')
        .filterNot { it in "「」『』“”\"【】" }.trim()
    return target == "此吧" || target == "该吧" || target == "这个吧" ||
        target.equals(name, ignoreCase = true) || target.equals(name + "吧", ignoreCase = true)
}

internal fun Block.isValidRule(): Boolean {
    if (category != Block.CATEGORY_BLACK_LIST && category != Block.CATEGORY_WHITE_LIST) return false
    if (type == Block.TYPE_USER) return !isRegex && (uid?.toLongOrNull()?.let { it > 0 } == true || !username.isNullOrBlank())
    if (type != Block.TYPE_KEYWORD && type != Block.TYPE_FORUM && type != Block.TYPE_FORUM_EXACT) return false
    if (type == Block.TYPE_FORUM_EXACT && isRegex) return false
    val expressions = getKeywords()
    return expressions.isNotEmpty() && expressions.all { expression ->
        expression.isNotBlank() && expression.length <= 512 && (!isRegex || validBlockRegex(expression))
    }
}

internal fun validBlockRegex(expression: String): Boolean = runCatching { Regex(expression) }.isSuccess

internal fun Block.sameRule(other: Block): Boolean {
    if (category != other.category || type != other.type || isRegex != other.isRegex) return false
    if (type == Block.TYPE_USER) {
        val ownId = uid?.toLongOrNull()?.takeIf { it > 0 }
        val otherId = other.uid?.toLongOrNull()?.takeIf { it > 0 }
        return if (ownId != null && otherId != null) ownId == otherId
        else !username.isNullOrBlank() && username == other.username
    }
    fun Block.expressions() = getKeywords().map {
        if (type == Block.TYPE_FORUM_EXACT || (type == Block.TYPE_FORUM && !isRegex)) it.trim().lowercase() else it
    }.toSet()
    return expressions() == other.expressions()
}

data class BlockMatch(val type: Int, val expression: String, val isRegex: Boolean)

class BlockRules internal constructor(val entries: List<Block>) {
    private class CompiledRule(val rule: Block) {
        private val expressions = rule.getKeywords().filter(String::isNotBlank).mapNotNull { expression ->
            val regex = if (rule.isRegex) runCatching { Regex(expression) }.getOrNull() ?: return@mapNotNull null
                else null
            expression to regex
        }

        fun textMatch(values: List<String>): BlockMatch? = expressions.firstOrNull { (expression, regex) ->
            values.any { value ->
                when {
                    regex != null -> regex.containsMatchIn(value)
                    rule.type == Block.TYPE_FORUM_EXACT -> value.trim().equals(expression.trim(), ignoreCase = true)
                    rule.type == Block.TYPE_FORUM -> value.contains(expression.trim(), ignoreCase = true)
                    else -> value.contains(expression)
                }
            }
        }?.let { (expression) -> BlockMatch(rule.type, expression, rule.isRegex) }

        fun userMatch(userId: Long, userName: String?): BlockMatch? {
            if (rule.isRegex) return null
            val ruleId = rule.uid?.toLongOrNull()?.takeIf { it > 0 }
            val matches = if (ruleId != null && userId > 0) ruleId == userId
                else !userName.isNullOrBlank() && userName == rule.username
            return if (matches) BlockMatch(rule.type, rule.username?.takeIf(String::isNotBlank) ?: rule.uid.orEmpty(), false) else null
        }
    }

    private val byCategory = entries.map(::CompiledRule).groupBy { it.rule.category }

    private inline fun match(predicate: (CompiledRule) -> BlockMatch?): BlockMatch? {
        if (byCategory[Block.CATEGORY_WHITE_LIST].orEmpty().any { predicate(it) != null }) return null
        return byCategory[Block.CATEGORY_BLACK_LIST].orEmpty().firstNotNullOfOrNull(predicate)
    }

    fun forumMatch(name: String): BlockMatch? {
        if (name.isBlank()) return null
        val values = listOf(name)
        return match { if (it.rule.type == Block.TYPE_FORUM || it.rule.type == Block.TYPE_FORUM_EXACT) it.textMatch(values) else null }
    }

    fun keywordMatch(vararg texts: String): BlockMatch? {
        val values = texts.filter(String::isNotBlank)
        return match { if (it.rule.type == Block.TYPE_KEYWORD) it.textMatch(values) else null }
    }

    fun userMatch(uid: Long, username: String?): BlockMatch? =
        match { if (it.rule.type == Block.TYPE_USER) it.userMatch(uid, username) else null }

    fun threadMatch(thread: ThreadInfo): BlockMatch? = keywordMatch(thread.title, thread.abstractText) ?: userMatch(
        thread.authorId.takeIf { it != 0L } ?: (thread.author?.id ?: -1L),
        thread.author?.let { it.name.ifEmpty { it.nameShow } },
    )
}
