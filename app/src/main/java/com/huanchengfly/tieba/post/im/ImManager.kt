package com.huanchengfly.tieba.post.im

import android.content.Context
import android.util.Log
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.GlobalEventFlow
import com.huanchengfly.tieba.post.models.database.Account
import com.huanchengfly.tieba.post.models.database.ImMessage
import com.huanchengfly.tieba.post.models.database.ImSession
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.CuidUtils
import com.huanchengfly.tieba.post.utils.DatabaseUtil
import com.huanchengfly.tieba.post.utils.UIDUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/** IM 整体可用状态（连接 + 鉴权） */
sealed interface ImStatus {
    data object Idle : ImStatus
    data object Connecting : ImStatus
    data object Ready : ImStatus
    data class Error(val throwable: Throwable) : ImStatus
}

/**
 * 私信（IM 长连接）业务编排：连接生命周期、鉴权、消息收发、已读、推送驱动的增量拉取与本地持久化。
 *
 * 一期范围：前台收发文本私信；App 启动即建连，无独立进程后台保活（二期）。
 * 协议要点（详见 docs 设计/私信功能调研）：
 * - 1v1 私信共用一个 priv 消息组（groupType=6），会话按对端 uid 划分视图；
 * - recordId = priv 组 lastMsgId * 100 + 1；
 * - 推送（CMD 202006）只带 groupId/msgId，需再按游标增量拉取（CMD 202003）。
 */
object ImManager {
    private const val TAG = "ImManager"
    private const val PREF_IM_CURSORS = "im_cursors"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val connection = ImConnection(scope)
    private val networkStatus by lazy { NetworkStatus(App.INSTANCE) }
    private val cursorPrefs by lazy {
        App.INSTANCE.getSharedPreferences(PREF_IM_CURSORS, Context.MODE_PRIVATE)
    }

    private val _imStatus = MutableStateFlow<ImStatus>(ImStatus.Idle)
    val imStatus: StateFlow<ImStatus> = _imStatus.asStateFlow()

    /** 1v1 私信所属的 priv 消息组 id（鉴权响应中 groupType=6 的组） */
    @Volatile
    private var privGid: Long = 0L

    /** 消息组本地拉取游标：groupId → 已拉取的最大 msgId */
    private val gid2LastMsgId = ConcurrentHashMap<Long, Long>()

    /** 每个对端最近一次发送使用的 recordId，保证短时间连发单调递增不撞号 */
    private val peer2LocalMsgId = ConcurrentHashMap<Long, Long>()

    @Volatile
    private var currentAccount: Account? = null

    /** 本账号数字 uid */
    @Volatile
    private var myUid: Long = 0L

    /** 本账号 uid 字符串（Room 隔离键） */
    @Volatile
    private var accountUid: String = ""

    private var monitorJob: Job? = null

    private var accountEventJob: Job? = null

    private var networkEventJob: Job? = null

    private var accountsLoadedJob: Job? = null

    /** App 启动钩子：有登录态则启动（幂等），并跟随切号/退出重启或停止连接 */
    fun onAppStart() {
        AccountUtil.getLoginInfo()?.let { start(it) }
        // 登录态冷启动的账号改为后台加载：加载完成后再启动一次（start 对同账号幂等）
        if (accountsLoadedJob?.isActive != true) {
            accountsLoadedJob = scope.launch {
                AccountUtil.accountsLoaded.collect { loaded ->
                    if (loaded) AccountUtil.getLoginInfo()?.let { start(it) }
                }
            }
        }
        if (networkEventJob?.isActive != true) {
            networkEventJob = scope.launch {
                var wasOnline = networkStatus.online.value
                networkStatus.online.collect { online ->
                    if (online && !wasOnline && accountUid.isNotEmpty()) {
                        // 网络恢复主动打断旧会话，让保活循环立即重连，而不是等退避结束
                        Log.i(TAG, "网络恢复，立即重连 IM")
                        connection.close()
                    }
                    wasOnline = online
                }
            }
        }
        if (accountEventJob?.isActive != true) {
            accountEventJob = scope.launch {
                GlobalEventFlow.filterIsInstance<GlobalEvent.AccountSwitched>().collect {
                    val account = AccountUtil.getLoginInfo()
                    if (account != null) start(account) else stop()
                }
            }
        }
    }

    /** 登录/切号后调用；同账号重复调用幂等 */
    fun start(account: Account) {
        if (accountUid == account.uid && monitorJob?.isActive == true) return
        if (account.bduss.isEmpty()) {
            Log.w(TAG, "账号缺少 BDUSS，私信长连接不可用")
            _imStatus.value = ImStatus.Error(IllegalStateException("账号登录态无效"))
            return
        }
        stop()
        currentAccount = account
        accountUid = account.uid
        myUid = account.uid.toLongOrNull() ?: 0L
        monitorJob = scope.launch { monitorLoop(account) }
    }

