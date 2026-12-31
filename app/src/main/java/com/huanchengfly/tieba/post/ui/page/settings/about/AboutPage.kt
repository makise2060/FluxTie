package com.huanchengfly.tieba.post.ui.page.settings.about

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Divider
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.huanchengfly.tieba.post.BuildConfig
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.diagnostics.DiagnosticsRuntime
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.LogPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.FluxTieBrandIconCanvas
import com.huanchengfly.tieba.post.ui.widgets.compose.PageIconBadge
import com.huanchengfly.tieba.post.ui.widgets.compose.dock.lens
import com.huanchengfly.tieba.post.ui.widgets.compose.dock.vibrancy
import com.huanchengfly.tieba.post.ui.widgets.compose.indicatorSpecular
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberGravityRotatedHighlight
import com.huanchengfly.tieba.post.utils.LauncherIcons
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.launchUrl
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop
import top.yukonga.miuix.kmp.blur.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

private const val AUTHOR_HANDLE = "makise2060"
private const val AUTHOR_NAME = "DrPepper"
private const val AUTHOR_URL = "https://github.com/$AUTHOR_HANDLE"
private const val REPO_URL = "$AUTHOR_URL/FluxTie"
private const val FEEDBACK_EMAIL = "makise2060@gmail.com"
private const val EASTER_EGG_TAP_COUNT = 5

private val PrismMonumentShape = RoundedCornerShape(30.dp)
private val BentoCardShape = RoundedCornerShape(24.dp)

private enum class FeedbackChannel { GitHub, Email }

