package com.huanchengfly.tieba.post.ui.page.settings.about

import android.content.Context
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.dock.InnerShadow
import com.huanchengfly.tieba.post.ui.widgets.compose.dock.innerShadow
import com.huanchengfly.tieba.post.ui.widgets.compose.dock.lens
import com.huanchengfly.tieba.post.ui.widgets.compose.dock.vibrancy
import com.huanchengfly.tieba.post.ui.widgets.compose.dockShell
import com.huanchengfly.tieba.post.ui.widgets.compose.indicatorSpecular
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGravityRotatedHighlight
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.blur.sensor.rememberDeviceTilt

internal enum class PrismOpticalMode(val labelRes: Int) {
    Droplet(R.string.about_prism_mode_droplet),
    Prism(R.string.about_prism_mode_prism),
    Frosted(R.string.about_prism_mode_frosted),
}

internal enum class PrismShapeStyle(val labelRes: Int) {
    Orb(R.string.about_prism_shape_orb),
    Capsule(R.string.about_prism_shape_capsule),
    Crystal(R.string.about_prism_shape_crystal),
}

/**
 * 将 miuix-blur [rememberDeviceTilt] 输出的设备物理坐标系重力单位向量 (gx = -R[6], gy = -R[7])，
 * 依据当前屏幕旋转角 [displayRotation] 转换为 Android Canvas 屏幕坐标加速度方向（+X 向右、+Y 向下）。
 */
internal fun mapDeviceGravityToScreen(
    deviceGx: Float,
    deviceGy: Float,
    displayRotation: Int,
): Pair<Float, Float> = when (displayRotation) {
    Surface.ROTATION_90 -> -deviceGy to -deviceGx
    Surface.ROTATION_180 -> -deviceGx to deviceGy
    Surface.ROTATION_270 -> deviceGy to deviceGx
    else -> deviceGx to -deviceGy
}

@Composable
private fun rememberCurrentDisplayRotation(): Int {
    val view = LocalView.current
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(view, configuration) {
        view.display?.rotation
            ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching { context.display?.rotation }.getOrNull()
            } else {
                @Suppress("DEPRECATION")
                (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.rotation
            }
            ?: Surface.ROTATION_0
    }
}

/**
 * 关于页光学陈列馆环境背景：
 * - 基于 MaterialKolor 动态主色衍生柔和极光色斑，兼容浅色、深邃灰与 AMOLED 纯黑；
 * - 极淡光学十字刻度微网格，平时隐于背景，当液态玻璃水滴经过时被透镜放大并析出彩虹色散；
 * - 随设备重力倾角轻柔视差漂移（开启减弱动态效果时静止）。
 */
