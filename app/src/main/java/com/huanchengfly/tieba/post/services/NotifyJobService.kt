package com.huanchengfly.tieba.post.services

import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobParameters
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.Intent.ACTION_VIEW
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.MsgBean
import com.huanchengfly.tieba.post.pendingIntentFlagImmutable
import com.huanchengfly.tieba.post.ui.common.theme.utils.ThemeUtils
import com.huanchengfly.tieba.post.utils.LauncherIcons
import com.huanchengfly.tieba.post.utils.PrivacyNotice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class NotifyJobService : JobService() {
    var notificationManager: NotificationManager? = null
    private var privacyCheck: Job? = null
    private fun createChannel(id: String, name: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                id,
                name, NotificationManager.IMPORTANCE_DEFAULT
            )
            channel.group = CHANNEL_GROUP
            channel.setShowBadge(true)
            notificationManager!!.createNotificationChannel(channel)
        }
    }

    override fun onStartJob(params: JobParameters): Boolean {
        privacyCheck?.cancel()
        privacyCheck = CoroutineScope(Dispatchers.Main).launch {
            if (PrivacyNotice.decisions(this@NotifyJobService).first()) requestNotifications(params)
            else jobFinished(params, false)
        }
        return true
    }

    private fun requestNotifications(params: JobParameters) {
        Log.i(TAG, "onStartJob")
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (notificationManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channelGroup = NotificationChannelGroup(CHANNEL_GROUP, CHANNEL_GROUP_NAME)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    channelGroup.description = "贴吧的各种消息通知"
                }
                notificationManager!!.createNotificationChannelGroup(channelGroup)
                createChannel(CHANNEL_REPLY, CHANNEL_REPLY_NAME)
                createChannel(CHANNEL_AT, CHANNEL_AT_NAME)
            }
        }
        TiebaApi.getInstance().msg().enqueue(object : Callback<MsgBean> {
            override fun onFailure(call: Call<MsgBean>, t: Throwable) {
                jobFinished(params, true)
            }

            override fun onResponse(call: Call<MsgBean>, response: Response<MsgBean>) {
                val msgBean = response.body() ?: return
                if (notificationManager != null) {
                    var total = 0
                    if ("0" != msgBean.message?.replyMe) {
                        val replyCount = msgBean.message?.replyMe?.let { Integer.valueOf(it) }
                        if (replyCount != null) {
                            total += replyCount
                        }
                        sendBroadcast(
                            Intent()
                                .setAction(ACTION_NEW_MESSAGE)
                                .putExtra("channel", CHANNEL_REPLY)
                                .putExtra("count", replyCount)
                        )
                        updateNotification(
                            getString(
                                R.string.tips_message_reply,
                                msgBean.message?.replyMe
                            ),
                            ID_REPLY,
                            CHANNEL_REPLY,
                            CHANNEL_REPLY_NAME,
                            Intent(ACTION_VIEW, Uri.parse("tblite://notifications/0"))
                        )
                    }
                    if ("0" != msgBean.message?.atMe) {
                        val atCount = msgBean.message?.atMe?.let { Integer.valueOf(it) }
                        if (atCount != null) {
                            total += atCount
                        }
                        sendBroadcast(
                            Intent()
                                .setAction(ACTION_NEW_MESSAGE)
                                .putExtra("channel", CHANNEL_AT)
                                .putExtra("count", msgBean.message?.atMe)
                        )
                        updateNotification(
                            getString(
                                R.string.tips_message_at,
                                msgBean.message?.atMe
                            ),
                            ID_AT,
                            CHANNEL_AT,
                            CHANNEL_AT_NAME,
                            Intent(ACTION_VIEW, Uri.parse("tblite://notifications/1"))
                        )
                    }
                    sendBroadcast(
                        Intent()
                            .setAction(ACTION_NEW_MESSAGE)
                            .putExtra("channel", CHANNEL_TOTAL)
                            .putExtra("count", total)
                    )
                }
                jobFinished(params, false)
            }
        })
    }

    override fun onStopJob(params: JobParameters): Boolean {
        privacyCheck?.cancel()
        return true
    }

    override fun onDestroy() {
        privacyCheck?.cancel()
        super.onDestroy()
    }

    /**
     * 把通知的 ACTION_VIEW 意图改成显式组件。
     *
     * 本包的 tblite scheme 同时被主 Activity 与各图标别名声明，隐式 intent 的落点由系统挑，
     * 可能挑到与当前任务根不同的组件，任务无法复用 → 点通知看起来像「App 重启」。显式指向
     * 当前启用的启动组件（用户桌面图标对应的那个）才能命中 singleTask 复用并走 onNewIntent。
     */
    private fun resolveLaunchIntent(intent: Intent): Intent {
        val probe = Intent(ACTION_VIEW, Uri.parse("tblite://notifications/0"))
        val candidates = packageManager.queryIntentActivities(probe, PackageManager.MATCH_DEFAULT_ONLY)
            .map { it.activityInfo }
            .filter { it.packageName == packageName }
            .map { it.name }
        // 图标切换后启用的是别名，优先它；否则回落到主 Activity
        val target = candidates.firstOrNull {
            it != LauncherIcons.NEW_ICON && LauncherIcons.ICONS.contains(it)
        } ?: candidates.firstOrNull() ?: LauncherIcons.NEW_ICON
        return Intent(intent).apply {
            component = ComponentName(this@NotifyJobService, target)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
    }

    private fun updateNotification(
        text: String,
        id: Int,
        channel: String,
        channelName: String,
        intent: Intent
    ) {
        val notification = NotificationCompat.Builder(this, channel)
            .setSubText(channelName)
            .setContentText(getString(R.string.tip_touch_to_view))
            .setContentTitle(text)
            .setSmallIcon(R.drawable.ic_round_drafts)
            .setWhen(System.currentTimeMillis())
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(
                PendingIntent.getActivity(
                    this,
                    0,
                    resolveLaunchIntent(intent),
                    pendingIntentFlagImmutable() or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            .setColor(ThemeUtils.getColorByAttr(this, R.attr.colorPrimary))
            .build()
        notificationManager!!.notify(id, notification)
    }

    companion object {
        val TAG = NotifyJobService::class.java.simpleName
        const val ACTION_NEW_MESSAGE = "com.huanchengfly.tieba.post.action.NEW_MESSAGE"
        const val CHANNEL_GROUP = "20"
        const val CHANNEL_AT = "3"
        const val CHANNEL_AT_NAME = "提到我的"
        const val CHANNEL_TOTAL = "total"
        const val ID_REPLY = 20
        const val ID_AT = 21
        private const val CHANNEL_GROUP_NAME = "消息通知"
        private const val CHANNEL_REPLY = "2"
        private const val CHANNEL_REPLY_NAME = "回复我的"
    }
}