@Destination
@Composable
fun AboutPage(navigator: DestinationsNavigator) {
    val context = LocalContext.current
    val colors = ExtendedTheme.colors
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val isBlurEnabled = isRuntimeShaderSupported()
    val statusTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInsetDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrollState = rememberScrollState()

    var pendingFeedback by remember { mutableStateOf<FeedbackChannel?>(null) }
    var prismLabActive by rememberSaveable { mutableStateOf(false) }
    var iconTapCount by remember { mutableIntStateOf(0) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var heroUnscrolledRect by remember { mutableStateOf<Rect?>(null) }

    val pageBackdropColor = colors.windowBackground
    val pageBackdrop = rememberLayerBackdrop {
        drawRect(pageBackdropColor)
        drawContent()
    }

    val openDirectFeedback: (FeedbackChannel) -> Unit = { channel ->
        when (channel) {
            FeedbackChannel.GitHub -> {
                val issueUrl = runCatching { DiagnosticsRuntime.feedbackIssueUrl() }
                    .getOrDefault("$REPO_URL/issues/new")
                launchUrl(context, navigator, issueUrl)
            }
            FeedbackChannel.Email -> {
                val subject = context.getString(R.string.feedback_email_subject, BuildConfig.VERSION_NAME)
                val body = runCatching { DiagnosticsRuntime.feedbackIssueTemplate() }.getOrDefault("")
                val intent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:$FEEDBACK_EMAIL")
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    if (body.isNotBlank()) putExtra(Intent.EXTRA_TEXT, body)
                }
                val launched = runCatching { context.startActivity(intent) }.isSuccess
                if (!launched) {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText("FluxTie Feedback Email", FEEDBACK_EMAIL))
                    context.toastShort(R.string.feedback_email_no_app)
                }
            }
        }
    }

    val unlockPrismLab: () -> Unit = {
        if (!prismLabActive) {
            prismLabActive = true
            iconTapCount = 0
        }
    }

    val onBrandIconTap: () -> Unit = {
        if (prismLabActive) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else {
            iconTapCount += 1
            val remaining = EASTER_EGG_TAP_COUNT - iconTapCount
            when {
                remaining <= 0 -> unlockPrismLab()
                remaining <= 2 -> context.toastShort(R.string.about_prism_easter_progress, remaining)
            }
        }
    }

    pendingFeedback?.let { channel ->
        FeedbackDiagnosticsGuideDialog(
            channel = channel,
            onGoLogs = {
                pendingFeedback = null
                navigator.navigate(LogPageDestination)
            },
            onContinueDirect = {
                pendingFeedback = null
                openDirectFeedback(channel)
            },
            onDismiss = { pendingFeedback = null },
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { rootSize = it },
    ) {
        // 第 1 层：整屏光学舞台 + 滚动 Bento 内容，整体录制进唯一 pageBackdrop 供顶栏与液态玻璃水滴折射
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (isBlurEnabled) Modifier.layerBackdrop(pageBackdrop) else Modifier),
        ) {
            AboutAmbientPrismBackground()

            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                val isTwoColumn = maxWidth >= 720.dp && maxHeight >= 480.dp
                val topContentPadding = statusTopDp + 66.dp
                val bottomContentPadding = bottomInsetDp + if (prismLabActive) 104.dp else 28.dp

                if (isTwoColumn) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 1080.dp)
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(
                                start = 24.dp,
                                end = 24.dp,
                                top = topContentPadding,
                                bottom = bottomContentPadding,
                            ),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            // 左栏（45%）：挺拔的 Liquid Prism 品牌纪念碑展台
                            AboutBrandPrismShowcase(
                                isWideMonument = true,
                                prismLabActive = prismLabActive,
                                onIconTap = onBrandIconTap,
                                onStarClick = { launchUrl(context, navigator, REPO_URL) },
                                modifier = Modifier
                                    .weight(0.45f)
                                    .onGloballyPositioned { coords ->
                                        val rect = coords.boundsInRoot()
                                        heroUnscrolledRect = Rect(
                                            left = rect.left,
                                            top = rect.top + scrollState.value,
                                            right = rect.right,
                                            bottom = rect.bottom + scrollState.value,
                                        )
                                    },
                            )

                            // 右栏（55%）：秩序 Bento 仪表板，顶部与左栏严丝合缝对齐
                            Column(
                                modifier = Modifier.weight(0.55f),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                AboutDesignPhilosophyStrip()

                                AboutDeveloperCard(
                                    onOpenProfile = { launchUrl(context, navigator, AUTHOR_URL) },
                                )

                                AboutQuickTilesRow(
                                    onSourceClick = { launchUrl(context, navigator, "$REPO_URL/tree/main") },
                                    onLicenseClick = { launchUrl(context, navigator, "$REPO_URL/blob/main/LICENSE") },
                                    onLogsClick = { navigator.navigate(LogPageDestination) },
                                )

                                AboutSupportCard(
                                    onIssueClick = { pendingFeedback = FeedbackChannel.GitHub },
                                    onEmailClick = { pendingFeedback = FeedbackChannel.Email },
                                )
                            }
                        }

                        AboutFooterCredits(visible = !prismLabActive)
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = topContentPadding,
                                bottom = bottomContentPadding,
                            ),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        AboutBrandPrismShowcase(
                            isWideMonument = false,
                            prismLabActive = prismLabActive,
                            onIconTap = onBrandIconTap,
                            onStarClick = { launchUrl(context, navigator, REPO_URL) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onGloballyPositioned { coords ->
                                    val rect = coords.boundsInRoot()
                                    heroUnscrolledRect = Rect(
                                        left = rect.left,
                                        top = rect.top + scrollState.value,
                                        right = rect.right,
                                        bottom = rect.bottom + scrollState.value,
                                    )
                                },
                        )

                        AboutDesignPhilosophyStrip()

                        AboutDeveloperCard(
                            onOpenProfile = { launchUrl(context, navigator, AUTHOR_URL) },
                        )

                        AboutQuickTilesRow(
                            onSourceClick = { launchUrl(context, navigator, "$REPO_URL/tree/main") },
                            onLicenseClick = { launchUrl(context, navigator, "$REPO_URL/blob/main/LICENSE") },
                            onLogsClick = { navigator.navigate(LogPageDestination) },
                        )

                        AboutSupportCard(
                            onIssueClick = { pendingFeedback = FeedbackChannel.GitHub },
                            onEmailClick = { pendingFeedback = FeedbackChannel.Email },
                        )

                        AboutFooterCredits(visible = !prismLabActive)
                    }
                }
            }
        }

        // 第 2 层：沉浸式悬浮液态玻璃双岛顶栏（滚动时内容从返回与棱镜胶囊后真实折射经过）
        AboutFloatingGlassTopBar(
            backdrop = pageBackdrop,
            prismLabActive = prismLabActive,
            onBack = { navigator.navigateUp() },
            onTogglePrismLab = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                if (prismLabActive) {
                    prismLabActive = false
                } else {
                    unlockPrismLab()
                }
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )

        // 第 3 层：液态玻璃水滴互动彩蛋（栖息于展台可随时拖拽折射，解锁后膨胀为全页物理滚珠实验室）
        AboutLiquidPrismOverlay(
            backdrop = pageBackdrop,
            containerSize = rootSize,
            heroBoundsInRoot = heroUnscrolledRect,
            scrollOffsetPx = scrollState.value.toFloat(),
            topSafePx = with(density) { (statusTopDp + 60.dp).toPx() },
            bottomSafePx = with(density) { bottomInsetDp.toPx() },
            prismLabActive = prismLabActive,
            onUnlockLab = unlockPrismLab,
            onCloseLab = { prismLabActive = false },
        )
    }
}

