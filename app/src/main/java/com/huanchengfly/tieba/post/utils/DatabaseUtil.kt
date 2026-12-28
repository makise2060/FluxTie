package com.huanchengfly.tieba.post.utils

import androidx.room.withTransaction
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.database.AppDatabase
import com.huanchengfly.tieba.post.database.AppDatabaseEntryPoint
import com.huanchengfly.tieba.post.models.database.Account
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.models.database.Draft
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.models.database.ImMessage
import com.huanchengfly.tieba.post.models.database.ImSession
import com.huanchengfly.tieba.post.models.database.MemeEmoticon
import com.huanchengfly.tieba.post.models.database.SearchHistory
import com.huanchengfly.tieba.post.models.database.SearchPostHistory
import com.huanchengfly.tieba.post.models.database.TopForum
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.flow.Flow

object DatabaseUtil {
    private val appDatabase: AppDatabase by lazy {
        EntryPointAccessors.fromApplication(
            App.INSTANCE,
            AppDatabaseEntryPoint::class.java,
        ).appDatabase()
    }

    // ── Account ─────────────────────────────────────────────────
    suspend fun getAllAccounts(): List<Account> = appDatabase.accountDao().getAll()

    suspend fun getAccountById(id: Int): Account? = appDatabase.accountDao().getById(id)

    suspend fun getAccountByUid(uid: String): Account? = appDatabase.accountDao().getByUid(uid)

    suspend fun getAccountByBduss(bduss: String): Account? = appDatabase.accountDao().getByBduss(bduss)

    suspend fun upsertAccountByUid(account: Account) = appDatabase.accountDao().upsertByUid(account)

    suspend fun updateAccount(account: Account) = appDatabase.accountDao().update(account)

    suspend fun deleteAccount(account: Account) = appDatabase.accountDao().delete(account)

    // ── History ─────────────────────────────────────────────────
    suspend fun getAllHistory(): List<History> = appDatabase.historyDao().getAll()

    suspend fun getHistoryByType(
        type: Int,
        pageSize: Int = 100,
        offset: Int = 0,
        keyword: String = "",
    ): List<History> =
        if (keyword.isBlank()) {
            appDatabase.historyDao().getByType(type, pageSize, offset)
        } else {
            appDatabase.historyDao().getByTypeAndKeyword(type, keyword, pageSize, offset)
        }

    fun getHistoryFlowByType(type: Int, pageSize: Int = 100, offset: Int = 0): Flow<List<History>> =
        appDatabase.historyDao().getFlowByType(type, pageSize, offset)

    fun getHistoryDataFlowByType(type: Int): Flow<List<String>> =
        appDatabase.historyDao().getDataFlowByType(type)

    suspend fun upsertHistory(history: History) = appDatabase.historyDao().upsert(history)

    suspend fun deleteHistoryById(id: Long) = appDatabase.historyDao().deleteById(id)

    suspend fun deleteAllHistory() = appDatabase.historyDao().deleteAll()

    // ── Block ───────────────────────────────────────────────────
    suspend fun getAllBlocks(): List<Block> = appDatabase.blockDao().getAll()

    fun getAllBlocksFlow(): Flow<List<Block>> = appDatabase.blockDao().getAllFlow()

    suspend fun insertBlock(block: Block): Long = appDatabase.blockDao().insert(block)

    suspend fun insertBlocks(blocks: List<Block>): List<Long> = appDatabase.blockDao().insertAll(blocks)

    suspend fun deleteBlockById(id: Long) = appDatabase.blockDao().deleteById(id)

    // ── Draft ───────────────────────────────────────────────────
    suspend fun getDraft(hash: String): Draft? = appDatabase.draftDao().getByHash(hash)

    suspend fun saveDraft(hash: String, content: String) {
        appDatabase.draftDao().upsert(Draft(hash = hash, content = content))
    }

    suspend fun deleteDraft(hash: String) = appDatabase.draftDao().deleteByHash(hash)

    internal suspend fun getDraftsForBackup(limit: Int): List<Draft> = appDatabase.draftDao().getForBackup(limit)

    internal suspend fun restoreLocalData(
        pinnedForums: List<String>,
        drafts: List<Draft>,
        history: List<History>,
    ) = appDatabase.withTransaction {
        val topForums = appDatabase.topForumDao()
        val existingForums = topForums.getAll().mapTo(mutableSetOf()) { it.forumId }
        pinnedForums.forEach { forumId ->
            if (existingForums.add(forumId)) topForums.insertOrReplace(TopForum(forumId = forumId))
        }
        val draftDao = appDatabase.draftDao()
        drafts.forEach { draft ->
            if (draftDao.getByHash(draft.hash)?.content.isNullOrEmpty()) draftDao.upsert(draft)
        }
        val historyDao = appDatabase.historyDao()
        history.forEach { item ->
            val existing = historyDao.getByTarget(item.type, item.data)
            if (existing == null) {
                historyDao.insert(item)
            } else if (item.timestamp > existing.timestamp) {
                historyDao.update(existing.copy(timestamp = item.timestamp, count = maxOf(item.count, existing.count)))
            }
        }
    }

