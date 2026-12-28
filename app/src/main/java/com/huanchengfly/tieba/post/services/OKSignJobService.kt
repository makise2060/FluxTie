package com.huanchengfly.tieba.post.services

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.util.Log
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AutoSignDashboard
import com.huanchengfly.tieba.post.utils.AutoSignScheduler
import com.huanchengfly.tieba.post.utils.OKSignCoordinator
import com.huanchengfly.tieba.post.utils.appPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class OKSignJobService : JobService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var runningJob: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        if (params.jobId == JOB_ID_SCHEDULED) return false
        val forceSign = params.extras.getInt(EXTRA_FORCE_SIGN, 0) == 1
        val firstOpen = params.extras.getBoolean(EXTRA_FIRST_OPEN, false)
        val uid = params.extras.getString(EXTRA_ACCOUNT_UID)
        runningJob = serviceScope.launch {
            try {
                AccountUtil.awaitAccountsLoaded()
                val account = AccountUtil.currentAccount
                if (account == null) {
                    if (forceSign) OKSignCoordinator.notifyNotLoggedIn(applicationContext)
                    return@launch
                }
                if (uid != null && uid != account.uid) return@launch
                if (firstOpen && (!applicationContext.appPreferences.autoSign ||
                    params.extras.getInt(EXTRA_DATE, 0) != AutoSignScheduler.todayDateKey())) return@launch
                if (!forceSign && AutoSignDashboard.current(applicationContext, account.uid).completed) return@launch
                OKSignCoordinator.executeSign(applicationContext, isAuto = !forceSign, accountUid = account.uid)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e(TAG, "sign job failed", error)
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        runningJob?.cancel()
        val uid = params.extras.getString(EXTRA_ACCOUNT_UID)
        return uid == AccountUtil.currentAccount?.uid &&
            (!params.extras.getBoolean(EXTRA_FIRST_OPEN, false) || applicationContext.appPreferences.autoSign)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "OKSignJobService"
        private const val EXTRA_FORCE_SIGN = "force_sign"
        private const val EXTRA_FIRST_OPEN = "first_open"
        private const val EXTRA_DATE = "date"
        const val EXTRA_ACCOUNT_UID = "account_uid"
        private const val JOB_ID_IMMEDIATE = 900101
        private const val JOB_ID_SCHEDULED = 900102

        fun enqueueImmediate(
            context: Context,
            forceSign: Boolean,
            accountUid: String? = AccountUtil.currentAccount?.uid,
            firstOpen: Boolean = false,
        ): Boolean {
            if (accountUid.isNullOrBlank()) return false
            val appContext = context.applicationContext
            val scheduler = appContext.getSystemService(JobScheduler::class.java) ?: return false
            val extras = PersistableBundle().apply {
                putInt(EXTRA_FORCE_SIGN, if (forceSign) 1 else 0)
                putBoolean(EXTRA_FIRST_OPEN, firstOpen)
                putString(EXTRA_ACCOUNT_UID, accountUid)
                putInt(EXTRA_DATE, AutoSignScheduler.todayDateKey())
            }
            val builder = JobInfo.Builder(JOB_ID_IMMEDIATE, ComponentName(appContext, OKSignJobService::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setExtras(extras)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) builder.setExpedited(true)
            var result = scheduler.schedule(builder.build())
            if (result != JobScheduler.RESULT_SUCCESS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                result = scheduler.schedule(builder.setExpedited(false).build())
            }
            Log.i(TAG, "enqueue sign: firstOpen=" + firstOpen + ", result=" + result)
            return result == JobScheduler.RESULT_SUCCESS
        }

        fun hasPending(context: Context, uid: String): Boolean =
            context.getSystemService(JobScheduler::class.java)?.allPendingJobs?.firstOrNull { it.id == JOB_ID_IMMEDIATE }
                ?.extras?.getString(EXTRA_ACCOUNT_UID) == uid

        fun cancelAutomatic(context: Context): String? {
            val scheduler = context.getSystemService(JobScheduler::class.java) ?: return null
            val pending = scheduler.allPendingJobs.firstOrNull { it.id == JOB_ID_IMMEDIATE } ?: return null
            if (!pending.extras.getBoolean(EXTRA_FIRST_OPEN, false)) return null
            scheduler.cancel(JOB_ID_IMMEDIATE)
            return pending.extras.getString(EXTRA_ACCOUNT_UID)
        }

        fun cancelScheduled(context: Context) {
            context.applicationContext.getSystemService(JobScheduler::class.java)?.cancel(JOB_ID_SCHEDULED)
        }
    }
}
