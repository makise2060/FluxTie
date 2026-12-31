package com.huanchengfly.tieba.post.ui.page.settings.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalInSplitDetailPane
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.ramcosta.composedestinations.navigation.DestinationsNavigator

@Composable
internal fun SettingsDetailPage(
    @StringRes title: Int,
    navigator: DestinationsNavigator,
    anchor: String = "",
    itemKeys: List<String> = emptyList(),
    content: LazyListScope.() -> Unit,
) {
    val state = rememberLazyListState(initialFirstVisibleItemIndex = itemKeys.indexOf(anchor).coerceAtLeast(0))
    val inSplitDetail = LocalInSplitDetailPane.current
    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            if (!inSplitDetail) {
                TitleCentredToolbar(
                    title = {
                        Text(stringResource(title))
                    },
                    navigationIcon = {
                        BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                    },
                )
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .then(if (inSplitDetail) Modifier.statusBarsPadding() else Modifier),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                state = state,
                contentPadding = settingsListContentPadding(),
                content = content,
            )
        }
    }
}
