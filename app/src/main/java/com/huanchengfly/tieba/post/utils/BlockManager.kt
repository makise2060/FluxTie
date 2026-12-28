package com.huanchengfly.tieba.post.utils

import android.database.SQLException
import com.huanchengfly.tieba.post.api.models.MessageListBean
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SubPostList
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.models.database.Block
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

enum class BlockAddResult { Added, AlreadyExists, Failed }

object BlockManager {
    private val mutex = Mutex()
    private val currentRules = MutableStateFlow<BlockRules?>(null)
    val rules = currentRules.asStateFlow()

    val blackList: List<Block>
        get() = currentRules.value?.entries.orEmpty().filter { it.category == Block.CATEGORY_BLACK_LIST }

    val whiteList: List<Block>
        get() = currentRules.value?.entries.orEmpty().filter { it.category == Block.CATEGORY_WHITE_LIST }

    private suspend fun initializedRules(): BlockRules =
        currentRules.value ?: BlockRules(DatabaseUtil.getAllBlocks()).also { currentRules.value = it }

    suspend fun init() {
        mutex.withLock { initializedRules() }
    }

    private suspend fun saveBlock(block: Block): Pair<Block, Boolean> {
        require(block.isValidRule())
        return mutex.withLock {
            withContext(NonCancellable) {
                val rules = initializedRules()
                val existing = rules.entries.firstOrNull { it.id != block.id && it.sameRule(block) }
                if (existing != null) return@withContext existing to false
                val id = DatabaseUtil.insertBlock(block)
                val saved = block.copy(id = id)
                currentRules.value = BlockRules(rules.entries.filterNot { it.id == id } + saved)
                saved to true
            }
        }
    }

    suspend fun addRule(block: Block): BlockAddResult = try {
        if (saveBlock(block).second) BlockAddResult.Added else BlockAddResult.AlreadyExists
    } catch (_: SQLException) {
        BlockAddResult.Failed
    } catch (_: IllegalArgumentException) {
        BlockAddResult.Failed
    }

    suspend fun blockForum(name: String): BlockAddResult = addRule(
        Block(
            category = Block.CATEGORY_BLACK_LIST,
            type = Block.TYPE_FORUM_EXACT,
            keywords = Json.encodeToString(listOf(name.trim())),
        )
    )

    suspend fun removeBlock(id: Long) {
        mutex.withLock {
            withContext(NonCancellable) {
                val rules = initializedRules()
                DatabaseUtil.deleteBlockById(id)
                currentRules.value = BlockRules(rules.entries.filterNot { it.id == id })
            }
        }
    }

    suspend fun mergeRules(incoming: List<Block>): Int = mutex.withLock {
        withContext(NonCancellable) {
            require(incoming.all(Block::isValidRule))
            val rules = initializedRules()
            val distinct = mutableListOf<Block>()
            for (block in incoming) {
                if (rules.entries.none { it.sameRule(block) } && distinct.none { it.sameRule(block) }) {
                    distinct += block.copy(id = 0L)
                }
            }
            if (distinct.isNotEmpty()) {
                val ids = DatabaseUtil.insertBlocks(distinct)
                currentRules.value = BlockRules(rules.entries + distinct.zip(ids) { rule, id -> rule.copy(id = id) })
            }
            distinct.size
        }
    }

    fun shouldBlock(content: String): Boolean = currentRules.value?.keywordMatch(content) != null

    fun shouldBlock(userId: Long = 0L, userName: String? = null): Boolean =
        currentRules.value?.userMatch(userId, userName) != null

    fun ThreadInfo.shouldBlock(): Boolean = currentRules.value?.threadMatch(this) != null

    fun Post.shouldBlock(): Boolean =
        shouldBlock(content.plainText) || shouldBlock(
            author_id.takeIf { it != 0L } ?: (author?.id ?: -1),
            author?.name?.ifEmpty { author.nameShow }
        )

    fun SubPostList.shouldBlock(): Boolean =
        shouldBlock(content.plainText) || shouldBlock(
            author_id.takeIf { it != 0L } ?: (author?.id ?: -1),
            author?.name?.ifEmpty { author.nameShow }
        )

    fun MessageListBean.MessageInfoBean.shouldBlock(): Boolean =
        shouldBlock(content.orEmpty()) || shouldBlock(
            this.replyer?.id?.toLongOrNull() ?: -1,
            this.replyer?.name?.ifEmpty { this.replyer.nameShow }
        )
}
