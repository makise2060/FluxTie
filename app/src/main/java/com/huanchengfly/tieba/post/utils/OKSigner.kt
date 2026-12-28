package com.huanchengfly.tieba.post.utils

import android.content.Context
import android.util.Log
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.interfaces.ITiebaApi
import com.huanchengfly.tieba.post.api.models.MSignBean
import com.huanchengfly.tieba.post.api.models.SignResultBean
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorCode
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.models.SignDataBean
import com.huanchengfly.tieba.post.models.database.Account
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference
import java.util.concurrent.ThreadLocalRandom

abstract class IOKSigner @JvmOverloads constructor(
    context: Context,
    protected val api: ITiebaApi = TiebaApi.getInstance(),
) {
    private val contextWeakReference: WeakReference<Context> = WeakReference(context)

    val context: Context
        get() = contextWeakReference.get()!!

    abstract suspend fun start(): Boolean

    fun signFlow(signDataBean: SignDataBean): Flow<SignResultBean> {
        return api
            .signFlow(signDataBean.forumId, signDataBean.forumName, signDataBean.tbs)
    }

    fun getSignDelay(): Long {
        return if (context.appPreferences.oksignSlowMode) {
            ThreadLocalRandom.current().nextInt(3500, 8000).toLong()
        } else {
            2000
        }
    }
}

/*
class MultiAccountSigner(
        context: Context
) : IOKSigner(context) {
    private val accounts: MutableList<Account> = mutableListOf()

    override suspend fun start() {
        accounts.clear()
        accounts.addAll(AccountUtil.allAccounts)
    }

    interface ProgressListener {
        fun onStart(
                total: Int
        )

        fun onProgressStart(
                signDataBean: SignDataBean,
                current: Int,
                total: Int
        )

        fun onProgressFinish(
                signResultBean: SignResultBean,
                current: Int,
                total: Int
        )

        fun onFinish(
                success: Boolean,
                signedCount: Int,
                total: Int
        )

        fun onFailure(
                current: Int,
                total: Int,
                errorCode: Int,
                errorMsg: String
        )
    }
}
*/

