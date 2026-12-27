package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.models.SignDataBean
import java.util.Locale

object SignForumFilter {
    fun parse(raw: String?): Set<String> = raw
        .orEmpty()
        .split(',', '，', ';', '；', '\n', '\r')
        .asSequence()
        .map(::normalize)
        .filter(String::isNotEmpty)
        .toCollection(linkedSetOf())

    fun encode(names: Collection<String>): String = names
        .asSequence()
        .map(::normalize)
        .filter(String::isNotEmpty)
        .distinct()
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it })
        .joinToString(",")

    fun filter(forums: List<SignDataBean>, blocked: Set<String>): List<SignDataBean> = forums
        .filterNot { normalize(it.forumName) in blocked }

    fun normalize(name: String): String = name.trim().lowercase(Locale.ROOT)
}
