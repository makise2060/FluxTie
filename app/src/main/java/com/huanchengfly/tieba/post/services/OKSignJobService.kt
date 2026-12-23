package com.huanchengfly.tieba.post.services

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.PersistableBundle
import android.util.Log
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AutoSignScheduler
import com.huanchengfly.tieba.post.utils.OKSignCoordinator
import com.huanchengfly.tieba.post.utils.appPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 后台安全签到 JobService：
 *
 * 在 Android 12+ (targetSdk 37) 下，后台 BroadcastReceiver（闹钟/开机/Tasker 广播）
 * 启动前台服务会直接抛出 ForegroundServiceStartNotAllowedException；
 * 通过系统 JobScheduler 调度网络任务可合法在后台完成全部签到，不受 FGS 后台限制且具备断网等待恢复能力。
 */
class OKSignJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var runningJob: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val forceSign = params.extras.getInt(EXTRA_FORCE_SIGN, 0) == 1
        val fromSchedule = params.jobId == JOB_ID_SCHEDULED
        Log.i(TAG, "onStartJob: jobId=${params.jobId}, forceSign=$forceSign, fromSchedule=$fromSchedule")

        runningJob = serviceScope.launch {
            var needsReschedule = false
            try {
                AccountUtil.awaitAccountsLoaded()
                if (!AccountUtil.isLoggedIn()) {
                    Log.i(TAG, "skip sign job: not logged in")
                    if (forceSign) {
                        OKSignCoordinator.notifyNotLoggedIn(applicationContext)
                    }
                    return@launch
                }
                if (!forceSign && AutoSignScheduler.hasSignedToday(applicationContext.appPreferences.signDay)) {
                    Log.i(TAG, "skip auto sign job: already signed today")
                    return@launch
                }
                val success = OKSignCoordinator.executeSign(
                    context = applicationContext,
                    isAuto = !forceSign,
                )
                if (!success && !forceSign) {
                    needsReschedule = true
                }
            } catch (e: Throwable) {
                Log.e(TAG, "sign job failed", e)
                if (!forceSign) {
                    needsReschedule = true
                }
            } finally {
                // 先调用 jobFinished 结束当前任务，再以同 jobId 预约下一日兜底任务，
                // 避免系统因 jobId 冲突立即回调 onStopJob 取消正在收尾的任务。
                val shouldSystemBackoff = needsReschedule && !fromSchedule
                jobFinished(params, shouldSystemBackoff)
                if (fromSchedule && applicationContext.appPreferences.autoSign) {
                    withContext(NonCancellable) {
                        AutoSignScheduler.scheduleNextDayOnly(applicationContext)
                    }
                }
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        Log.w(TAG, "onStopJob: jobId=${params.jobId}")
        runningJob?.cancel()
        return true
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        private const val TAG = "OKSignJobService"
        private const val EXTRA_FORCE_SIGN = "force_sign"
        private const val JOB_ID_IMMEDIATE = 900101
        private const val JOB_ID_SCHEDULED = 900102

        fun enqueueImmediate(context: Context, forceSign: Boolean) {
            val appContext = context.applicationContext
            val scheduler = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            val extras = PersistableBundle().apply {
                putInt(EXTRA_FORCE_SIGN, if (forceSign) 1 else 0)
            }
            val jobInfo = JobInfo.Builder(
                JOB_ID_IMMEDIATE,
                ComponentName(appContext, OKSignJobService::class.java)
            )
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setOverrideDeadline(15_000L)
                .setExtras(extras)
                .build()
            val result = scheduler.schedule(jobInfo)
            Log.i(TAG, "enqueueImmediate(forceSign=$forceSign) -> result=$result")
        }

        fun schedulePeriodicFallback(context: Context, delayMillis: Long) {
            val appContext = context.applicationContext
            val scheduler = appContext.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            val safeDelay = delayMillis.coerceAtLeast(1_000L)
            val extras = PersistableBundle().apply {
                putInt(EXTRA_FORCE_SIGN, 0)
            }
            val jobInfo = JobInfo.Builder(
                JOB_ID_SCHEDULED,
                ComponentName(appContext, OKSignJobService::class.java)
            )
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setMinimumLatency(safeDelay)
                .setOverrideDeadline(safeDelay + 30 * 60 * 1000L)
                .setPersisted(true)
                .setExtras(extras)
                .build()
            val result = scheduler.schedule(jobInfo)
            Log.i(TAG, "schedulePeriodicFallback(delayMs=$safeDelay) -> result=$result")
        }

        fun cancelScheduled(context: Context) {
            val scheduler = context.applicationContext
                .getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
            scheduler.cancel(JOB_ID_SCHEDULED)
        }
    }
}
