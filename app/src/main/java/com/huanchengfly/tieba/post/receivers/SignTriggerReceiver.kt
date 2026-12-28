package com.huanchengfly.tieba.post.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AutoSignDashboard
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 外部自动化触发签到入口（macrodroid / Tasker 等通过显式广播调用）。
 *
 *  exported 开放是刻意的：触发即「用户本来也会做的签到动作」，且有三重幂等守卫——
 *  未登录、今天已签（`signDay` 在真正签到成功后写入）、非本应用 action 均直接忽略，
 *  恶意反复拉起最多完成一次签到，不会产生重复请求。
 *
 *  用法：`adb shell am broadcast -a com.makise.fluxtie.action.TRIGGER_SIGN -p com.makise.fluxtie`
 */
class SignTriggerReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_TRIGGER_SIGN) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            try {
                AccountUtil.awaitAccountsLoaded()
                if (!AccountUtil.isLoggedIn()) {
                    Log.i(TAG, "trigger sign ignored: not logged in")
                    return@launch
                }
                val uid = AccountUtil.currentAccount?.uid ?: return@launch
                if (AutoSignDashboard.current(appContext, uid).completed) {
                    Log.i(TAG, "trigger sign ignored: already signed today")
                    return@launch
                }
                Log.i(TAG, "trigger sign accepted")
                TiebaUtil.startAutoSign(appContext)
            } catch (e: Throwable) {
                Log.e(TAG, "trigger sign failed", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val TAG: String = "SignTrigger"
        const val ACTION_TRIGGER_SIGN = "com.makise.fluxtie.action.TRIGGER_SIGN"
    }
}