@Composable
internal fun AboutAmbientPrismBackground(
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val reducedMotion = LocalReducedMotion.current
    val tiltState = rememberDeviceTilt()
    val displayRotation = rememberCurrentDisplayRotation()
    val isDark = colors.isNightMode

    val primaryGlow = colors.primary
    val coolAccent = lerp(colors.primary, Color(0xFF4CC9F0), 0.42f)
    val warmAccent = lerp(colors.primary, Color(0xFFF59E0B), if (isDark) 0.34f else 0.28f)
    val reticleColor = if (isDark) {
        Color.White.copy(alpha = 0.055f)
    } else {
        colors.primary.copy(alpha = 0.065f)
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(colors.windowBackground)

        val tilt = tiltState.value
        val (screenGx, screenGy) = mapDeviceGravityToScreen(tilt.gravityX, tilt.gravityY, displayRotation)
        val parallaxX = if (reducedMotion) 0f else (screenGx.fastCoerceIn(-1f, 1f) * 22.dp.toPx())
        val parallaxY = if (reducedMotion) 0f else (screenGy.fastCoerceIn(-1f, 1f) * 18.dp.toPx())

        // 左上主色氛围光晕
        val r1 = size.minDimension * 0.62f
        val c1 = Offset(size.width * 0.18f + parallaxX, size.height * 0.16f + parallaxY)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryGlow.copy(alpha = if (isDark) 0.20f else 0.13f),
                    Color.Transparent,
                ),
                center = c1,
                radius = r1,
            ),
            radius = r1,
            center = c1,
        )

        // 右上冰蓝棱镜色光
        val r2 = size.minDimension * 0.50f
        val c2 = Offset(size.width * 0.84f - parallaxX * 0.8f, size.height * 0.22f + parallaxY * 0.6f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    coolAccent.copy(alpha = if (isDark) 0.15f else 0.10f),
                    Color.Transparent,
                ),
                center = c2,
                radius = r2,
            ),
            radius = r2,
            center = c2,
        )

        // 底部暖光平衡
        val r3 = size.minDimension * 0.52f
        val c3 = Offset(size.width * 0.62f + parallaxX * 0.5f, size.height * 0.84f - parallaxY * 0.6f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    warmAccent.copy(alpha = if (isDark) 0.10f else 0.08f),
                    Color.Transparent,
                ),
                center = c3,
                radius = r3,
            ),
            radius = r3,
            center = c3,
        )

        // 微米光学十字底纹：静观克制，穿过液态玻璃水滴时折射纹理极其惊艳
        val step = 36.dp.toPx()
        val arm = 2.8.dp.toPx()
        val stroke = 0.8.dp.toPx()
        var y = step * 0.7f
        while (y < size.height) {
            var x = step * 0.7f
            while (x < size.width) {
                drawLine(
                    color = reticleColor,
                    start = Offset(x - arm, y),
                    end = Offset(x + arm, y),
                    strokeWidth = stroke,
                )
                drawLine(
                    color = reticleColor,
                    start = Offset(x, y - arm),
                    end = Offset(x, y + arm),
                    strokeWidth = stroke,
                )
                x += step
            }
            y += step
        }
    }
}

/**
 * 统一的液态玻璃互动水滴浮层（单 Backdrop 零嵌套）：
 * - 常规浏览态（prismLabActive = false）：作为 62dp 栖息微滴悬浮在品牌展台右上方，
 *   同步贴合展台滚动位置；手指随时可按住拖动，在展台图标与文字上实时产生真实球面放大与彩虹色散，
 *   松手弹性回位；双击水滴即可就地膨胀跃升为全页棱镜实验室！
 * - 棱镜实验室态（prismLabActive = true）：膨胀为 108dp 超级液态透镜，支持整页任意位置拖拽、
 *   甩动惯性飞行、四壁弹性碰撞挤压 + 触感反馈、倾斜设备真实重力滚珠物理，以及底部悬浮光学调参岛。
 */
