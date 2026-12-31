package com.huanchengfly.tieba.post.ui.page.forum.rule

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.Alignment
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.ProvideTextStyle
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.getOrNull
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.StringUtil
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf


@Destination
@Composable
fun ForumRuleDetailPage(
    forumId: Long,
    navigator: DestinationsNavigator,
    viewModel: ForumRuleDetailViewModel = pageViewModel(),
) {
    LazyLoad(loaded = viewModel.initialized) {
        viewModel.send(ForumRuleDetailUiIntent.Load(forumId))
        viewModel.initialized = true
    }

    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = ForumRuleDetailUiState::isLoading,
        initial = true
    )
    val error by viewModel.uiState.collectPartialAsState(
        prop1 = ForumRuleDetailUiState::error,
        initial = null
    )
    val title by viewModel.uiState.collectPartialAsState(
        prop1 = ForumRuleDetailUiState::title,
        initial = ""
    )
    val publishTime by viewModel.uiState.collectPartialAsState(
        prop1 = ForumRuleDetailUiState::publishTime,
        initial = ""
    )
    val preface by viewModel.uiState.collectPartialAsState(
        prop1 = ForumRuleDetailUiState::preface,
        initial = ""
    )
    val data by viewModel.uiState.collectPartialAsState(
        prop1 = ForumRuleDetailUiState::data,
        initial = persistentListOf()
    )
    val author by viewModel.uiState.collectPartialAsState(
        prop1 = ForumRuleDetailUiState::author,
        initial = null
    )

    ProvideNavigator(navigator) {
        MyScaffold(topBar = {
            TitleCentredToolbar(title = { Text(stringResource(R.string.title_forum_rule)) }, navigationIcon = { BackNavigationIcon(navigator::navigateUp) })
        }) { padding ->
            StateScreen(
                modifier = Modifier.fillMaxSize().padding(padding), isEmpty = data.isEmpty(), isError = error != null, isLoading = isLoading,
                onReload = { viewModel.send(ForumRuleDetailUiIntent.Load(forumId)) }, errorScreen = { ErrorScreen(error.getOrNull()) },
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Column(
                        Modifier
                            .widthIn(max = ContentWidth.Reading)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(ExtendedTheme.colors.card).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(title, color = ExtendedTheme.colors.text, style = MaterialTheme.typography.h5, fontWeight = FontWeight.SemiBold)
                            author?.let { user ->
                                UserHeader(
                                    avatar = { Avatar(StringUtil.getAvatarUrl(user.get { portrait }), Sizes.Small, null) },
                                    name = { Text(StringUtil.getUsernameAnnotatedString(LocalContext.current, user.get { user_name }, user.get { name_show }, LocalContentColor.current)) },
                                    desc = (@Composable { Text(publishTime, color = ExtendedTheme.colors.textSecondary) }).takeIf { publishTime.isNotEmpty() },
                                )
                            }
                            if (preface.isNotBlank()) Text(preface, color = ExtendedTheme.colors.text, style = MaterialTheme.typography.body1)
                        }
                        data.fastForEach { rule ->
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(ExtendedTheme.colors.card).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (rule.title.isNotEmpty()) Text(rule.title, color = ExtendedTheme.colors.text, style = MaterialTheme.typography.subtitle1, fontWeight = FontWeight.SemiBold)
                                ProvideTextStyle(MaterialTheme.typography.body1.copy(color = ExtendedTheme.colors.text)) { rule.contentRenders.fastForEach { it.Render() } }
                            }
                        }
                    }
                }
            }
        }
    }
}
