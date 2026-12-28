package com.huanchengfly.tieba.post.utils

import android.Manifest
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import android.util.Log
import com.huanchengfly.tieba.post.ui.feedback.AppFeedback
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE
import androidx.core.app.NotificationManagerCompat
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.SignResultBean
import com.huanchengfly.tieba.post.models.SignDataBean
import com.huanchengfly.tieba.post.pendingIntentFlagImmutable
import com.huanchengfly.tieba.post.services.OKSignService
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 统一的一键/自动签到协调器：
 * - 单实例防重入（避免前台/闹钟/JobScheduler 并发双跑）；
 * - 进度通知按 500ms 节流（规避 Android 系统对单包 5条/秒 通知限速丢弃最终「签到完成」通知）；
 * - 仅在真正执行完成（无致命异常、无遗漏失败）后才落盘今日 `signDay`（YYYYMMDD）。
 */
object OKSignCoordinator {
    private const val TAG = "OKSignCoordinator"

    private val isSigning = AtomicBoolean(false)
    private val signingMutex = Mutex()
    val isRunning: Boolean get() = isSigning.get()

    fun createNotificationChannel(context: Context) {
        NotificationManagerCompat.from(context).createNotificationChannel(
            NotificationChannelCompat.Builder(
                OKSignService.NOTIFICATION_CHANNEL_ID,
                NotificationManagerCompat.IMPORTANCE_LOW
            )
                .setName(context.getString(R.string.title_oksign))
                .setLightsEnabled(false)
                .setShowBadge(false)
                .build()
        )
    }

    fun buildNotification(context: Context, title: String, text: String?): NotificationCompat.Builder {
        createNotificationChannel(context)
        return NotificationCompat.Builder(context, OKSignService.NOTIFICATION_CHANNEL_ID)
            .setForegroundServiceBehavior(FOREGROUND_SERVICE_IMMEDIATE)
            .setContentText(text)
            .setContentTitle(title)
            .setSubText(context.getString(R.string.title_oksign))
            .setSmallIcon(R.drawable.ic_oksign)
            .setAutoCancel(true)
            .setStyle(NotificationCompat.BigTextStyle())
            .setColor(ThemeUtils.getColorByAttr(context, R.attr.colorPrimary))
    }

    fun notifyNotLoggedIn(context: Context) {
        notifySafe(
            context,
            OKSignService.NOTIFICATION_ID,
            buildNotification(
                context,
                context.getString(R.string.title_oksign_fail),
                context.getString(R.string.text_login_first)
            ).build()
        )
    }

    suspend fun executeSign(
        context: Context,
        isAuto: Boolean,
        externalListener: ProgressListener? = null,
        accountUid: String? = AccountUtil.currentAccount?.uid,
        createSigner: (Context, com.huanchengfly.tieba.post.models.database.Account) -> SingleAccountSigner = { signContext, account -> SingleAccountSigner(signContext, account) },
    ): Boolean = signingMutex.withLock { executeSignLocked(context, isAuto, externalListener, accountUid, createSigner) }

