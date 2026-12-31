package com.huanchengfly.tieba.post.ui.page.settings.about

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.TextButton
import androidx.compose.material.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.huanchengfly.tieba.post.BuildConfig
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.diagnostics.DiagnosticsRuntime
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.destinations.LogPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.FluxTieBrandIconCanvas
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PageIconBadge
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.utils.LauncherIcons
import com.huanchengfly.tieba.post.utils.appPreferences
import com.huanchengfly.tieba.post.utils.launchUrl
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch

private const val AUTHOR_HANDLE = "makise2060"
private const val AUTHOR_NAME = "DrPepper"
private const val AUTHOR_URL = "https://github.com/$AUTHOR_HANDLE"
private const val REPO_URL = "$AUTHOR_URL/FluxTie"
private const val FEEDBACK_EMAIL = "makise2060@gmail.com"

private val BentoHeroShape = RoundedCornerShape(26.dp)
private val BentoTileShape = RoundedCornerShape(22.dp)

private enum class FeedbackChannel { GitHub, Email }

@Destination
@Composable
fun AboutPage(navigator: DestinationsNavigator) {
    val context = LocalContext.current
    val colors = ExtendedTheme.colors
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var pendingFeedback by remember { mutableStateOf<FeedbackChannel?>(null) }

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

    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            TitleCentredToolbar(
                title = {
                    Text(
                        text = stringResource(R.string.title_about),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.h6,
                    )
                },
                navigationIcon = {
                    BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                },
            )
        },
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.TopCenter,
        ) {
            val isTwoColumn = maxWidth >= 720.dp && maxHeight >= 480.dp
            if (isTwoColumn) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 1040.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = 24.dp,
                            end = 24.dp,
                            top = 12.dp,
                            bottom = 24.dp + bottomInset,
                        ),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        // 左栏：品牌主卡 + 开发者名片
                        Column(
                            modifier = Modifier.weight(0.46f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AboutHeroBentoCard(
                                onStarClick = { launchUrl(context, navigator, REPO_URL) },
                            )
                            AboutDeveloperCompactCard(
                                onOpenProfile = { launchUrl(context, navigator, AUTHOR_URL) },
                            )
                        }

                        // 右栏：源码/许可/日志快捷卡 + 反馈支持卡
                        Column(
                            modifier = Modifier.weight(0.54f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                                    onClick = { launchUrl(context, navigator, "$REPO_URL/tree/main") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                                AboutQuickTile(
                                    icon = Icons.Rounded.Description,
                                    title = stringResource(R.string.title_open_source_license),
                                    subtitle = stringResource(R.string.summary_open_source_license_short),
                                    onClick = { launchUrl(context, navigator, "$REPO_URL/blob/main/LICENSE") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                                AboutQuickTile(
                                    icon = Icons.Rounded.BugReport,
                                    title = stringResource(R.string.title_app_logs),
                                    subtitle = stringResource(R.string.summary_app_logs_short),
                                    onClick = { navigator.navigate(LogPageDestination) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }

                            AboutSupportCard(
                                onIssueClick = { pendingFeedback = FeedbackChannel.GitHub },
                                onEmailClick = { pendingFeedback = FeedbackChannel.Email },
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.summary_about_footer),
                        color = colors.textDisabled,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = 16.dp + bottomInset,
                        ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AboutHeroBentoCard(
                        onStarClick = { launchUrl(context, navigator, REPO_URL) },
                    )

                    AboutDeveloperCompactCard(
                        onOpenProfile = { launchUrl(context, navigator, AUTHOR_URL) },
                    )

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
                            onClick = { launchUrl(context, navigator, "$REPO_URL/tree/main") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        AboutQuickTile(
                            icon = Icons.Rounded.Description,
                            title = stringResource(R.string.title_open_source_license),
                            subtitle = stringResource(R.string.summary_open_source_license_short),
                            onClick = { launchUrl(context, navigator, "$REPO_URL/blob/main/LICENSE") },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                        AboutQuickTile(
                            icon = Icons.Rounded.BugReport,
                            title = stringResource(R.string.title_app_logs),
                            subtitle = stringResource(R.string.summary_app_logs_short),
                            onClick = { navigator.navigate(LogPageDestination) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }

                    AboutSupportCard(
                        onIssueClick = { pendingFeedback = FeedbackChannel.GitHub },
                        onEmailClick = { pendingFeedback = FeedbackChannel.Email },
                    )

                    // 6. 克制页脚
                    Text(
                        text = stringResource(R.string.summary_about_footer),
                        color = colors.textDisabled,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

/** 统一液态玻璃细描边（上亮下敛），让每块 Bento 卡片在浅色与纯黑 AMOLED 下都有清晰边界。 */
@Composable
private fun bentoRimBrush(): Brush {
    val colors = ExtendedTheme.colors
    return if (colors.isNightMode) {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.13f),
                colors.divider.copy(alpha = 0.25f),
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.85f),
                colors.divider.copy(alpha = 0.34f),
            )
        )
    }
}

@Composable
private fun AboutHeroBentoCard(
    onStarClick: () -> Unit,
) {
    val context = LocalContext.current
    val colors = ExtendedTheme.colors
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val iconScale = remember { Animatable(1f) }
    val activeSpec = remember {
        LauncherIcons.resolveSpec(context.appPreferences.appIcon, context.appPreferences.useThemedIcon)
    }

    val heroGradient = Brush.linearGradient(
        colors = listOf(
            lerp(colors.card, colors.primary, if (colors.isNightMode) 0.19f else 0.10f),
            colors.card,
        )
    )
    val glowColor = colors.primary.copy(alpha = if (colors.isNightMode) 0.28f else 0.16f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentoHeroShape)
            .background(heroGradient)
            .drawBehind {
                // 使用 drawBehind 绘制内部环境光晕，避免撑大卡片布局高度
                val radius = 115.dp.toPx()
                val center = Offset(x = 54.dp.toPx(), y = 48.dp.toPx())
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                )
            }
            .border(width = 1.dp, brush = bentoRimBrush(), shape = BentoHeroShape),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                val iconShape = RoundedCornerShape(19.dp)
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .graphicsLayer {
                            scaleX = iconScale.value
                            scaleY = iconScale.value
                        }
                        .shadow(
                            elevation = if (colors.isNightMode) 12.dp else 8.dp,
                            shape = iconShape,
                            ambientColor = colors.primary.copy(alpha = 0.30f),
                            spotColor = colors.primary.copy(alpha = 0.26f),
                        )
                        .clip(iconShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                coroutineScope.launch {
                                    iconScale.animateTo(
                                        targetValue = 0.90f,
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
                                color = Color.White.copy(alpha = if (colors.isNightMode) 0.18f else 0.45f),
                                shape = iconShape,
                            )
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        color = colors.text,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp,
                        modifier = Modifier.semantics { heading() },
                    )
                    // 点击复制版本号胶囊
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = if (colors.isNightMode) 0.18f else 0.11f))
                            .clickable(role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val versionInfo = "FluxTie v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("FluxTie Version", versionInfo))
                                context.toastShort(R.string.toast_copied)
                            }
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "v${BuildConfig.VERSION_NAME}",
                            color = colors.primary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.button_copy),
                            tint = colors.primary.copy(alpha = 0.8f),
                            modifier = Modifier.size(11.5.dp),
                        )
                    }
                }

                // 右侧 Star 胶囊
                val starBg = if (colors.isNightMode) Color(0xFF332814) else Color(0xFFFFF4D2)
                val starFg = if (colors.isNightMode) Color(0xFFFFD573) else Color(0xFF8A5900)
                val starBorder = if (colors.isNightMode) Color(0xFF5A451F) else Color(0xFFF0D48A)
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(starBg)
                        .border(1.dp, starBorder, CircleShape)
                        .clickable(role = Role.Button, onClick = onStarClick)
                        .padding(horizontal = 12.dp, vertical = 7.dp),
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
                        text = stringResource(R.string.title_about_star_short),
                        color = starFg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Text(
                text = stringResource(R.string.summary_about_description),
                color = colors.textSecondary,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
            )
        }
    }
}

