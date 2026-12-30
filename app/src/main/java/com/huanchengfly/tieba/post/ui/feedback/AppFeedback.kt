package com.huanchengfly.tieba.post.ui.feedback

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import com.huanchengfly.tieba.post.findActivity
import com.huanchengfly.tieba.post.utils.ThemeUtil
import kotlinx.coroutines.delay
import java.lang.ref.WeakReference
import java.util.UUID

object AppFeedback {
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private var foreground: WeakReference<ComponentActivity>? = null
    private var overlay: FeedbackOverlay? = null
    private val bottomClearances = LinkedHashMap<String, Dp>()
    internal var bottomClearanceDp by mutableStateOf(0.dp)
        private set

    internal fun setBottomClearance(token: String, clearance: Dp) {
        synchronized(bottomClearances) {
            if (clearance > 0.dp) {
                bottomClearances[token] = clearance
            } else {
                bottomClearances.remove(token)
            }
            bottomClearanceDp = bottomClearances.values.maxOrNull() ?: 0.dp
        }
    }

    internal fun removeBottomClearance(token: String) {
        synchronized(bottomClearances) {
            if (bottomClearances.remove(token) != null) {
                bottomClearanceDp = bottomClearances.values.maxOrNull() ?: 0.dp
            }
        }
    }

    internal fun onResume(activity: ComponentActivity) {
        if (foreground?.get() !== activity) {
            overlay?.dispose()
            overlay = null
            foreground = WeakReference(activity)
        }
    }

    internal fun onPause(activity: ComponentActivity) {
        if (foreground?.get() === activity) {
            overlay?.dispose()
            overlay = null
            foreground = null
        }
    }

    @JvmStatic
    @JvmOverloads
    fun show(context: Context, message: CharSequence, long: Boolean = false) {
        val text = message.toString()
        if (text.isBlank()) return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            display(context, text, long)
        } else {
            mainHandler.post { display(context, text, long) }
        }
    }

    @JvmStatic
    fun showLong(context: Context, message: CharSequence) = show(context, message, true)

    @JvmStatic
    fun short(context: Context, resId: Int, vararg args: Any) = show(context, context.getString(resId, *args))

    private fun display(context: Context, message: String, long: Boolean) {
        val activity = foreground?.get() ?: context.findActivity() as? ComponentActivity
        if (activity != null && !activity.isFinishing && !activity.isDestroyed &&
            activity.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        ) {
            onResume(activity)
            val host = overlay ?: FeedbackOverlay.attach(activity)?.also { overlay = it }
            if (host != null) {
                host.show(message, long)
                return
            }
        }
        runCatching {
            Toast.makeText(context.applicationContext, message, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
        }
    }
}

private class FeedbackMessage(val text: String, val timeoutMillis: Long)

private class FeedbackOverlay(private val view: ComposeView) {
    private var message by mutableStateOf<FeedbackMessage?>(null)

    init {
        view.setContent {
            val current = message
            if (current != null) {
                val accessibility = LocalAccessibilityManager.current
                LaunchedEffect(current) {
                    delay(accessibility?.calculateRecommendedTimeoutMillis(
                        originalTimeoutMillis = current.timeoutMillis,
                        containsText = true,
                    ) ?: current.timeoutMillis)
                    if (message === current) message = null
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(bottom = AppFeedback.bottomClearanceDp),
                    contentAlignment = Alignment.Center,
                ) {
                    FeedbackSurface(dark = ThemeUtil.isNightMode(ThemeUtil.themeState.value)) {
                        FeedbackText(current.text, Modifier.padding(vertical = 12.dp))
                    }
                }
            }
        }
    }

    fun show(text: String, long: Boolean) {
        message = FeedbackMessage(text, if (long) 5000L else 2800L)
    }

    fun dispose() {
        (view.parent as? FrameLayout)?.removeView(view)
    }

    companion object {
        fun attach(activity: ComponentActivity): FeedbackOverlay? {
            val decor = activity.window.decorView as? FrameLayout ?: return null
            val view = ComposeView(activity).apply {
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
            }
            val overlay = FeedbackOverlay(view)
            decor.addView(view, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
            return overlay
        }
    }
}

@Composable
fun RegisterFeedbackBottomClearance(clearance: Dp) {
    val token = remember { UUID.randomUUID().toString() }
    DisposableEffect(token, clearance) {
        AppFeedback.setBottomClearance(token, clearance)
        onDispose {
            AppFeedback.removeBottomClearance(token)
        }
    }
}

@Composable
internal fun FeedbackSurface(dark: Boolean, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            shape = RoundedCornerShape(20.dp),
            color = if (dark) Color(0xFFE6E1E5) else Color(0xFF313033),
            contentColor = if (dark) Color(0xFF1C1B1F) else Color(0xFFF8F5F9),
            elevation = 3.dp,
        ) {
            Box(Modifier.padding(horizontal = 16.dp), content = { content() })
        }
    }
}

@Composable
internal fun FeedbackText(message: String, modifier: Modifier = Modifier) {
    Text(
        text = message,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    )
}
