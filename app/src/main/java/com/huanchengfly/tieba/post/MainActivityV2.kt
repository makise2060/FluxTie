package com.huanchengfly.tieba.post

import android.annotation.SuppressLint
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.MaterialTheme
import androidx.compose.material.ModalBottomSheetValue
import androidx.compose.material.Surface
import androidx.compose.material.SwipeableDefaults
import androidx.compose.material.Text
import androidx.compose.material.rememberModalBottomSheetState
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import android.view.KeyEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.ui.page.destinations.SearchPageDestination
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.doOnPreDraw
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.flowWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.navigation.plusAssign
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.github.panpf.sketch.compose.AsyncImage
import com.github.panpf.sketch.fetch.newFileUri
import com.github.panpf.sketch.request.DisplayRequest
import com.github.panpf.sketch.resize.Scale
import com.huanchengfly.tieba.post.components.transformations.SketchBlurTransformation
import androidx.compose.material.navigation.BottomSheetNavigator
import androidx.compose.material.navigation.ModalBottomSheetLayout
import androidx.compose.material.navigation.bottomSheet
import androidx.compose.material.navigation.rememberBottomSheetNavigator
import com.stoyanvuchev.systemuibarstweaker.SystemUIBarsTweaker
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.arch.BaseComposeActivity
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.emitGlobalEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.components.ClipBoardForumLink
import com.huanchengfly.tieba.post.components.ClipBoardLink
import com.huanchengfly.tieba.post.components.ClipBoardLinkDetector
import com.huanchengfly.tieba.post.components.ClipBoardThreadLink
import com.huanchengfly.tieba.post.diagnostics.DiagnosticsRuntime
import com.huanchengfly.tieba.post.ui.common.LocalContentFilters
import com.huanchengfly.tieba.post.ui.common.currentContentFilters
import com.huanchengfly.tieba.post.ui.page.settings.sync.WebDavAutomaticSync
import com.huanchengfly.tieba.post.ui.page.settings.PrivacyWelcome
import com.huanchengfly.tieba.post.services.NotifyJobService
import com.huanchengfly.tieba.post.rememberPreferenceAsState
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.NavGraphs
import com.huanchengfly.tieba.post.ui.page.destinations.ForumPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.MainPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.page.destinations.TopicDetailPageDestination
import com.huanchengfly.tieba.post.ui.page.main.MAIN_TAB_ID_NOTIFICATION
import com.huanchengfly.tieba.post.ui.page.main.home.HomeForumSkeleton
import com.huanchengfly.tieba.post.ui.utils.DevicePosture
import com.huanchengfly.tieba.post.ui.utils.isBookPosture
import com.huanchengfly.tieba.post.ui.utils.isSeparating
import com.huanchengfly.tieba.post.update.UpdateManager
import com.huanchengfly.tieba.post.ui.widgets.compose.AlertDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.AvatarIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Dialog
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogNegativeButton
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogPositiveButton
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.UpdateDialogHost
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberPostingRiskNoticeCleared
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.ClientUtils
import com.huanchengfly.tieba.post.utils.ImageCacheUtil
import com.huanchengfly.tieba.post.utils.JobServiceUtil
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.huanchengfly.tieba.post.utils.LocalReadThreadIds
import com.huanchengfly.tieba.post.utils.PermissionUtils
import com.huanchengfly.tieba.post.utils.PrivacyNotice
import com.huanchengfly.tieba.post.utils.PickMediasRequest
import com.huanchengfly.tieba.post.utils.QuickPreviewUtil
import com.huanchengfly.tieba.post.utils.StartupMetrics
import com.huanchengfly.tieba.post.utils.ThemeUtil
import com.huanchengfly.tieba.post.utils.TiebaUtil
import com.huanchengfly.tieba.post.utils.compose.LaunchActivityForResult
import com.huanchengfly.tieba.post.utils.compose.LaunchActivityRequest
import com.huanchengfly.tieba.post.utils.isIgnoringBatteryOptimizations
import com.huanchengfly.tieba.post.utils.newIntentFilter
import com.huanchengfly.tieba.post.utils.registerPickMediasLauncher
import com.huanchengfly.tieba.post.utils.requestIgnoreBatteryOptimizations
import com.huanchengfly.tieba.post.utils.requestPermission
import com.ramcosta.composedestinations.DestinationsNavHost
import com.ramcosta.composedestinations.animations.defaults.RootNavGraphDefaultAnimations
import com.ramcosta.composedestinations.animations.rememberAnimatedNavHostEngine
import com.ramcosta.composedestinations.spec.DestinationSpec
import com.ramcosta.composedestinations.spec.Direction
import com.ramcosta.composedestinations.spec.NavHostEngine
import com.ramcosta.composedestinations.utils.currentDestinationAsState
import com.ramcosta.composedestinations.utils.currentDestinationFlow
import com.ramcosta.composedestinations.utils.toDestinationsNavigator
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.huanchengfly.tieba.post.dataStore
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

