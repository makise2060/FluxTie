package com.huanchengfly.tieba.post.services

import android.app.IntentService
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.core.app.ServiceCompat
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.utils.OKSignCoordinator
import kotlinx.coroutines.runBlocking

class OKSignService : IntentService(TAG) {

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i(TAG, "onStartCommand")
        if (intent?.action == ACTION_START_SIGN) {
            val notification = OKSignCoordinator.buildNotification(
                this,
                getString(R.string.title_loading_data),
                getString(R.string.text_please_wait)
            ).build()
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onHandleIntent(intent: Intent?) {
        Log.i(TAG, "onHandleIntent")
        if (intent?.action == ACTION_START_SIGN) {
            runBlocking {
                OKSignCoordinator.executeSign(
                    context = applicationContext,
                    isAuto = false,
                    accountUid = intent.getStringExtra(OKSignJobService.EXTRA_ACCOUNT_UID),
                )
            }
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
        } else {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
    }

    companion object {
        const val TAG = "OKSignService"
        const val NOTIFICATION_CHANNEL_ID = "1"
        const val NOTIFICATION_ID = 1
        const val ACTION_SIGN_SUCCESS_ALL =
            "com.huanchengfly.tieba.post.service.action.SIGN_SUCCESS_ALL"
        const val ACTION_START_SIGN = "com.huanchengfly.tieba.post.service.action.ACTION_SIGN_START"
    }
}
