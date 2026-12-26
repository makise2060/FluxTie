package com.huanchengfly.tieba.post.ui.widgets.compose

import android.graphics.Matrix
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.BuildConfig
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.utils.IconPalette
import com.huanchengfly.tieba.post.utils.IconShape
import com.huanchengfly.tieba.post.utils.IconSpec
import com.huanchengfly.tieba.post.utils.LauncherIcons
import com.huanchengfly.tieba.post.utils.StartupMetrics
import com.huanchengfly.tieba.post.utils.appPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 系统启动窗中图标的真实可见尺寸与相对窗口中心的偏移，用于 Compose 首帧 1:1 零缝接管。
 */
data class SystemSplashIconMetrics(
    val sizePx: Int,
    val offsetXPx: Float,
    val offsetYPx: Float,
)

/**
 * 启动屏就绪信号：首页数据加载完成后置位，启动屏随之淡出。
 */
object SplashState {
    val ready = MutableStateFlow(false)

    /** 系统 SplashScreen 是否已开始退场交接 */
    val systemSplashDismissed = MutableStateFlow(false)

    /** 启动屏是否已结束（退场触发）——供启动静默检查等待，避免弹窗被遮挡。 */
    val finished = MutableStateFlow(false)

    /** 系统启动窗图标实测几何信息（若系统未提供则回退 160dp 居中） */
    val systemIconMetrics = MutableStateFlow<SystemSplashIconMetrics?>(null)

    fun markReady() {
        StartupMetrics.mark("splash_ready")
        ready.value = true
    }

    fun markSystemSplashDismissed() {
        systemSplashDismissed.value = true
    }

    fun updateSystemIconMetrics(metrics: SystemSplashIconMetrics) {
        systemIconMetrics.value = metrics
    }

    fun resetForLaunch() {
        ready.value = false
        systemSplashDismissed.value = false
        finished.value = false
        systemIconMetrics.value = null
    }

    fun reset() {
        ready.value = false
        finished.value = false
    }
}

/**
 * 与当前设备桌面及 Android 12+ 系统启动屏完全一致的 AdaptiveIcon 原生裁切轮廓：
 * - Pixel 等原生圆形桌面设备自动呈现正圆；
 * - HyperOS / MIUI / ColorOS / OneUI / MuMu 等圆角方块桌面设备自动呈现同款圆角/超椭圆轮廓。
 */
private fun createSystemAdaptiveIconShape(): Shape {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
        return RoundedCornerShape(percent = 22)
    }
    return object : Shape {
        override fun createOutline(
            size: Size,
            layoutDirection: LayoutDirection,
            density: Density
        ): Outline {
            val w = size.width.roundToInt().coerceAtLeast(1)
            val h = size.height.roundToInt().coerceAtLeast(1)
            val maskPath = runCatching {
                val adaptive = AdaptiveIconDrawable(null, null)
                adaptive.setBounds(0, 0, w, h)
                val path = android.graphics.Path(adaptive.iconMask)
                val bounds = RectF()
                path.computeBounds(bounds, true)
                if (bounds.isEmpty || bounds.width() < 1f || bounds.height() < 1f) {
                    null
                } else {
                    val scaleX = size.width / bounds.width()
                    val scaleY = size.height / bounds.height()
                    if (abs(scaleX - 1f) > 0.02f || abs(scaleY - 1f) > 0.02f ||
                        abs(bounds.left) > 1f || abs(bounds.top) > 1f
                    ) {
                        val matrix = Matrix().apply {
                            postTranslate(-bounds.left, -bounds.top)
                            postScale(scaleX, scaleY)
                        }
                        path.transform(matrix)
                    }
                    path
                }
            }.getOrNull()

            return if (maskPath != null) {
                Outline.Generic(maskPath.asComposePath())
            } else {
                RoundedCornerShape(percent = 22).createOutline(size, layoutDirection, density)
            }
        }
    }
}

private val SplashFontFamily = FontFamily(
    Font(R.font.roboto_regular),
    Font(R.font.roboto_medium, FontWeight.Medium),
)

// 零初速平滑起飞曲线：从系统启动窗静止态无突变柔和加速，中段舒展升腾，末端绵长稳停
private val FluidBuoyancyEasing = CubicBezierEasing(0.32f, 0.0f, 0.16f, 1.0f)

private data class BrandColorTokens(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
)

@Composable
private fun rememberBrandColorTokens(spec: IconSpec, isDarkSurface: Boolean): BrandColorTokens {
    val monetPrimary = colorResource(id = R.color.ic_launcher_new_themed_background)
    val monetLight = colorResource(id = R.color.ic_launcher_new_themed_foreground_1)
    return when (spec.palette) {
        IconPalette.AURORA -> if (isDarkSurface) {
            BrandColorTokens(Color(0xFF60A5FA), Color(0xFF38BDF8), Color(0xFFC084FC))
        } else {
            BrandColorTokens(Color(0xFF2563EB), Color(0xFF06B6D4), Color(0xFF8B5CF6))
        }
        IconPalette.HORIZON -> if (isDarkSurface) {
            BrandColorTokens(Color(0xFF38BDF8), Color(0xFF60A5FA), Color(0xFFFBBF24))
        } else {
            BrandColorTokens(Color(0xFF1D4ED8), Color(0xFF0284C7), Color(0xFFF59E0B))
        }
        IconPalette.GLACIER -> if (isDarkSurface) {
            BrandColorTokens(Color(0xFF38BDF8), Color(0xFF5EEAD4), Color(0xFF2DD4BF))
        } else {
            BrandColorTokens(Color(0xFF1D4ED8), Color(0xFF0284C7), Color(0xFF0D9488))
        }
        IconPalette.MONET -> BrandColorTokens(
            primary = if (isDarkSurface) monetLight else monetPrimary,
            secondary = lerpColor(monetPrimary, monetLight, 0.55f),
            tertiary = monetLight,
        )
    }
}

/**
 * 应用内启动屏（与系统 SplashScreen 零缝交接的一镜到底编排）：
 * 1. 首帧与系统启动窗 1:1 对齐：同背景色、同实测位置与尺寸、同设备原生 AdaptiveIcon 轮廓、
 *    完整呈现当前所选图标（不擦空重画），消除「方块跳变正圆」与「图案闪空重绘」的割裂；
 * 2. 系统启动窗撤离瞬间零延迟接管：沿同一设备图标轮廓荡出极光波纹与液态高光掠过，
 *    同步以流体浮力曲线平滑升腾至顶部徽标位，展开 FluxTie 品牌大标、同色系「为兴趣而生」
 *    流光徽章、液态水球 Loading 与底部版本号；
 * 3. 首页数据就绪后轻柔上浮淡出，全造型与浅暗模式严格同步。
 */
