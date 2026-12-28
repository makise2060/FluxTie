package com.huanchengfly.tieba.post.ui.page.main.explore.personalized

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material3.DropdownMenu
import androidx.compose.material.Surface
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.personalized.DislikeReason
import com.huanchengfly.tieba.post.api.models.protos.personalized.ThreadPersonalized
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.anim.MotionTokens
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalGrid
import com.huanchengfly.tieba.post.ui.widgets.compose.items
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.utils.isForumDislikeReason
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun ThreadFeedbackMenu(
    forumName: String,
    onBlockForum: (String, (() -> Unit)?) -> Unit,
    personalized: ImmutableHolder<ThreadPersonalized>? = null,
    onDislike: (clickTime: Long, reasons: ImmutableList<ImmutableHolder<DislikeReason>>) -> Unit = { _, _ -> },
) {
    val (forumReasons, otherReasons) = remember(personalized, forumName) {
        val reasons = personalized?.getImmutableList { dislikeResource }.orEmpty()
        val (forum, other) = reasons.partition { isForumDislikeReason(it.get { dislikeReason }, forumName) }
        forum.toImmutableList() to other.toImmutableList()
    }
    if (forumName.isBlank() && otherReasons.isEmpty()) return

    val menuState = rememberMenuState()
    Box {
        IconButton(
            onClick = { menuState.expanded = true },
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = stringResource(R.string.block_thread_menu),
                tint = ExtendedTheme.colors.textSecondary
            )
        }
        DropdownMenu(
            expanded = menuState.expanded,
            onDismissRequest = { menuState.dismiss() },
            modifier = Modifier.width(296.dp),
            shape = RoundedCornerShape(24.dp),
            containerColor = ExtendedTheme.colors.card,
        ) {
            val colors = ExtendedTheme.colors
            val reducedMotion = LocalReducedMotion.current
            val clickTime = remember { System.currentTimeMillis() }
            var showingReasons by remember(personalized, forumName) { mutableStateOf(false) }
            AnimatedContent(
                targetState = showingReasons,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                transitionSpec = {
                    if (reducedMotion) {
                        (EnterTransition.None togetherWith ExitTransition.None).using(null)
                    } else {
                        (fadeIn(tween(MotionTokens.DurationFast, easing = MotionTokens.EasingEnter)) togetherWith
                            fadeOut(tween(MotionTokens.DurationExit, easing = MotionTokens.EasingExit)))
                            .using(SizeTransform { _, _ -> tween(MotionTokens.DurationNormal, easing = MotionTokens.EasingStandard) })
                    }
                },
                label = "ThreadFeedbackLevel",
            ) { reasonsPage ->
                val active = menuState.expanded && reasonsPage == showingReasons
                if (reasonsPage) {
                    ThreadFeedbackReasons(
                        reasons = otherReasons,
                        enabled = active,
                        onBack = { showingReasons = false },
                        onSubmit = { reasons ->
                            if (menuState.expanded && showingReasons) {
                                menuState.dismiss()
                                onDislike(clickTime, reasons)
                            }
                        },
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (forumName.isNotBlank()) {
                            ThreadFeedbackAction(
                                label = stringResource(R.string.block_forum_named, forumName),
                                icon = Icons.Rounded.Block,
                                tint = colors.onSecondaryContainer,
                                container = colors.secondaryContainer,
                                enabled = active,
                            ) {
                                menuState.dismiss()
                                val feedbackTime = System.currentTimeMillis()
                                onBlockForum(forumName, forumReasons.firstOrNull()?.let { reason ->
                                    { onDislike(feedbackTime, persistentListOf(reason)) }
                                })
                            }
                        }
                        if (otherReasons.isNotEmpty()) {
                            ThreadFeedbackAction(
                                label = stringResource(R.string.thread_feedback_not_interested),
                                icon = Icons.Rounded.HeartBroken,
                                tint = colors.primary,
                                container = colors.primaryContainer,
                                enabled = active,
                                opensSubmenu = true,
                            ) { showingReasons = true }
                        }
                    }
                }
            }

        }
    }
}

@Composable
private fun ThreadFeedbackAction(
    label: String,
    icon: ImageVector,
    tint: Color,
    container: Color,
    enabled: Boolean,
    opensSubmenu: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    Surface(
        color = colors.card,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).background(container.takeOrElse { colors.chip }, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, Modifier.size(22.dp), tint = tint.takeOrElse { colors.text }) }
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.subtitle2,
                color = colors.text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (opensSubmenu) {
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(18.dp), tint = colors.textSecondary)
            }
        }
    }
}

@Composable
private fun ThreadFeedbackReasons(
    reasons: ImmutableList<ImmutableHolder<DislikeReason>>,
    enabled: Boolean,
    onBack: () -> Unit,
    onSubmit: (ImmutableList<ImmutableHolder<DislikeReason>>) -> Unit,
) {
    val colors = ExtendedTheme.colors
    val reducedMotion = LocalReducedMotion.current
    var selectedReasons by remember(reasons) { mutableStateOf(persistentListOf<ImmutableHolder<DislikeReason>>()) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    selectedReasons = persistentListOf()
                    onBack()
                },
                enabled = enabled,
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.button_back))
            }
            Text(
                text = stringResource(R.string.thread_feedback_not_interested),
                style = MaterialTheme.typography.subtitle1,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Text(
            text = stringResource(R.string.thread_feedback_reasons_hint),
            modifier = Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.caption,
            color = colors.textSecondary,
        )
        VerticalGrid(
            column = 2,
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(reasons, span = { if (it.get { dislikeId } == 7) 2 else 1 }) { reason ->
                val selected = reason in selectedReasons
                val background by animateColorAsState(
                    targetValue = if (selected) {
                        colors.primaryContainer.takeOrElse { colors.primary.copy(alpha = 0.18f) }
                    } else colors.chip,
                    animationSpec = if (reducedMotion) snap() else tween(MotionTokens.DurationFast, easing = MotionTokens.EasingStandard),
                    label = "ThreadFeedbackReasonBackground",
                )
                val contentColor = if (selected) colors.onPrimaryContainer.takeOrElse { colors.text } else colors.onChip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(background)
                        .toggleable(value = selected, enabled = enabled, role = Role.Checkbox) { checked ->
                            selectedReasons = if (checked) selectedReasons.add(reason) else selectedReasons.remove(reason)
                        }
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (selected) Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = contentColor)
                    Text(
                        text = reason.get { dislikeReason },
                        style = MaterialTheme.typography.body2,
                        color = contentColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Button(
            onClick = { onSubmit(selectedReasons) },
            modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
            enabled = enabled,
            colors = ButtonDefaults.buttonColors(backgroundColor = colors.primary, contentColor = colors.onPrimary),
            shape = RoundedCornerShape(24.dp),
            elevation = null,
        ) {
            Text(stringResource(R.string.thread_feedback_submit))
        }
    }
}
