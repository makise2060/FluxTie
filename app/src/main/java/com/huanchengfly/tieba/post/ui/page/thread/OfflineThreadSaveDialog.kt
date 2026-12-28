package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import kotlinx.coroutines.launch

@Composable
internal fun OfflineThreadSaveDialog(
    dialogState: DialogState,
    document: ThreadToolDocument,
) {
    val context = LocalContext.current
    val accountsLoaded by AccountUtil.accountsLoaded.collectAsState()
    val accountUid = LocalAccount.current?.uid
    val summary = remember(document) { document.offlineSummary() }
    val scope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }
    var resultMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(dialogState.show) {
        if (dialogState.show && !isSaving) resultMessage = null
    }

    Dialog(
        dialogState = dialogState,
        cancelable = !isSaving,
        cancelableOnTouchOutside = !isSaving,
        title = { Text(text = stringResource(R.string.offline_thread_save_title)) },
        buttons = {
            DialogNegativeButton(text = stringResource(R.string.btn_close))
        },
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!summary.hasContent) {
                Text(
                    text = stringResource(R.string.offline_thread_no_content),
                    color = ExtendedTheme.colors.text,
                )
            } else {
                Text(
                    text = stringResource(
                        R.string.offline_thread_save_summary,
                        summary.firstPostCount,
                        summary.replyCount,
                        summary.subPostCount,
                        summary.imageCount,
                    ),
                    color = ExtendedTheme.colors.text,
                    style = MaterialTheme.typography.body2,
                )
            }
            Text(
                text = stringResource(R.string.offline_thread_save_scope),
                color = ExtendedTheme.colors.text.copy(alpha = 0.7f),
                fontSize = 12.sp,
            )
            if (!accountsLoaded) {
                Text(
                    text = stringResource(R.string.text_loading),
                    color = ExtendedTheme.colors.textSecondary,
                    fontSize = 12.sp,
                )
            }
            resultMessage?.let { message ->
                Text(
                    text = message,
                    color = ExtendedTheme.colors.primary,
                    fontSize = 13.sp,
                )
            }
            Button(
                onClick = {
                    if (accountsLoaded && !isSaving && summary.hasContent) {
                        val ownerKey = OfflineThreadOwnerScope.keyFor(accountUid)
                        isSaving = true
                        resultMessage = null
                        scope.launch {
                            val result = saveOfflineThread(
                                context = context.applicationContext,
                                document = document,
                                ownerKey = ownerKey,
                            )
                            isSaving = false
                            resultMessage = when (result) {
                                is OfflineThreadSaveResult.Saved -> context.getString(
                                    R.string.offline_thread_saved,
                                    result.snapshot.savedImageCount,
                                    result.snapshot.totalImageCount,
                                )

                                is OfflineThreadSaveResult.Rejected -> context.getString(
                                    R.string.offline_thread_save_rejected
                                )

                                is OfflineThreadSaveResult.Failed -> context.getString(
                                    R.string.offline_thread_save_failed,
                                    result.message,
                                )
                            }
                            context.toastShort(resultMessage.orEmpty())
                        }
                    }
                },
                enabled = accountsLoaded && !isSaving && summary.hasContent,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (isSaving) {
                        stringResource(R.string.offline_thread_saving)
                    } else {
                        stringResource(R.string.offline_thread_save_button)
                    }
                )
            }
        }
    }
}
