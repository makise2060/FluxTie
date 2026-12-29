package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.AlertDialog
import androidx.compose.material.MaterialTheme
import androidx.compose.material.ProvideTextStyle
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.collectPreferenceAsState
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.destinations.BlockListPageDestination
import com.huanchengfly.tieba.post.utils.BlockAddResult
import com.huanchengfly.tieba.post.utils.BlockManager
import com.huanchengfly.tieba.post.utils.BlockMatch
import com.huanchengfly.tieba.post.utils.claimForumBlockHint
import com.huanchengfly.tieba.post.utils.hideBlockedContentKey
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import java.io.IOException

@Composable
fun BlockTip(
    text: @Composable () -> Unit = { Text(text = stringResource(id = R.string.tip_blocked_content)) },
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ExtendedTheme.colors.floorCard)
            .padding(vertical = 10.dp, horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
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
    hideBlockedContent: Boolean? = null,
    reason: BlockMatch? = null,
    expandable: Boolean = false,
    content: @Composable () -> Unit,
) {
    val hideContent = hideBlockedContent ?: (blocked && LocalContext.current.dataStore
        .collectPreferenceAsState(hideBlockedContentKey, false).value)
    var temporarilyExpanded by remember(reason, blocked, expandable) { mutableStateOf(false) }
    if (!blocked || (temporarilyExpanded && !hideContent)) {
        content()
    } else if (!hideContent) {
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { temporarilyExpanded = true }) { Text(stringResource(R.string.block_rule_show_once)) }
                        TextButton(onClick = { navigator.navigate(BlockListPageDestination) }) { Text(stringResource(R.string.title_block_list)) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun rememberBlockForumAction(): (String, (() -> Unit)?) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hintForum by rememberSaveable { mutableStateOf<String?>(null) }
    var enabling by remember { mutableStateOf(false) }
    hintForum?.let { name ->
        AlertDialog(
            onDismissRequest = { if (!enabling) hintForum = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text(stringResource(R.string.block_forum_hint_title, name)) },
            text = { Text(stringResource(R.string.block_forum_hint_body)) },
            confirmButton = {
                TextButton(enabled = !enabling, onClick = {
                    enabling = true
                    scope.launch {
                        try {
                            context.dataStore.edit { it[hideBlockedContentKey] = true }
                            hintForum = null
                        } catch (_: IOException) {
                            context.toastShort(R.string.settings_save_error)
                        } finally {
                            enabling = false
                        }
                    }
                }) { Text(stringResource(R.string.block_forum_hint_enable)) }
            },
            dismissButton = {
                TextButton(enabled = !enabling, onClick = { hintForum = null }) { Text(stringResource(R.string.btn_close)) }
            },
        )
    }
    return remember(context, scope) {
        { name, onLocallyBlocked ->
            scope.launch {
                when (BlockManager.blockForum(name)) {
                    BlockAddResult.Added -> {
                        if (BlockManager.rules.value?.forumMatch(name) == null) {
                            context.toastShort(R.string.block_forum_allowlisted, name)
                        } else {
                            onLocallyBlocked?.invoke()
                            var showHint = false
                            try {
                                context.dataStore.edit { showHint = it.claimForumBlockHint() }
                            } catch (_: IOException) {
                                showHint = false
                            }
                            if (showHint) hintForum = name else context.toastShort(R.string.block_forum_done, name)
                        }
                    }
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

@Composable
internal fun isEnhancedForumBlocked(forumName: String): Boolean {
    if (forumName.isBlank()) return false
    val enabled by LocalContext.current.dataStore.collectPreferenceAsState(hideBlockedContentKey, false)
    if (!enabled) return false
    val rules by BlockManager.rules.collectAsStateWithLifecycle()
    return rules?.forumMatch(forumName) != null
}

@Composable
internal fun EnhancedForumBlockedScreen(forumName: String, navigator: DestinationsNavigator) {
    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            TitleCentredToolbar(
                title = { Text(stringResource(R.string.title_forum, forumName)) },
                navigationIcon = { BackNavigationIcon(onBackPressed = { navigator.navigateUp() }) },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            EmptyState(
                title = stringResource(R.string.block_forum_hidden_title),
                subtitle = stringResource(R.string.block_forum_hidden_body),
                illustration = EmptyIllustration.Hide,
            ) {
                TextButton(onClick = { navigator.navigate(BlockListPageDestination) }) {
                    Text(stringResource(R.string.title_block_list))
                }
            }
        }
    }
}
