package com.huanchengfly.tieba.post.diagnostics

import android.app.Activity
import android.os.Build
import android.os.SystemClock
import android.view.Choreographer
import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

internal class AndroidDiagnosticsFrameMonitor(
    private val activity: ComponentActivity,
) : DefaultLifecycleObserver, Choreographer.FrameCallback {
    private val choreographer = Choreographer.getInstance()
    private val sampler = FrameSampler(
        refreshRateHz = { currentRefreshRate(activity) },
        nanoClock = { System.nanoTime() },
        elapsedClock = { SystemClock.elapsedRealtime() },
    )
    private var resumed = false
    private var sampling = false

    fun attach() {
        activity.lifecycle.addObserver(this)
        activity.lifecycleScope.launch {
            DiagnosticsRuntime.state.collect { state ->
                updateSampling(state.settings)
            }
        }
    }

    override fun onResume(owner: LifecycleOwner) {
        resumed = true
        DiagnosticsRuntime.recordLifecycle(LifecycleAction.ACTIVITY_RESUMED)
        updateSampling(DiagnosticsRuntime.state.value.settings)
    }

    override fun onPause(owner: LifecycleOwner) {
        resumed = false
        stopSampling()
        DiagnosticsRuntime.recordLifecycle(LifecycleAction.ACTIVITY_PAUSED)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!sampling) return
        sampler.onFrame()?.let { DiagnosticsRuntime.recordFrameSample(it) }
        if (sampling) {
            choreographer.postFrameCallback(this)
        }
    }

    private fun updateSampling(settings: DiagnosticsSettings) {
        val shouldSample = resumed &&
            settings.enabled &&
            settings.level == DiagnosticsLevel.DETAILED
        if (shouldSample) {
            startSampling()
        } else {
            stopSampling()
        }
    }

    private fun startSampling() {
        if (sampling) return
        sampling = true
        sampler.reset()
        choreographer.postFrameCallback(this)
    }

    private fun stopSampling() {
        if (!sampling) return
        sampling = false
        choreographer.removeFrameCallback(this)
        sampler.reset()
    }

    @Suppress("DEPRECATION")
    private fun currentRefreshRate(activity: Activity): Float {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display?.refreshRate?.takeIf { it > 0f } ?: 60f
        } else {
            activity.windowManager.defaultDisplay.refreshRate.takeIf { it > 0f } ?: 60f
        }
    }
}