@Composable
fun AppSplashOverlay() {
    val context = LocalContext.current
    val splashEnabled = remember { context.appPreferences.splashAnimationEnabled }
    if (!splashEnabled) {
        LaunchedEffect(Unit) {
            SplashState.finished.value = true
        }
        return
    }

    val activeSpec = remember {
        LauncherIcons.resolveSpec(
            icon = context.appPreferences.appIcon,
            useThemed = context.appPreferences.useThemedIcon
        )
    }
    val systemDark = isSystemInDarkTheme()
    val effectiveIconDark = activeSpec.pinnedDark || (activeSpec.palette != IconPalette.MONET && systemDark)
    // 启动屏底色 colorSplashBg 跟随系统日夜模式，文字与徽章明暗随之对齐，避免与 App 内主题反色撞色
    val brandTokens = rememberBrandColorTokens(activeSpec, isDarkSurface = systemDark)
    val systemIconShape = remember { createSystemAdaptiveIconShape() }
    val iconMetrics by SplashState.systemIconMetrics.collectAsState()
    val density = LocalDensity.current

    val startIconSizeDp = remember(iconMetrics, density) {
        val px = iconMetrics?.sizePx
        if (px != null && px > 0) {
            with(density) { px.toDp() }.coerceIn(96.dp, 192.dp)
        } else {
            160.dp
        }
    }
    val startOffsetXDp = remember(iconMetrics, density) {
        with(density) { (iconMetrics?.offsetXPx ?: 0f).toDp() }
    }
    val startOffsetYDp = remember(iconMetrics, density) {
        with(density) { (iconMetrics?.offsetYPx ?: 0f).toDp() }
    }
    val targetHeaderScale = remember(startIconSizeDp) {
        (90.dp / startIconSizeDp).coerceIn(0.45f, 0.78f)
    }

    var visible by remember { mutableStateOf(true) }
    var isHeaderStage by remember { mutableStateOf(false) }

    // 唤醒微动效进度（0f -> 1f）：沿同一图标轮廓荡出极光波纹 + 玻璃高光掠过，不擦空原图案
    val wakeProgress = remember { Animatable(0f) }

    // 一镜到底流体浮力升腾至头部徽标位
    val logoTranslateX by animateDpAsState(
        targetValue = if (isHeaderStage) 0.dp else startOffsetXDp,
        animationSpec = tween(durationMillis = 620, easing = FluidBuoyancyEasing),
        label = "logoTranslateX"
    )
    val logoTranslateY by animateDpAsState(
        targetValue = if (isHeaderStage) (-132).dp else startOffsetYDp,
        animationSpec = tween(durationMillis = 620, easing = FluidBuoyancyEasing),
        label = "logoTranslateY"
    )
    val logoScale by animateFloatAsState(
        targetValue = if (isHeaderStage) targetHeaderScale else 1.0f,
        animationSpec = tween(durationMillis = 620, easing = FluidBuoyancyEasing),
        label = "logoScale"
    )

    // 品牌文字、流光徽章与版本号同步柔滑展开
    val brandLetterSpacing by animateFloatAsState(
        targetValue = if (isHeaderStage) 3.5f else 1.2f,
        animationSpec = tween(durationMillis = 480, delayMillis = 120, easing = FluidBuoyancyEasing),
        label = "brandLetterSpacing"
    )
    val brandScale by animateFloatAsState(
        targetValue = if (isHeaderStage) 1.0f else 0.92f,
        animationSpec = tween(durationMillis = 480, delayMillis = 120, easing = FluidBuoyancyEasing),
        label = "brandScale"
    )
    val contentRevealAlpha by animateFloatAsState(
        targetValue = if (isHeaderStage) 1.0f else 0.0f,
        animationSpec = tween(durationMillis = 380, delayMillis = 120, easing = FluidBuoyancyEasing),
        label = "contentRevealAlpha"
    )
    val contentRevealSlide by animateDpAsState(
        targetValue = if (isHeaderStage) 0.dp else 20.dp,
        animationSpec = tween(durationMillis = 440, delayMillis = 120, easing = FluidBuoyancyEasing),
        label = "contentRevealSlide"
    )
    val badgeExpansion by animateFloatAsState(
        targetValue = if (isHeaderStage) 1.0f else 0.0f,
        animationSpec = tween(durationMillis = 420, delayMillis = 160, easing = FluidBuoyancyEasing),
        label = "badgeExpansion"
    )

    // 整体退场过渡
    val transition = updateTransition(targetState = visible, label = "splashExit")
    val bgAlpha by transition.animateFloat(
        transitionSpec = { tween(durationMillis = MotionTokens.DurationSlow, easing = LinearEasing) },
        label = "splashBgAlpha"
    ) { if (it) 1f else 0f }
    val exitAlpha by transition.animateFloat(
        transitionSpec = { tween(durationMillis = MotionTokens.DurationNormal, easing = MotionTokens.EasingExit) },
        label = "splashExitAlpha"
    ) { if (it) 1f else 0f }
    val exitScale by transition.animateFloat(
        transitionSpec = { tween(durationMillis = MotionTokens.DurationHandover, easing = MotionTokens.EasingStandard) },
        label = "splashExitScale"
    ) { if (it) 1f else 0.96f }
    val exitTranslateY by transition.animateDp(
        transitionSpec = { tween(durationMillis = MotionTokens.DurationHandover, easing = MotionTokens.EasingStandard) },
        label = "splashExitTranslateY"
    ) { if (it) 0.dp else (-18).dp }

    LaunchedEffect(Unit) {
        // 零轮询延迟等待系统启动窗交接（短超时兜底避免旧系统阻塞）
        withTimeoutOrNull(1200L) {
            SplashState.systemSplashDismissed.first { it }
        }
        if (!context.appPreferences.splashAnimationEnabled) {
            visible = false
            SplashState.finished.value = true
            return@LaunchedEffect
        }

        // 1. 系统启动窗撤离后立即并行触发同轮廓唤醒光晕与流光掠过
        launch {
            wakeProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }

        // 2. 极短唤醒缓冲后即刻无缝升腾展开品牌与内容，无停顿割裂
        delay(40L)
        isHeaderStage = true

        val headerStart = SystemClock.elapsedRealtime()
        val minHeaderDuration = 720L
        val timeout = 2200L
        while (true) {
            val elapsed = SystemClock.elapsedRealtime() - headerStart
            if ((SplashState.ready.value && elapsed >= minHeaderDuration) || elapsed >= timeout) break
            delay(50)
        }
        visible = false
        SplashState.finished.value = true
    }

    if (bgAlpha > 0.01f) {
        val splashBg = colorResource(id = R.color.colorSplashBg)
        val titleColor = if (systemDark) Color(0xFFF3F4F6) else Color(0xFF111827)
        val versionColor = if (systemDark) Color(0xFF9CA3AF) else Color(0xFF6B7280)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = bgAlpha }
                .background(splashBg)
        ) {
            // 居中同轮廓脉冲波纹 + 与系统启动窗像素级一致的品牌图标
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer {
                        translationX = logoTranslateX.toPx()
                        translationY = (logoTranslateY + exitTranslateY).toPx()
                        scaleX = logoScale * exitScale
                        scaleY = logoScale * exitScale
                        alpha = exitAlpha
                    },
                contentAlignment = Alignment.Center
            ) {
                // 沿同一设备图标轮廓柔和扩散的极光波纹（sin 曲线柔和起亮再消散，无硬闪）
                val wp = wakeProgress.value
                val haloAlpha = if (wp > 0.005f && wp < 0.995f) {
                    (sin(wp * PI).toFloat() * 0.34f).coerceIn(0f, 0.34f)
                } else {
                    0f
                }
                if (haloAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .size(startIconSizeDp)
                            .graphicsLayer {
                                val s = 1.0f + 0.24f * wp
                                scaleX = s
                                scaleY = s
                                alpha = haloAlpha
                            }
                            .clip(systemIconShape)
                            .border(
                                width = 2.dp,
                                brush = Brush.linearGradient(
                                    listOf(brandTokens.secondary, brandTokens.tertiary)
                                ),
                                shape = systemIconShape
                            )
                    )
                }

                FluxTieBrandIconCanvas(
                    spec = activeSpec,
                    isDark = effectiveIconDark,
                    introProgress = 1f,
                    shape = systemIconShape,
                    modifier = Modifier.size(startIconSizeDp)
                )

                // 细腻液态玻璃高光掠过（覆盖于完整图标之上，唤醒质感且绝不擦空原图案）
                if (wp > 0.01f && wp < 0.99f) {
                    Canvas(
                        modifier = Modifier
                            .size(startIconSizeDp)
                            .clip(systemIconShape)
                    ) {
                        val span = size.width + size.height
                        val centerPos = -size.height * 0.35f + wp * (span + size.height * 0.7f)
                        val bandHalf = size.minDimension * 0.26f
                        val peakAlpha = sin(wp * PI).toFloat().coerceIn(0f, 1f) * 0.24f
                        drawRect(
                            brush = Brush.linearGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Transparent,
                                    0.5f to Color.White.copy(alpha = peakAlpha),
                                    1.0f to Color.Transparent,
                                ),
                                start = Offset(centerPos - bandHalf, 0f),
                                end = Offset(centerPos + bandHalf, size.height)
                            )
                        )
                    }
                }
            }

            // 品牌文案与液态水球 Loading
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = 54.dp)
                    .graphicsLayer {
                        translationY = (contentRevealSlide + exitTranslateY).toPx()
                        alpha = contentRevealAlpha * exitAlpha
                        scaleX = exitScale
                        scaleY = exitScale
                    }
            ) {
                Text(
                    text = "FluxTie",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = brandLetterSpacing.sp,
                    fontFamily = SplashFontFamily,
                    color = titleColor,
                    modifier = Modifier.graphicsLayer {
                        scaleX = brandScale
                        scaleY = brandScale
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                LiquidSloganBadge(
                    text = stringResource(id = R.string.splash_tagline),
                    tokens = brandTokens,
                    isDarkSurface = systemDark,
                    expansionProgress = badgeExpansion
                )

                Spacer(modifier = Modifier.height(30.dp))

                BlobLoading(accentColor = brandTokens.primary)
            }

            Text(
                text = stringResource(id = R.string.summary_about_version, BuildConfig.VERSION_NAME),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = SplashFontFamily,
                color = versionColor.copy(alpha = contentRevealAlpha * exitAlpha),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp)
            )
        }
    }
}

