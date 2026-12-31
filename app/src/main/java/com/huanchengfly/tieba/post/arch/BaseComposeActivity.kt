package com.huanchengfly.tieba.post.arch

import android.content.Intent
import android.os.Bundle
import android.os.Parcelable
import androidx.activity.compose.setContent
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.stoyanvuchev.systemuibarstweaker.SystemBarStyle
import com.stoyanvuchev.systemuibarstweaker.SystemUIBarsTweaker
import com.stoyanvuchev.systemuibarstweaker.rememberSystemUIBarsTweaker
import com.huanchengfly.tieba.post.activities.BaseActivity
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowSizeClass
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.calculateWindowSizeClass
import com.huanchengfly.tieba.post.ui.feedback.AppFeedback
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccountProvider
import com.huanchengfly.tieba.post.utils.ThemeUtil

abstract class BaseComposeActivityWithParcelable<DATA : Parcelable> : BaseComposeActivityWithData<DATA>() {
    abstract val dataExtraKey: String

    override fun parseData(intent: Intent): DATA? {
        return intent.extras?.getParcelable(dataExtraKey)
    }
}

abstract class BaseComposeActivityWithData<DATA> : BaseComposeActivity() {
    var data: DATA? = null

    abstract fun parseData(intent: Intent): DATA?

    override fun onCreate(savedInstanceState: Bundle?) {
        data = parseData(intent)
        super.onCreate(savedInstanceState)
    }

    @Composable
    final override fun Content() {
        data?.let { data ->
            Content(data)
        }
    }

    @Composable
    abstract fun Content(data: DATA)
}

abstract class BaseComposeActivity : BaseActivity<Nothing>() {
    override val isNeedImmersionBar: Boolean = false
    override val isNeedFixBg: Boolean = false
    override val isNeedSetTheme: Boolean = false

    /** 全屏沉浸式页面（如看图页）可置 true，避免基类在获焦/重组时覆写状态栏样式导致清除 IMMERSIVE_STICKY */
    protected open val useImmersiveSystemBars: Boolean = false

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (useImmersiveSystemBars) return
        // 部分 ROM（如 MIUI/HyperOS）会在窗口焦点变化时重置状态栏外观，此处强制刷新
        if (hasFocus) {
            WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars =
                ThemeUtil.isStatusBarFontDark()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            TiebaLiteTheme {
                val systemUIBarsTweaker = rememberSystemUIBarsTweaker()
                if (!useImmersiveSystemBars) {
                    SideEffect {
                        val statusBarDarkIcons = ThemeUtil.isStatusBarFontDark()
                        val navigationBarDarkIcons = ThemeUtil.isNavigationBarFontDark()

                        systemUIBarsTweaker.tweakStatusBarStyle(
                            SystemBarStyle(
                                color = Color.Transparent,
                                darkIcons = statusBarDarkIcons
                            )
                        )
                        systemUIBarsTweaker.tweakNavigationBarStyle(
                            SystemBarStyle(
                                color = Color.Transparent,
                                darkIcons = navigationBarDarkIcons
                            )
                        )
                    }
                }

                LaunchedEffect(key1 = "onCreateContent") {
                    onCreateContent(systemUIBarsTweaker)
                }

                LocalAccountProvider {
                    val windowSizeClass = calculateWindowSizeClass(activity = this)
                    CompositionLocalProvider(
                        LocalRootWindowSizeClass provides windowSizeClass,
                        LocalWindowSizeClass provides windowSizeClass,
                    ) {
                        Content()
                    }
                }
            }
        }
    }

    /**
     * 在创建内容前执行
     *
     * @param systemUIBarsTweaker SystemUIBarsTweaker
     */
    open fun onCreateContent(
        systemUIBarsTweaker: SystemUIBarsTweaker
    ) {}

    @Composable
    abstract fun Content()

    fun handleCommonEvent(event: CommonUiEvent) {
        when (event) {
            is CommonUiEvent.Toast -> {
                AppFeedback.show(this, event.message, event.length == android.widget.Toast.LENGTH_LONG)
            }

            else -> {}
        }
    }

    companion object {
        val LocalRootWindowSizeClass =
            staticCompositionLocalOf<WindowSizeClass> {
                WindowSizeClass.calculateFromSize(DpSize(0.dp, 0.dp))
            }

        val LocalWindowSizeClass =
            staticCompositionLocalOf<WindowSizeClass> {
                WindowSizeClass.calculateFromSize(DpSize(0.dp, 0.dp))
            }
    }
}



sealed interface CommonUiEvent : UiEvent {
    object ScrollToTop : CommonUiEvent

    object NavigateUp : CommonUiEvent

    data class Toast(
        val message: CharSequence,
        val length: Int = android.widget.Toast.LENGTH_SHORT
    ) : CommonUiEvent

    @Composable
    fun BaseViewModel<*, *, *, *>.bindScrollToTopEvent(
        lazyListState: LazyListState,
        staggeredGridState: LazyStaggeredGridState? = null,
    ) {
        onEvent<ScrollToTop> {
            lazyListState.scrollToItem(0, 0)
            staggeredGridState?.scrollToItem(0, 0)
        }
    }
}
