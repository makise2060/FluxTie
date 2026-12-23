package com.huanchengfly.tieba.post.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.huanchengfly.tieba.post.utils.AutoSignScheduler
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.appPreferences

class AutoSignAlarm : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        if (!appContext.appPreferences.autoSign) {
            AutoSignScheduler.cancelAll(appContext)
            return
        }
        Log.i(TAG, "auto sign alarm triggered")
        // 立即预约明天的下一次闹钟（链式调度替代 Doze 下不可靠的 setRepeating）
        AutoSignScheduler.scheduleNextDayOnly(appContext)
        // 通过 JobScheduler 后台合法执行，不触发 Android 12+ 后台 FGS 限制
        TiebaUtil.startAutoSign(appContext)
    }

    companion object {
        const val TAG: String = "AutoSignAlarm"
    }
}