/**
 * FluxTie 全造型 × 全色阶 × 浅暗双态原生 Compose 矢量渲染与专属分层动画组件。
 * 同时用于启动屏（160dp 圆形 1:1 动画）与外观设置页（满铺圆角无白边预览及实时动效演示）。
 *
 * @param spec 图标配置（几何图形 / 液态文字 × 极光星云 / 破晓流金 / 冰川极昼 / 动态莫奈 × 常驻暗色）
 * @param isDark 是否渲染暗色熏黑水晶态（对 MONET 动态莫奈则由系统莫奈色板承载）
 * @param introProgress 分层入场动画进度 [0f..1f]；传 1f 即完整静止态
 * @param shape 容器裁切形状（启动屏传 CircleShape，设置页传 RoundedCornerShape(16.dp)，严丝合缝零白边）
 */
@Composable
fun FluxTieBrandIconCanvas(
    spec: IconSpec,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    introProgress: Float = 1f,
    shape: Shape = RoundedCornerShape(16.dp),
) {
    val monetBg = colorResource(id = R.color.ic_launcher_new_themed_background)
    val monetFg1 = colorResource(id = R.color.ic_launcher_new_themed_foreground_1)
    val monetFg2 = colorResource(id = R.color.ic_launcher_new_themed_foreground_2)

    Canvas(
        modifier = modifier.clip(shape)
    ) {
        val progress = introProgress.coerceIn(0f, 1f)
        when (spec.shape) {
            IconShape.GEOMETRIC -> drawGeometricIcon(
                palette = spec.palette,
                isDark = isDark,
                progress = progress,
                monetBg = monetBg,
                monetFg1 = monetFg1,
                monetFg2 = monetFg2,
            )
            IconShape.LIQUID_TEXT -> drawLiquidTextIcon(
                palette = spec.palette,
                isDark = isDark,
                progress = progress,
                monetBg = monetBg,
                monetFg1 = monetFg1,
                monetFg2 = monetFg2,
            )
        }
    }
}