@Composable
private fun Modifier.aboutTopPillShell(
    backdrop: Backdrop,
): Modifier {
    val colors = ExtendedTheme.colors
    val isDark = colors.isNightMode
    val isBlurEnabled = isRuntimeShaderSupported()
    val baseShadow = dropShadow(
        shape = CircleShape,
        shadow = Shadow(
            radius = 8.dp,
            color = Color.Black,
            alpha = if (isDark) 0.24f else 0.10f,
        ),
    )
    if (!isBlurEnabled) {
        val borderAlpha = if (isDark) 0.50f else 0.65f
        return baseShadow
            .background(colors.bottomBarSurface, CircleShape)
            .border(0.5.dp, colors.divider.copy(alpha = borderAlpha), CircleShape)
    }
    val highlight = rememberGravityRotatedHighlight(indicatorSpecular, extraDegrees = -45f)
    val surfaceColor = colors.bottomBarSurface.copy(alpha = if (isDark) 0.52f else 0.58f)
    // 适配 42dp 小高度顶栏胶囊：折射带 10dp 严格小于半高 21dp，中心通透平整无折痕线
    return baseShadow.drawBackdrop(
        backdrop = backdrop,
        shape = { CircleShape },
        effects = {
            padding = maxOf(padding, 24.dp.toPx())
            vibrancy()
            blur(8.dp.toPx(), 8.dp.toPx())
            lens(refractionHeight = 10.dp.toPx(), refractionAmount = 10.dp.toPx())
        },
        highlight = { highlight.value.copy(alpha = 0.72f) },
        onDrawSurface = { drawRect(surfaceColor) },
    )
}

@Composable
private fun AboutFloatingGlassTopBar(
    backdrop: Backdrop,
    prismLabActive: Boolean,
    onBack: () -> Unit,
    onTogglePrismLab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val prismTint by animateColorAsState(
        targetValue = if (prismLabActive) colors.primary else colors.text,
        animationSpec = tween(MotionTokens.DurationFast),
        label = "aboutPrismTint",
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // 左侧返回液态玻璃岛
        Row(
            modifier = Modifier
                .height(42.dp)
                .aboutTopPillShell(backdrop = backdrop)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onBack)
                .padding(start = 10.dp, end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.button_back),
                tint = colors.text,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.title_about),
                color = colors.text,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.semantics { heading() },
            )
        }

        // 右侧液态棱镜彩蛋胶囊入口
        Row(
            modifier = Modifier
                .height(42.dp)
                .aboutTopPillShell(backdrop = backdrop)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onTogglePrismLab)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = prismTint,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(
                    if (prismLabActive) R.string.about_prism_pill_close else R.string.about_prism_pill_open
                ),
                color = prismTint,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** 统一高光玻璃细描边（上亮下敛），在浅色、深邃灰与 AMOLED 纯黑下均具清晰雕琢感。 */
@Composable
private fun glassRimBrush(strong: Boolean = false): Brush {
    val colors = ExtendedTheme.colors
    return if (colors.isNightMode) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (strong) 0.22f else 0.14f),
                colors.divider.copy(alpha = 0.24f),
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (strong) 0.96f else 0.88f),
                colors.divider.copy(alpha = 0.34f),
            )
        )
    }
}