val LocalNotificationCountFlow =
    staticCompositionLocalOf<Flow<Int>> { throw IllegalStateException("not allowed here!") }
val LocalDevicePosture =
    staticCompositionLocalOf<State<DevicePosture>> { throw IllegalStateException("not allowed here!") }
val LocalNavController =
    staticCompositionLocalOf<NavHostController> { throw IllegalStateException("not allowed here!") }
val LocalDestination = compositionLocalOf<DestinationSpec<*>?> { null }

/**
 * 外部入口（通知、快捷方式）请求主界面切到底栏某个 tab。
 *
 * 用 StateFlow 而不是 GlobalEvent：通知点击可能发生在冷启动（进程已被回收）时，
 * 事件流没有重放，请求会丢；StateFlow 的当前值能在 MainPage 首次组合时补上。
 * MainPage 消费后置空，避免配置变更/回栈时重复切 tab。
 */
class MainTabRequestState {
    private val request = MutableStateFlow<String?>(null)
    val tabId: StateFlow<String?> = request.asStateFlow()

    fun request(tabId: String) {
        request.value = tabId
    }

    fun consume() {
        request.value = null
    }
}

val LocalMainTabRequest =
    staticCompositionLocalOf<MainTabRequestState> { throw IllegalStateException("not allowed here!") }

@OptIn(ExperimentalMaterialApi::class)
@Composable
fun rememberBottomSheetNavigator(
    animationSpec: AnimationSpec<Float> = SwipeableDefaults.AnimationSpec,
    skipHalfExpanded: Boolean = false
): BottomSheetNavigator {
    val sheetState = rememberModalBottomSheetState(
        ModalBottomSheetValue.Hidden,
        animationSpec = animationSpec,
        skipHalfExpanded = skipHalfExpanded
    )
    return remember(sheetState) { BottomSheetNavigator(sheetState) }
}

