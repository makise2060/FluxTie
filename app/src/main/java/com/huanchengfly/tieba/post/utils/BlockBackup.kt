package com.huanchengfly.tieba.post.utils

import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.models.database.Block.Companion.getKeywords
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer

internal object BlockBackup {
    private const val VERSION = 1
    private const val MAX_BYTES = 512 * 1024
    private const val MAX_RULES = 2_000
    private val json = Json { prettyPrint = true }

    @Serializable
    private data class FileContents(val version: Int, val rules: List<Rule>)

    @Serializable
    private data class Rule(
        val category: Int,
        val type: Int,
        val expressions: List<String> = emptyList(),
        val username: String? = null,
        val userId: String? = null,
        val regex: Boolean = false,
    )

    fun encode(blocks: List<Block>): ByteArray {
        require(blocks.size <= MAX_RULES)
        val rules = blocks.map { block ->
            if (block.type == Block.TYPE_USER) {
                Rule(block.category, block.type, username = block.username, userId = block.uid)
            } else {
                Rule(block.category, block.type, block.getKeywords().filter(String::isNotBlank), regex = block.isRegex)
            }
        }
        return json.encodeToString(FileContents(VERSION, rules)).encodeToByteArray().also {
            require(it.size <= MAX_BYTES)
        }
    }

    fun decode(input: InputStream): List<Block> {
        val bytes = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            require(bytes.size() + read <= MAX_BYTES)
            bytes.write(buffer, 0, read)
        }
        val text = Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes.toByteArray())).toString()
        val backup = json.decodeFromString<FileContents>(text.removePrefix("﻿"))
        require(backup.version == VERSION && backup.rules.size <= MAX_RULES)
        return backup.rules.map { rule ->
            require(rule.expressions.size <= 64 && rule.username.orEmpty().length <= 512 && rule.userId.orEmpty().length <= 32)
            val block = if (rule.type == Block.TYPE_USER) {
                require(rule.expressions.isEmpty() && !rule.regex)
                Block(category = rule.category, type = rule.type, username = rule.username, uid = rule.userId)
            } else {
                require(rule.username == null && rule.userId == null)
                Block(
                    category = rule.category,
                    type = rule.type,
                    keywords = Json.encodeToString(rule.expressions),
                    isRegex = rule.regex,
                )
            }
            require(block.isValidRule())
            block
        }
    }
}
