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
        AutoSignScheduler.cancelLegacySchedules(appContext)
    }

    companion object {
        const val TAG: String = "AutoSignAlarm"
    }
}