    /** 主动触发重连（UI 手动重试 / 下拉刷新在断连态时调用） */
    fun reconnect() {
        val account = currentAccount ?: AccountUtil.getLoginInfo() ?: return
        stop()
        start(account)
    }

    /** 主动停止：同时断开旧连接，唤醒可能正在等待网络恢复的保活循环 */
    fun stop() {
        monitorJob?.cancel()
        monitorJob = null
        currentAccount = null
        accountUid = ""
        myUid = 0L
        connection.close()
        privGid = 0L
        gid2LastMsgId.clear()
        peer2LocalMsgId.clear()
        _imStatus.value = ImStatus.Idle
    }

    /**
     * 连接保活循环：connect → 鉴权 → 收推送，断开后指数退避重连。
     */
    private suspend fun monitorLoop(account: Account) {
        var backoff = ImConstants.RECONNECT_BASE_DELAY_MS
        while (currentCoroutineContext().isActive) {
            try {
                if (!networkStatus.online.value) {
                    _imStatus.value = ImStatus.Idle
                    // 离线时不重试握手，等待 NetworkCallback 恢复信号
                    networkStatus.online.first { it }
                }
                _imStatus.value = ImStatus.Connecting
                connection.connect()
                auth(account)
                _imStatus.value = ImStatus.Ready
                backoff = ImConstants.RECONNECT_BASE_DELAY_MS
                // 推送与「会话结束」并行等待：SharedFlow 不会自行结束，断线必须靠 sessionEnd 感知
                coroutineScope {
                    launch { connection.pushFlow.collect { frame -> onPush(frame) } }
                    connection.awaitSessionEnd()
                }
                Log.i(TAG, "IM 连接已断开，准备重连")
                _imStatus.value = ImStatus.Error(IllegalStateException("IM 连接已断开"))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "IM 连接异常：${e.message}")
                _imStatus.value = ImStatus.Error(e)
            }
            connection.close()
            delay(backoff)
            backoff = minOf(backoff * 2, ImConstants.RECONNECT_MAX_DELAY_MS)
        }
    }

    private fun cursorKey(uid: String, gid: Long): String = "${uid}_$gid"

    private fun loadSavedCursor(uid: String, gid: Long): Long =
        cursorPrefs.getLong(cursorKey(uid, gid), 0L)

    private fun saveCursor(uid: String, gid: Long, msgId: Long) {
        if (uid.isEmpty() || gid <= 0L || msgId <= 0L) return
        val key = cursorKey(uid, gid)
        if (msgId > cursorPrefs.getLong(key, 0L)) {
            cursorPrefs.edit().putLong(key, msgId).apply()
        }
    }

    /** CMD 1001 上线鉴权：上报密钥换取消息组列表，初始化游标并自动补拉离线/历史消息 */
    private suspend fun auth(account: Account) {
        val secKey = connection.newSessionKey()
        val body = connection.request(
            ImConstants.CMD_UPDATE_CLIENT_INFO,
            ImApi.buildUpdateClientInfo(
                bduss = account.bduss,
                stoken = account.sToken,
                // IM 的 cuid 用官方形态 baidutiebaapp{uuid}；session/device 里再带 cuid_galaxy2
                cuid = UIDUtil.newCUID,
                cuidGalaxy2 = CuidUtils.getNewCuid(),
                secKey = secKey,
            ),
            encrypt = false,
        )
        val authResult = ImApi.parseUpdateClientInfo(body)
        if (authResult.userId > 0L) {
            myUid = authResult.userId
        }
        val groups = authResult.groups
        privGid = groups.firstOrNull { it.groupType == ImConstants.GROUP_TYPE_PRIVATE_MSG }?.groupId ?: 0L

        val gidsToPull = mutableListOf<Pair<Long, Long>>()
        for (group in groups) {
            val savedCursor = loadSavedCursor(account.uid, group.groupId)
            val dbMaxMsgId = DatabaseUtil.getMaxImMsgIdByGroup(account.uid, group.groupId) ?: 0L
            val localCursor = maxOf(savedCursor, dbMaxMsgId)
            if (group.groupType == ImConstants.GROUP_TYPE_PRIVATE_MSG && group.lastMsgId > localCursor) {
                // 保留本地游标，立即拉取离线或首次同步窗口消息，而不是直接覆盖跳过
                gid2LastMsgId[group.groupId] = localCursor
                gidsToPull += group.groupId to group.lastMsgId
            } else {
                val effective = maxOf(localCursor, group.lastMsgId)
                gid2LastMsgId[group.groupId] = effective
                saveCursor(account.uid, group.groupId, effective)
            }
        }
        Log.i(TAG, "IM 鉴权成功：myUid=$myUid, privGid=$privGid, groups=${groups.size}, pendingPull=${gidsToPull.size}")

        if (gidsToPull.isNotEmpty()) {
            runCatching {
                pullMessages(gidsToPull.map { it.first })
            }.onFailure {
                Log.w(TAG, "鉴权后初始增量拉取失败", it)
            }
            // 拉取完成后若服务端最新 lastMsgId 更高（例如窗口外旧消息），推进游标避免每次重启重复拉空
            for ((gid, serverLastMsgId) in gidsToPull) {
                val merged = maxOf(gid2LastMsgId[gid] ?: 0L, serverLastMsgId)
                gid2LastMsgId[gid] = merged
                saveCursor(account.uid, gid, merged)
            }
        }
    }

    /** 服务端推送（CMD 202006）：按 groupType 过滤私信推送并触发增量拉取 */
    private suspend fun onPush(frame: ImFrame.Frame) {
        val notifies = try {
            ImApi.parsePushNotify(frame.payload)
        } catch (e: Exception) {
            Log.w(TAG, "推送解析失败", e)
            return
        }
        val gids = notifies
            .filter { it.third == ImConstants.GROUP_TYPE_PRIVATE_MSG }
            .map { it.first }
            .distinct()
        if (gids.isEmpty()) return
        if (privGid == 0L) {
            privGid = gids.first()
        }
        runCatching { pullMessages(gids) }
            .onFailure { Log.w(TAG, "推送拉取失败", it) }
    }

    /**
     * 按游标增量拉取并持久化（推送驱动 / 聊天页主动刷新共用）。
     */
    suspend fun pullMessages(groupIds: List<Long> = listOfNotNull(privGid.takeIf { it > 0L })) {
        if (accountUid.isEmpty() || groupIds.isEmpty()) return
        val pairs = groupIds.map { it to (gid2LastMsgId[it] ?: 0L) }
        val body = connection.request(ImConstants.CMD_GET_GROUP_MSG, ImApi.buildGetGroupMsg(UIDUtil.newCUID, pairs))
        persistPull(ImApi.parseGetGroupMsg(body))
    }

    private suspend fun persistPull(results: List<ImPullResult>) {
        for (result in results) {
            // 服务端未回组信息时按 1v1 私信默认组归属，避免落到 gid=0
            val gid = result.groupId.takeIf { it > 0L } ?: privGid
            var maxMsgId = gid2LastMsgId[gid] ?: 0L
            for (msg in result.messages) {
                maxMsgId = maxOf(maxMsgId, msg.msgId)
                val isMine = msg.fromUid == myUid
                when {
                    msg.msgType == ImConstants.MSG_TYPE_READED -> {
                        // 对端已读回执：更新我方消息的已读游标，不入消息表
                        if (!isMine) {
                            val peer = msg.fromUid
                            DatabaseUtil.getImSession(accountUid, peer)?.let { session ->
                                if (msg.msgId > session.peerReadMsgId) {
                                    DatabaseUtil.upsertImSession(session.copy(peerReadMsgId = msg.msgId))
                                }
                            }
                        }
                    }

                    msg.msgType == ImConstants.MSG_TYPE_TEXT || ImRichMessages.kindOf(msg.msgType) != null -> {
                        val peerUid = if (isMine) msg.toUid else msg.fromUid
                        if (peerUid <= 0L) {
                            Log.w(TAG, "消息缺少归属会话（toUid 推断失败），msgId=${msg.msgId}")
                            continue
                        }
                        val rawContent = if (msg.msgType == ImConstants.MSG_TYPE_TEXT) msg.content
                            else msg.content.takeIf { it.length <= ImRichMessages.MAX_PAYLOAD_CHARS }.orEmpty()
                        val richContent = ImRichMessages.decode(msg.msgType, rawContent)
                        val preview = richContent?.let { content ->
                            content.searchable.take(200).ifEmpty { App.INSTANCE.getString(content.kind.label) }
                        } ?: rawContent
                        // 重复投递（IGNORE 命中）不算新消息，避免未读重复累加
                        val inserted = DatabaseUtil.insertImMessages(
                            listOf(
                                ImMessage(
                                    uid = accountUid,
                                    peerUid = peerUid,
                                    groupId = gid,
                                    msgId = msg.msgId,
                                    msgType = msg.msgType,
                                    content = rawContent,
                                    createTime = msg.createTime,
                                    fromUid = msg.fromUid,
                                    isMine = isMine,
                                )
                            )
                        )
                        val isNew = inserted.any { it != -1L }
                        val peerNameFromMsg = if (isMine) "" else msg.fromName
                        val peerPortraitFromMsg = if (isMine) "" else msg.fromPortrait
                        DatabaseUtil.getImSession(accountUid, peerUid)?.let { session ->
                            val isNewerOrSame = msg.msgId >= session.lastMsgId
                            DatabaseUtil.upsertImSession(
                                session.copy(
                                    peerName = peerNameFromMsg.ifEmpty { session.peerName },
                                    peerPortrait = peerPortraitFromMsg.ifEmpty { session.peerPortrait },
                                    lastMsgId = maxOf(session.lastMsgId, msg.msgId),
                                    lastMsgTime = maxOf(session.lastMsgTime, msg.createTime),
                                    lastMsgPreview = if (isNewerOrSame) preview else session.lastMsgPreview,
                                    lastMsgFromMe = if (isNewerOrSame) isMine else session.lastMsgFromMe,
                                    unreadCount = if (isMine || !isNew) session.unreadCount else session.unreadCount + 1,
                                )
                            )
                        } ?: DatabaseUtil.upsertImSession(
                            ImSession(
                                uid = accountUid,
                                peerUid = peerUid,
                                peerName = peerNameFromMsg,
                                peerPortrait = peerPortraitFromMsg,
                                lastMsgId = msg.msgId,
                                lastMsgTime = msg.createTime,
                                lastMsgPreview = preview,
                                lastMsgFromMe = isMine,
                                unreadCount = if (isMine || !isNew) 0 else 1,
                            )
                        )
                    }

                }
            }
            gid2LastMsgId[gid] = maxMsgId
            saveCursor(accountUid, gid, maxMsgId)
        }
    }

    /**
     * 发送文本私信。返回服务端分配的 msgId；被屏蔽时抛 [ImException]。
     */
    suspend fun sendMessage(toUid: Long, content: String): Long {
        check(_imStatus.value == ImStatus.Ready) { "私信服务未连接" }
        check(privGid > 0L) { "私信会话未初始化" }
        val baseMsgId = gid2LastMsgId[privGid] ?: 0L
        val recordId = maxOf(peer2LocalMsgId[toUid] ?: 0L, baseMsgId * 100) + 1
        peer2LocalMsgId[toUid] = recordId
        val body = connection.request(
            ImConstants.CMD_COMMIT_PERSONAL_MSG,
            ImApi.buildCommitPersonalMsg(toUid, content, recordId),
        )
        val msgId = ImApi.parseCommitPersonalMsg(body)
        val createTime = System.currentTimeMillis() / 1000
        if (msgId <= 0L) {
            // 服务端未回消息 id：不写本地（避免 msgId=0 撞唯一索引或留下幽灵气泡），下次拉取会带回
            Log.w(TAG, "发送成功但未返回 msgId，跳过本地落库")
            return msgId
        }
        val nextCursor = maxOf(gid2LastMsgId[privGid] ?: 0L, msgId)
        gid2LastMsgId[privGid] = nextCursor
        saveCursor(accountUid, privGid, nextCursor)
        // 本地落库（乐观）：响应成功即视为已发出
        DatabaseUtil.insertImMessages(
            listOf(
                ImMessage(
                    uid = accountUid,
                    peerUid = toUid,
                    groupId = privGid,
                    msgId = msgId,
                    msgType = ImConstants.MSG_TYPE_TEXT,
                    content = content,
                    createTime = createTime,
                    fromUid = myUid,
                    isMine = true,
                )
            )
        )
        DatabaseUtil.getImSession(accountUid, toUid)?.let { session ->
            DatabaseUtil.upsertImSession(
                session.copy(
                    lastMsgId = maxOf(session.lastMsgId, msgId),
                    lastMsgTime = maxOf(session.lastMsgTime, createTime),
                    lastMsgPreview = content,
                    lastMsgFromMe = true,
                )
            )
        } ?: DatabaseUtil.upsertImSession(
            ImSession(
                uid = accountUid,
                peerUid = toUid,
                lastMsgId = msgId,
                lastMsgTime = createTime,
                lastMsgPreview = content,
                lastMsgFromMe = true,
            )
        )
        return msgId
    }

    /**
     * 标记某会话已读（对端为 peerUid，读到 msgId），并清零本地未读。
     */
    suspend fun markRead(peerUid: Long, msgId: Long) {
        if (_imStatus.value != ImStatus.Ready || privGid <= 0L || msgId <= 0L) return
        runCatching {
            val body = connection.request(
                ImConstants.CMD_COMMIT_RECEIVED_PMSG,
                ImApi.buildCommitReceivedPmsg(privGid, peerUid, msgId),
            )
            ImApi.parseCommitReceivedPmsg(body)
            DatabaseUtil.clearImUnread(accountUid, peerUid)
        }.onFailure { Log.w(TAG, "标记已读失败", it) }
    }
}