class SingleAccountSigner @JvmOverloads constructor(
    context: Context,
    private val account: Account,
    api: ITiebaApi = TiebaApi.getInstance(),
    private val refreshAccount: (Account) -> Flow<Account> = { AccountUtil.fetchAccountFlow(it) },
) : IOKSigner(context, api) {
    companion object {
        const val TAG = "SingleAccountSigner"
        /** 贴吧单吧签到接口「你今天已经签过了」错误码，视为成功而非失败。 */
        const val ERROR_CODE_ALREADY_SIGNED = 160002

        /**
         * 单个贴吧永久/结构性不可签到的错误码（封禁吧、目录损坏吧、单吧黑名单等）：
         * - 340006：贴吧目录出问题啦，请到贴吧签到吧反馈（被封/异常贴吧，服务端永久返回）
         * - 340008：你在黑名单中，不能签到（单吧黑名单）
         * - 300003：贴吧不存在或已关闭
         * 这些错误仅影响该单个贴吧，不应触发「失败中止」拖死剩余正常贴吧，也不应阻断当日签到完成标记。
         */
        val PERMANENT_SKIP_ERROR_CODES: Set<Int> = setOf(340006, 340008, 300003)

        internal fun classifySignError(errorCode: Int): SignErrorKind = when {
            errorCode == ERROR_CODE_ALREADY_SIGNED -> SignErrorKind.ALREADY_SIGNED
            errorCode in PERMANENT_SKIP_ERROR_CODES -> SignErrorKind.PERMANENT_SKIP
            else -> SignErrorKind.RETRYABLE_FAILURE
        }
    }

    enum class SignErrorKind {
        ALREADY_SIGNED,
        PERMANENT_SKIP,
        RETRYABLE_FAILURE,
    }

    private val signData: MutableList<SignDataBean> = mutableListOf()
    private var position = 0
    private var successCount = 0
    private var totalCount = 0
    private var mSignCount = 0
    private var failedCount = 0
    private var skippedCount = 0
    private var blockedCount = 0
    private var initialSignedCount = 0
    private var countsListener: ((SignCounts) -> Unit)? = null

    internal val signCounts: SignCounts
        get() = SignCounts.normalized(initialSignedCount + totalCount, initialSignedCount + successCount, failedCount + skippedCount)

    internal fun setCountsListener(listener: (SignCounts) -> Unit): SingleAccountSigner {
        countsListener = listener
        return this
    }

    val skippedForumCount: Int
        get() = skippedCount

    val blockedForumCount: Int
        get() = blockedCount

    var lastFailure: Throwable? = null

    private var mProgressListener: ProgressListener? = null

    fun setProgressListener(listener: ProgressListener?): SingleAccountSigner {
        mProgressListener = listener
        return this
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    override suspend fun start(): Boolean {
        signData.clear()
        position = 0
        successCount = 0
        totalCount = 0
        mSignCount = 0
        failedCount = 0
        skippedCount = 0
        blockedCount = 0
        initialSignedCount = 0
        lastFailure = null

        var userName: String = account.name
        var tbs: String = account.tbs
        Log.i(TAG, "start")

        // 账号刷新接口（initNickname/fetchZid 等）偶发抽风时回退使用已登录账号，不阻断签到
        val refreshedAccount = refreshAccount(account)
            .catch { e ->
                Log.w(TAG, "fetchAccountFlow failed, fallback to local account", e)
                emit(account)
            }
            .first()
        userName = refreshedAccount.name
        tbs = refreshedAccount.tbs

        // 两个吧列表接口各自独立容错：仅当两者全部失败时才报错退出
        var forumListErr: Throwable? = null
        var forumGuideErr: Throwable? = null
        val getForumListBean = api.getForumListFlow()
            .catch { e ->
                forumListErr = e
                Log.w(TAG, "getForumListFlow failed, will rely on forumGuide", e)
            }
            .firstOrNull()
        val forumGuideBean = api.allForumGuideFlow()
            .catch { e ->
                forumGuideErr = e
                Log.w(TAG, "allForumGuideFlow failed, will rely on getForumList", e)
            }
            .firstOrNull()

        if (getForumListBean == null && forumGuideBean == null) {
            val fatal = forumGuideErr ?: forumListErr ?: IllegalStateException("获取贴吧列表失败")
            lastFailure = fatal
            withContext(Dispatchers.Main) {
                mProgressListener?.onFailure(
                    0,
                    0,
                    fatal.getErrorCode(),
                    fatal.getErrorMessage()
                )
            }
            return false
        }

        val useMSign = context.appPreferences.oksignUseOfficialOksign
        val mSignLevel = getForumListBean?.level?.toIntOrNull() ?: 0
        val mSignMax = getForumListBean?.msignStepNum?.toIntOrNull() ?: 0
        fun buildSignData(
            forums: List<Triple<String, String, Int>>,
        ): List<SignDataBean> = forums.mapIndexed { index, (forumName, forumId, level) ->
            SignDataBean(
                forumName,
                forumId,
                userName,
                tbs,
                getForumListBean != null && level >= mSignLevel && index < mSignMax
            )
        }

        val fromGuide = forumGuideBean?.likeForum.orEmpty()
            .filter { it.isSign != 1 }
            .map { Triple(it.forumName, it.forumId.toString(), it.levelId) }
        // forumGuide 的 is_sign 字段在部分账号/版本上会全部返回已签或列表为空，
        // 导致一键签到误报「没有可签到的吧」；此时改用 getforumlist 的 forum_info 兜底（#58）
        val signableForums = if (fromGuide.isNotEmpty()) {
            fromGuide
        } else {
            getForumListBean?.forumInfo.orEmpty()
                .filter { it.isSignIn != "1" }
                .map {
                    Triple(
                        it.forumName,
                        it.forumId,
                        it.userLevel.toIntOrNull() ?: 0
                    )
                }
        }
        val blockedForumNames = SignForumFilter.parse(context.appPreferences.oksignForumBlacklist)
        val filteredForums = signableForums.distinctBy { it.second }.filterNot {
            SignForumFilter.normalize(it.first) in blockedForumNames
        }
        blockedCount = signableForums.size - filteredForums.size
        signData.addAll(buildSignData(filteredForums))
        totalCount = signData.size
        val knownForums = (getForumListBean?.forumInfo.orEmpty().map { it.forumId to it.forumName } +
            forumGuideBean?.likeForum.orEmpty().map { it.forumId.toString() to it.forumName })
            .distinctBy { it.first }.filterNot { SignForumFilter.normalize(it.second) in blockedForumNames }
        initialSignedCount = (knownForums.size - totalCount).coerceAtLeast(0)
        mSignCount = 0

        withContext(Dispatchers.Main) {
            mProgressListener?.onStart(totalCount)
            countsListener?.invoke(signCounts)
        }

        if (totalCount == 0) {
            withContext(Dispatchers.Main) {
                mProgressListener?.onFinish(true, 0, 0)
            }
            return true
        }

        val mSignInfo: List<MSignBean.Info> = if (useMSign) {
            val mSignData = signData.filter { it.canUseMSign }
            if (mSignData.isEmpty()) {
                emptyList()
            } else {
                api.mSign(mSignData.joinToString(",") { it.forumId }, tbs)
                    .map { it.info }
                    .catch { e ->
                        Log.w(TAG, "mSign failed, fallback to per-forum sign", e)
                        emit(emptyList())
                    }
                    .firstOrNull()
                    .orEmpty()
            }
        } else {
            emptyList()
        }

        val newSignData = if (mSignInfo.isNotEmpty()) {
            val mSignInfoMap = mSignInfo.associateBy { it.forumId }
            val signedCount = signData.count { it.canUseMSign && mSignInfoMap[it.forumId]?.signed == "1" }
            successCount += signedCount
            signData.filter { !it.canUseMSign || mSignInfoMap[it.forumId]?.signed != "1" }
        } else {
            signData.toList()
        }
        mSignCount = totalCount - newSignData.size
        withContext(Dispatchers.Main) { countsListener?.invoke(signCounts) }

        val stopOnFail = context.appPreferences.oksignFailAutoStop
        for ((idx, item) in newSignData.withIndex()) {
            position = signData.indexOf(item).coerceAtLeast(0)
            withContext(Dispatchers.Main) {
                mProgressListener?.onProgressStart(item, position, totalCount)
            }
            val signResult = runCatching { signFlow(item).first() }
                .onFailure { if (it is CancellationException) throw it }
            if (signResult.isSuccess) {
                successCount += 1
                withContext(Dispatchers.Main) {
                    mProgressListener?.onProgressFinish(
                        item,
                        signResult.getOrThrow(),
                        position,
                        totalCount
                    )
                    countsListener?.invoke(signCounts)
                }
            } else {
                val err = signResult.exceptionOrNull()!!
                val errorCode = err.getErrorCode()
                val errorMsg = err.getErrorMessage()
                when (classifySignError(errorCode)) {
                    SignErrorKind.ALREADY_SIGNED -> {
                        // 今日已在别处签过，计为成功并不触发失败中止
                        successCount += 1
                        withContext(Dispatchers.Main) {
                            mProgressListener?.onProgressFinish(
                                item,
                                SignResultBean(),
                                position,
                                totalCount
                            )
                            countsListener?.invoke(signCounts)
                        }
                    }

                    SignErrorKind.PERMANENT_SKIP -> {
                        // 封禁/目录损坏/单吧黑名单等单个贴吧永久性异常：记录跳过并继续签剩余正常贴吧
                        skippedCount += 1
                        withContext(Dispatchers.Main) { countsListener?.invoke(signCounts) }
                        Log.w(TAG, "skip permanently unsignable forum '${item.forumName}': [$errorCode] $errorMsg")
                    }

                    SignErrorKind.RETRYABLE_FAILURE -> {
                        failedCount += 1
                        lastFailure = err
                        withContext(Dispatchers.Main) {
                            mProgressListener?.onFailure(
                                position,
                                totalCount,
                                errorCode,
                                errorMsg
                            )
                            countsListener?.invoke(signCounts)
                        }
                        if (stopOnFail) {
                            break
                        }
                    }
                }
            }
            if (idx < newSignData.lastIndex) {
                delay(getSignDelay())
            }
        }

        val allSucceeded = failedCount == 0 && (successCount + skippedCount) >= totalCount
        withContext(Dispatchers.Main) {
            mProgressListener?.onFinish(allSucceeded, successCount, totalCount)
        }
        return allSucceeded
    }
}

interface ProgressListener {
    fun onStart(
        total: Int
    )

    fun onProgressStart(
        signDataBean: SignDataBean,
        current: Int,
        total: Int
    )

    fun onProgressFinish(
        signDataBean: SignDataBean,
        signResultBean: SignResultBean,
        current: Int,
        total: Int
    )

    fun onFinish(
        success: Boolean,
        signedCount: Int,
        total: Int
    )

    fun onFailure(
        current: Int,
        total: Int,
        errorCode: Int,
        errorMsg: String
    )
}
