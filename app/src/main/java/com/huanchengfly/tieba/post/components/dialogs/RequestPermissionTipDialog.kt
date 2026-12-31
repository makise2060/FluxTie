package com.huanchengfly.tieba.post.components.dialogs

import android.app.AlertDialog
import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.dpToPx
import com.huanchengfly.tieba.post.utils.PermissionUtils


class RequestPermissionTipDialog(context: Context, permission: PermissionUtils.PermissionData) :
    AlertDialog(context, R.style.Dialog_RequestPermissionTip) {
    val title: TextView
    val message: TextView
    private val actionsContainer: View
    private val cancelButton: TextView
    private val confirmButton: TextView

    /** 用户点击"去授权"后回调，此时才发起真正的系统权限请求 */
    var onConfirm: (() -> Unit)? = null

    /** 用户取消/关闭说明弹窗时回调（区分于系统权限请求被拒绝） */
    var onCancel: (() -> Unit)? = null

    init {
        setCancelable(true)
        setCanceledOnTouchOutside(true)
        setOnCancelListener { onCancel?.invoke() }
        setView(View.inflate(context, R.layout.dialog_request_permission_tip, null).also {
            title = it.findViewById(R.id.request_permission_tip_dialog_title)
            message = it.findViewById(R.id.request_permission_tip_dialog_message)
            actionsContainer = it.findViewById(R.id.request_permission_tip_dialog_actions)
            cancelButton = it.findViewById(R.id.request_permission_tip_dialog_cancel)
            confirmButton = it.findViewById(R.id.request_permission_tip_dialog_confirm)
        })
        val permissionName = PermissionUtils.transformText(context, permission.permissions).firstOrNull().orEmpty()
        title.text = context.getString(R.string.title_request_permission_tip_dialog, permissionName)
        message.text =
            context.getString(R.string.message_request_permission_tip_dialog, permission.desc)
        // 操作按钮内置在圆角卡片内并走应用主题配色，避免 AlertDialog.setButton
        // 落在透明 windowBackground 上在纯黑/深色主题下文字隐身（issue #75）。
        confirmButton.setOnClickListener {
            dismiss()
            onConfirm?.invoke()
        }
        cancelButton.setOnClickListener {
            // 必须走 cancel() 让 OnCancelListener 触发 onCancel 回调写「已拒绝」标记；
            // 空实现只 dismiss，标记永远写不进去，用户每次启动都会再看到弹窗（issue #44）
            cancel()
        }
    }

    override fun show() {
        // 仅两段式权限引导（设置了 onConfirm）展示「取消/去授权」按钮；
        // 纯悬浮说明条（ShowPermissionTipInterceptor）不展示按钮。
        actionsContainer.visibility = if (onConfirm != null) View.VISIBLE else View.GONE
        super.show()
        window?.let {
            it.attributes = it.attributes.apply {
                width = WindowManager.LayoutParams.MATCH_PARENT
                height = WindowManager.LayoutParams.WRAP_CONTENT
                it.decorView.setPadding(16f.dpToPx(), 0, 16f.dpToPx(), 0)
            }
            it.setGravity(Gravity.TOP or Gravity.CENTER_HORIZONTAL)
        }
    }
}