private fun segProgress(p: Float, start: Float, end: Float): Float {
    val raw = ((p - start) / (end - start)).coerceIn(0f, 1f)
    return FastOutSlowInEasing.transform(raw)
}

private fun overshootProgress(p: Float, start: Float, end: Float): Float {
    val t = ((p - start) / (end - start)).coerceIn(0f, 1f)
    if (t <= 0f) return 0f
    if (t >= 1f) return 1f
    val c1 = 1.45f
    val c3 = c1 + 1f
    val u = t - 1f
    return 1f + c3 * u * u * u + c1 * u * u
}

/**
 * 造型一：几何图形（叠楼气泡帖 6A）—— 100% 还原 Liquid Glass × M3 多色阶与分层展开动画
 */
private fun DrawScope.drawGeometricIcon(
    palette: IconPalette,
    isDark: Boolean,
    progress: Float,
    monetBg: Color,
    monetFg1: Color,
    monetFg2: Color,
) {
    // 将 [4..96] 的 92×92 视觉区域满铺映射到 Canvas 宽高
    val s = size.minDimension / 92f
    fun x(v: Float) = (v - 4f) * s
    fun y(v: Float) = (v - 4f) * s
    fun d(v: Float) = v * s

    val isMonet = palette == IconPalette.MONET
    val darkStyle = !isMonet && isDark

    // 1. 背景渐变与双极光球
    val bgColors = when {
        isMonet -> listOf(lerpColor(monetBg, Color.White, 0.14f), monetBg, lerpColor(monetBg, Color.Black, 0.16f))
        darkStyle -> when (palette) {
            IconPalette.AURORA -> listOf(Color(0xFF141826), Color(0xFF0B0E17), Color(0xFF07090F))
            IconPalette.HORIZON -> listOf(Color(0xFF141926), Color(0xFF0B0F18), Color(0xFF07090F))
            else -> listOf(Color(0xFF111B27), Color(0xFF0A1018), Color(0xFF06090F))
        }
        else -> when (palette) {
            IconPalette.AURORA -> listOf(Color(0xFF1D4ED8), Color(0xFF2563EB), Color(0xFF312E81))
            IconPalette.HORIZON -> listOf(Color(0xFF0284C7), Color(0xFF1D4ED8), Color(0xFF1E3A8A))
            else -> listOf(Color(0xFF0284C7), Color(0xFF1D4ED8), Color(0xFF1E3A8A))
        }
    }
    drawRect(
        brush = Brush.linearGradient(
            colors = bgColors,
            start = Offset(x(10f), y(0f)),
            end = Offset(x(90f), y(100f))
        )
    )

    val (orb1Color, orb1Alpha, orb2Color, orb2Alpha) = when {
        isMonet -> Quadruple(monetFg1, 0.42f, Color.White, 0.16f)
        darkStyle -> when (palette) {
            IconPalette.AURORA -> Quadruple(Color(0xFF2563EB), 0.44f, Color(0xFF9333EA), 0.40f)
            IconPalette.HORIZON -> Quadruple(Color(0xFF0284C7), 0.44f, Color(0xFFF59E0B), 0.24f)
            else -> Quadruple(Color(0xFF0284C7), 0.44f, Color(0xFF0D9488), 0.36f)
        }
        else -> when (palette) {
            IconPalette.AURORA -> Quadruple(Color(0xFF22D3EE), 0.56f, Color(0xFFA855F7), 0.50f)
            IconPalette.HORIZON -> Quadruple(Color(0xFF38BDF8), 0.60f, Color(0xFF3B82F6), 0.40f)
            else -> Quadruple(Color(0xFF2DD4BF), 0.54f, Color(0xFF38BDF8), 0.50f)
        }
    }
    drawSoftOrb(Offset(x(22f), y(20f)), d(48f), orb1Color, orb1Alpha)
    drawSoftOrb(Offset(x(78f), y(78f)), d(50f), orb2Color, orb2Alpha)

    val (c1Start, c1End, c1Alpha) = when {
        isMonet -> Triple(monetFg1, monetFg1, 0.52f)
        palette == IconPalette.AURORA -> Triple(Color(0xFFC084FC), Color(if (darkStyle) 0xFF7C3AED else 0xFF8B5CF6), 0.90f)
        palette == IconPalette.HORIZON -> Triple(Color(if (darkStyle) 0xFFFBBF24 else 0xFFFCD34D), Color(0xFFF97316), 0.93f)
        else -> Triple(Color(if (darkStyle) 0xFF2DD4BF else 0xFF5EEAD4), Color(if (darkStyle) 0xFF0D9488 else 0xFF14B8A6), 0.92f)
    }
    val (c2Start, c2End, c2Alpha) = when {
        isMonet -> Triple(monetFg1, monetFg1, 0.78f)
        palette == IconPalette.AURORA -> Triple(Color(if (darkStyle) 0xFF38BDF8 else 0xFF67E8F9), Color(if (darkStyle) 0xFF2563EB else 0xFF38BDF8), if (darkStyle) 0.90f else 0.82f)
        palette == IconPalette.HORIZON -> Triple(Color(if (darkStyle) 0xFF38BDF8 else 0xFF7DD3FC), Color(if (darkStyle) 0xFF2563EB else 0xFF38BDF8), if (darkStyle) 0.90f else 0.82f)
        else -> Triple(Color(if (darkStyle) 0xFF38BDF8 else 0xFF7DD3FC), Color(if (darkStyle) 0xFF2563EB else 0xFF0EA5E9), if (darkStyle) 0.90f else 0.82f)
    }

    // 2. 后卡 1：错落上浮并旋转展开至 +5°
    val p1 = segProgress(progress, 0.00f, 0.52f)
    val o1 = overshootProgress(progress, 0.00f, 0.56f)
    if (p1 > 0.01f) {
        val dy = d(15f) * (1f - o1)
        val rot = -6f + 11f * o1
        val sc = 0.74f + 0.26f * o1
        rotate(degrees = rot, pivot = Offset(x(53f), y(30f))) {
            scale(scale = sc, pivot = Offset(x(53f), y(30f))) {
                translate(top = dy) {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            listOf(c1Start.copy(alpha = c1Alpha * p1), c1End.copy(alpha = c1Alpha * p1)),
                            start = Offset(x(30f), y(16.5f)),
                            end = Offset(x(74f), y(44.5f))
                        ),
                        topLeft = Offset(x(30f), y(16.5f)),
                        size = Size(d(44f), d(28f)),
                        cornerRadius = CornerRadius(d(10.5f), d(10.5f))
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.65f * p1),
                        topLeft = Offset(x(30f), y(16.5f)),
                        size = Size(d(44f), d(28f)),
                        cornerRadius = CornerRadius(d(10.5f), d(10.5f)),
                        style = Stroke(width = d(1.0f))
                    )
                }
            }
        }
    }

    // 3. 中卡 2：反向扇入至 -3.5°
    val p2 = segProgress(progress, 0.12f, 0.64f)
    val o2 = overshootProgress(progress, 0.12f, 0.68f)
    if (p2 > 0.01f) {
        val dy = d(13f) * (1f - o2)
        val rot = 5f - 8.5f * o2
        val sc = 0.78f + 0.22f * o2
        rotate(degrees = rot, pivot = Offset(x(48f), y(40f))) {
            scale(scale = sc, pivot = Offset(x(48f), y(40f))) {
                translate(top = dy) {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            listOf(c2Start.copy(alpha = c2Alpha * p2), c2End.copy(alpha = c2Alpha * p2)),
                            start = Offset(x(23f), y(25.5f)),
                            end = Offset(x(76f), y(58.5f))
                        ),
                        topLeft = Offset(x(23f), y(25.5f)),
                        size = Size(d(53f), d(33f)),
                        cornerRadius = CornerRadius(d(12.5f), d(12.5f))
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.75f * p2),
                        topLeft = Offset(x(23f), y(25.5f)),
                        size = Size(d(53f), d(33f)),
                        cornerRadius = CornerRadius(d(12.5f), d(12.5f)),
                        style = Stroke(width = d(1.1f))
                    )
                }
            }
        }
    }

    // 4. 前层磨砂液态玻璃社区气泡主卡
    val p3 = segProgress(progress, 0.24f, 0.74f)
    val o3 = overshootProgress(progress, 0.24f, 0.78f)
    if (p3 > 0.01f) {
        val dy = d(10f) * (1f - o3)
        val sc = 0.82f + 0.18f * o3
        val heroPath = buildForumBubblePath(
            left = x(18f), top = y(37f), right = x(82f), bottom = y(79.2f),
            bigR = d(15.5f), tailR = d(4.2f)
        )
        scale(scale = sc, pivot = Offset(x(50f), y(58f))) {
            translate(top = dy) {
                // 柔和环境投影
                translate(top = d(3.2f)) {
                    drawPath(heroPath, color = Color(0xFF020817).copy(alpha = (if (darkStyle) 0.36f else 0.18f) * p3))
                }
                // 玻璃本体填充
                val heroColors = when {
                    isMonet -> listOf(Color.White.copy(alpha = 0.96f * p3), Color.White.copy(alpha = 0.90f * p3))
                    darkStyle -> when (palette) {
                        IconPalette.AURORA -> listOf(Color(0xFF60A5FA).copy(alpha = 0.60f * p3), Color(0xFF1E3A8A).copy(alpha = 0.84f * p3), Color(0xFF0F172A).copy(alpha = 0.93f * p3))
                        IconPalette.HORIZON -> listOf(Color(0xFF38BDF8).copy(alpha = 0.60f * p3), Color(0xFF1E40AF).copy(alpha = 0.84f * p3), Color(0xFF0F172A).copy(alpha = 0.93f * p3))
                        else -> listOf(Color(0xFF38BDF8).copy(alpha = 0.60f * p3), Color(0xFF1E3A8A).copy(alpha = 0.84f * p3), Color(0xFF0C1426).copy(alpha = 0.93f * p3))
                    }
                    else -> listOf(
                        Color.White.copy(alpha = 0.96f * p3),
                        Color(0xFFF6FAFF).copy(alpha = 0.91f * p3),
                        Color(0xFFE6F2FF).copy(alpha = 0.87f * p3)
                    )
                }
                drawPath(
                    path = heroPath,
                    brush = Brush.linearGradient(
                        colors = heroColors,
                        start = Offset(x(24f), y(37f)),
                        end = Offset(x(78f), y(79f))
                    )
                )

                // 内部光学彩晕折射 + 顶部弧唇高光
                clipPath(heroPath) {
                    if (!isMonet) {
                        val refrA = (if (darkStyle) 0.46f else 0.32f) * p3
                        drawSoftOrb(Offset(x(62f), y(36f)), d(24f), c1Start, refrA)
                        drawSoftOrb(Offset(x(36f), y(40f)), d(26f), c2Start, refrA)
                    }
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = (if (darkStyle) 0.34f else 0.56f) * p3), Color.Transparent),
                            startY = y(37f),
                            endY = y(43.5f)
                        ),
                        topLeft = Offset(x(18f), y(37f)),
                        size = Size(d(64f), d(6.5f))
                    )
                }

                // 双峰液态玻璃高光描边
                drawPath(
                    path = heroPath,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (if (darkStyle) 0.92f else 0.98f) * p3),
                            (if (darkStyle) Color(0xFF7DD3FC) else Color.White).copy(alpha = 0.26f * p3),
                            (if (darkStyle) c1Start else c2Start).copy(alpha = 0.74f * p3),
                        ),
                        start = Offset(x(20f), y(37f)),
                        end = Offset(x(82f), y(79f))
                    ),
                    style = Stroke(width = d(1.3f))
                )

                // 5. 超椭圆头像 Q 弹绽放
                val avScale = overshootProgress(progress, 0.46f, 0.86f)
                val (avStart, avEnd) = when {
                    isMonet -> monetFg2 to monetFg2
                    darkStyle -> when (palette) {
                        IconPalette.AURORA -> Color(0xFFA78BFA) to Color(0xFF38BDF8)
                        IconPalette.HORIZON -> Color(0xFFFCD34D) to Color(0xFFF97316)
                        else -> Color(0xFF5EEAD4) to Color(0xFF14B8A6)
                    }
                    else -> when (palette) {
                        IconPalette.AURORA -> Color(0xFF6366F1) to Color(0xFF2563EB)
                        IconPalette.HORIZON -> Color(0xFFF59E0B) to Color(0xFFEA580C)
                        else -> Color(0xFF0D9488) to Color(0xFF0284C7)
                    }
                }
                if (avScale > 0.01f) {
                    scale(scale = avScale, pivot = Offset(x(32f), y(58f))) {
                        drawRoundRect(
                            brush = Brush.linearGradient(listOf(avStart, avEnd), Offset(x(25.5f), y(51.5f)), Offset(x(38.5f), y(64.5f))),
                            topLeft = Offset(x(25.5f), y(51.5f)),
                            size = Size(d(13f), d(13f)),
                            cornerRadius = CornerRadius(d(4.6f), d(4.6f))
                        )
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.48f),
                            topLeft = Offset(x(25.5f), y(51.5f)),
                            size = Size(d(13f), d(13f)),
                            cornerRadius = CornerRadius(d(4.6f), d(4.6f)),
                            style = Stroke(width = d(0.8f))
                        )
                    }
                }

                // 6. 双行帖流胶囊自左向右流式伸展
                val b1Prog = overshootProgress(progress, 0.56f, 0.92f).coerceIn(0f, 1.06f)
                val b2Prog = overshootProgress(progress, 0.66f, 1.00f).coerceIn(0f, 1.06f)
                val (b1Start, b1End) = when {
                    isMonet -> monetFg2 to monetFg2
                    darkStyle -> Color.White to Color(0xFFE0F2FE)
                    else -> Color(0xFF1E3A8A) to Color(0xFF2563EB)
                }
                val (b2Start, b2End) = when {
                    isMonet -> monetFg1 to monetFg1
                    darkStyle -> when (palette) {
                        IconPalette.AURORA -> Color(0xFFC4B5FD) to Color(0xFF7DD3FC)
                        IconPalette.HORIZON -> Color(0xFF7DD3FC) to Color(0xFF38BDF8)
                        else -> Color(0xFF7DD3FC) to Color(0xFF5EEAD4)
                    }
                    else -> when (palette) {
                        IconPalette.AURORA -> Color(0xFF7C3AED) to Color(0xFF0EA5E9)
                        IconPalette.HORIZON -> Color(0xFF0284C7) to Color(0xFF38BDF8)
                        else -> Color(0xFF0891B2) to Color(0xFF14B8A6)
                    }
                }
                if (b1Prog > 0.02f) {
                    val w1 = d(27.5f) * b1Prog
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(b1Start, b1End), x(43f), x(43f) + w1),
                        topLeft = Offset(x(43f), y(51.8f)),
                        size = Size(w1, d(5.6f)),
                        cornerRadius = CornerRadius(d(2.8f), d(2.8f))
                    )
                }
                if (b2Prog > 0.02f) {
                    val w2 = d(18.5f) * b2Prog
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(b2Start.copy(alpha = 0.92f), b2End.copy(alpha = 0.92f)), x(43f), x(43f) + w2),
                        topLeft = Offset(x(43f), y(61.2f)),
                        size = Size(w2, d(5.0f)),
                        cornerRadius = CornerRadius(d(2.5f), d(2.5f))
                    )
                }
            }
        }
    }
}

