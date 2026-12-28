package com.huanchengfly.tieba.post.models.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.json.Json

@Entity(tableName = "block")
data class Block @JvmOverloads constructor(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: Int = 0,
    val type: Int = 0,
    val keywords: String? = null,
    val username: String? = null,
    val uid: String? = null,
    @ColumnInfo(name = "isregex") val isRegex: Boolean = false,
) {
    companion object {
        const val CATEGORY_BLACK_LIST = 10
        const val CATEGORY_WHITE_LIST = 11
        const val TYPE_KEYWORD = 0
        const val TYPE_USER = 1
        const val TYPE_FORUM = 2
        const val TYPE_FORUM_EXACT = 3

        fun Block.getKeywords(): List<String> = keywords?.let {
            runCatching { Json.decodeFromString<List<String>>(it) }.getOrNull()
        }.orEmpty()
    }
}
