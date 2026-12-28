package com.huanchengfly.tieba.post.diagnostics

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import java.io.File

class AndroidSystemExitDetector(context: Context) : SystemExitDetector {
    private val appContext = context.applicationContext

    override val isSupported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    override fun latestAbnormalExit(afterTimestampMs: Long): DetectedExit? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return latestAbnormalExitApi30(afterTimestampMs)
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun latestAbnormalExitApi30(afterTimestampMs: Long): DetectedExit? {
        val activityManager = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return null
        val exitReasons = activityManager.getHistoricalProcessExitReasons(
            appContext.packageName,
            0,
            10,
        )
        var latest: DetectedExit? = null
        for (info in exitReasons) {
            if (info.timestamp <= afterTimestampMs) continue
            val reason = when (info.reason) {
                ApplicationExitInfo.REASON_CRASH -> AbnormalExitReason.CRASH
                ApplicationExitInfo.REASON_CRASH_NATIVE -> AbnormalExitReason.NATIVE_CRASH
                ApplicationExitInfo.REASON_ANR -> AbnormalExitReason.ANR
                ApplicationExitInfo.REASON_LOW_MEMORY -> AbnormalExitReason.LOW_MEMORY
                ApplicationExitInfo.REASON_SIGNALED -> AbnormalExitReason.SIGNALED
                ApplicationExitInfo.REASON_INITIALIZATION_FAILURE ->
                    AbnormalExitReason.INITIALIZATION_FAILURE

                else -> null
            } ?: continue
            if (latest == null || info.timestamp > latest.timestampMs) {
                latest = DetectedExit(
                    reason = reason,
                    timestampMs = info.timestamp,
                    systemDetected = true,
                )
            }
        }
        return latest
    }
}

class SharedPreferencesExitMarkerStore(context: Context) : ExitMarkerStore {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val snapshotFile = File(File(appContext.filesDir, DIR_NAME), SNAPSHOT_FILE)

    override fun readPendingExit(): PendingExitMarker? {
        val reason = AbnormalExitReason.fromCode(prefs.getString(KEY_REASON, null))
            ?: return null
        val timestampMs = prefs.getLong(KEY_TIMESTAMP, 0L)
        val systemDetected = prefs.getBoolean(KEY_SYSTEM_DETECTED, false)
        val hasSnapshot = prefs.getBoolean(KEY_HAS_SNAPSHOT, false) &&
            snapshotFile.exists() && snapshotFile.length() > 0L
        return PendingExitMarker(
            reason = reason,
            timestampMs = timestampMs,
            systemDetected = systemDetected,
            hasSnapshot = hasSnapshot,
        )
    }

    override fun readPendingSnapshotLines(): List<String> {
        if (!snapshotFile.exists()) return emptyList()
        return runCatching {
            snapshotFile.readLines(Charsets.UTF_8).filter { it.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    @SuppressLint("ApplySharedPref")
    override fun writePendingExit(marker: PendingExitMarker, snapshotLines: List<String>) {
        val snapshotWritten = if (snapshotLines.isNotEmpty()) {
            runCatching { writeSnapshot(snapshotLines) }.getOrDefault(false)
        } else {
            runCatching { snapshotFile.delete() }.getOrDefault(false)
            false
        }
        prefs.edit()
            .putString(KEY_REASON, marker.reason.code)
            .putLong(KEY_TIMESTAMP, marker.timestampMs)
            .putBoolean(KEY_SYSTEM_DETECTED, marker.systemDetected)
            .putBoolean(KEY_HAS_SNAPSHOT, snapshotWritten)
            .commit()
    }

    private fun writeSnapshot(snapshotLines: List<String>): Boolean {
        val dir = snapshotFile.parentFile ?: return false
        if (!dir.exists() && !dir.mkdirs()) return false
        val temp = File(dir, "$SNAPSHOT_FILE.tmp")
        temp.writeText(
            snapshotLines.joinToString(separator = "\n", postfix = "\n"),
            Charsets.UTF_8,
        )
        if (snapshotFile.exists() && !snapshotFile.delete()) {
            temp.delete()
            return false
        }
        if (!temp.renameTo(snapshotFile)) {
            snapshotFile.writeText(temp.readText(Charsets.UTF_8), Charsets.UTF_8)
            temp.delete()
        }
        return snapshotFile.exists() && snapshotFile.length() > 0L
    }

    @SuppressLint("ApplySharedPref")
    override fun clearPendingExit() {
        runCatching { snapshotFile.delete() }
        prefs.edit()
            .remove(KEY_REASON)
            .remove(KEY_TIMESTAMP)
            .remove(KEY_SYSTEM_DETECTED)
            .remove(KEY_HAS_SNAPSHOT)
            .commit()
    }

    override fun readLastSystemCheckTimestampMs(): Long =
        prefs.getLong(KEY_LAST_SYSTEM_CHECK, 0L)

    @SuppressLint("ApplySharedPref")
    override fun writeLastSystemCheckTimestampMs(timestampMs: Long) {
        prefs.edit().putLong(KEY_LAST_SYSTEM_CHECK, timestampMs).commit()
    }

    companion object {
        private const val PREFS_NAME = "diagnostics_exit_state"
        private const val DIR_NAME = "diagnostics"
        private const val SNAPSHOT_FILE = "pending_exit.jsonl"
        private const val KEY_REASON = "pending_exit_reason"
        private const val KEY_TIMESTAMP = "pending_exit_timestamp_ms"
        private const val KEY_SYSTEM_DETECTED = "pending_exit_system_detected"
        private const val KEY_HAS_SNAPSHOT = "pending_exit_has_snapshot"
        private const val KEY_LAST_SYSTEM_CHECK = "last_system_exit_check_ms"
    }
}