/**
 * 造型二：液态文字（棱镜折流 F，方案 4）—— 100% 还原三色阶折光与分层滑入动画
 */
private fun DrawScope.drawLiquidTextIcon(
    palette: IconPalette,
    isDark: Boolean,
    progress: Float,
    monetBg: Color,
    monetFg1: Color,
    monetFg2: Color,
) {
    val s = size.minDimension / 92f
    fun x(v: Float) = (v - 4f) * s
    fun y(v: Float) = (v - 4f) * s
    fun d(v: Float) = v * s

    val isMonet = palette == IconPalette.MONET
    val darkStyle = !isMonet && isDark

    // 1. 背景表面与极光球
    val bgColors = when {
        isMonet -> listOf(lerpColor(monetBg, Color.White, 0.14f), monetBg, lerpColor(monetBg, Color.Black, 0.16f))
        darkStyle -> when (palette) {
            IconPalette.AURORA -> listOf(Color(0xFF141826), Color(0xFF0B0E17), Color(0xFF07090F))
            IconPalette.HORIZON -> listOf(Color(0xFF141926), Color(0xFF0B0F18), Color(0xFF07090F))
            else -> listOf(Color(0xFF111B27), Color(0xFF0A1018), Color(0xFF06090F))
        }
        else -> when (palette) {
            IconPalette.AURORA -> listOf(Color(0xFFF5F7FF), Color(0xFFE8EEFF), Color(0xFFEDE9FE))
            IconPalette.HORIZON -> listOf(Color(0xFFF6FAFF), Color(0xFFE6F0FF), Color(0xFFFFF4E6))
            else -> listOf(Color(0xFFF2FBFF), Color(0xFFE2F2FE), Color(0xFFE6FFFA))
        }
    }
    drawRect(
        brush = Brush.linearGradient(bgColors, Offset(x(10f), y(0f)), Offset(x(90f), y(100f)))
    )

    val (orb1Color, orb1Alpha, orb2Color, orb2Alpha) = when {
        isMonet -> Quadruple(monetFg1, 0.36f, Color.White, 0.14f)
        darkStyle -> when (palette) {
            IconPalette.AURORA -> Quadruple(Color(0xFF2563EB), 0.44f, Color(0xFF9333EA), 0.40f)
            IconPalette.HORIZON -> Quadruple(Color(0xFF0284C7), 0.44f, Color(0xFFF59E0B), 0.24f)
            else -> Quadruple(Color(0xFF0284C7), 0.44f, Color(0xFF0D9488), 0.36f)
        }
        else -> when (palette) {
            IconPalette.AURORA -> Quadruple(Color(0xFF22D3EE), 0.22f, Color(0xFFA855F7), 0.18f)
            IconPalette.HORIZON -> Quadruple(Color(0xFF38BDF8), 0.22f, Color(0xFF3B82F6), 0.16f)
            else -> Quadruple(Color(0xFF2DD4BF), 0.22f, Color(0xFF38BDF8), 0.18f)
        }
    }
    drawSoftOrb(Offset(x(22f), y(20f)), d(44f), orb1Color, orb1Alpha)
    drawSoftOrb(Offset(x(78f), y(78f)), d(46f), orb2Color, orb2Alpha)

    val (pil0, pil1) = when {
        isMonet -> Color.White.copy(alpha = 0.96f) to Color.White.copy(alpha = 0.88f)
        darkStyle -> when (palette) {
            IconPalette.AURORA -> Color(0xFF60A5FA) to Color(0xFF2563EB)
            IconPalette.HORIZON -> Color(0xFF60A5FA) to Color(0xFF1D4ED8)
            else -> Color(0xFF38BDF8) to Color(0xFF1D4ED8)
        }
        else -> when (palette) {
            IconPalette.AURORA -> Color(0xFF2563EB) to Color(0xFF1E3A8A)
            else -> Color(0xFF1D4ED8) to Color(0xFF1E3A8A)
        }
    }
    val (mid0, mid1) = when {
        isMonet -> monetFg1 to lerpColor(monetFg1, Color.White, 0.18f)
        palette == IconPalette.AURORA -> Color(if (darkStyle) 0xFFC084FC else 0xFFA855F7) to Color(if (darkStyle) 0xFF7C3AED else 0xFF6366F1)
        palette == IconPalette.HORIZON -> Color(0xFFFBBF24) to Color(0xFFF97316)
        else -> Color(0xFF2DD4BF) to Color(0xFF0D9488)
    }
    val (top0, top1) = when {
        isMonet -> Color.White.copy(alpha = 0.90f) to monetFg1.copy(alpha = 0.72f)
        darkStyle -> Color(0xFF38BDF8).copy(alpha = 0.84f) to Color(0xFF2563EB).copy(alpha = 0.68f)
        palette == IconPalette.AURORA -> Color(0xFF22D3EE).copy(alpha = 0.86f) to Color(0xFF2563EB).copy(alpha = 0.78f)
        else -> Color(0xFF38BDF8).copy(alpha = 0.86f) to Color(0xFF0284C7).copy(alpha = 0.78f)
    }

    // 底部双色焦散微光
    val causticP = segProgress(progress, 0.20f, 0.90f)
    if (!isMonet && causticP > 0.01f) {
        drawSoftOrb(Offset(x(33f), y(79f)), d(18f), pil0, (if (darkStyle) 0.44f else 0.24f) * causticP)
        drawSoftOrb(Offset(x(56f), y(63f)), d(20f), mid0, (if (darkStyle) 0.40f else 0.24f) * causticP)
    }

    // 2. 垂直蓝晶立柱自下而上破光升起
    val p1 = segProgress(progress, 0.00f, 0.56f)
    val o1 = overshootProgress(progress, 0.00f, 0.60f)
    if (p1 > 0.01f) {
        val hPil = d(58f) * o1.coerceIn(0f, 1.04f)
        val topPil = y(79f) - hPil
        drawRoundRect(
            brush = Brush.linearGradient(listOf(pil0.copy(alpha = pil0.alpha * p1), pil1.copy(alpha = pil1.alpha * p1)), Offset(x(24f), topPil), Offset(x(42.5f), y(79f))),
            topLeft = Offset(x(24f), topPil),
            size = Size(d(18.5f), hPil),
            cornerRadius = CornerRadius(d(9.25f), d(9.25f))
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.50f * p1),
            topLeft = Offset(x(24f), topPil),
            size = Size(d(18.5f), hPil),
            cornerRadius = CornerRadius(d(9.25f), d(9.25f)),
            style = Stroke(width = d(0.95f))
        )
    }

    // 3. 中部 M3 第三色阶折流胶囊向右弹性绽放
    val p3 = segProgress(progress, 0.36f, 0.92f)
    val o3 = overshootProgress(progress, 0.36f, 1.00f)
    if (p3 > 0.01f) {
        val wMid = d(35f) * o3.coerceIn(0f, 1.05f)
        drawRoundRect(
            brush = Brush.linearGradient(listOf(mid0.copy(alpha = 0.92f * p3), mid1.copy(alpha = 0.92f * p3)), Offset(x(36f), y(44.5f)), Offset(x(36f) + wMid, y(60.5f))),
            topLeft = Offset(x(36f), y(44.5f)),
            size = Size(wMid, d(16f)),
            cornerRadius = CornerRadius(d(8f), d(8f))
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.92f * p3), Color.White.copy(alpha = 0.24f * p3), mid0.copy(alpha = 0.72f * p3)),
                Offset(x(36f), y(44.5f)),
                Offset(x(36f) + wMid, y(60.5f))
            ),
            topLeft = Offset(x(36f), y(44.5f)),
            size = Size(wMid, d(16f)),
            cornerRadius = CornerRadius(d(8f), d(8f)),
            style = Stroke(width = d(1.1f))
        )
    }

    // 4. 顶部液态玻璃横翼自左向右滑移折光叠加
    val p2 = segProgress(progress, 0.18f, 0.76f)
    val o2 = overshootProgress(progress, 0.18f, 0.80f)
    if (p2 > 0.01f) {
        val wTop = d(52f) * o2.coerceIn(0f, 1.04f)
        val topRectPath = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(x(24f), y(21f), x(24f) + wTop, y(39f)),
                    cornerRadius = CornerRadius(d(9f), d(9f))
                )
            )
        }
        drawPath(
            path = topRectPath,
            brush = Brush.linearGradient(
                listOf(top0.copy(alpha = top0.alpha * p2), top1.copy(alpha = top1.alpha * p2)),
                Offset(x(24f), y(21f)),
                Offset(x(24f) + wTop, y(39f))
            )
        )
        clipPath(topRectPath) {
            if (!isMonet) {
                drawSoftOrb(Offset(x(33f), y(30f)), d(16f), Color(0xFF172554), 0.36f * p2)
            }
            drawLine(
                color = Color.White.copy(alpha = 0.52f * p2),
                start = Offset(x(28f), y(22.6f)),
                end = Offset(x(24f) + (wTop - d(4f)).coerceAtLeast(d(4f)), y(22.6f)),
                strokeWidth = d(2.0f),
                cap = StrokeCap.Round
            )
        }
        drawPath(
            path = topRectPath,
            brush = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.95f * p2), Color.White.copy(alpha = 0.24f * p2), mid0.copy(alpha = 0.72f * p2)),
                Offset(x(24f), y(21f)),
                Offset(x(24f) + wTop, y(39f))
            ),
            style = Stroke(width = d(1.2f))
        )
    }
}

