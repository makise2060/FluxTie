package com.huanchengfly.tieba.post.utils

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import android.widget.Toast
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
import kotlinx.coroutines.Dispatchers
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
    private const val PROGRESS_NOTIFY_INTERVAL_MS = 500L

    private val isSigning = AtomicBoolean(false)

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
    ): Boolean {
        if (!isSigning.compareAndSet(false, true)) {
            Log.i(TAG, "skip sign: already signing")
            return true
        }
        val appContext = context.applicationContext
        var lastSignData: SignDataBean? = null
        var lastProgressNotifyAt = 0L
        var signerRef: SingleAccountSigner? = null

        val internalListener = object : ProgressListener {
            override fun onStart(total: Int) {
                updateOngoing(appContext, appContext.getString(R.string.title_start_sign), null)
                if (!isAuto && total > 0) {
                    Toast.makeText(appContext, R.string.toast_oksign_start, Toast.LENGTH_SHORT).show()
                }
                externalListener?.onStart(total)
            }

            override fun onProgressStart(signDataBean: SignDataBean, current: Int, total: Int) {
                lastSignData = signDataBean
                val now = System.currentTimeMillis()
                if (now - lastProgressNotifyAt >= PROGRESS_NOTIFY_INTERVAL_MS || current == 0) {
                    lastProgressNotifyAt = now
                    updateOngoing(
                        appContext,
                        appContext.getString(
                            R.string.title_signing_progress,
                            signDataBean.userName,
                            current,
                            total
                        ),
                        appContext.getString(R.string.title_forum_name, signDataBean.forumName)
                    )
                }
                externalListener?.onProgressStart(signDataBean, current, total)
            }

            override fun onProgressFinish(
                signDataBean: SignDataBean,
                signResultBean: SignResultBean,
                current: Int,
                total: Int
            ) {
                val now = System.currentTimeMillis()
                if (now - lastProgressNotifyAt >= PROGRESS_NOTIFY_INTERVAL_MS || current + 1 >= total) {
                    lastProgressNotifyAt = now
                    updateOngoing(
                        appContext,
                        appContext.getString(
                            R.string.title_signing_progress,
                            signDataBean.userName,
                            current + 1,
                            total
                        ),
                        if (signResultBean.userInfo?.signBonusPoint != null) {
                            appContext.getString(
                                R.string.text_singing_progress_exp,
                                signDataBean.forumName,
                                signResultBean.userInfo.signBonusPoint
                            )
                        } else {
                            appContext.getString(R.string.text_singing_progress, signDataBean.forumName)
                        }
                    )
                }
                externalListener?.onProgressFinish(signDataBean, signResultBean, current, total)
            }

            override fun onFinish(success: Boolean, signedCount: Int, total: Int) {
                val launchIntent = appContext.packageManager
                    .getLaunchIntentForPackage(appContext.packageName)
                    ?.apply { addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP) }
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
                ).apply {
                    if (launchIntent != null) {
                        setContentIntent(
                            PendingIntent.getActivity(
                                appContext,
                                0,
                                launchIntent,
                                pendingIntentFlagImmutable()
                            )
                        )
                    }
                }
                notifySafe(appContext, OKSignService.NOTIFICATION_ID, builder.build())
                appContext.sendBroadcast(
                    Intent(OKSignService.ACTION_SIGN_SUCCESS_ALL).setPackage(appContext.packageName)
                )
                externalListener?.onFinish(success, signedCount, total)
            }

            override fun onFailure(current: Int, total: Int, errorCode: Int, errorMsg: String) {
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
                if (!isAuto) {
                    withContext(Dispatchers.Main) { notifyNotLoggedIn(appContext) }
                }
                return false
            }
            val signer = SingleAccountSigner(appContext, loginInfo).setProgressListener(internalListener)
            signerRef = signer
            val success = signer.start()
            if (success) {
                appContext.appPreferences.signDay = AutoSignScheduler.todayDateKey()
                Log.i(TAG, "sign succeeded, marked signDay=${AutoSignScheduler.todayDateKey()}")
            } else {
                Log.w(TAG, "sign finished with failures, signDay not marked", signer.lastFailure)
            }
            success
        } finally {
            isSigning.set(false)
        }
    }

    private fun updateOngoing(context: Context, title: String, text: String?) {
        val notification = buildNotification(context, title, text).build()
        notification.flags = notification.flags or NotificationCompat.FLAG_ONGOING_EVENT
        notifySafe(context, OKSignService.NOTIFICATION_ID, notification)
    }

    private fun notifySafe(context: Context, id: Int, notification: android.app.Notification) {
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        NotificationManagerCompat.from(context).notify(id, notification)
    }
}