@Composable
internal fun AboutLiquidPrismOverlay(
    backdrop: Backdrop,
    containerSize: IntSize,
    heroBoundsInRoot: Rect?,
    scrollOffsetPx: Float,
    topSafePx: Float,
    bottomSafePx: Float,
    prismLabActive: Boolean,
    onUnlockLab: () -> Unit,
    onCloseLab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (containerSize.width <= 0 || containerSize.height <= 0) return

    val colors = ExtendedTheme.colors
    val isDark = colors.isNightMode
    val isBlurEnabled = isRuntimeShaderSupported()
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val tiltState = rememberDeviceTilt()

    var opticalMode by rememberSaveable { mutableStateOf(PrismOpticalMode.Droplet) }
    var shapeStyle by rememberSaveable { mutableStateOf(PrismShapeStyle.Orb) }
    var gravityEnabled by rememberSaveable { mutableStateOf(false) }

    // 目标尺寸随状态与形态平滑弹性形变
    val targetWidthDp by animateDpAsState(
        targetValue = when {
            !prismLabActive -> 62.dp
            shapeStyle == PrismShapeStyle.Orb -> 106.dp
            shapeStyle == PrismShapeStyle.Capsule -> 136.dp
            else -> 104.dp
        },
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "prismW",
    )
    val targetHeightDp by animateDpAsState(
        targetValue = when {
            !prismLabActive -> 62.dp
            shapeStyle == PrismShapeStyle.Orb -> 106.dp
            shapeStyle == PrismShapeStyle.Capsule -> 82.dp
            else -> 104.dp
        },
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "prismH",
    )
    val dropShape: Shape = remember(prismLabActive, shapeStyle) {
        when {
            !prismLabActive -> CircleShape
            shapeStyle == PrismShapeStyle.Crystal -> RoundedCornerShape(30.dp)
            else -> CircleShape
        }
    }

    val dropWidthPx = with(density) { targetWidthDp.toPx() }
    val dropHeightPx = with(density) { targetHeightDp.toPx() }
    val wallPadPx = with(density) { 10.dp.toPx() }
    val labControlReservePx = with(density) { 84.dp.toPx() }

    // 展台栖息点（零帧延迟随 scrollOffsetPx 同步更新）
    val restingAnchor: Offset? = heroBoundsInRoot?.let { rect ->
        val visibleTop = rect.top - scrollOffsetPx
        val visibleBottom = rect.bottom - scrollOffsetPx
        val anchorX = (rect.right - with(density) { 52.dp.toPx() })
            .fastCoerceIn(dropWidthPx / 2f + wallPadPx, containerSize.width - dropWidthPx / 2f - wallPadPx)
        val anchorY = visibleTop + with(density) { 56.dp.toPx() }
        // 展台滚出顶栏安全区后平滑隐身，不遮挡下方卡片
        if (visibleBottom < topSafePx + with(density) { 40.dp.toPx() } ||
            anchorY < topSafePx - with(density) { 16.dp.toPx() }
        ) {
            null
        } else {
            Offset(anchorX, anchorY)
        }
    }

    // 物理状态（中心点坐标、速度、按压态、碰撞挤压）
    var isDragging by remember { mutableStateOf(false) }
    var posX by remember { mutableFloatStateOf(containerSize.width * 0.72f) }
    var posY by remember { mutableFloatStateOf(containerSize.height * 0.24f) }
    var velX by remember { mutableFloatStateOf(0f) }
    var velY by remember { mutableFloatStateOf(0f) }
    var physicsActive by remember { mutableStateOf(false) }
    var initializedPos by remember { mutableStateOf(false) }
    var dragOffsetInRestX by remember { mutableFloatStateOf(0f) }
    var dragOffsetInRestY by remember { mutableFloatStateOf(0f) }
    val restSnapX = remember { Animatable(0f) }
    val restSnapY = remember { Animatable(0f) }
    val bounceSquashX = remember { Animatable(1f) }
    val bounceSquashY = remember { Animatable(1f) }

    val pressProgress by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "prismPress",
    )

    // 栖息态轻盈呼吸浮漂
    val idleTransition = rememberInfiniteTransition(label = "prismIdleFloat")
    val idlePhase by idleTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "prismIdlePhase",
    )

    // 从栖息态无缝衔接进全页实验室态的初始坐标
    LaunchedEffect(prismLabActive, restingAnchor) {
        if (prismLabActive) {
            val seed = restingAnchor ?: Offset(containerSize.width * 0.5f, containerSize.height * 0.34f)
            if (!initializedPos) {
                posX = seed.x + restSnapX.value
                posY = seed.y + restSnapY.value
                initializedPos = true
            }
            // 解锁瞬间给一个温柔的弹跳初速，展示活体物理感
            velX = with(density) { -180.dp.toPx() }
            velY = with(density) { 120.dp.toPx() }
            physicsActive = true
        } else {
            initializedPos = false
            velX = 0f
            velY = 0f
            physicsActive = false
            gravityEnabled = false
        }
    }

    val latestDropW by rememberUpdatedState(dropWidthPx)
    val latestDropH by rememberUpdatedState(dropHeightPx)
    val latestContainer by rememberUpdatedState(containerSize)
    val latestGravity by rememberUpdatedState(gravityEnabled)
    val latestDragging by rememberUpdatedState(isDragging)
    val displayRotation = rememberCurrentDisplayRotation()
    val latestDisplayRotation by rememberUpdatedState(displayRotation)

    // 按需驱动的 60fps 2D 弹性物理引擎（静止且未开重力时自动休眠，零空闲帧耗电）
    LaunchedEffect(prismLabActive, physicsActive, gravityEnabled) {
        if (!prismLabActive || (!physicsActive && !gravityEnabled)) return@LaunchedEffect
        var lastNanos = 0L
        while (prismLabActive && (physicsActive || latestGravity)) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                    return@withFrameNanos
                }
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).fastCoerceIn(0.001f, 0.04f)
                lastNanos = frameNanos

                if (!latestDragging) {
                    val halfW = latestDropW / 2f
                    val halfH = latestDropH / 2f
                    val minX = wallPadPx + halfW
                    val maxX = (latestContainer.width - wallPadPx - halfW).coerceAtLeast(minX)
                    val minY = topSafePx + wallPadPx + halfH
                    val maxY = (latestContainer.height - bottomSafePx - labControlReservePx - halfH).coerceAtLeast(minY)

                    if (latestGravity) {
                        val tilt = tiltState.value
                        val (screenGx, screenGy) = mapDeviceGravityToScreen(
                            deviceGx = tilt.gravityX,
                            deviceGy = tilt.gravityY,
                            displayRotation = latestDisplayRotation,
                        )
                        // 依当前屏幕旋转校正后的真实屏幕方向重力加速度（+X 向右、+Y 向下）
                        val accelScale = with(density) { 1450.dp.toPx() }
                        velX += screenGx.fastCoerceIn(-1.2f, 1.2f) * accelScale * dt
                        velY += screenGy.fastCoerceIn(-1.2f, 1.2f) * accelScale * dt
                    }

                    val damping = exp((-if (latestGravity) 1.35f else 2.25f) * dt)
                    velX *= damping
                    velY *= damping
                    if (!latestGravity && abs(velX) < 5f) velX = 0f
                    if (!latestGravity && abs(velY) < 5f) velY = 0f

                    var nextX = posX + velX * dt
                    var nextY = posY + velY * dt
                    var hitX = false
                    var hitY = false

                    if (nextX < minX) {
                        nextX = minX
                        if (abs(velX) > 120f) hitX = true
                        velX = abs(velX) * 0.74f
                    } else if (nextX > maxX) {
                        nextX = maxX
                        if (abs(velX) > 120f) hitX = true
                        velX = -abs(velX) * 0.74f
                    }
                    if (nextY < minY) {
                        nextY = minY
                        if (abs(velY) > 120f) hitY = true
                        velY = abs(velY) * 0.74f
                    } else if (nextY > maxY) {
                        nextY = maxY
                        if (abs(velY) > 120f) hitY = true
                        velY = -abs(velY) * 0.74f
                    }

                    posX = nextX
                    posY = nextY

                    if (hitX || hitY) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            val sx = if (hitX) 0.86f else 1.12f
                            val sy = if (hitY) 0.86f else 1.12f
                            launch {
                                bounceSquashX.snapTo(sx)
                                bounceSquashX.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 420f))
                            }
                            launch {
                                bounceSquashY.snapTo(sy)
                                bounceSquashY.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 420f))
                            }
                        }
                    }

                    if (!latestGravity && velX == 0f && velY == 0f) {
                        physicsActive = false
                    }
                }
            }
        }
    }

    val dropletVisible = prismLabActive || restingAnchor != null
    val dropletAlpha by animateFloatAsState(
        targetValue = if (dropletVisible) 1f else 0f,
        animationSpec = tween(MotionTokens.DurationFast),
        label = "prismDropAlpha",
    )

    val idleFloatY = if (!prismLabActive && !isDragging && !reducedMotion) {
        sin(idlePhase) * with(density) { 4.dp.toPx() }
    } else 0f

    val drawCenterX = if (prismLabActive) {
        posX
    } else {
        val anchor = restingAnchor ?: Offset(containerSize.width * 0.75f, topSafePx + with(density) { 64.dp.toPx() })
        anchor.x + if (isDragging) dragOffsetInRestX else restSnapX.value
    }
    val drawCenterY = if (prismLabActive) {
        posY
    } else {
        val anchor = restingAnchor ?: Offset(containerSize.width * 0.75f, topSafePx + with(density) { 64.dp.toPx() })
        anchor.y + (if (isDragging) dragOffsetInRestY else restSnapY.value) + idleFloatY
    }

    val highlight = rememberGravityRotatedHighlight(indicatorSpecular, extraDegrees = -35f)
    val speed = hypot(velX, velY)
    val speedStretch = (speed / 2400f).fastCoerceIn(0f, 0.14f)
    val velRatioX = if (speed > 60f) abs(velX) / speed else 0f
    val velRatioY = if (speed > 60f) abs(velY) / speed else 0f

    Box(modifier = modifier.fillMaxSize()) {
        if (dropletAlpha > 0.01f) {
            val lensEffectModifier = if (isBlurEnabled) {
                Modifier
                    .dropShadow(
                        shape = dropShape,
                        shadow = Shadow(
                            radius = if (prismLabActive) 18.dp else 11.dp,
                            color = Color.Black,
                            alpha = if (isDark) 0.36f else 0.18f,
                        ),
                    )
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { dropShape },
                        effects = {
                            val activeBoost = if (prismLabActive) 1f else (0.72f + 0.38f * pressProgress)
                            padding = maxOf(padding, 48.dp.toPx())
                            when (opticalMode) {
                                PrismOpticalMode.Droplet -> {
                                    vibrancy()
                                    lens(
                                        refractionHeight = (if (prismLabActive) 22.dp else 15.dp).toPx() * activeBoost,
                                        refractionAmount = (if (prismLabActive) 34.dp else 22.dp).toPx() * activeBoost,
                                        depthEffect = true,
                                        chromaticAberration = if (prismLabActive) 0.76f else 0.62f,
                                    )
                                }
                                PrismOpticalMode.Prism -> {
                                    vibrancy()
                                    lens(
                                        refractionHeight = 26.dp.toPx() * activeBoost,
                                        refractionAmount = 40.dp.toPx() * activeBoost,
                                        depthEffect = true,
                                        chromaticAberration = 1.25f,
                                    )
                                }
                                PrismOpticalMode.Frosted -> {
                                    vibrancy()
                                    blur(7.dp.toPx(), 7.dp.toPx())
                                    lens(
                                        refractionHeight = 16.dp.toPx(),
                                        refractionAmount = 20.dp.toPx(),
                                        depthEffect = true,
                                        chromaticAberration = 0.35f,
                                    )
                                }
                            }
                        },
                        highlight = { highlight.value.copy(alpha = 0.92f) },
                        onDrawSurface = {
                            val tintAlpha = when (opticalMode) {
                                PrismOpticalMode.Frosted -> if (isDark) 0.16f else 0.24f
                                PrismOpticalMode.Prism -> if (isDark) 0.05f else 0.06f
                                PrismOpticalMode.Droplet -> if (isDark) 0.07f else 0.09f
                            }
                            drawRect(colors.primary.copy(alpha = tintAlpha))
                        },
                    )
                    .innerShadow(shape = dropShape) {
                        InnerShadow(
                            radius = if (prismLabActive) 10.dp else 7.dp,
                            color = Color.Black.copy(alpha = if (isDark) 0.26f else 0.15f),
                            alpha = 0.85f,
                        )
                    }
            } else {
                // Android < 13 优雅降级：拟态水晶玻璃球（双高光 + 彩虹光环 + 完整拖拽碰撞物理）
                val rainbowBorder = Brush.sweepGradient(
                    listOf(
                        Color.White.copy(alpha = 0.72f),
                        colors.primary.copy(alpha = 0.55f),
                        Color(0xFF4CC9F0).copy(alpha = 0.50f),
                        Color(0xFFF59E0B).copy(alpha = 0.40f),
                        Color.White.copy(alpha = 0.72f),
                    )
                )
                Modifier
                    .dropShadow(
                        shape = dropShape,
                        shadow = Shadow(
                            radius = 12.dp,
                            color = colors.primary,
                            alpha = if (isDark) 0.28f else 0.16f,
                        ),
                    )
                    .clip(dropShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.28f else 0.65f),
                                colors.primary.copy(alpha = if (isDark) 0.22f else 0.16f),
                                colors.card.copy(alpha = if (isDark) 0.45f else 0.36f),
                            )
                        )
                    )
                    .border(1.5.dp, rainbowBorder, dropShape)
            }

            val latestLabActive by rememberUpdatedState(prismLabActive)
            val latestOnUnlock by rememberUpdatedState(onUnlockLab)

            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = dropletAlpha
                        translationX = drawCenterX - dropWidthPx / 2f
                        translationY = drawCenterY - dropHeightPx / 2f
                        val pressScale = 1f + (if (prismLabActive) 0.10f else 0.20f) * pressProgress
                        val dynamicSx = 1f + speedStretch * (velRatioX - velRatioY * 0.5f)
                        val dynamicSy = 1f + speedStretch * (velRatioY - velRatioX * 0.5f)
                        scaleX = pressScale * bounceSquashX.value * dynamicSx
                        scaleY = pressScale * bounceSquashY.value * dynamicSy
                    }
                    .size(width = targetWidthDp, height = targetHeightDp)
                    .then(lensEffectModifier)
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!latestLabActive) {
                                    latestOnUnlock()
                                } else {
                                    // 实验室内双击水滴切换光学材质，惊喜加倍！
                                    opticalMode = PrismOpticalMode.entries[
                                        (opticalMode.ordinal + 1) % PrismOpticalMode.entries.size
                                    ]
                                }
                            },
                        )
                    }
                    .pointerInput(Unit) {
                        val velocityTracker = VelocityTracker()
                        detectDragGestures(
                            onDragStart = {
                                velocityTracker.resetTracking()
                                isDragging = true
                                velX = 0f
                                velY = 0f
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!latestLabActive) {
                                    dragOffsetInRestX = restSnapX.value
                                    dragOffsetInRestY = restSnapY.value
                                }
                            },
                            onDragEnd = {
                                if (latestLabActive) {
                                    isDragging = false
                                    val v = velocityTracker.calculateVelocity()
                                    velX = v.x.fastCoerceIn(-3200f, 3200f)
                                    velY = v.y.fastCoerceIn(-3200f, 3200f)
                                    if (abs(velX) > 6f || abs(velY) > 6f) {
                                        physicsActive = true
                                    }
                                } else {
                                    val releaseX = dragOffsetInRestX
                                    val releaseY = dragOffsetInRestY
                                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        restSnapX.snapTo(releaseX)
                                        restSnapY.snapTo(releaseY)
                                        isDragging = false
                                        launch { restSnapX.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 260f)) }
                                        launch { restSnapY.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 260f)) }
                                    }
                                }
                            },
                            onDragCancel = {
                                if (!latestLabActive) {
                                    val releaseX = dragOffsetInRestX
                                    val releaseY = dragOffsetInRestY
                                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        restSnapX.snapTo(releaseX)
                                        restSnapY.snapTo(releaseY)
                                        isDragging = false
                                        launch { restSnapX.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 280f)) }
                                        launch { restSnapY.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 280f)) }
                                    }
                                } else {
                                    isDragging = false
                                }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (latestLabActive) {
                                    val halfW = latestDropW / 2f
                                    val halfH = latestDropH / 2f
                                    val minX = wallPadPx + halfW
                                    val maxX = (latestContainer.width - wallPadPx - halfW).coerceAtLeast(minX)
                                    val minY = topSafePx + wallPadPx + halfH
                                    val maxY = (latestContainer.height - bottomSafePx - labControlReservePx - halfH)
                                        .coerceAtLeast(minY)
                                    posX = (posX + dragAmount.x).fastCoerceIn(minX, maxX)
                                    posY = (posY + dragAmount.y).fastCoerceIn(minY, maxY)
                                    // 传世界坐标给 VelocityTracker，避免节点平移抵消局部坐标变化
                                    velocityTracker.addPosition(change.uptimeMillis, Offset(posX, posY))
                                } else {
                                    // 栖息态允许在展台周围大范围拖动折射文字与图标，带柔和橡皮筋边界
                                    val maxSpan = with(density) { 210.dp.toPx() }
                                    dragOffsetInRestX = (dragOffsetInRestX + dragAmount.x).fastCoerceIn(-maxSpan, maxSpan)
                                    dragOffsetInRestY = (dragOffsetInRestY + dragAmount.y).fastCoerceIn(-maxSpan, maxSpan)
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                // 极细镜面反光点，增强玻璃球体三维通透体积感
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val glintCenter = Offset(size.width * 0.30f, size.height * 0.25f)
                    val glintRadius = size.minDimension * 0.22f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.38f else 0.68f),
                                Color.Transparent,
                            ),
                            center = glintCenter,
                            radius = glintRadius,
                        ),
                        radius = glintRadius,
                        center = glintCenter,
                    )
                }
            }
        }

        // 底部液态玻璃光学控制台（仅全页实验室开启时优雅升起）
        AnimatedVisibility(
            visible = prismLabActive,
            enter = fadeIn(tween(MotionTokens.DurationNormal)) +
                slideInVertically(tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard)) { it / 2 },
            exit = fadeOut(tween(MotionTokens.DurationExit)) +
                slideOutVertically(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = with(density) { bottomSafePx.toDp() } + 14.dp, start = 16.dp, end = 16.dp),
        ) {
            PrismLabControlDock(
                backdrop = backdrop,
                opticalMode = opticalMode,
                shapeStyle = shapeStyle,
                gravityEnabled = gravityEnabled,
                onCycleOptical = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    opticalMode = PrismOpticalMode.entries[(opticalMode.ordinal + 1) % PrismOpticalMode.entries.size]
                },
                onCycleShape = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    shapeStyle = PrismShapeStyle.entries[(shapeStyle.ordinal + 1) % PrismShapeStyle.entries.size]
                },
                onToggleGravity = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    gravityEnabled = !gravityEnabled
                },
                onClose = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCloseLab()
                },
            )
        }
    }
}

