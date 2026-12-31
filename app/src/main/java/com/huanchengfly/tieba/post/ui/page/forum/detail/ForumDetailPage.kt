package com.huanchengfly.tieba.post.ui.page.forum.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.api.models.protos.PbContent
import com.huanchengfly.tieba.post.api.models.protos.RecommendForumInfo
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.getOrNull
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.TiebaLiteTheme
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import androidx.compose.foundation.layout.navigationBarsPadding
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

@Destination
@Composable
fun ForumDetailPage(forumId: Long, navigator: DestinationsNavigator, viewModel: ForumDetailViewModel = pageViewModel()) {
    LazyLoad(viewModel.initialized) { viewModel.send(ForumDetailUiIntent.Load(forumId)); viewModel.initialized = true }
    val loading by viewModel.uiState.collectPartialAsState(ForumDetailUiState::isLoading, initial = true)
    val error by viewModel.uiState.collectPartialAsState(ForumDetailUiState::error, initial = null)
    val info by viewModel.uiState.collectPartialAsState(ForumDetailUiState::forumInfo, initial = null)
    MyScaffold(topBar = {
        TitleCentredToolbar(title = { Text(stringResource(R.string.title_forum_info)) }, navigationIcon = { BackNavigationIcon(navigator::navigateUp) })
    }) { padding ->
        StateScreen(isEmpty = info == null, isError = error != null, isLoading = loading, modifier = Modifier.fillMaxSize().padding(padding), onReload = { viewModel.send(ForumDetailUiIntent.Load(forumId)) }, errorScreen = { ErrorScreen(error.getOrNull()) }) {
            Container { info?.let { ForumDetailContent(it, Modifier.fillMaxWidth()) } }
        }
    }
}

@Composable
internal fun ForumDetailContent(forumInfo: ImmutableHolder<RecommendForumInfo>, modifier: Modifier = Modifier) {
    val colors = ExtendedTheme.colors
    val intro = remember(forumInfo) { forumInfo.get { content.plainText } }
    Column(modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(colors.primaryContainer).padding(20.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Avatar(forumInfo.get { avatar }, 64.dp, null, shape = RoundedCornerShape(20.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.title_forum, forumInfo.get { forum_name }), color = colors.onPrimaryContainer, style = MaterialTheme.typography.h6, fontWeight = FontWeight.SemiBold)
                val slogan = forumInfo.get { slogan }
                if (slogan.isNotBlank()) Text(slogan, color = colors.onPrimaryContainer.copy(alpha = 0.8f), style = MaterialTheme.typography.body2)
            }
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(colors.card).padding(vertical = 20.dp)) {
            ForumStat(forumInfo.get { member_count }, stringResource(R.string.text_stat_follow))
            ForumStat(forumInfo.get { thread_count }, stringResource(R.string.text_stat_threads))
        }
        if (intro.isNotBlank()) {
            SectionLabel(stringResource(R.string.title_forum_intro))
            Text(intro, color = colors.text, style = MaterialTheme.typography.body1, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(colors.card).padding(20.dp))
        }
    }
}

@Composable
private fun RowScope.ForumStat(value: Int, label: String) {
    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(value.getShortNumString(), color = ExtendedTheme.colors.text, style = MaterialTheme.typography.h5, fontWeight = FontWeight.SemiBold)
        Text(label, color = ExtendedTheme.colors.textSecondary, style = MaterialTheme.typography.body2)
    }
}

@Preview
@Composable
fun PreviewForumDetailPage() {
    TiebaLiteTheme { ForumDetailContent(RecommendForumInfo(forum_name = "minecraft", slogan = "像素点之家", content = listOf(PbContent(type = 0, text = "分享创造与冒险")), member_count = 2520287, thread_count = 31531580).wrapImmutable()) }
}
