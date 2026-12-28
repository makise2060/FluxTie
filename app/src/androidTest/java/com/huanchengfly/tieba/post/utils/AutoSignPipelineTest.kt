package com.huanchengfly.tieba.post.utils

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.snapshots.Snapshot
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.gson.Gson
import com.huanchengfly.tieba.post.api.interfaces.ITiebaApi
import com.huanchengfly.tieba.post.api.models.ForumGuideBean
import com.huanchengfly.tieba.post.api.models.GetForumListBean
import com.huanchengfly.tieba.post.api.models.SignResultBean
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.models.database.Account
import kotlinx.collections.immutable.PersistentMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException
import java.lang.reflect.Proxy
import java.util.Collections
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
class AutoSignPipelineTest {
    @Test
    fun firstOpenIsClaimedOncePerAccountAndNeverWhenDisabledOrLoggedOut() = runBlocking {
        withAccount { context, current, account ->
            val launches = mutableListOf<String>()
            val enqueue: (Context, String) -> Boolean = { _, uid -> launches.add(uid); true }
            AutoSignScheduler.onAppOpened(context, enqueue)
            AutoSignScheduler.onAppOpened(context, enqueue)
            assertEquals(listOf(account.uid), launches)
            assertEquals(AutoSignScheduler.todayDateKey(), context.dataStore.data.first()[AutoSignScheduler.attemptKey(account.uid)])
            current.value = account.copy(uid = account.uid + "-second")
            Snapshot.sendApplyNotifications()
            AutoSignScheduler.onAppOpened(context, enqueue)
            assertEquals(listOf(account.uid, account.uid + "-second"), launches)
            context.dataStore.edit { it[booleanPreferencesKey("auto_sign")] = false }
            current.value = account.copy(uid = account.uid + "-disabled")
            Snapshot.sendApplyNotifications()
            AutoSignScheduler.onAppOpened(context, enqueue)
            assertEquals(2, launches.size)
            assertNull(context.dataStore.data.first()[AutoSignScheduler.attemptKey(account.uid + "-disabled")])
            context.dataStore.edit { it[booleanPreferencesKey("auto_sign")] = true }
            current.value = null
            Snapshot.sendApplyNotifications()
            AutoSignScheduler.onAppOpened(context, enqueue)
            assertEquals(2, launches.size)
        }
    }

    @Test
    fun successfulBackgroundRunIncludesPreviouslySignedForumsAndPersistsCompletion() = runBlocking {
        withAccount { context, _, account ->
            val calls = AtomicInteger()
            val api = fakeApi(calls)
            assertTrue(OKSignCoordinator.executeSign(context, true, accountUid = account.uid, createSigner = { owner, target -> signer(owner, target, api) }))
            val snapshot = AutoSignDashboard.current(context, account.uid)
            assertEquals(3, snapshot.signed)
            assertEquals(0, snapshot.pending)
            assertEquals(0, snapshot.failed)
            assertTrue(snapshot.completed)
            assertEquals(2, calls.get())
            delay(120)
            val stored = Json.decodeFromString<AutoSignSnapshot>(checkNotNull(context.dataStore.data.first()[AutoSignDashboard.storageKey(account.uid)]))
            assertEquals(snapshot, stored)
            assertFalse(OKSignCoordinator.isRunning)
        }
    }

    @Test
    fun partialFailurePublishesEveryCountAndKeepsTheFailureDistinctFromPending() = runBlocking {
        withAccount { context, _, account -> coroutineScope {
            val calls = AtomicInteger()
            val api = fakeApi(calls, failLast = true)
            val snapshots = Collections.synchronizedList(mutableListOf<AutoSignSnapshot>())
            val observer = launch(start = CoroutineStart.UNDISPATCHED) { AutoSignDashboard.observe(context, account.uid).collect { snapshots.add(it) } }
            try {
                assertFalse(OKSignCoordinator.executeSign(context, true, accountUid = account.uid, createSigner = { owner, target -> signer(owner, target, api) }))
            } finally { observer.cancelAndJoin() }
            val snapshot = AutoSignDashboard.current(context, account.uid)
            assertEquals(AutoSignPhase.FINISHED, snapshot.phase)
            assertEquals(2, snapshot.signed)
            assertEquals(0, snapshot.pending)
            assertEquals(1, snapshot.failed)
            assertFalse(snapshot.completed)
            assertTrue(snapshots.any { it.phase == AutoSignPhase.RUNNING && it.signed == 1 && it.pending == 2 })
            assertEquals(2, calls.get())
            val stored = Json.decodeFromString<AutoSignSnapshot>(checkNotNull(context.dataStore.data.first()[AutoSignDashboard.storageKey(account.uid)]))
            assertEquals(snapshot, stored)
        } }
    }