@Composable
private fun PrismLabControlDock(
    backdrop: Backdrop,
    opticalMode: PrismOpticalMode,
    shapeStyle: PrismShapeStyle,
    gravityEnabled: Boolean,
    onCycleOptical: () -> Unit,
    onCycleShape: () -> Unit,
    onToggleGravity: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    val isDark = colors.isNightMode
    val isBlurEnabled = isRuntimeShaderSupported()
    val highlight = rememberGravityRotatedHighlight(indicatorSpecular, extraDegrees = -45f)
    val dockSurface = colors.bottomBarSurface.copy(alpha = if (isDark) 0.68f else 0.74f)
    val shellModifier = Modifier
        .dropShadow(
            shape = CircleShape,
            shadow = Shadow(
                radius = 12.dp,
                color = Color.Black,
                alpha = if (isDark) 0.28f else 0.12f,
            ),
        )
        .then(
            if (isBlurEnabled) {
                Modifier.drawBackdrop(
                    backdrop = backdrop,
                    shape = { CircleShape },
                    effects = {
                        padding = maxOf(padding, 36.dp.toPx())
                        vibrancy()
                        blur(10.dp.toPx(), 10.dp.toPx())
                        lens(refractionHeight = 16.dp.toPx(), refractionAmount = 16.dp.toPx())
                    },
                    highlight = { highlight.value.copy(alpha = 0.80f) },
                    onDrawSurface = { drawRect(dockSurface) },
                )
            } else {
                Modifier
                    .clip(CircleShape)
                    .background(colors.bottomBarSurface, CircleShape)
                    .border(0.5.dp, colors.divider.copy(alpha = 0.6f), CircleShape)
            }
        )

    Row(
        modifier = shellModifier.padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PrismControlChip(
            icon = Icons.Rounded.AutoAwesome,
            label = stringResource(opticalMode.labelRes),
            active = true,
            onClick = onCycleOptical,
        )
        PrismControlChip(
            icon = Icons.Rounded.Interests,
            label = stringResource(shapeStyle.labelRes),
            active = false,
            onClick = onCycleShape,
        )
        PrismControlChip(
            icon = Icons.Rounded.Explore,
            label = stringResource(
                if (gravityEnabled) R.string.about_prism_gravity_on else R.string.about_prism_gravity_off
            ),
            active = gravityEnabled,
            onClick = onToggleGravity,
        )
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.text.copy(alpha = if (colors.isNightMode) 0.12f else 0.08f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = onClose,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.about_prism_pill_close),
                tint = colors.text,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun PrismControlChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    val bg = if (active) {
        colors.primary.copy(alpha = if (colors.isNightMode) 0.24f else 0.16f)
    } else {
        Color.Transparent
    }
    val fg = if (active) colors.primary else colors.text

    Row(
        modifier = Modifier
            .height(34.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            color = fg,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