/**
 * 品牌光学纪念碑展台卡：
 * - 内置高对比几何光学弧线与大字水印排版，为上方栖息的液态玻璃水滴提供极佳折射底纹；
 * - 居中悬浮品牌图标支持 Q 弹按压与涟漪扩散，连点 5 次惊喜解锁全页棱镜实验室；
 * - 集成版本铭牌点击复制与琥珀金 GitHub Star 胶囊。
 */
@Composable
private fun AboutBrandPrismShowcase(
    isWideMonument: Boolean,
    prismLabActive: Boolean,
    onIconTap: () -> Unit,
    onStarClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = ExtendedTheme.colors
    val isDark = colors.isNightMode
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val iconScale = remember { Animatable(1f) }
    val rippleProgress = remember { Animatable(0f) }
    val activeSpec = remember {
        LauncherIcons.resolveSpec(context.appPreferences.appIcon, context.appPreferences.useThemedIcon)
    }

    val surfaceBase = if (isDark) {
        colors.card.copy(alpha = 0.86f)
    } else {
        colors.card.copy(alpha = 0.90f)
    }
    val heroGradient = Brush.linearGradient(
        colors = listOf(
            lerp(surfaceBase, colors.primary, if (isDark) 0.22f else 0.11f),
            surfaceBase,
            lerp(surfaceBase, Color(0xFF4CC9F0), if (isDark) 0.10f else 0.06f),
        )
    )
    val arcColor = colors.primary.copy(alpha = if (isDark) 0.20f else 0.13f)
    val glowPrimary = colors.primary.copy(alpha = if (isDark) 0.34f else 0.19f)
    val glowSecondary = lerp(colors.primary, Color(0xFF4CC9F0), 0.5f).copy(alpha = if (isDark) 0.20f else 0.13f)
    val iconSize = if (isWideMonument) 88.dp else 76.dp
    val iconCorner = if (isWideMonument) 24.dp else 21.dp

    Box(
        modifier = modifier
            .clip(PrismMonumentShape)
            .background(heroGradient)
            .drawBehind {
                // 柔和双色光学晕影
                val r1 = size.minDimension * 0.62f
                val c1 = Offset(size.width * 0.24f, size.height * 0.24f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(glowPrimary, Color.Transparent), center = c1, radius = r1),
                    radius = r1,
                    center = c1,
                )
                val r2 = size.minDimension * 0.48f
                val c2 = Offset(size.width * 0.82f, size.height * 0.32f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(glowSecondary, Color.Transparent), center = c2, radius = r2),
                    radius = r2,
                    center = c2,
                )

                // 精密光学同心圆轨道与十字轴线（穿过水滴透镜时极其通透耐看）
                val orbitCenter = Offset(size.width * 0.5f, if (isWideMonument) size.height * 0.34f else size.height * 0.32f)
                val strokeW = 1.dp.toPx()
                drawCircle(color = arcColor, radius = 64.dp.toPx(), center = orbitCenter, style = Stroke(strokeW))
                drawCircle(
                    color = arcColor.copy(alpha = arcColor.alpha * 0.65f),
                    radius = 98.dp.toPx(),
                    center = orbitCenter,
                    style = Stroke(strokeW),
                )
                drawLine(
                    color = arcColor.copy(alpha = arcColor.alpha * 0.5f),
                    start = Offset(20.dp.toPx(), orbitCenter.y),
                    end = Offset(size.width - 20.dp.toPx(), orbitCenter.y),
                    strokeWidth = strokeW,
                )
            }
            .border(width = 1.dp, brush = glassRimBrush(strong = true), shape = PrismMonumentShape),
    ) {
        // 顶部背景超大排版水印（静观如浮雕，水滴滑过时放大弯曲产生极致光学层次）
        Text(
            text = "FLUXTIE",
            color = colors.primary.copy(alpha = if (isDark) 0.085f else 0.075f),
            fontSize = if (isWideMonument) 66.sp else 54.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 6.sp,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (isWideMonument) 22.dp else 14.dp),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isWideMonument) 24.dp else 20.dp,
                    vertical = if (isWideMonument) 28.dp else 22.dp,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isWideMonument) 18.dp else 14.dp),
        ) {
            // 左上精致双理念标签，右侧为栖息液态水滴预留呼吸位
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                AboutDesignTagPill(text = stringResource(R.string.about_design_badge_material))
                AboutDesignTagPill(text = stringResource(R.string.about_design_badge_glass), accent = true)
            }

            if (isWideMonument) {
                Spacer(modifier = Modifier.height(6.dp))
            }

            // 居中悬浮品牌图标 + 点击涟漪扩散
            val iconShape = RoundedCornerShape(iconCorner)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(iconSize + 28.dp),
            ) {
                if (rippleProgress.value > 0.01f && rippleProgress.value < 0.99f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val p = rippleProgress.value
                        val radius = (size.minDimension * 0.36f) + (size.minDimension * 0.24f) * p
                        drawCircle(
                            color = colors.primary.copy(alpha = (1f - p) * 0.45f),
                            radius = radius,
                            style = Stroke(width = 2.dp.toPx() * (1f - p * 0.6f)),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(iconSize)
                        .graphicsLayer {
                            scaleX = iconScale.value
                            scaleY = iconScale.value
                        }
                        .shadow(
                            elevation = if (isDark) 18.dp else 12.dp,
                            shape = iconShape,
                            ambientColor = colors.primary.copy(alpha = 0.36f),
                            spotColor = colors.primary.copy(alpha = 0.30f),
                        )
                        .clip(iconShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onIconTap()
                                scope.launch {
                                    launch {
                                        rippleProgress.snapTo(0f)
                                        rippleProgress.animateTo(1f, tween(durationMillis = 480))
                                    }
                                    iconScale.animateTo(
                                        targetValue = 0.88f,
                                        animationSpec = tween(durationMillis = MotionTokens.DurationFast / 2),
                                    )
                                    iconScale.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                    )
                                }
                            },
                        ),
                ) {
                    FluxTieBrandIconCanvas(
                        spec = activeSpec,
                        isDark = activeSpec.isDark,
                        shape = iconShape,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = if (isDark) 0.22f else 0.52f),
                                shape = iconShape,
                            ),
                    )
                }
            }

            // 品牌名称与 Slogan
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    color = colors.text,
                    fontSize = if (isWideMonument) 30.sp else 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.6).sp,
                )
                Text(
                    text = stringResource(R.string.about_slogan),
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.summary_about_description),
                    color = colors.textDisabled,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                )
            }

            // 操作胶囊组：版本复制铭牌 + 琥珀金 Star 按钮
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = if (isDark) 0.20f else 0.11f))
                        .border(0.8.dp, colors.primary.copy(alpha = if (isDark) 0.32f else 0.20f), CircleShape)
                        .clickable(role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val versionInfo = "FluxTie v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("FluxTie Version", versionInfo))
                            context.toastShort(R.string.toast_copied)
                        }
                        .padding(horizontal = 13.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        color = colors.primary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(R.string.button_copy),
                        tint = colors.primary.copy(alpha = 0.85f),
                        modifier = Modifier.size(12.5.dp),
                    )
                }

                val starBg = if (isDark) Color(0xFF362912) else Color(0xFFFFF4D2)
                val starFg = if (isDark) Color(0xFFFFD670) else Color(0xFF8A5900)
                val starBorder = if (isDark) Color(0xFF634B20) else Color(0xFFF0D48A)
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(starBg)
                        .border(1.dp, starBorder, CircleShape)
                        .clickable(role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStarClick()
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = starFg,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = stringResource(R.string.title_about_star),
                        color = starFg,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // 精致彩蛋引导微注脚（常态与实验室态原位平滑切换，保持左栏纪念碑高度恒定、与右栏严格底对齐）
            AnimatedContent(
                targetState = prismLabActive,
                transitionSpec = {
                    fadeIn(tween(MotionTokens.DurationFast)) togetherWith fadeOut(tween(MotionTokens.DurationFast))
                },
                label = "prismHintState",
            ) { active ->
                Row(
                    modifier = Modifier
                        .padding(top = if (isWideMonument) 6.dp else 0.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) {
                                colors.primary.copy(alpha = if (isDark) 0.18f else 0.10f)
                            } else {
                                colors.text.copy(alpha = if (isDark) 0.06f else 0.045f)
                            }
                        )
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.primary.copy(alpha = if (active) 0.95f else 0.8f),
                        modifier = Modifier.size(12.dp),
                    )
                    Text(
                        text = stringResource(
                            if (active) R.string.about_prism_easter_unlocked else R.string.about_prism_hint_drag
                        ),
                        color = if (active) colors.primary else colors.textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutDesignTagPill(
    text: String,
    accent: Boolean = false,
) {
    val colors = ExtendedTheme.colors
    val isDark = colors.isNightMode
    val bg = when {
        accent -> colors.primary.copy(alpha = if (isDark) 0.20f else 0.12f)
        else -> colors.text.copy(alpha = if (isDark) 0.08f else 0.06f)
    }
    val fg = if (accent) colors.primary else colors.textSecondary
    Text(
        text = text,
        color = fg,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.5.dp),
    )
}

/** 极简三联设计语言与工程特性微参数带 */
@Composable
private fun AboutDesignPhilosophyStrip() {
    val colors = ExtendedTheme.colors
    val cardColor = colors.card.copy(alpha = if (colors.isNightMode) 0.82f else 0.88f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentoCardShape)
            .background(cardColor)
            .border(width = 1.dp, brush = glassRimBrush(), shape = BentoCardShape)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AboutMetricCell(
            label = stringResource(R.string.about_metric_design_title),
            value = stringResource(R.string.about_metric_design_value),
            accent = true,
            modifier = Modifier.weight(1.15f),
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(26.dp)
                .background(colors.divider.copy(alpha = 0.55f)),
        )
        AboutMetricCell(
            label = stringResource(R.string.about_metric_license_title),
            value = stringResource(R.string.about_metric_license_value),
            modifier = Modifier.weight(0.85f),
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(26.dp)
                .background(colors.divider.copy(alpha = 0.55f)),
        )
        AboutMetricCell(
            label = stringResource(R.string.about_metric_stack_title),
            value = stringResource(R.string.about_metric_stack_value),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun AboutMetricCell(
    label: String,
    value: String,
    accent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            color = if (accent) colors.primary else colors.text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AboutDeveloperCard(
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val isDark = colors.isNightMode
    val haptic = LocalHapticFeedback.current
    val cardBg = Brush.horizontalGradient(
        listOf(
            lerp(colors.card, colors.primary, if (isDark) 0.14f else 0.06f).copy(alpha = 0.90f),
            colors.card.copy(alpha = if (isDark) 0.84f else 0.90f),
        )
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(BentoCardShape)
            .background(cardBg)
            .border(width = 1.dp, brush = glassRimBrush(), shape = BentoCardShape)
            .clickable(role = Role.Button, onClick = onOpenProfile)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.12f))
                .border(1.5.dp, colors.primary.copy(alpha = 0.36f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Avatar(
                data = R.drawable.about_author_avatar,
                size = 44.dp,
                contentDescription = null,
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(min = 0.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = AUTHOR_NAME,
                    color = colors.text,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = colors.textDisabled,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = stringResource(R.string.summary_about_developer, AUTHOR_HANDLE),
                color = colors.textSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onOpenProfile()
            },
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 6.dp),
            colors = ButtonDefaults.buttonColors(
                backgroundColor = colors.primary.copy(alpha = if (isDark) 0.24f else 0.13f),
                contentColor = colors.primary,
            ),
            elevation = ButtonDefaults.elevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.PersonAddAlt1,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = stringResource(R.string.title_follow_developer),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AboutQuickTilesRow(
    onSourceClick: () -> Unit,
    onLicenseClick: () -> Unit,
    onLogsClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AboutQuickTile(
            icon = Icons.Rounded.Code,
            title = stringResource(R.string.title_project_source),
            subtitle = stringResource(R.string.summary_project_source_short),
            tint = ExtendedTheme.colors.primary,
            onClick = onSourceClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
        AboutQuickTile(
            icon = Icons.Rounded.Description,
            title = stringResource(R.string.title_open_source_license),
            subtitle = stringResource(R.string.summary_open_source_license_short),
            tint = lerp(ExtendedTheme.colors.primary, Color(0xFF0EA5E9), 0.45f),
            onClick = onLicenseClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
        AboutQuickTile(
            icon = Icons.Rounded.BugReport,
            title = stringResource(R.string.title_app_logs),
            subtitle = stringResource(R.string.summary_app_logs_short),
            tint = lerp(ExtendedTheme.colors.primary, Color(0xFF10B981), 0.45f),
            onClick = onLogsClick,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
        )
    }
}

@Composable
private fun AboutQuickTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val isDark = colors.isNightMode
    Column(
        modifier = modifier
            .clip(BentoCardShape)
            .background(colors.card.copy(alpha = if (isDark) 0.84f else 0.90f))
            .border(width = 1.dp, brush = glassRimBrush(), shape = BentoCardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = if (isDark) 0.20f else 0.12f))
                .border(0.8.dp, tint.copy(alpha = if (isDark) 0.28f else 0.18f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(19.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = colors.text,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AboutSupportCard(
    onIssueClick: () -> Unit,
    onEmailClick: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    val isDark = colors.isNightMode
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentoCardShape)
            .background(colors.card.copy(alpha = if (isDark) 0.84f else 0.90f))
            .border(width = 1.dp, brush = glassRimBrush(), shape = BentoCardShape),
    ) {
        AboutCompactListRow(
            icon = Icons.Rounded.Report,
            title = stringResource(R.string.title_feedback_github_issue),
            summary = stringResource(R.string.summary_feedback_github_issue),
            badgeText = stringResource(R.string.about_feedback_diag_badge),
            onClick = onIssueClick,
        )
        Divider(
            thickness = 1.dp,
            color = colors.divider.copy(alpha = if (isDark) 0.40f else 0.52f),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        AboutCompactListRow(
            icon = Icons.Rounded.Email,
            title = stringResource(R.string.title_feedback_email),
            summary = FEEDBACK_EMAIL,
            badgeText = null,
            onClick = onEmailClick,
        )
    }
}

@Composable
private fun AboutCompactListRow(
    icon: ImageVector,
    title: String,
    summary: String,
    badgeText: String?,
    onClick: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    val isDark = colors.isNightMode
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.primary.copy(alpha = if (isDark) 0.18f else 0.11f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    color = colors.text,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (badgeText != null) {
                    Text(
                        text = badgeText,
                        color = colors.primary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = if (isDark) 0.18f else 0.10f))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = summary,
                color = colors.textSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textDisabled,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun AboutFooterCredits(visible: Boolean = true) {
    val colors = ExtendedTheme.colors
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(MotionTokens.DurationFast),
        label = "aboutFooterAlpha",
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .graphicsLayer { this.alpha = alpha },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = stringResource(R.string.about_credits_line),
            color = colors.textSecondary.copy(alpha = 0.78f),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.summary_about_footer),
            color = colors.textDisabled,
            fontSize = 11.5.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun FeedbackDiagnosticsGuideDialog(
    channel: FeedbackChannel,
    onGoLogs: () -> Unit,
    onContinueDirect: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    val continueLabel = stringResource(
        if (channel == FeedbackChannel.GitHub) R.string.feedback_diag_guide_continue_github
        else R.string.feedback_diag_guide_continue_email
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .widthIn(max = 460.dp)
            .fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        containerColor = colors.card,
        icon = { PageIconBadge(Icons.Rounded.BugReport, size = 48.dp) },
        title = {
            Text(
                text = stringResource(R.string.feedback_diag_guide_title),
                color = colors.text,
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.feedback_diag_guide_reason),
                    color = colors.text,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.floorCard)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.feedback_diag_guide_steps),
                        color = colors.text,
                        fontSize = 13.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Text(
                    text = stringResource(R.string.feedback_diag_guide_privacy),
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            }
        },
        confirmButton = {
            Button(onClick = onGoLogs) {
                Text(text = stringResource(R.string.feedback_diag_guide_go_logs))
            }
        },
        dismissButton = {
            TextButton(onClick = onContinueDirect) {
                Text(text = continueLabel, color = colors.textSecondary)
            }
        },
    )
}
