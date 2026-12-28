package com.huanchengfly.tieba.post.utils

import android.content.Context
import android.content.pm.PackageManager
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import com.huanchengfly.tieba.post.BuildConfig

internal const val POSTING_RISK_SHOW_ON_UPDATE = "posting_risk_show_on_update"
private val showOnUpdateKey = booleanPreferencesKey(POSTING_RISK_SHOW_ON_UPDATE)
private val acknowledgedInstallKey = longPreferencesKey("posting_risk_acknowledged_install")

internal fun Preferences.shouldShowPostingRisk(installStamp: Long): Boolean {
    val acknowledged = this[acknowledgedInstallKey] ?: return true
    return acknowledged != installStamp && this[showOnUpdateKey] != false
}

internal fun MutablePreferences.acknowledgePostingRisk(installStamp: Long, skipUpdates: Boolean) {
    this[acknowledgedInstallKey] = installStamp
    this[showOnUpdateKey] = !skipUpdates
}

@Suppress("DEPRECATION")
internal fun Context.postingRiskInstallStamp(): Long = try {
    packageManager.getPackageInfo(packageName, 0).lastUpdateTime
} catch (_: PackageManager.NameNotFoundException) {
    -BuildConfig.VERSION_CODE.toLong()
}