    // ── TopForum ────────────────────────────────────────────────
    suspend fun getTopForums(): List<TopForum> = appDatabase.topForumDao().getAll()

    suspend fun addTopForum(forumId: String) {
        appDatabase.topForumDao().insertOrReplace(TopForum(forumId = forumId))
    }

    suspend fun deleteTopForum(forumId: String) = appDatabase.topForumDao().deleteByForumId(forumId)

    // ── SearchHistory ───────────────────────────────────────────
    suspend fun getAllSearchHistories(): List<SearchHistory> = appDatabase.searchHistoryDao().getAll()

    suspend fun saveSearchHistory(content: String) {
        appDatabase.searchHistoryDao().upsert(SearchHistory(content = content))
    }

    suspend fun deleteSearchHistory(id: Long) = appDatabase.searchHistoryDao().deleteById(id)

    suspend fun clearSearchHistory() = appDatabase.searchHistoryDao().deleteAll()

    // ── SearchPostHistory ───────────────────────────────────────
    suspend fun getAllSearchPostHistories(): List<SearchPostHistory> = appDatabase.searchPostHistoryDao().getAll()

    suspend fun saveSearchPostHistory(content: String, forumName: String) {
        appDatabase.searchPostHistoryDao().upsert(
            SearchPostHistory(content = content, forumName = forumName)
        )
    }

    suspend fun deleteSearchPostHistory(id: Long) = appDatabase.searchPostHistoryDao().deleteById(id)

    suspend fun clearSearchPostHistory() = appDatabase.searchPostHistoryDao().deleteAll()

    // ── MemeEmoticon ────────────────────────────────────────────
    fun getMemeEmoticonFlow(uid: String): Flow<List<MemeEmoticon>> =
        appDatabase.memeEmoticonDao().getFlowByUid(uid)

    suspend fun getMemeEmoticons(uid: String): List<MemeEmoticon> =
        appDatabase.memeEmoticonDao().getByUid(uid)

    suspend fun getMemeEmoticons(uid: String, type: Int): List<MemeEmoticon> =
        appDatabase.memeEmoticonDao().getByUidAndType(uid, type)

    suspend fun upsertMemeEmoticon(item: MemeEmoticon) =
        appDatabase.memeEmoticonDao().insert(item)

    suspend fun upsertMemeEmoticons(items: List<MemeEmoticon>) =
        appDatabase.memeEmoticonDao().insertAll(items)

    suspend fun deleteMemeEmoticon(uid: String, picId: String, type: Int) =
        appDatabase.memeEmoticonDao().delete(uid, picId, type)

    suspend fun replaceMemeEmoticons(uid: String, items: List<MemeEmoticon>) =
        appDatabase.memeEmoticonDao().replaceAll(uid, items)

    // ── IM 私信 ─────────────────────────────────────────────────
    fun getImSessionFlow(uid: String): Flow<List<ImSession>> =
        appDatabase.imSessionDao().getFlowByUid(uid)

    fun getImUnreadCountFlow(uid: String): Flow<Int?> =
        appDatabase.imSessionDao().getUnreadCountFlow(uid)

    fun getImMessageFlow(uid: String, peerUid: Long): Flow<List<ImMessage>> =
        appDatabase.imMessageDao().getFlowByPeer(uid, peerUid)

    internal fun getImContactedPeers(uid: String): Flow<List<Long>> =
        appDatabase.imMessageDao().getContactedPeers(uid)

    suspend fun getImSession(uid: String, peerUid: Long): ImSession? =
        appDatabase.imSessionDao().getByPeerUid(uid, peerUid)

    suspend fun upsertImSession(session: ImSession) =
        appDatabase.imSessionDao().upsert(session)

    suspend fun clearImUnread(uid: String, peerUid: Long) =
        appDatabase.imSessionDao().clearUnread(uid, peerUid)

    suspend fun insertImMessages(messages: List<ImMessage>): List<Long> =
        appDatabase.imMessageDao().insertAll(messages)

    suspend fun getLatestImMessage(uid: String, peerUid: Long): ImMessage? =
        appDatabase.imMessageDao().getLatestByPeer(uid, peerUid)

    suspend fun getMaxImMsgIdByGroup(uid: String, groupId: Long): Long? =
        appDatabase.imMessageDao().getMaxMsgIdByGroup(uid, groupId)
}