private fun DrawScope.drawSoftOrb(center: Offset, radius: Float, color: Color, peakAlpha: Float) {
    if (radius <= 0f || peakAlpha <= 0.005f) return
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to color.copy(alpha = peakAlpha),
            0.42f to color.copy(alpha = peakAlpha * 0.52f),
            0.76f to color.copy(alpha = peakAlpha * 0.14f),
            1.0f to Color.Transparent,
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

private fun buildForumBubblePath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    bigR: Float,
    tailR: Float,
): Path = Path().apply {
    addRoundRect(
        RoundRect(
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            topLeftCornerRadius = CornerRadius(bigR, bigR),
            topRightCornerRadius = CornerRadius(bigR, bigR),
            bottomRightCornerRadius = CornerRadius(tailR, tailR),
            bottomLeftCornerRadius = CornerRadius(bigR, bigR),
        )
    )
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

/**
 * “为兴趣而生”专属液态流光徽章组件（同步当前图标三色阶）。
 */
@Composable
private fun LiquidSloganBadge(
    text: String,
    tokens: BrandColorTokens,
    modifier: Modifier = Modifier,
    isDarkSurface: Boolean = ExtendedTheme.colors.isNightMode,
    expansionProgress: Float = 1.0f
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sloganFlow")
    val shimmerOffset by infiniteTransition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )
    val colorPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sloganColorPhase"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val isNight = isDarkSurface
    val animatedTextColor = run {
        val palette = listOf(tokens.primary, tokens.secondary, tokens.tertiary, tokens.secondary, tokens.primary)
        val t = colorPhase * (palette.size - 1)
        val index = t.toInt().coerceIn(0, palette.size - 2)
        lerpColor(palette[index], palette[index + 1], t - index)
    }

    val borderBrush = Brush.horizontalGradient(
        colors = listOf(
            tokens.secondary.copy(alpha = 0.48f),
            tokens.tertiary.copy(alpha = 0.56f),
            tokens.primary.copy(alpha = 0.42f)
        ),
        startX = shimmerOffset * 180f,
        endX = (shimmerOffset + 1.2f) * 180f
    )

    val currentScaleX = 0.70f + 0.30f * expansionProgress
    val currentAlpha = expansionProgress.coerceIn(0f, 1f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .graphicsLayer {
                scaleX = currentScaleX
                scaleY = 0.88f + 0.12f * expansionProgress
                alpha = currentAlpha
            }
            .clip(RoundedCornerShape(18.dp))
            .background(tokens.primary.copy(alpha = (if (isNight) 0.14f else 0.08f) * expansionProgress))
            .border(
                border = BorderStroke(1.dp, borderBrush),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Canvas(
            modifier = Modifier
                .size(11.dp)
                .graphicsLayer {
                    scaleX = pulseScale * expansionProgress
                    scaleY = pulseScale * expansionProgress
                }
        ) {
            drawSparkleStar(color = tokens.tertiary)
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (2.0f + 1.5f * expansionProgress).sp,
            fontFamily = SplashFontFamily,
            color = animatedTextColor
        )

        Spacer(modifier = Modifier.width(6.dp))

        Canvas(
            modifier = Modifier
                .size(6.dp)
                .graphicsLayer {
                    scaleX = (2f - pulseScale) * expansionProgress
                    scaleY = (2f - pulseScale) * expansionProgress
                }
        ) {
            drawCircle(color = tokens.secondary)
            drawCircle(color = Color.White, radius = size.minDimension / 4f)
        }
    }
}

private fun DrawScope.drawSparkleStar(color: Color) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val rOuter = minOf(w, h) / 2f
    val rInner = rOuter * 0.28f

    val path = Path().apply {
        moveTo(cx, cy - rOuter)
        quadraticTo(cx, cy, cx + rInner, cy)
        lineTo(cx + rOuter, cy)
        quadraticTo(cx, cy, cx, cy + rInner)
        lineTo(cx, cy + rOuter)
        quadraticTo(cx, cy, cx - rInner, cy)
        lineTo(cx - rOuter, cy)
        quadraticTo(cx, cy, cx, cy - rOuter)
        close()
    }
    drawPath(path, color)
    drawCircle(Color.White, radius = rInner * 0.75f, center = Offset(cx, cy))
}

