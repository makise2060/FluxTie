package com.huanchengfly.tieba.post.utils

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import androidx.core.content.ContextCompat
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.retrofit.doIfFailure
import com.huanchengfly.tieba.post.api.retrofit.doIfSuccess
import com.huanchengfly.tieba.post.components.dialogs.LoadingDialog
import com.huanchengfly.tieba.post.services.OKSignService
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.page.destinations.WebViewPageDestination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

object TiebaUtil {
    private fun ClipData.setIsSensitive(isSensitive: Boolean): ClipData = apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            description.extras = PersistableBundle().apply {
                putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, isSensitive)
            }
        }
    }

    @JvmStatic
    @JvmOverloads
    fun copyText(
        context: Context,
        text: String?,
        toast: String = context.getString(R.string.toast_copy_success),
        isSensitive: Boolean = false
    ) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clipData = ClipData.newPlainText("FluxTie", text).setIsSensitive(isSensitive)
        cm.setPrimaryClip(clipData)
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.S_V2) {
            context.toastShort(toast)
        }
    }

    fun initAutoSign(
        context: Context,
        autoSignOverride: Boolean? = null,
        autoSignTimeOverride: String? = null,
        allowCompensate: Boolean = true,
    ): AutoSignScheduleDecision = AutoSignScheduler.syncSchedule(
        context = context,
        autoSignOverride = autoSignOverride,
        autoSignTimeOverride = autoSignTimeOverride,
        allowCompensate = allowCompensate,
    )

    /** 后台自动触发签到：走 JobScheduler，合法绕过 Android 12+ 后台启动前台服务限制。 */
    @JvmStatic
    fun startAutoSign(context: Context) {
        com.huanchengfly.tieba.post.services.OKSignJobService.enqueueImmediate(
            context = context,
            forceSign = false,
        )
    }

    /** 前台手动一键签到：优先启动前台服务，若处于受限后台态自动平滑降级为 JobScheduler。 */
    @JvmStatic
    fun startSign(context: Context) {
        val intent = Intent(context, OKSignService::class.java)
            .setAction(OKSignService.ACTION_START_SIGN)
        try {
            ContextCompat.startForegroundService(context, intent)
        } catch (e: Exception) {
            android.util.Log.w("TiebaUtil", "startForegroundService blocked, fallback to OKSignJobService", e)
            com.huanchengfly.tieba.post.services.OKSignJobService.enqueueImmediate(
                context = context,
                forceSign = true,
            )
        }
    }

    @JvmStatic
    @JvmOverloads
    fun shareText(context: Context, text: String, title: String? = null) {
        context.startActivity(Intent().apply {
            action = Intent.ACTION_SEND
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "${if (title != null) "「$title」\n" else ""}$text\n（分享自 FluxTie）"
            )
        })
    }

    suspend fun reportPost(
        context: Context,
        navigator: DestinationsNavigator,
        postId: String,
    ) {
        val dialog = LoadingDialog(context).apply { show() }
        TiebaApi.getInstance()
            .checkReportPostAsync(postId)
            .doIfSuccess {
                dialog.dismiss()
                navigator.navigate(
                    WebViewPageDestination(it.data.url)
                )
            }
            .doIfFailure {
                dialog.dismiss()
                context.toastShort(R.string.toast_load_failed)
            }
    }
}
