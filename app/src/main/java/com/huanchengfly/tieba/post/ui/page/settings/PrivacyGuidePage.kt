package com.huanchengfly.tieba.post.ui.page.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.main.adaptive.LocalInSplitDetailPane
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.SwitchSettingRow
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.utils.PrivacyNotice
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun PrivacyWelcome(onExit: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var saving by remember { mutableStateOf(false) }
    Surface(color = ExtendedTheme.colors.background, modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        stringResource(R.string.privacy_welcome),
                        color = ExtendedTheme.colors.text,
                        style = MaterialTheme.typography.h5,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.semantics { heading() },
                    )
                    PrivacyGuideContent()
                }
                Button(enabled = !saving, modifier = Modifier.fillMaxWidth(), onClick = {
                    saving = true
                    scope.launch {
                        try {
                            PrivacyNotice.accept(context)
                        } catch (error: CancellationException) {
                            throw error
                        } catch (_: Exception) {
                            context.toastShort(R.string.privacy_save_failed)
                            saving = false
                        }
                    }
                }) { Text(stringResource(R.string.privacy_accept)) }
                TextButton(enabled = !saving, onClick = onExit, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.privacy_exit))
                }
            }
        }
    }
}

@Destination
@Composable
fun PrivacyGuidePage(navigator: DestinationsNavigator) {
    val inSplitDetail = LocalInSplitDetailPane.current
    MyScaffold(
        backgroundColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            if (!inSplitDetail) {
                TitleCentredToolbar(
                    title = { Text(stringResource(R.string.privacy_guide_title), style = MaterialTheme.typography.h6) },
                    navigationIcon = { BackNavigationIcon { navigator.navigateUp() } },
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
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState())) {
                SectionLabel(stringResource(R.string.privacy_history_section))
                AppearanceCard {
                    SwitchSettingRow(
                        icon = Icons.Rounded.History,
                        title = stringResource(R.string.settings_incognito_mode),
                        summary = stringResource(R.string.privacy_incognito_summary),
                        key = "incognitoMode",
                        defaultValue = false,
                    )
                }
                Box(Modifier.padding(20.dp)) { PrivacyGuideContent() }
            }
        }
    }
}

@Composable
private fun PrivacyGuideContent() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(stringResource(R.string.privacy_overview), color = ExtendedTheme.colors.text)
        GuideSection(R.string.privacy_online_title, R.string.privacy_online_body)
        GuideSection(R.string.privacy_local_title, R.string.privacy_local_body)
        GuideSection(R.string.privacy_optional_title, R.string.privacy_optional_body)
        GuideSection(R.string.privacy_tips_title, R.string.privacy_tips_body)
    }
}

@Composable
private fun GuideSection(@StringRes title: Int, @StringRes body: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(stringResource(title), color = ExtendedTheme.colors.text, fontWeight = FontWeight.SemiBold, modifier = Modifier.semantics { heading() })
        Text(stringResource(body), color = ExtendedTheme.colors.textSecondary, style = MaterialTheme.typography.body2)
    }
}