@AndroidEntryPoint
class MainActivityV2 : BaseComposeActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val newMessageReceiver: BroadcastReceiver = NewMessageReceiver()
    private var newMessageReceiverRegistered = false

    @Inject
    lateinit var updateManager: UpdateManager

    private val notificationCountFlow: MutableSharedFlow<Int> =
        MutableSharedFlow(replay = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** 通知/快捷方式点击待消费的底栏 tab 请求 */
    private val mainTabRequest = MainTabRequestState()

    private val pickMediasLauncher =
        registerPickMediasLauncher {
            emitGlobalEvent(GlobalEvent.SelectedImages(it.id, it.uris))
        }

    private val mLaunchActivityForResultLauncher = registerForActivityResult(
        LaunchActivityForResult()
    ) {
        emitGlobalEvent(GlobalEvent.ActivityResult(it.requesterId, it.resultCode, it.intent))
    }

    private val devicePostureFlow: StateFlow<DevicePosture> by lazy {
        WindowInfoTracker.getOrCreate(this)
            .windowLayoutInfo(this)
            .flowWithLifecycle(lifecycle)
            .map { layoutInfo ->
                val foldingFeature =
                    layoutInfo.displayFeatures
                        .filterIsInstance<FoldingFeature>()
                        .firstOrNull()
                when {
                    isBookPosture(foldingFeature) ->
                        DevicePosture.BookPosture(foldingFeature.bounds)

                    isSeparating(foldingFeature) ->
                        DevicePosture.Separating(foldingFeature.bounds, foldingFeature.orientation)

                    else -> DevicePosture.NormalPosture
                }
            }
            .stateIn(
                scope = lifecycleScope,
                started = SharingStarted.Eagerly,
                initialValue = DevicePosture.NormalPosture
            )
    }

    private var direction: Direction? = null
    private var waitingNavCollectorToNavigate = AtomicBoolean(false)
    private var myNavController: NavHostController? = null
        set(value) {
            field = value
            if (value != null && waitingNavCollectorToNavigate.get() && direction != null) {
                launch {
                    value.currentDestinationFlow
                        .take(1)
                        .collect {
                            if (waitingNavCollectorToNavigate.get() && direction != null) {
                                value.toDestinationsNavigator().navigate(direction!!)
                                waitingNavCollectorToNavigate.set(false)
                                direction = null
                            }
                        }
                }
            }
        }

    private fun navigate(direction: Direction) {
        if (myNavController == null) {
            waitingNavCollectorToNavigate.set(true)
            this.direction = direction
        } else {
            myNavController?.toDestinationsNavigator()?.navigate(direction)
        }
    }

    private fun checkIntent(intent: Intent): Boolean {
        val data = intent.data
        if (data?.scheme == "tblite" && data.host == "widget-topic") {
            val topicId = data.pathSegments.singleOrNull()?.toLongOrNull()?.takeIf { it > 0 } ?: return true
            val title = data.getQueryParameter("title").orEmpty().take(120)
            navigate(TopicDetailPageDestination(topicId, title))
            return true
        }
        // 通知点击：tblite://notifications/{initialTab} → 切底栏「消息」tab（issue #32）
        if (data?.scheme == "tblite" && data.host == "notifications") {
            openNotificationsTab()
            return true
        }
        return if (data?.scheme == "com.baidu.tieba" && data.host == "unidispatch") {
            val uri = data
            when (uri.path.orEmpty().lowercase()) {
                "/frs" -> {
                    val forumName = uri.getQueryParameter("kw") ?: return true
                    navigate(ForumPageDestination(forumName))
                }

                "/pb" -> {
                    val threadId = uri.getQueryParameter("tid")?.toLongOrNull() ?: return true
                    navigate(ThreadPageDestination(threadId))
                }
            }
            true
        } else return if (data?.host == "tieba.baidu.com") {
            val uri = data
            val path = uri.path.orEmpty().lowercase()
            when {
                path == "/f" -> {
                    val forumName = uri.getQueryParameter("kw") ?: return true
                    navigate(ForumPageDestination(forumName))
                }

                path.startsWith("/p/") -> {
                    val threadId = uri.pathSegments.getOrNull(1)?.toLongOrNull() ?: return true
                    navigate(ThreadPageDestination(threadId))
                }

                // 移动端跳转形态：/p?kz=<tid>、/mo/q/m?kz=<tid>（issue #19）
                path == "/p" || path == "/mo/q/m" -> {
                    val threadId = uri.getQueryParameter("kz")?.toLongOrNull()
                        ?: uri.getQueryParameter("tid")?.toLongOrNull()
                        ?: return true
                    navigate(ThreadPageDestination(threadId))
                }
            }
            true
        } else {
            false
        }
    }

    /**
     * 切到「消息」tab。
     *
     * 冷启动时 NavController 尚未创建，请求先落在 [MainTabRequestState] 里等 MainPage 首次组合消费；
     * 已运行时若当前停在帖子/设置等页面，先回主界面，否则 MainPage 不参与组合、收不到切 tab 请求。
     */
    private fun openNotificationsTab() {
        mainTabRequest.request(MAIN_TAB_ID_NOTIFICATION)
        myNavController?.popBackStack(MainPageDestination.route, inclusive = false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (myNavController == null) setIntent(intent)
        if (!checkIntent(intent)) {
            myNavController?.handleDeepLink(intent)
        }
        if (myNavController != null) handleUpdateIntent(intent)
    }

    /** 通知点击「安装更新」入口（单例状态在手时直接进安装流程）。 */
    private fun handleUpdateIntent(intent: Intent) {
        if (intent.getBooleanExtra(UpdateManager.EXTRA_INSTALL_UPDATE, false)) {
            intent.removeExtra(UpdateManager.EXTRA_INSTALL_UPDATE)
            updateManager.installOrPrompt(this)
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !AccountUtil.isLoggedIn()) return
        launch {
            // 用户拒绝过就不再主动请求（issue #24），需要时到系统设置里开启
            val denied = runCatching {
                dataStore.data.first()[booleanPreferencesKey("notification_permission_denied")] ?: false
            }.getOrDefault(false)
            if (denied || isFinishing || isDestroyed) return@launch
            runCatching {
                requestPermission {
                    permissions = listOf(PermissionUtils.POST_NOTIFICATIONS)
                    description = getString(R.string.desc_permission_post_notifications)
                    onGranted = {
                        // 曾拒绝后又授权，重置标记以便再次拒绝时仍能提示
                        dataStore.putBoolean("notification_permission_denied", false)
                    }
                    onDenied = {
                        dataStore.putBoolean("notification_permission_denied", true)
                    }
                    onCancel = {
                        dataStore.putBoolean("notification_permission_denied", true)
                    }
                }
            }
        }
    }

    private fun initAutoSign() {
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                AccountUtil.activeUidChanges.collectLatest { uid ->
                    if (uid != null) withContext(Dispatchers.IO) {
                        try {
                            TiebaUtil.initAutoSign(this@MainActivityV2)
                        } catch (cancelled: kotlinx.coroutines.CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            android.util.Log.w("AutoSignScheduler", "first-open sign failed", error)
                        }
                    }
                }
            }
        }
    }

    private fun startNotificationMonitoring() {
        runCatching {
            if (!newMessageReceiverRegistered) {
                ContextCompat.registerReceiver(
                    this,
                    newMessageReceiver,
                    newIntentFilter(NotifyJobService.ACTION_NEW_MESSAGE),
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                newMessageReceiverRegistered = true
            }
            startService(Intent(this, NotifyJobService::class.java))
            val builder = JobInfo.Builder(
                JobServiceUtil.getJobId(this),
                ComponentName(this, NotifyJobService::class.java)
            )
                .setPersisted(true)
                .setPeriodic(30 * 60 * 1000L)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            val jobScheduler = getSystemService(Context.JOB_SCHEDULER_SERVICE) as JobScheduler
            jobScheduler.schedule(builder.build())
        }
    }

    private var localScreenReady = false
    private val firstPreDraw = kotlinx.coroutines.CompletableDeferred<Unit>()
    private val postingRiskCleared = kotlinx.coroutines.CompletableDeferred<Unit>()

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_K) {
                myNavController?.let { nav ->
                    if (nav.currentDestination?.route != SearchPageDestination.route) {
                        nav.navigate(SearchPageDestination.route)
                    }
                }
                return true
            }
            if ((event.isCtrlPressed && event.keyCode == KeyEvent.KEYCODE_R) ||
                event.keyCode == KeyEvent.KEYCODE_F5
            ) {
                lifecycleScope.launch {
                    emitGlobalEvent(GlobalEvent.Refresh(key = "home"))
                    emitGlobalEvent(GlobalEvent.Refresh(key = "explore"))
                }
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        val splashDeadline = SystemClock.uptimeMillis() + MotionTokens.DurationSlow
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { !localScreenReady && SystemClock.uptimeMillis() < splashDeadline }
        StartupMetrics.mark("activity_created")
        val splashDark = if (appPreferences.followSystemNight) App.isSystemNight else ThemeUtil.isNightMode()
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(
            if (splashDark) android.graphics.Color.BLACK else android.graphics.Color.WHITE,
        ))
        window.decorView.doOnPreDraw { view ->
            view.post {
                firstPreDraw.complete(Unit)
                DiagnosticsRuntime.attachFrameMonitor(this)
            }
        }
        intent?.let(::checkIntent)
        launch {
            PrivacyNotice.awaitAcceptance()
            ClientUtils.setActiveTimestamp()
            postingRiskCleared.await()
            intent?.let(::handleUpdateIntent)
            delay(2600)
            requestNotificationPermission()
        }
        launch {
            PrivacyNotice.awaitAcceptance()
            firstPreDraw.await()
            updateManager.autoCheckIfNeeded()
        }
        lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                PrivacyNotice.awaitAcceptance()
                firstPreDraw.await()
                startNotificationMonitoring()
            }
        }
    }

    override fun onCreateContent(systemUiController: SystemUIBarsTweaker) {
        super.onCreateContent(systemUiController)
        lifecycleScope.launch {
            PrivacyNotice.awaitAcceptance()
            firstPreDraw.await()
            initAutoSign()
            AccountUtil.activeUidChanges.collectLatest { uid ->
                val account = AccountUtil.currentAccount?.takeIf { it.uid == uid } ?: return@collectLatest
                AccountUtil.fetchAccountFlow(account)
                    .catch { error -> toastShort(error.getErrorMessage()) }
                    .collect()
            }
        }
    }

    override fun onDestroy() {
        if (newMessageReceiverRegistered) unregisterReceiver(newMessageReceiver)
        super.onDestroy()
        if (isFinishing && appPreferences.clearCacheOnExit) {
            // 退出时后台清理图片缓存（尽力而为，进程存活期间完成；issue #26）
            CoroutineScope(Dispatchers.IO).launch {
                runCatching { ImageCacheUtil.clearImageAllCache(applicationContext) }
            }
        }
    }

    private fun openClipBoardLink(link: ClipBoardLink) {
        when (link) {
            is ClipBoardThreadLink -> {
                myNavController?.navigate(Uri.parse("tblite://thread/${link.threadId}"))
            }

            is ClipBoardForumLink -> {
                myNavController?.navigate(Uri.parse("tblite://forum/${link.forumName}"))
            }

            else -> {
//                launchUrl(this, link.url)
            }
        }
    }

    @Composable
    private fun ClipBoardDetectDialog() {
        val previewInfo by ClipBoardLinkDetector.previewInfoStateFlow.collectAsState()

        val dialogState = rememberDialogState()

        LaunchedEffect(previewInfo) {
            if (previewInfo != null) {
                dialogState.show()
            }
        }

        Dialog(
            dialogState = dialogState,
            title = {
                Text(text = stringResource(id = R.string.title_dialog_clip_board_tieba_url))
            },
            buttons = {
                DialogPositiveButton(text = stringResource(id = R.string.button_open)) {
                    previewInfo?.let {
                        openClipBoardLink(it.clipBoardLink)
                    }
                }
                DialogNegativeButton(text = stringResource(id = R.string.btn_close))
            },
        ) {
            previewInfo?.let {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    border = BorderStroke(1.dp, ExtendedTheme.colors.divider),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        it.icon?.let { icon ->
                            if (icon.type == QuickPreviewUtil.Icon.TYPE_DRAWABLE_RES) {
                                AvatarIcon(
                                    resId = icon.res,
                                    size = Sizes.Medium,
                                    contentDescription = null
                                )
                            } else {
                                Avatar(
                                    data = icon.url,
                                    size = Sizes.Medium,
                                    contentDescription = null
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            it.title?.let { title ->
                                Text(text = title, style = MaterialTheme.typography.subtitle1)
                            }
                            it.subtitle?.let { subtitle ->
                                Text(text = subtitle, style = MaterialTheme.typography.body2)
                            }
                        }
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalMaterialApi::class)
    @Composable
    override fun Content() {
        val privacyDecision by PrivacyNotice.decision.collectAsState()
        if (privacyDecision != null) SideEffect { localScreenReady = true }
        if (privacyDecision != true) {
            if (privacyDecision == false) {
                PrivacyWelcome(onExit = { finish() })
            } else {
                Column(
                    Modifier.fillMaxSize()
                        .background(ExtendedTheme.colors.windowBackground)
                        .safeDrawingPadding()
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.h6,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    )
                    HomeForumSkeleton(listSingle = false)
                }
            }
            return
        }
        val okSignAlertDialogState = rememberDialogState()
        if (rememberPostingRiskNoticeCleared()) {
            SideEffect { postingRiskCleared.complete(Unit) }
            ClipBoardDetectDialog()
            UpdateDialogHost(updateManager)
        }
        WebDavAutomaticSync(lifecycle)
        AlertDialog(
            dialogState = okSignAlertDialogState,
            title = { Text(text = stringResource(id = R.string.title_dialog_oksign_battery_optimization)) },
            content = { Text(text = stringResource(id = R.string.message_dialog_oksign_battery_optimization)) },
            buttons = {
                DialogPositiveButton(
                    text = stringResource(id = R.string.button_go_to_ignore_battery_optimization),
                    onClick = {
                        requestIgnoreBatteryOptimizations()
                    }
                )
                DialogNegativeButton(
                    text = stringResource(id = R.string.button_cancel)
                )
                DialogNegativeButton(
                    text = stringResource(id = R.string.button_dont_remind_again),
                    onClick = {
                        appPreferences.ignoreBatteryOptimizationsDialog = true
                    }
                )
            },
        )
        LaunchedEffect(Unit) {
            onGlobalEvent<GlobalEvent.StartSelectImages> {
                pickMediasLauncher.launch(
                    PickMediasRequest(it.id, it.maxCount, it.mediaType)
                )
            }
            onGlobalEvent<GlobalEvent.StartActivityForResult> {
                mLaunchActivityForResultLauncher.launch(
                    LaunchActivityRequest(
                        it.requesterId,
                        it.intent
                    )
                )
            }
        }
        TiebaLiteLocalProvider {
            TranslucentThemeBackground {
                val navController = rememberNavController()
                val engine = TiebaNavHostDefaults.rememberNavHostEngine(LocalReducedMotion.current)
                val navigator = TiebaNavHostDefaults.rememberBottomSheetNavigator()
                remember(navController, navigator) {
                    navController.navigatorProvider += navigator
                }
                val currentDestination by navController.currentDestinationAsState()

                // 预测性返回开关:关闭时以高优先级回调接管返回,直接执行导航弹栈
                // (无手势预览),系统级 predictive back 预览由 manifest 的
                // enableOnBackInvokedCallback + navigation 库在开关开启时生效。
                // 回调只在导航栈可弹时启用：栈底时放行系统返回，否则侧滑/返回键
                // 会被这里的空 navigateUp() 吃掉，无法退出应用（issue #43）
                val predictiveBack by rememberPreferenceAsState(
                    key = booleanPreferencesKey("predictive_back"),
                    defaultValue = true
                )
                if (!predictiveBack) {
                    val backDispatcher = LocalOnBackPressedDispatcherOwner.current
                    val backCallback = remember(navController) {
                        object : OnBackPressedCallback(false) {
                            override fun handleOnBackPressed() {
                                navController.navigateUp()
                            }
                        }
                    }
                    val isAtRoot = currentDestination?.route == NavGraphs.root.startRoute.route
                    SideEffect {
                        backCallback.isEnabled = !isAtRoot
                    }
                    DisposableEffect(backDispatcher) {
                        backDispatcher?.onBackPressedDispatcher?.addCallback(
                            backDispatcher,
                            backCallback
                        )
                        onDispose { backCallback.remove() }
                    }
                }

                val isCompactWindow = LocalRootWindowSizeClass.current.widthSizeClass ==
                    com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass.Compact
                CompositionLocalProvider(
                    LocalNavController provides navController,
                    LocalDestination provides currentDestination,
                    LocalContentFilters provides currentContentFilters(),
                ) {
                    ModalBottomSheetLayout(
                        bottomSheetNavigator = navigator,
                        sheetShape = if (isCompactWindow) {
                            RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                        } else {
                            RoundedCornerShape(0.dp)
                        },
                        sheetBackgroundColor = if (isCompactWindow) {
                            ExtendedTheme.colors.windowBackground
                        } else {
                            Color.Transparent
                        },
                        sheetElevation = if (isCompactWindow) 16.dp else 0.dp,
                        scrimColor = Color.Black.copy(alpha = 0.32f),
                    ) {
                        DestinationsNavHost(
                            navController = navController,
                            navGraph = NavGraphs.root,
                            engine = engine,
                        )
                    }
                }

                SideEffect {
                    myNavController = navController
                }
            }
        }
    }

    @Composable
    private fun TranslucentThemeBackground(
        modifier: Modifier = Modifier,
        content: @Composable () -> Unit,
    ) {
        val context = LocalContext.current
        val backgroundPath by context.dataStore.collectPreferenceAsState(
            key = stringPreferencesKey("translucent_theme_background_path"),
            defaultValue = ""
        )
        val backgroundAlpha by context.dataStore.collectPreferenceAsState(
            key = intPreferencesKey("translucent_background_alpha"),
            defaultValue = 255
        )
        val backgroundBlur by context.dataStore.collectPreferenceAsState(
            key = intPreferencesKey("translucent_background_blur"),
            defaultValue = 0
        )
        Surface(
            color = ExtendedTheme.colors.windowBackground,
            modifier = modifier.fillMaxSize()
        ) {
            if (backgroundPath.isNotBlank()) {
                val request = remember(backgroundPath, backgroundBlur) {
                    DisplayRequest(context, newFileUri(backgroundPath)) {
                        resizeScale(Scale.CENTER_CROP)
                        if (backgroundBlur > 0) {
                            transformations(SketchBlurTransformation(backgroundBlur))
                        }
                    }
                }
                AsyncImage(
                    request = request,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = backgroundAlpha.coerceIn(0, 255) / 255f
                        },
                    contentScale = ContentScale.Crop
                )
            }
            content()
        }
    }

    @Composable
    fun TiebaLiteLocalProvider(content: @Composable () -> Unit) {
        val readThreadIdsFlow = remember { HistoryUtil.getThreadIdsFlow() }
        val readThreadIds by readThreadIdsFlow.collectAsState(initial = emptySet())
        CompositionLocalProvider(
            LocalNotificationCountFlow provides notificationCountFlow,
            LocalDevicePosture provides devicePostureFlow.collectAsState(),
            LocalMainTabRequest provides mainTabRequest,
            LocalReadThreadIds provides readThreadIds,
        ) {
            content()
        }
    }

    private inner class NewMessageReceiver : BroadcastReceiver() {
        @SuppressLint("RestrictedApi")
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == NotifyJobService.ACTION_NEW_MESSAGE) {
                val channel = intent.getStringExtra("channel")
                val count = intent.getIntExtra("count", 0)
                if (channel != null && channel == NotifyJobService.CHANNEL_TOTAL) {
                    lifecycleScope.launch {
                        notificationCountFlow.emit(count)
                    }
                }
            }
        }
    }
}