@Composable
private fun AboutDeveloperCompactCard(
    onOpenProfile: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val haptic = LocalHapticFeedback.current
    Column(
        modifier = modifier
            .clip(BentoTileShape)
            .background(colors.card)
            .border(width = 1.dp, brush = bentoRimBrush(), shape = BentoTileShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, colors.primary.copy(alpha = 0.28f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Avatar(
                    data = R.drawable.about_author_avatar,
                    size = 42.dp,
                    contentDescription = null,
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = 0.dp)
                    .clickable(role = Role.Button, onClick = onOpenProfile),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = AUTHOR_NAME,
                        color = colors.text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = colors.textDisabled,
                        modifier = Modifier.size(12.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.summary_about_developer, AUTHOR_HANDLE),
                    color = colors.textSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onOpenProfile()
                },
                shape = RoundedCornerShape(11.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                colors = ButtonDefaults.buttonColors(
                    backgroundColor = colors.primary.copy(alpha = if (colors.isNightMode) 0.22f else 0.13f),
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
}


@Composable
private fun AboutQuickTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    Column(
        modifier = modifier
            .clip(BentoTileShape)
            .background(colors.card)
            .border(width = 1.dp, brush = bentoRimBrush(), shape = BentoTileShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.primary.copy(alpha = if (colors.isNightMode) 0.16f else 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp),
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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(BentoTileShape)
            .background(colors.card)
            .border(width = 1.dp, brush = bentoRimBrush(), shape = BentoTileShape),
    ) {
        AboutCompactListRow(
            icon = Icons.Rounded.Report,
            title = stringResource(R.string.title_feedback_github_issue),
            summary = stringResource(R.string.summary_feedback_github_issue),
            onClick = onIssueClick,
        )
        Divider(
            thickness = 1.dp,
            color = colors.divider.copy(alpha = if (colors.isNightMode) 0.42f else 0.55f),
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        AboutCompactListRow(
            icon = Icons.Rounded.Email,
            title = stringResource(R.string.title_feedback_email),
            summary = FEEDBACK_EMAIL,
            onClick = onEmailClick,
        )
    }
}

@Composable
private fun AboutCompactListRow(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.primary.copy(alpha = if (colors.isNightMode) 0.16f else 0.10f)),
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
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = title,
                color = colors.text,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Medium,
            )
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
