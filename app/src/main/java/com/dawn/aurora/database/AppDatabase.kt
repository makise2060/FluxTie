package com.dawn.aurora.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.dawn.aurora.models.database.Account
import com.dawn.aurora.models.database.Block
import com.dawn.aurora.models.database.Draft
import com.dawn.aurora.models.database.History
import com.dawn.aurora.models.database.ImMessage
import com.dawn.aurora.models.database.ImSession
import com.dawn.aurora.models.database.MemeEmoticon
import com.dawn.aurora.models.database.SearchHistory
import com.dawn.aurora.models.database.SearchPostHistory
import com.dawn.aurora.models.database.TopForum
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Database(
    entities = [
        Account::class,
        Draft::class,
        History::class,
        Block::class,
        TopForum::class,
        SearchHistory::class,
        SearchPostHistory::class,
        MemeEmoticon::class,
        ImSession::class,
        ImMessage::class,
    ],
    version = 42,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun draftDao(): DraftDao
    abstract fun historyDao(): HistoryDao
    abstract fun blockDao(): BlockDao
    abstract fun topForumDao(): TopForumDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun searchPostHistoryDao(): SearchPostHistoryDao
    abstract fun memeEmoticonDao(): MemeEmoticonDao
    abstract fun imSessionDao(): ImSessionDao
    abstract fun imMessageDao(): ImMessageDao
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AppDatabaseEntryPoint {
    fun appDatabase(): AppDatabase
}
