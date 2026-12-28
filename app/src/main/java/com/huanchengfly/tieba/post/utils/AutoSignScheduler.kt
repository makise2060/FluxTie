package com.huanchengfly.tieba.post.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.pendingIntentFlagImmutable
import com.huanchengfly.tieba.post.receivers.AutoSignAlarm
import com.huanchengfly.tieba.post.services.OKSignJobService
import java.util.Calendar

object AutoSignScheduler {
    private const val TAG = "AutoSignScheduler"

    fun todayDateKey(calendar: Calendar = Calendar.getInstance()): Int =
        calendar[Calendar.YEAR] * 10000 + (calendar[Calendar.MONTH] + 1) * 100 + calendar[Calendar.DAY_OF_MONTH]

    fun hasSignedToday(storedSignDay: Int, now: Calendar = Calendar.getInstance()): Boolean =
        storedSignDay == todayDateKey(now)

    internal fun attemptKey(uid: String) = intPreferencesKey("auto_sign_open_date_" + uid)

    internal fun shouldStartOnOpen(enabled: Boolean, uid: String?, today: Int, lastOpenDate: Int, running: Boolean, completed: Boolean): Boolean =
        enabled && !uid.isNullOrBlank() && lastOpenDate != today && !running && !completed

    suspend fun onAppOpened(
        context: Context,
        enqueue: (Context, String) -> Boolean = { signContext, uid ->
            OKSignJobService.enqueueImmediate(signContext, forceSign = false, accountUid = uid, firstOpen = true)
        },
    ) {
        val appContext = context.applicationContext
        cancelLegacySchedules(appContext)
        AccountUtil.awaitAccountsLoaded()
        val uid = AccountUtil.currentAccount?.uid?.takeIf(String::isNotBlank) ?: return
        val today = todayDateKey()
        var previous = AutoSignDashboard.current(appContext, uid)
        if (previous.isRunning && !OKSignCoordinator.isRunning && !OKSignJobService.hasPending(appContext, uid)) {
            previous = previous.copy(phase = AutoSignPhase.INTERRUPTED, message = appContext.getString(com.huanchengfly.tieba.post.R.string.auto_sign_interrupted))
            AutoSignDashboard.save(appContext, previous)
        }
        val queued = previous.copy(phase = AutoSignPhase.WAITING, automatic = true, message = "")
        var claimed = false
        appContext.dataStore.edit { preferences ->
            if (AccountUtil.currentAccount?.uid == uid && shouldStartOnOpen(
                    preferences[booleanPreferencesKey("auto_sign")] ?: false,
                    uid,
                    today,
                    preferences[attemptKey(uid)] ?: 0,
                    previous.isRunning,
                    previous.completed,
                )) {
                preferences[attemptKey(uid)] = today
                preferences[AutoSignDashboard.storageKey(uid)] = AutoSignDashboard.encode(queued)
                claimed = true
            }
        }
        if (!claimed) return
        AutoSignDashboard.publish(queued)
        if (!enqueue(appContext, uid)) {
            AutoSignDashboard.save(appContext, queued.copy(phase = AutoSignPhase.INTERRUPTED, message = appContext.getString(com.huanchengfly.tieba.post.R.string.auto_sign_schedule_failed)))
        }
        Log.i(TAG, "daily first-open sign queued: date=" + today)
    }

    suspend fun setEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        appContext.dataStore.edit {
            it[booleanPreferencesKey("auto_sign")] = enabled
            if (enabled) it[booleanPreferencesKey("auto_sign_intro_seen")] = true
        }
        cancelLegacySchedules(appContext)
        if (enabled) onAppOpened(appContext) else {
            OKSignJobService.cancelAutomatic(appContext)?.let { uid ->
                val previous = AutoSignDashboard.current(appContext, uid)
                AutoSignDashboard.save(appContext, previous.copy(phase = AutoSignPhase.INTERRUPTED, message = appContext.getString(com.huanchengfly.tieba.post.R.string.toast_auto_sign_disabled)))
            }
        }
    }

    fun cancelLegacySchedules(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        for (requestCode in listOf(0, 10086)) {
            val pendingIntent = PendingIntent.getBroadcast(
                appContext, requestCode, Intent(appContext, AutoSignAlarm::class.java),
                PendingIntent.FLAG_NO_CREATE or pendingIntentFlagImmutable(),
            ) ?: continue
            alarmManager?.cancel(pendingIntent)
            pendingIntent.cancel()
        }
        OKSignJobService.cancelScheduled(appContext)
    }
}