@Composable
private fun BlobLoading(accentColor: Color = ExtendedTheme.colors.primary) {
    val transition = rememberInfiniteTransition(label = "blob")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing)
        ),
        label = "blobPhase"
    )
    val sheen by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blobSheen"
    )
    Canvas(modifier = Modifier.size(36.dp)) {
        drawLiquidBlob(
            phase = phase,
            brush = Brush.linearGradient(
                colors = listOf(accentColor, lerpColor(accentColor, Color.White, 0.24f * sheen))
            )
        )
    }
}

private fun DrawScope.drawLiquidBlob(phase: Float, brush: Brush) {
    val points = 8
    val radius = size.minDimension / 2f * 0.84f
    val vertices = (0 until points).map { i ->
        val angle = 2.0 * PI * i / points
        val wobble = 0.10f * sin(phase * 1.0f + i * 0.9f) +
            0.06f * sin(phase * 1.7f + i * 1.9f)
        val r = radius * (1f + wobble)
        Offset(
            center.x + (cos(angle) * r).toFloat(),
            center.y + (sin(angle) * r).toFloat()
        )
    }
    val path = Path()
    val mid = { a: Offset, b: Offset -> Offset((a.x + b.x) / 2f, (a.y + b.y) / 2f) }
    val firstMid = mid(vertices[0], vertices[1])
    path.moveTo(firstMid.x, firstMid.y)
    for (i in 1..points) {
        val control = vertices[i % points]
        val anchor = mid(control, vertices[(i + 1) % points])
        path.quadraticTo(control.x, control.y, anchor.x, anchor.y)
    }
    path.close()
    drawPath(path, brush)
}

private fun lerpColor(start: Color, stop: Color, fraction: Float): Color =
    Color(
        red = start.red + (stop.red - start.red) * fraction,
        green = start.green + (stop.green - start.green) * fraction,
        blue = start.blue + (stop.blue - start.blue) * fraction,
        alpha = start.alpha + (stop.alpha - start.alpha) * fraction
    )
