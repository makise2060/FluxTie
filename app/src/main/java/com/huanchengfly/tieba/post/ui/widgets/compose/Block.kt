package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.ProvideTextStyle
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.BlockListPageDestination
import com.huanchengfly.tieba.post.utils.BlockAddResult
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.BlockMatch
import com.huanchengfly.tieba.post.utils.appPreferences
import kotlinx.coroutines.launch

@Composable
fun BlockTip(
    text: @Composable () -> Unit = { Text(text = stringResource(id = R.string.tip_blocked_content)) },
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(ExtendedTheme.colors.textSecondary.copy(alpha = 0.1f))
            .padding(vertical = 8.dp, horizontal = 16.dp)
    ) {
        ProvideTextStyle(value = MaterialTheme.typography.caption) {
            ProvideContentColor(color = ExtendedTheme.colors.textSecondary) {
                text()
            }
        }
    }
}

@Composable
fun BlockableContent(
    blocked: Boolean,
    modifier: Modifier = Modifier,
    blockedTip: @Composable () -> Unit = { BlockTip() },
    hideBlockedContent: Boolean = LocalContext.current.appPreferences.hideBlockedContent,
    reason: BlockMatch? = null,
    expandable: Boolean = false,
    content: @Composable () -> Unit,
) {
    var temporarilyExpanded by remember(reason, blocked, expandable) { mutableStateOf(false) }
    if (!blocked || (temporarilyExpanded && !hideBlockedContent)) {
        content()
    } else if (!hideBlockedContent) {
        Column(modifier = modifier) {
            if (reason == null) {
                if (expandable) {
                    BlockTip {
                        blockedTip()
                        TextButton(onClick = { temporarilyExpanded = true }) { Text(stringResource(R.string.block_rule_show_once)) }
                    }
                } else {
                    blockedTip()
                }
            } else {
                val navigator = LocalNavigator.current
                val type = stringResource(when (reason.type) {
                    Block.TYPE_FORUM -> R.string.block_type_forum
                    Block.TYPE_FORUM_EXACT -> R.string.block_type_forum_exact
                    Block.TYPE_USER -> R.string.block_type_user
                    else -> R.string.block_type_keywords
                })
                BlockTip {
                    Text(stringResource(R.string.block_rule_hit, type, reason.expression))
                    TextButton(onClick = { temporarilyExpanded = true }) { Text(stringResource(R.string.block_rule_show_once)) }
                    TextButton(onClick = { navigator.navigate(BlockListPageDestination) }) { Text(stringResource(R.string.title_block_list)) }
                }
            }
        }
    }
}

@Composable
internal fun rememberBlockForumAction(): (String) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember(context, scope) {
        { name ->
            scope.launch {
                when (BlockManager.blockForum(name)) {
                    BlockAddResult.Added -> context.toastShort(
                        if (BlockManager.rules.value?.forumMatch(name) != null) R.string.block_forum_done else R.string.block_forum_allowlisted,
                        name,
                    )
                    BlockAddResult.AlreadyExists -> context.toastShort(R.string.block_rule_exists)
                    BlockAddResult.Failed -> context.toastShort(R.string.block_rule_save_failed)
                }
            }
        }
    }
}

@Composable
internal fun ForumFilteredEmpty(modifier: Modifier = Modifier, onNext: (() -> Unit)? = null, loading: Boolean = false) {
    EmptyState(
        title = stringResource(R.string.block_rule_feed_empty),
        modifier = modifier,
        illustration = EmptyIllustration.Hide,
        scrollable = false,
    ) {
        if (onNext != null) {
            TextButton(enabled = !loading, onClick = onNext) { Text(stringResource(R.string.block_rule_next_page)) }
        }
    }
}
