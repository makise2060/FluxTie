package com.huanchengfly.tieba.post.ui.page.settings.block.blocklist

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.AlertDialog
import androidx.compose.material.Checkbox
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.RadioButton
import androidx.compose.material.Tab
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Block as BlockIcon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.models.database.Block
import com.huanchengfly.tieba.post.models.database.Block.Companion.getKeywords
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.main.BottomNavigationDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.PagerTabIndicator
import com.huanchengfly.tieba.post.ui.widgets.compose.TabRow
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.isValidRule
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

@Destination
@Composable
fun BlockListPage(
    navigator: DestinationsNavigator,
    viewModel: BlockListViewModel = viewModel(),
) {
    val pagerState = rememberPagerState { 2 }
    val scope = rememberCoroutineScope()
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var query by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<Block?>(null) }
    val categories = remember { listOf(Block.CATEGORY_BLACK_LIST, Block.CATEGORY_WHITE_LIST) }
    LaunchedEffect(viewModel, context) {
        viewModel.events.collect { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }
    editing?.let { block ->
        key(block) {
            RuleEditor(block = block, onDismiss = { editing = null }, onSave = {
                viewModel.save(it)
                editing = null
            })
        }
    }
    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            TitleCentredToolbar(
                title = { Text(stringResource(R.string.title_block_list), fontWeight = FontWeight.Bold) },
                navigationIcon = { BackNavigationIcon(onBackPressed = { navigator.navigateUp() }) },
                content = {
                    TabRow(
                        selectedTabIndex = pagerState.currentPage,
                        indicator = { PagerTabIndicator(pagerState = pagerState, tabPositions = it) },
                        divider = {},
                        backgroundColor = Color.Transparent,
                        contentColor = ExtendedTheme.colors.onTopBar,
                        modifier = Modifier.align(Alignment.CenterHorizontally).width(168.dp),
                    ) {
                        categories.forEachIndexed { index, category ->
                            Tab(
                                selected = pagerState.currentPage == index,
                                onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                                text = {
                                    Text(stringResource(if (category == Block.CATEGORY_WHITE_LIST) R.string.title_white_list else R.string.title_black_list))
                                },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            Column {
                BottomNavigationDivider()
                Row(Modifier.fillMaxWidth().navigationBarsPadding()) {
                    categories.forEach { category ->
                        TextButton(
                            modifier = Modifier.weight(1f),
                            onClick = { editing = Block(category = category) },
                        ) {
                            Text(stringResource(if (category == Block.CATEGORY_WHITE_LIST) R.string.title_add_white else R.string.title_add_black))
                        }
                    }
                }
            }
        },
    ) { paddingValues ->
        Column(Modifier.fillMaxSize().padding(paddingValues)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.block_rule_search)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            )
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f), verticalAlignment = Alignment.Top) { position ->
                val items = remember(position, rules, query) {
                    val search = query.trim()
                    rules?.entries.orEmpty().asSequence().filter { block ->
                        block.category == categories[position] && (search.isEmpty() ||
                            block.description().contains(search, ignoreCase = true) || block.uid.orEmpty().contains(search))
                    }.sortedByDescending { it.id }.toList()
                }
                StateScreen(isEmpty = items.isEmpty(), isError = false, isLoading = rules == null, modifier = Modifier.fillMaxSize()) {
                    MyLazyColumn(Modifier.fillMaxSize()) {
                        items(items, key = { it.id }) { item ->
                            val menu = rememberMenuState()
                            LongClickMenu(menuState = menu, menuContent = {
                                if (item.type != Block.TYPE_USER) {
                                    DropdownMenuItem(onClick = {
                                        menu.expanded = false
                                        editing = item
                                    }) { Text(stringResource(R.string.block_rule_edit)) }
                                }
                                DropdownMenuItem(onClick = {
                                    menu.expanded = false
                                    clipboard.setText(AnnotatedString(item.description()))
                                    Toast.makeText(context, R.string.toast_copy_success, Toast.LENGTH_SHORT).show()
                                }) { Text(stringResource(R.string.title_copy)) }
                                DropdownMenuItem(onClick = {
                                    menu.expanded = false
                                    viewModel.delete(item)
                                }) { Text(stringResource(R.string.title_delete)) }
                            }) { RuleItem(item) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleEditor(block: Block, onDismiss: () -> Unit, onSave: (Block) -> Unit) {
    var type by rememberSaveable { mutableStateOf(block.type) }
    var regex by rememberSaveable { mutableStateOf(block.isRegex) }
    var expression by rememberSaveable { mutableStateOf(block.getKeywords().joinToString(" ")) }
    val savedRule = remember(type, regex, expression, block) {
        val isRegex = regex && type != Block.TYPE_FORUM_EXACT
        val terms = if (!isRegex && type == Block.TYPE_KEYWORD) expression.trim().split(' ', Char(9)).filter(String::isNotBlank)
            else listOf(expression.trim())
        block.copy(type = type, keywords = Json.encodeToString(terms), isRegex = isRegex)
    }
    val isValid = remember(savedRule) { savedRule.isValidRule() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(when {
                block.id != 0L -> R.string.block_rule_edit
                block.category == Block.CATEGORY_WHITE_LIST -> R.string.title_add_white
                else -> R.string.title_add_black
            }))
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                listOf(Block.TYPE_KEYWORD, Block.TYPE_FORUM, Block.TYPE_FORUM_EXACT).forEach { option ->
                    Row(
                        Modifier.fillMaxWidth().clickable { type = option }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RadioButton(selected = type == option, onClick = null)
                        Text(stringResource(option.label()))
                    }
                }
                Text(stringResource(when (type) {
                    Block.TYPE_FORUM -> R.string.block_type_forum_description
                    Block.TYPE_FORUM_EXACT -> R.string.block_type_forum_exact_description
                    else -> R.string.block_type_content_description
                }), style = MaterialTheme.typography.caption)
                OutlinedTextField(
                    value = expression,
                    onValueChange = { if (it.length <= 512) expression = it },
                    singleLine = true,
                    isError = expression.isNotBlank() && !isValid,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
                if (expression.isNotBlank() && !isValid) {
                    Text(stringResource(R.string.block_rule_invalid), color = MaterialTheme.colors.error, style = MaterialTheme.typography.caption)
                }
                if (type != Block.TYPE_FORUM_EXACT) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = regex, onCheckedChange = { regex = it })
                        Text(stringResource(R.string.block_use_regex))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = isValid, onClick = { onSave(savedRule) }) { Text(stringResource(R.string.button_sure_default)) }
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
private fun RuleItem(item: Block) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(if (item.type == Block.TYPE_USER) Icons.Outlined.AccountCircle else Icons.Outlined.BlockIcon, contentDescription = null)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.description(), style = MaterialTheme.typography.subtitle1)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(item.type.label()), style = MaterialTheme.typography.caption)
                if (item.isRegex) Text(stringResource(R.string.block_rule_regex), style = MaterialTheme.typography.caption)
                if (item.type == Block.TYPE_USER && !item.uid.isNullOrBlank()) {
                    Text("UID: " + item.uid, style = MaterialTheme.typography.caption)
                }
            }
        }
    }
}