    private suspend fun executeSignLocked(
        context: Context,
        isAuto: Boolean,
        externalListener: ProgressListener?,
        accountUid: String?,
        createSigner: (Context, com.huanchengfly.tieba.post.models.database.Account) -> SingleAccountSigner,
    ): Boolean {
        if (!PrivacyNotice.decisions(context.applicationContext).first()) {
            if (!isAuto) withContext(Dispatchers.Main) {
                AppFeedback.short(context.applicationContext, R.string.privacy_before_sign)
            }
            return false
        }
        if (!isSigning.compareAndSet(false, true)) {
            Log.i(TAG, "skip sign: already signing")
            return true
        }
        val appContext = context.applicationContext
        var lastSignData: SignDataBean? = null
        val progressUpdates = SignProgressUpdates()
        var signerRef: SingleAccountSigner? = null
        var snapshot: AutoSignSnapshot? = null
        var finished = false
        var finalMessage = ""

        fun publishProgress(title: String, text: String?, completed: Int, total: Int) {
            val progress = SignProgress.normalized(completed, total)
            if (!progressUpdates.shouldPublish(SystemClock.elapsedRealtime(), progress)) return
            updateOngoing(appContext, title, text, progress, allowPromotion = !isAuto)
        }

        val internalListener = object : ProgressListener {
            override fun onStart(total: Int) {
                publishProgress(appContext.getString(R.string.title_start_sign), null, completed = 0, total = total)
                if (!isAuto && total > 0) {
                    AppFeedback.short(appContext, R.string.toast_oksign_start)
                }
                externalListener?.onStart(total)
            }

            override fun onProgressStart(signDataBean: SignDataBean, current: Int, total: Int) {
                lastSignData = signDataBean
                publishProgress(
                    appContext.getString(R.string.title_signing_progress, signDataBean.userName, current, total),
                    appContext.getString(R.string.title_forum_name, signDataBean.forumName),
                    completed = current,
                    total = total,
                )
                externalListener?.onProgressStart(signDataBean, current, total)
            }

            override fun onProgressFinish(
                signDataBean: SignDataBean,
                signResultBean: SignResultBean,
                current: Int,
                total: Int
            ) {
                val completed = if (current < total) current + 1 else total
                publishProgress(
                    appContext.getString(R.string.title_signing_progress, signDataBean.userName, completed, total),
                    if (signResultBean.userInfo?.signBonusPoint != null) {
                        appContext.getString(R.string.text_singing_progress_exp, signDataBean.forumName, signResultBean.userInfo.signBonusPoint)
                    } else {
                        appContext.getString(R.string.text_singing_progress, signDataBean.forumName)
                    },
                    completed = completed,
                    total = total,
                )
                externalListener?.onProgressFinish(signDataBean, signResultBean, current, total)
            }

            override fun onFinish(success: Boolean, signedCount: Int, total: Int) {
                val skipped = signerRef?.skippedForumCount ?: 0
                val blocked = signerRef?.blockedForumCount ?: 0
                val text = when {
                    total <= 0 && blocked > 0 -> appContext.getString(
                        R.string.text_oksign_no_signable_with_blocked,
                        blocked
                    )
                    total <= 0 -> appContext.getString(R.string.text_oksign_no_signable)
                    skipped > 0 && blocked > 0 -> appContext.getString(
                        R.string.text_oksign_done_with_skipped_and_blocked,
                        signedCount,
                        skipped,
                        blocked
                    )
                    blocked > 0 -> appContext.getString(
                        R.string.text_oksign_done_with_blocked,
                        signedCount,
                        blocked
                    )
                    skipped > 0 -> appContext.getString(
                        R.string.text_oksign_done_with_skipped,
                        signedCount,
                        skipped
                    )
                    else -> appContext.getString(R.string.text_oksign_done, signedCount)
                }
                val builder = buildNotification(
                    appContext,
                    appContext.getString(R.string.title_oksign_finish),
                    text
                ).setContentIntent(openAppIntent(appContext))
                notifySafe(appContext, OKSignService.NOTIFICATION_ID, builder.build())
                appContext.sendBroadcast(
                    Intent(OKSignService.ACTION_SIGN_SUCCESS_ALL).setPackage(appContext.packageName)
                )
                externalListener?.onFinish(success, signedCount, total)
            }

            override fun onFailure(current: Int, total: Int, errorCode: Int, errorMsg: String) {
                finalMessage = errorMsg
                val target = lastSignData
                if (target == null) {
                    notifySafe(
                        appContext,
                        OKSignService.NOTIFICATION_ID,
                        buildNotification(
                            appContext,
                            appContext.getString(R.string.title_oksign_fail),
                            errorMsg
                        ).build()
                    )
                } else {
                    val notification = buildNotification(
                        appContext,
                        appContext.getString(R.string.title_oksign_fail),
                        appContext.getString(
                            R.string.text_singing_progress_fail,
                            target.forumName,
                            errorCode,
                            errorMsg
                        )
                    ).build()
                    notification.flags =
                        notification.flags and NotificationCompat.FLAG_ONGOING_EVENT.inv()
                    notifySafe(
                        appContext,
                        (System.currentTimeMillis() and 0x7FFFFFFF).toInt().coerceAtLeast(2),
                        notification
                    )
                }
                externalListener?.onFailure(current, total, errorCode, errorMsg)
            }
        }

        return try {
            AccountUtil.awaitAccountsLoaded()
            val loginInfo = AccountUtil.getLoginInfo()
            if (loginInfo == null) {
                if (!isAuto) withContext(Dispatchers.Main) { notifyNotLoggedIn(appContext) }
                return false
            }
            if (accountUid != null && loginInfo.uid != accountUid) return false
            val previous = AutoSignDashboard.current(appContext, loginInfo.uid)
            if (isAuto && previous.completed) return true
            snapshot = previous.copy(phase = AutoSignPhase.RUNNING, automatic = isAuto, message = "")
            AutoSignDashboard.publish(appContext, checkNotNull(snapshot))
            val signer = createSigner(appContext, loginInfo)
                .setProgressListener(internalListener)
                .setCountsListener { counts ->
                    snapshot = snapshot?.withCounts(counts)
                    snapshot?.let { AutoSignDashboard.publish(appContext, it) }
                }
            signerRef = signer
            val success = coroutineScope {
                val owner = checkNotNull(currentCoroutineContext()[Job])
                val accountWatcher = launch {
                    AccountUtil.activeUidChanges.first { it != loginInfo.uid }
                    owner.cancel(CancellationException("签到账号已切换"))
                }
                try { signer.start() } finally { accountWatcher.cancel() }
            }
            finished = true
            if (!success && finalMessage.isBlank()) finalMessage = signer.lastFailure?.getErrorMessage().orEmpty()
            success
        } catch (cancelled: CancellationException) {
            finalMessage = appContext.getString(R.string.auto_sign_interrupted)
            throw cancelled
        } catch (error: Exception) {
            finalMessage = error.getErrorMessage()
            Log.w(TAG, "sign failed", error)
            false
        } finally {
            try {
                snapshot?.let { current ->
                    val final = (signerRef?.signCounts?.let(current::withCounts) ?: current)
                        .copy(phase = if (finished) AutoSignPhase.FINISHED else AutoSignPhase.INTERRUPTED, message = finalMessage)
                    withContext(NonCancellable + Dispatchers.IO) {
                        runCatching { AutoSignDashboard.save(appContext, final) }
                            .onFailure { Log.w(TAG, "save sign status failed", it) }
                    }
                }
            } finally {
                isSigning.set(false)
            }
        }
    }

    private fun openAppIntent(context: Context): PendingIntent? {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(context, 0, intent, pendingIntentFlagImmutable())
    }

    private fun updateOngoing(
        context: Context,
        title: String,
        text: String?,
        progress: SignProgress,
        allowPromotion: Boolean,
    ) {
        val indeterminate = progress.total == 0
        val builder = buildNotification(context, title, text)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentIntent(openAppIntent(context))
            .setProgress(progress.total, progress.completed, indeterminate)
        if (allowPromotion && Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
            context.getSystemService(NotificationManager::class.java)?.canPostPromotedNotifications() == true
        ) {
            val style = NotificationCompat.ProgressStyle().setProgressIndeterminate(indeterminate)
            if (!indeterminate) {
                style.addProgressSegment(NotificationCompat.ProgressStyle.Segment(progress.total))
                    .setProgress(progress.completed)
            }
            builder.setStyle(style).setRequestPromotedOngoing(true)
        }
        notifySafe(context, OKSignService.NOTIFICATION_ID, builder.build())
    }

    private fun notifySafe(context: Context, id: Int, notification: android.app.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        NotificationManagerCompat.from(context).notify(id, notification)
    }
}
