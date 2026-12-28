package com.huanchengfly.tieba.post.ui.page.settings.components

import android.content.Context
import android.content.Intent
import android.content.pm.verify.domain.DomainVerificationManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.os.Build
import android.provider.Settings
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.toastShort

internal enum class TiebaLinkStatus { Verified, Selected, Disabled, NotSelected, Unknown }

internal fun tiebaLinkStatus(allowed: Boolean, domainState: Int?): TiebaLinkStatus = when {
    !allowed -> TiebaLinkStatus.Disabled
    domainState == DomainVerificationUserState.DOMAIN_STATE_VERIFIED -> TiebaLinkStatus.Verified
    domainState == DomainVerificationUserState.DOMAIN_STATE_SELECTED -> TiebaLinkStatus.Selected
    domainState == DomainVerificationUserState.DOMAIN_STATE_NONE -> TiebaLinkStatus.NotSelected
    else -> TiebaLinkStatus.Unknown
}

@RequiresApi(31)
private fun getAndroidTiebaLinkStatus(context: Context): TiebaLinkStatus {
    val state = runCatching {
        context.getSystemService(DomainVerificationManager::class.java)?.getDomainVerificationUserState(context.packageName)
    }.getOrNull() ?: return TiebaLinkStatus.Unknown
    return tiebaLinkStatus(state.isLinkHandlingAllowed, state.hostToStateMap["tieba.baidu.com"])
}

@Composable
internal fun AppLinksSettingRow() {
    val context = LocalContext.current
    fun readStatus() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) getAndroidTiebaLinkStatus(context) else TiebaLinkStatus.Unknown
    var status by remember(context) { mutableStateOf(readStatus()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { status = readStatus() }
    SettingRow(
        icon = ImageVector.vectorResource(R.drawable.ic_link),
        title = stringResource(R.string.title_open_by_default),
        summary = stringResource(when (status) {
            TiebaLinkStatus.Verified -> R.string.app_links_verified
            TiebaLinkStatus.Selected -> R.string.app_links_selected
            TiebaLinkStatus.Disabled -> R.string.app_links_disabled
            TiebaLinkStatus.NotSelected -> R.string.app_links_not_selected
            TiebaLinkStatus.Unknown -> R.string.app_links_status_unavailable
        }),
        onClick = {
            val packageUri = "package:${context.packageName}".toUri()
            val opened = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching { context.startActivity(Intent(Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, packageUri)) }.isSuccess
            } else false
            if (!opened && runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)) }.isFailure) {
                context.toastShort(R.string.app_links_settings_unavailable)
            }
        },
    )
}
