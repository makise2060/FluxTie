package com.huanchengfly.tieba.post.utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.huanchengfly.tieba.post.pendingIntentFlagImmutable
import com.huanchengfly.tieba.post.receivers.AutoSignAlarm
import com.huanchengfly.tieba.post.services.OKSignJobService
import java.util.Calendar
import java.util.Locale

data class AutoSignScheduleDecision(
    val shouldCancel: Boolean,
    val nextTriggerAtMillis: Long = 0L,
    val shouldCompensateNow: Boolean = false,
)

/**
 * 自动签到时间计算与双保险调度（AlarmManager 链式 + JobScheduler 持久化兜底）。
 *
 * 历史失效原因：
 * 1. 设置页开关/改时间未触发重排；
 * 2. 独立 `:oksign` 进程导致冷启动异步加载账号竞态返回 null 且并发读写 DataStore；
 * 3. Android 12+ 后台广播调 `startForegroundService` 抛 `ForegroundServiceStartNotAllowedException` 且被吞；
 * 4. `signDay` 在启动服务前就写入且仅存 `DAY_OF_MONTH`（跨月同日碰撞）。
 */
object AutoSignScheduler {
    private const val TAG = "AutoSignScheduler"
    private const val ALARM_REQUEST_CODE = 10086

    /** 返回 YYYYMMDD 格式日期整数，避免仅存 DAY_OF_MONTH 时跨月同日碰撞。 */
    fun todayDateKey(calendar: Calendar = Calendar.getInstance()): Int {
        val year = calendar[Calendar.YEAR]
        val month = calendar[Calendar.MONTH] + 1
        val day = calendar[Calendar.DAY_OF_MONTH]
        return year * 10000 + month * 100 + day
    }

    /** 兼容旧版 1..31 存储值（升级后首日自然不匹配 YYYYMMDD，会正常签到并写入新格式）。 */
    fun hasSignedToday(storedSignDay: Int, now: Calendar = Calendar.getInstance()): Boolean {
        return storedSignDay == todayDateKey(now)
    }

    fun parseHourMinute(timeStr: String?, defaultHour: Int = 9, defaultMinute: Int = 0): Pair<Int, Int> {
        val parts = timeStr?.trim()?.split(":")
        val hour = parts?.getOrNull(0)?.toIntOrNull()?.takeIf { it in 0..23 } ?: defaultHour
        val minute = parts?.getOrNull(1)?.toIntOrNull()?.takeIf { it in 0..59 } ?: defaultMinute
        return hour to minute
    }

    fun formatHourMinute(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour, minute)

    /** 纯函数调度决策，便于单测覆盖跨天、已过定时点补签、当日已签、跨月同日等场景。 */
    fun computeDecision(
        autoSignEnabled: Boolean,
        timeStr: String?,
        now: Calendar,
        lastSignedDay: Int,
        allowCompensate: Boolean = true,
    ): AutoSignScheduleDecision {
        if (!autoSignEnabled) {
            return AutoSignScheduleDecision(shouldCancel = true)
        }
        val (hour, minute) = parseHourMinute(timeStr)
        val target = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return if (target.timeInMillis > now.timeInMillis) {
            AutoSignScheduleDecision(
                shouldCancel = false,
                nextTriggerAtMillis = target.timeInMillis,
                shouldCompensateNow = false,
            )
        } else {
            val needCompensate = allowCompensate && !hasSignedToday(lastSignedDay, now)
            target.add(Calendar.DAY_OF_MONTH, 1)
            AutoSignScheduleDecision(
                shouldCancel = false,
                nextTriggerAtMillis = target.timeInMillis,
                shouldCompensateNow = needCompensate,
            )
        }
    }

    /**
     * 应用最新自动签到配置，返回计算后的决策供 UI 提示下次时间。
     */
    fun syncSchedule(
        context: Context,
        autoSignOverride: Boolean? = null,
        autoSignTimeOverride: String? = null,
        allowCompensate: Boolean = true,
    ): AutoSignScheduleDecision {
        val appContext = context.applicationContext
        val enabled = autoSignOverride ?: appContext.appPreferences.autoSign
        val timeStr = autoSignTimeOverride ?: appContext.appPreferences.autoSignTime
        val now = Calendar.getInstance()
        val decision = computeDecision(
            autoSignEnabled = enabled,
            timeStr = timeStr,
            now = now,
            lastSignedDay = appContext.appPreferences.signDay,
            allowCompensate = allowCompensate,
        )
        if (decision.shouldCancel) {
            cancelAll(appContext)
            Log.i(TAG, "auto sign cancelled")
            return decision
        }

        scheduleAlarm(appContext, decision.nextTriggerAtMillis)
        val delayMillis = (decision.nextTriggerAtMillis - now.timeInMillis).coerceAtLeast(1_000L)
        OKSignJobService.schedulePeriodicFallback(appContext, delayMillis)
        Log.i(
            TAG,
            "auto sign scheduled: nextTrigger=${decision.nextTriggerAtMillis}, delayMs=$delayMillis, compensate=${decision.shouldCompensateNow}"
        )

        if (decision.shouldCompensateNow && AccountUtil.isLoggedIn()) {
            OKSignJobService.enqueueImmediate(appContext, forceSign = false)
        }
        return decision
    }

    /** 闹钟触发后立即顺延到下一天，替代 Doze 下不可靠的 setRepeating。 */
    fun scheduleNextDayOnly(context: Context) {
        val appContext = context.applicationContext
        if (!appContext.appPreferences.autoSign) return
        val timeStr = appContext.appPreferences.autoSignTime
        val (hour, minute) = parseHourMinute(timeStr)
        val now = Calendar.getInstance()
        val signedToday = hasSignedToday(appContext.appPreferences.signDay, now)
        val next = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (signedToday || timeInMillis <= now.timeInMillis + 60_000L) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }
        scheduleAlarm(appContext, next.timeInMillis)
        val delayMillis = (next.timeInMillis - now.timeInMillis).coerceAtLeast(60_000L)
        OKSignJobService.schedulePeriodicFallback(appContext, delayMillis)
        Log.i(TAG, "rescheduled next day auto sign at ${next.time} (signedToday=$signedToday)")
    }

    fun cancelAll(context: Context) {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        alarmManager?.cancel(buildAlarmPendingIntent(appContext))
        // 同时清理旧版本 requestCode=0 遗留的 repeating 闹钟，避免重复触发
        val legacyPi = PendingIntent.getBroadcast(
            appContext,
            0,
            Intent(appContext, AutoSignAlarm::class.java),
            PendingIntent.FLAG_NO_CREATE or pendingIntentFlagImmutable()
        )
        if (legacyPi != null) {
            alarmManager?.cancel(legacyPi)
            legacyPi.cancel()
        }
        OKSignJobService.cancelScheduled(appContext)
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, AutoSignAlarm::class.java)
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or pendingIntentFlagImmutable()
        )
    }

    private fun scheduleAlarm(context: Context, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(context)
        alarmManager.cancel(pendingIntent)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerAtMillis,
                        pendingIntent
                    )
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }.onFailure {
            Log.w(TAG, "scheduleAlarm failed, fallback to JobScheduler only", it)
        }
    }
}