private object TiebaNavHostDefaults {
    private val SlideSpec = tween<IntOffset>(MotionTokens.DurationHandover, easing = MotionTokens.EasingStandard)
    private val FadeInSpec = tween<Float>(MotionTokens.DurationNormal, easing = MotionTokens.EasingEnter)
    private val FadeOutSpec = tween<Float>(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)
    private val BottomSheetSpec = spring<Float>(dampingRatio = 1f, stiffness = 500f)

    @Composable
    @OptIn(ExperimentalMaterialApi::class, ExperimentalAnimationApi::class)
    fun rememberNavHostEngine(reducedMotion: Boolean): NavHostEngine {
        val reducedMotionState = rememberUpdatedState(reducedMotion)
        val rootDefaultAnimations = remember(reducedMotionState) {
            RootNavGraphDefaultAnimations(
                enterTransition = {
                    if (reducedMotionState.value) EnterTransition.None
                    else slideInHorizontally(SlideSpec) { it / 6 } + fadeIn(FadeInSpec)
                },
                exitTransition = {
                    if (reducedMotionState.value) ExitTransition.None
                    else slideOutHorizontally(SlideSpec) { -it / 10 } + fadeOut(FadeOutSpec)
                },
                popEnterTransition = {
                    if (reducedMotionState.value) EnterTransition.None
                    else slideInHorizontally(SlideSpec) { -it / 10 } + fadeIn(FadeInSpec)
                },
                popExitTransition = {
                    if (reducedMotionState.value) ExitTransition.None
                    else slideOutHorizontally(SlideSpec) { it / 6 } + fadeOut(FadeOutSpec)
                },
            )
        }
        return rememberAnimatedNavHostEngine(
            navHostContentAlignment = Alignment.TopStart,
            rootDefaultAnimations = rootDefaultAnimations,
        )
    }

    @OptIn(ExperimentalMaterialApi::class)
    @Composable
    fun rememberBottomSheetNavigator(): BottomSheetNavigator {
        // animationSpec 必须保持稳定：Compose Material 的 rememberModalBottomSheetState 会以
        // animationSpec 为 key 重建实例，导致 BottomSheetNavigator 重建并触发 NavController 崩溃（issue #70）。
        return rememberBottomSheetNavigator(
            animationSpec = BottomSheetSpec,
            skipHalfExpanded = true
        )
    }
}
