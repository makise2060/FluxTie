package com.huanchengfly.tieba.post.ui.page.settings.block.blocklist

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Button
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextField
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.models.database.Block.Companion.getKeywords
import com.huanchengfly.tieba.post.ui.common.anim.LocalReducedMotion
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.feedback.AppFeedback
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingsSegments
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyIllustration
import com.huanchengfly.tieba.post.ui.widgets.compose.EmptyState
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.selectPage
import com.huanchengfly.tieba.post.utils.isValidRule
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

private val ruleCategories = listOf(Block.CATEGORY_BLACK_LIST, Block.CATEGORY_WHITE_LIST)
private val editableRuleTypes = listOf(Block.TYPE_KEYWORD, Block.TYPE_FORUM, Block.TYPE_FORUM_EXACT)

@Destination
@Composable
fun BlockListPage(
    navigator: DestinationsNavigator,
    viewModel: BlockListViewModel = viewModel(),
) {
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val pagerState = rememberPagerState { ruleCategories.size }
    val coroutineScope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val category = ruleCategories.getOrElse(pagerState.currentPage) { Block.CATEGORY_BLACK_LIST }
    var query by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<Block?>(null) }
    var removing by remember { mutableStateOf<Block?>(null) }
    val entriesByCategory = remember(rules) { rules?.entries.orEmpty().groupBy(Block::category) }
    val allowList = category == Block.CATEGORY_WHITE_LIST
    val addTitle = stringResource(if (allowList) R.string.block_add_allow_rule else R.string.block_add_deny_rule)
    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { AppFeedback.short(context, it) }
    }
    editing?.let { block ->
        key(block) {
            RuleEditor(block, onDismiss = { editing = null }, onSave = {
                viewModel.save(it)
                editing = null
            })
        }
    }
    removing?.let { block ->
        AlertDialog(
            onDismissRequest = { removing = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text(stringResource(R.string.block_delete_rule_title)) },
            text = { Text(block.description(), maxLines = 3, overflow = TextOverflow.Ellipsis) },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(block); removing = null }) { Text(stringResource(R.string.title_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { removing = null }) { Text(stringResource(R.string.button_cancel)) }
            },
        )
    }
    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            TitleCentredToolbar(
                title = { Text(stringResource(R.string.title_block_list), style = MaterialTheme.typography.h6, fontWeight = FontWeight.Bold) },
                navigationIcon = { BackNavigationIcon(onBackPressed = { navigator.navigateUp() }) },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 600.dp).fillMaxSize().imePadding().navigationBarsPadding().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SettingsSegments(
                    options = ruleCategories,
                    selected = category,
                    label = { option ->
                        stringResource(
                            if (option == Block.CATEGORY_BLACK_LIST) R.string.block_deny_tab else R.string.block_allow_tab,
                            entriesByCategory[option].orEmpty().size,
                        )
                    },
                    onSelect = { target ->
                        val index = ruleCategories.indexOf(target).coerceAtLeast(0)
                        coroutineScope.launch { pagerState.selectPage(index, reducedMotion) }
                    },
                    pagerState = pagerState,
                    modifier = Modifier.padding(top = 12.dp),
                )
                RuleSearchField(query, onQueryChange = { query = it })
                if (allowList) {
                    Text(
                        stringResource(R.string.block_allow_priority),
                        modifier = Modifier.padding(horizontal = 4.dp),
                        style = MaterialTheme.typography.body2,
                        color = ExtendedTheme.colors.textSecondary,
                    )
                }
                HorizontalPager(
                    state = pagerState,
                    key = { ruleCategories[it] },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) { page ->
                    val pageCategory = ruleCategories[page]
                    val pageAllowList = pageCategory == Block.CATEGORY_WHITE_LIST
                    val pageRules = remember(entriesByCategory, pageCategory, query) {
                        val search = query.trim()
                        entriesByCategory[pageCategory].orEmpty().filter { block ->
                            search.isEmpty() || block.description().contains(search, ignoreCase = true) || block.uid.orEmpty().contains(search)
                        }.sortedByDescending(Block::id)
                    }
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        when {
                            rules == null -> CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
                            pageRules.isEmpty() -> EmptyState(
                                title = stringResource(
                                    when {
                                        query.isNotBlank() -> R.string.block_search_empty
                                        pageAllowList -> R.string.block_allow_empty
                                        else -> R.string.block_deny_empty
                                    },
                                ),
                                subtitle = stringResource(if (query.isNotBlank()) R.string.block_search_empty_hint else R.string.block_rules_empty_hint),
                                illustration = if (query.isNotBlank() || pageAllowList) EmptyIllustration.Box else EmptyIllustration.Hide,
                                modifier = Modifier.widthIn(max = 360.dp),
                            )
                            else -> key(pageCategory, query) {
                                LazyColumn(Modifier.fillMaxSize()) {
                                    itemsIndexed(pageRules, key = { _, rule -> rule.id }) { index, rule ->
                                        val top = if (index == 0) 20.dp else 0.dp
                                        val bottom = if (index == pageRules.lastIndex) 20.dp else 0.dp
                                        Column(
                                            Modifier.clip(RoundedCornerShape(top, top, bottom, bottom)).background(ExtendedTheme.colors.card),
                                        ) {
                                            RuleItem(
                                                rule,
                                                onEdit = if (rule.type != Block.TYPE_USER) ({ editing = rule }) else null,
                                                onCopy = {
                                                    clipboard.setText(AnnotatedString(rule.description()))
                                                    AppFeedback.short(context, R.string.toast_copy_success)
                                                },
                                                onDelete = { removing = rule },
                                            )
                                            if (index < pageRules.lastIndex) CardDivider()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = { editing = Block(category = category) },
                    enabled = rules != null,
                    shape = RoundedCornerShape(24.dp),
                    elevation = null,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text(addTitle, Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun RuleSearchField(query: String, onQueryChange: (String) -> Unit) {
    val focus = LocalFocusManager.current
    TextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(stringResource(R.string.block_rule_search)) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = if (query.isNotEmpty()) ({
            IconButton(onClick = { onQueryChange("") }) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.block_search_clear))
            }
        }) else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        shape = RoundedCornerShape(28.dp),
        colors = TextFieldDefaults.textFieldColors(
            backgroundColor = ExtendedTheme.colors.card,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun RuleEditor(block: Block, onDismiss: () -> Unit, onSave: (Block) -> Unit) {
    var type by rememberSaveable { mutableStateOf(block.type) }
    var regex by rememberSaveable { mutableStateOf(block.isRegex) }
    var expression by rememberSaveable { mutableStateOf(block.getKeywords().joinToString(" ")) }
    val savedRule = remember(type, regex, expression, block) {
        val isRegex = regex && type != Block.TYPE_FORUM_EXACT
        val terms = if (!isRegex && type == Block.TYPE_KEYWORD) expression.trim().split(' ', '\t').filter(String::isNotBlank)
            else listOf(expression.trim())
        block.copy(type = type, keywords = Json.encodeToString(terms), isRegex = isRegex)
    }
    val isValid = remember(savedRule) { savedRule.isValidRule() }
    val showError = expression.isNotBlank() && !isValid
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = {
            Text(stringResource(when {
                block.id != 0L -> R.string.block_rule_edit
                block.category == Block.CATEGORY_WHITE_LIST -> R.string.block_add_allow_rule
                else -> R.string.block_add_deny_rule
            }))
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsSegments(
                    options = editableRuleTypes,
                    selected = type,
                    label = { option -> stringResource(if (option == Block.TYPE_FORUM) R.string.block_type_forum_short else option.label()) },
                    onSelect = { type = it },
                )
                OutlinedTextField(
                    value = expression,
                    onValueChange = { if (it.length <= 512 || it.length < expression.length) expression = it },
                    label = { Text(stringResource(if (regex && type != Block.TYPE_FORUM_EXACT) R.string.block_rule_regex else type.label())) },
                    singleLine = true,
                    isError = showError,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    stringResource(when {
                        showError -> R.string.block_rule_invalid
                        regex && type != Block.TYPE_FORUM_EXACT -> R.string.block_rule_regex_hint
                        type == Block.TYPE_FORUM -> R.string.block_type_forum_description
                        type == Block.TYPE_FORUM_EXACT -> R.string.block_type_forum_exact_description
                        else -> R.string.block_type_content_description
                    }),
                    color = if (showError) MaterialTheme.colors.error else ExtendedTheme.colors.textSecondary,
                    style = MaterialTheme.typography.caption,
                )
                if (type != Block.TYPE_FORUM_EXACT) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(regex, role = Role.Switch, onValueChange = { regex = it }),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(stringResource(R.string.block_use_regex), Modifier.weight(1f), color = ExtendedTheme.colors.text)
                        Switch(checked = regex, onCheckedChange = null)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = isValid, onClick = { onSave(savedRule) }) { Text(stringResource(R.string.block_rule_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.button_cancel)) }
        },
    )
}

private fun Block.description(): String = if (type == Block.TYPE_USER) username.orEmpty().ifBlank { uid.orEmpty() }
    else getKeywords().joinToString(" ")

private fun Int.label() = when (this) {
    Block.TYPE_FORUM -> R.string.block_type_forum
    Block.TYPE_FORUM_EXACT -> R.string.block_type_forum_exact
    Block.TYPE_USER -> R.string.block_type_user
    else -> R.string.block_type_keywords
}

@Composable
private fun RuleItem(rule: Block, onEdit: (() -> Unit)?, onCopy: () -> Unit, onDelete: () -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp)
            .then(if (onEdit != null) Modifier.clickable(onClick = onEdit) else Modifier)
            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(ExtendedTheme.colors.chip),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                when (rule.type) {
                    Block.TYPE_USER -> Icons.Rounded.Person
                    Block.TYPE_FORUM, Block.TYPE_FORUM_EXACT -> Icons.Rounded.Forum
                    else -> Icons.Rounded.AlternateEmail
                },
                contentDescription = null,
                tint = ExtendedTheme.colors.onChip,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(rule.description(), style = MaterialTheme.typography.subtitle1, maxLines = 2, overflow = TextOverflow.Ellipsis)
            val label = stringResource(rule.type.label())
            val qualifier = when {
                rule.isRegex -> stringResource(R.string.block_rule_regex)
                rule.type == Block.TYPE_USER && !rule.uid.isNullOrBlank() -> "UID: " + rule.uid
                else -> null
            }
            Text(
                if (qualifier != null) "$label · $qualifier" else label,
                style = MaterialTheme.typography.caption,
                color = ExtendedTheme.colors.textSecondary,
            )
        }
        Box {
            IconButton(onClick = { menuOpen = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.block_rule_actions), tint = ExtendedTheme.colors.textSecondary)
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                if (onEdit != null) {
                    DropdownMenuItem(onClick = { menuOpen = false; onEdit() }) { Text(stringResource(R.string.block_rule_edit)) }
                }
                DropdownMenuItem(onClick = { menuOpen = false; onCopy() }) { Text(stringResource(R.string.title_copy)) }
                DropdownMenuItem(onClick = { menuOpen = false; onDelete() }) { Text(stringResource(R.string.title_delete)) }
            }
        }
    }
}