    @Test
    fun switchingAccountsCancelsTheOwnerBeforeAnyFurtherForumIsSigned() = runBlocking {
        withAccount { context, current, account -> coroutineScope {
            val calls = AtomicInteger()
            val entered = CompletableDeferred<Unit>()
            val release = CompletableDeferred<Unit>()
            val api = fakeApi(calls, entered = entered, release = release)
            val work = async(Dispatchers.IO) { OKSignCoordinator.executeSign(context, true, accountUid = account.uid, createSigner = { owner, target -> signer(owner, target, api) }) }
            withTimeout(10_000) { entered.await() }
            current.value = account.copy(uid = account.uid + "-second")
            Snapshot.sendApplyNotifications()
            var cancelled = false
            try { withTimeout(10_000) { work.await() } } catch (_: CancellationException) { cancelled = true }
            assertTrue(cancelled)
            assertEquals(1, calls.get())
            val owner = AutoSignDashboard.current(context, account.uid)
            assertEquals(AutoSignPhase.INTERRUPTED, owner.phase)
            assertEquals(1, owner.signed)
            assertEquals(2, owner.pending)
            assertFalse(owner.isRunning)
            val next = AutoSignDashboard.current(context, account.uid + "-second")
            assertEquals(0, next.signed)
            assertEquals(0, next.failed)
        } }
    }

    private fun signer(context: Context, account: Account, api: ITiebaApi) =
        SingleAccountSigner(context, account, api, refreshAccount = { flowOf(it) })

    private fun fakeApi(calls: AtomicInteger, failLast: Boolean = false, entered: CompletableDeferred<Unit>? = null, release: CompletableDeferred<Unit>? = null): ITiebaApi {
        val list = Gson().fromJson("""{"level":"1","msign_step_num":"0","forum_info":[{"forum_id":"101","forum_name":"已签测试吧","is_sign_in":"1","user_level":"1"},{"forum_id":"102","forum_name":"待签测试甲","is_sign_in":"0","user_level":"1"},{"forum_id":"103","forum_name":"待签测试乙","is_sign_in":"0","user_level":"1"}]}""", GetForumListBean::class.java)
        val guide = ForumGuideBean(likeForum = listOf(
            ForumGuideBean.LikeForum(forumId = 101L, forumName = "已签测试吧", isSign = 1, levelId = 1),
            ForumGuideBean.LikeForum(forumId = 102L, forumName = "待签测试甲", isSign = 0, levelId = 1),
            ForumGuideBean.LikeForum(forumId = 103L, forumName = "待签测试乙", isSign = 0, levelId = 1),
        ))
        return Proxy.newProxyInstance(ITiebaApi::class.java.classLoader, arrayOf(ITiebaApi::class.java)) { _, method, arguments ->
            when (method.name) {
                "getForumListFlow" -> flowOf(list)
                "allForumGuideFlow" -> flowOf(guide)
                "signFlow" -> flow {
                    calls.incrementAndGet()
                    entered?.complete(Unit)
                    release?.await()
                    delay(90)
                    if (failLast && arguments?.firstOrNull().toString() == "103") throw IOException("模拟单吧签到异常")
                    emit(SignResultBean())
                }
                "toString" -> "AutoSignTestApi"
                else -> error("未预期的接口调用：" + method.name)
            }
        } as ITiebaApi
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun withAccount(test: suspend (Context, MutableState<Account?>, Account) -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        AccountUtil.awaitAccountsLoaded()
        val current = AccountUtil::class.java.getDeclaredField("mutableCurrentAccountState").apply { isAccessible = true }.get(AccountUtil) as MutableState<Account?>
        val original = current.value
        val account = Account(uid = "qa-sign-" + UUID.randomUUID(), name = "后台签到测试", tbs = "test-only")
        val preferences = context.dataStore.data.first()
        val autoKey = booleanPreferencesKey("auto_sign")
        val slowKey = booleanPreferencesKey("oksign_slow_mode")
        val blacklistKey = stringPreferencesKey("oksign_forum_blacklist")
        try {
            context.dataStore.edit { it[autoKey] = true; it[slowKey] = false; it[blacklistKey] = "" }
            current.value = account
            Snapshot.sendApplyNotifications()
            test(context, current, account)
        } finally {
            current.value = original
            Snapshot.sendApplyNotifications()
            val lock = AutoSignDashboard::class.java.getDeclaredField("persistenceMutex").apply { isAccessible = true }.get(AutoSignDashboard) as Mutex
            val live = AutoSignDashboard::class.java.getDeclaredField("live").apply { isAccessible = true }.get(AutoSignDashboard) as MutableStateFlow<PersistentMap<String, AutoSignSnapshot>>
            lock.withLock {
                val owned = listOf(account.uid, account.uid + "-second", account.uid + "-disabled")
                live.value = owned.fold(live.value) { values, uid -> values.remove(uid) }
                context.dataStore.edit { values ->
                    owned.forEach { uid -> values.remove(AutoSignDashboard.storageKey(uid)); values.remove(AutoSignScheduler.attemptKey(uid)) }
                    preferences[autoKey]?.let { values[autoKey] = it } ?: values.remove(autoKey)
                    preferences[slowKey]?.let { values[slowKey] = it } ?: values.remove(slowKey)
                    preferences[blacklistKey]?.let { values[blacklistKey] = it } ?: values.remove(blacklistKey)
                }
            }
        }
    }
}
