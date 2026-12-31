package com.huanchengfly.tieba.post.ui.page.settings.about

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.diagnostics.AbnormalExitReason
import com.huanchengfly.tieba.post.diagnostics.DiagnosticsEnvironment
import com.huanchengfly.tieba.post.diagnostics.DiagnosticsFeedback
import com.huanchengfly.tieba.post.diagnostics.DiagnosticsLevel
import com.huanchengfly.tieba.post.diagnostics.DiagnosticsUiEvent
import com.huanchengfly.tieba.post.diagnostics.DiagnosticsUiState
import com.huanchengfly.tieba.post.diagnostics.DiagnosticsViewModel
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.SectionLabel
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingRow
import androidx.compose.foundation.layout.widthIn
import com.huanchengfly.tieba.post.ui.page.main.adaptive.ContentWidth
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Switch
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.utils.launchUrl
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class LogEntry(
    val id: Int,
    val level: Char,
    val tag: String,
    val message: String,
    val time: String,
)

private data class LogLevelFilter(
    @StringRes val labelRes: Int,
    val level: Char?,
)

private val LEVEL_COLORS = mapOf(
    'E' to Color(0xFFE53935),
    'W' to Color(0xFFFB8C00),
    'I' to Color(0xFF43A047),
    'D' to Color(0xFF1E88E5),
)

private val LEVEL_FILTERS = listOf(
    LogLevelFilter(R.string.diagnostics_filter_all, null),
    LogLevelFilter(R.string.diagnostics_filter_error, 'E'),
    LogLevelFilter(R.string.diagnostics_filter_warning, 'W'),
)

@Destination
@Composable
fun LogPage(
    navigator: DestinationsNavigator,
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val filterScrollState = rememberScrollState()
    val diagnosticsViewModel: DiagnosticsViewModel = viewModel()
    val diagnosticsState by diagnosticsViewModel.state.collectAsState()
    var entries by remember { mutableStateOf<List<LogEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var levelFilter by remember { mutableIntStateOf(0) }
    val pid = android.os.Process.myPid()

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-ndjson"),
    ) { uri ->
        if (uri != null) {
            diagnosticsViewModel.export(uri, context.contentResolver)
        }
    }

    LaunchedEffect(diagnosticsViewModel) {
        diagnosticsViewModel.events.collect { event ->
            when (event) {
                DiagnosticsUiEvent.ExportSucceeded -> context.toastShort(R.string.diagnostics_export_success)
                DiagnosticsUiEvent.ExportFailed -> context.toastShort(R.string.diagnostics_export_failed)
                DiagnosticsUiEvent.NoExportableData -> context.toastShort(R.string.diagnostics_export_empty)
                DiagnosticsUiEvent.Cleared -> context.toastShort(R.string.diagnostics_cleared)
            }
        }
    }

    suspend fun refresh() {
        loading = true
        entries = withContext(Dispatchers.IO) {
            runCatching {
                val process = Runtime.getRuntime()
                    .exec(arrayOf("logcat", "-d", "-v", "time", "--pid=$pid"))
                process.inputStream.bufferedReader().readLines().mapIndexedNotNull { index, line ->
                    // 格式：MM-DD HH:MM:SS.mmm LEVEL/TAG( pid): message
                    val match = Regex("^\\d{2}-\\d{2}\\s+(\\d{2}:\\d{2}:\\d{2}\\.\\d+)\\s+([VDIWEF])/([^(:]*)\\(\\s*\\d+\\):\\s?(.*)$").find(line)
                        ?: return@mapIndexedNotNull null
                    val (time, level, tag, msg) = match.destructured
                    LogEntry(id = index, level = level.first(), tag = tag.trim(), message = msg, time = time)
                }
            }.getOrDefault(emptyList())
        }
        loading = false
    }

    LaunchedEffect(Unit) { refresh() }

    MyScaffold(
        backgroundColor = Color.Transparent,
        topBar = {
            TitleCentredToolbar(
                title = {
                    Text(
                        text = stringResource(id = R.string.title_app_logs),
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.h6,
                    )
                },
                navigationIcon = {
                    BackNavigationIcon(onBackPressed = { navigator.navigateUp() })
                },
                actions = {
                    IconButton(onClick = {
                        coroutineScope.launch {
                            clipboardManager.setText(
                                AnnotatedString(
                                    entries.joinToString("\n") { "${it.time} ${it.level}/${it.tag}: ${it.message}" }
                                )
                            )
                            context.toastShort(R.string.toast_copied)
                        }
                    }) {
                        Icon(Icons.Rounded.TextSnippet, contentDescription = stringResource(id = R.string.button_copy))
                    }
                    IconButton(onClick = {
                        val text = entries.joinToString("\n") { "${it.time} ${it.level}/${it.tag}: ${it.message}" }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = stringResource(id = R.string.button_share))
                    }
                    IconButton(onClick = {
                        coroutineScope.launch {
                            withContext(Dispatchers.IO) {
                                Runtime.getRuntime().exec(arrayOf("logcat", "-c")).waitFor()
                            }
                            refresh()
                        }
                    }) {
                        Icon(Icons.Rounded.Delete, contentDescription = stringResource(id = R.string.button_clear))
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
                modifier = Modifier
                    .widthIn(max = ContentWidth.Reading)
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                item(key = "diagnostics") {
                    DiagnosticsSection(
                        state = diagnosticsState,
                        onToggle = diagnosticsViewModel::setEnabled,
                        onSelectLevel = diagnosticsViewModel::setLevel,
                        onExport = {
                            if (diagnosticsState.canExport) {
                                exportLauncher.launch(diagnosticsViewModel.suggestedExportFileName())
                            } else {
                                context.toastShort(R.string.diagnostics_export_empty)
                            }
                        },
                        onClear = diagnosticsViewModel::clear,
                        onCopyTemplate = {
                            diagnosticsState.environment?.let { environment ->
                                clipboardManager.setText(
                                    AnnotatedString(DiagnosticsFeedback.issueTemplate(environment))
                                )
                                context.toastShort(R.string.toast_copied)
                            }
                        },
                        onOpenIssue = {
                            diagnosticsState.environment?.let { environment ->
                                launchUrl(
                                    context,
                                    navigator,
                                    DiagnosticsFeedback.issueUrl(environment),
                                )
                            }
                        },
                    )
                }
                item(key = "logcat-filters") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(filterScrollState)
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.diagnostics_logcat_title),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = ExtendedTheme.colors.text,
                        )
                        LEVEL_FILTERS.forEachIndexed { index, filter ->
                            val selected = levelFilter == index
                            Text(
                                text = stringResource(filter.labelRes),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) ExtendedTheme.colors.onPrimary else ExtendedTheme.colors.text,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        color = if (selected) ExtendedTheme.colors.primary else ExtendedTheme.colors.card
                                    )
                                    .clickable { levelFilter = index }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                        if (loading) {
                            Text(
                                text = "…",
                                fontSize = 13.sp,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
                val filterLevel: Char? = LEVEL_FILTERS.getOrNull(levelFilter)?.level
                val filtered = if (filterLevel == null) entries else entries.filter { it.level == filterLevel }
                items(filtered, key = { "log-${it.id}" }) { entry ->
                    val levelColor = LEVEL_COLORS[entry.level] ?: ExtendedTheme.colors.textSecondary
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = "${entry.time}  ${entry.level}/${entry.tag}",
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            color = levelColor,
                            fontWeight = FontWeight.Medium,
                        )
                        if (entry.message.isNotBlank()) {
                            Text(
                                text = entry.message,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                color = ExtendedTheme.colors.text,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
                if (!loading && filtered.isEmpty()) {
                    item(key = "logs-empty") {
                        Text(
                            text = stringResource(id = R.string.summary_logs_empty),
                            fontSize = 13.sp,
                            color = ExtendedTheme.colors.textSecondary,
                            modifier = Modifier.padding(24.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsSection(
    state: DiagnosticsUiState,
    onToggle: (Boolean) -> Unit,
    onSelectLevel: (DiagnosticsLevel) -> Unit,
    onExport: () -> Unit,
    onClear: () -> Unit,
    onCopyTemplate: () -> Unit,
    onOpenIssue: () -> Unit,
) {
    SectionLabel(
        text = stringResource(R.string.diagnostics_title),
        icon = Icons.Rounded.BugReport,
    )
    AppearanceCard {
        val levelText = diagnosticsLevelLabel(state.settings.level)
        SettingRow(
            icon = Icons.Rounded.BugReport,
            title = stringResource(R.string.diagnostics_toggle_title),
            summary = if (state.settings.enabled) {
                stringResource(
                    R.string.diagnostics_toggle_summary_on,
                    levelText,
                    state.stats.capacity,
                )
            } else {
                stringResource(R.string.diagnostics_toggle_summary_off)
            },
            onClick = { onToggle(!state.settings.enabled) },
            trailing = {
                Switch(
                    checked = state.settings.enabled,
                    onCheckedChange = null,
                )
            },
        )
        CardDivider()
        DiagnosticsLevelSelector(
            selectedLevel = state.settings.level,
            onSelectLevel = onSelectLevel,
        )
        CardDivider()
        DiagnosticsStatus(state = state)
        CardDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DiagnosticsActionButton(
                text = stringResource(R.string.diagnostics_action_export),
                primary = true,
                enabled = state.canExport,
                onClick = onExport,
                modifier = Modifier.weight(1f),
            )
            DiagnosticsActionButton(
                text = stringResource(R.string.diagnostics_action_clear),
                primary = false,
                enabled = state.canExport,
                onClick = onClear,
                modifier = Modifier.weight(1f),
            )
        }
        CardDivider()
        DiagnosticsFeedbackSection(
            environment = state.environment,
            onCopyTemplate = onCopyTemplate,
            onOpenIssue = onOpenIssue,
        )
    }
}

@Composable
private fun DiagnosticsLevelSelector(
    selectedLevel: DiagnosticsLevel,
    onSelectLevel: (DiagnosticsLevel) -> Unit,
) {
    val colors = ExtendedTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.diagnostics_level_title),
            style = MaterialTheme.typography.subtitle1,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.divider.copy(alpha = if (colors.isNightMode) 0.30f else 0.20f))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            DiagnosticsLevel.entries.forEach { level ->
                val selected = selectedLevel == level
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(if (selected) colors.primary else Color.Transparent)
                        .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = { onSelectLevel(level) },
                        )
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = diagnosticsLevelLabel(level),
                        color = if (selected) colors.onPrimary else colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.diagnostics_level_hint),
            fontSize = 11.sp,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun DiagnosticsStatus(
    state: DiagnosticsUiState,
) {
    val colors = ExtendedTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(
                R.string.diagnostics_stats,
                state.stats.size,
                state.stats.capacity,
                state.stats.dropped,
            ),
            fontSize = 12.sp,
            color = colors.text,
        )
        Text(
            text = stringResource(R.string.diagnostics_privacy),
            fontSize = 11.sp,
            color = colors.textSecondary,
        )
        Text(
            text = stringResource(
                if (state.systemExitDetectionSupported) {
                    R.string.diagnostics_system_exit_supported
                } else {
                    R.string.diagnostics_system_exit_unsupported
                }
            ),
            fontSize = 11.sp,
            color = colors.textSecondary,
        )
        state.pendingExit?.let { pending ->
            val warningColor = Color(0xFFE53935)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(warningColor.copy(alpha = if (colors.isNightMode) 0.22f else 0.10f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = stringResource(
                        R.string.diagnostics_pending_exit,
                        diagnosticsExitReasonLabel(pending.reason),
                    ),
                    color = warningColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (!pending.hasSnapshot) {
                    Text(
                        text = stringResource(R.string.diagnostics_pending_exit_no_snapshot),
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                    )
                }
                Text(
                    text = stringResource(
                        if (pending.systemDetected) {
                            R.string.diagnostics_pending_system_detected
                        } else {
                            R.string.diagnostics_pending_crash_detected
                        }
                    ),
                    color = colors.textSecondary,
                    fontSize = 10.5.sp,
                )
            }
        }
    }
}

@Composable
private fun DiagnosticsFeedbackSection(
    environment: DiagnosticsEnvironment?,
    onCopyTemplate: () -> Unit,
    onOpenIssue: () -> Unit,
) {
    val colors = ExtendedTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(R.string.diagnostics_feedback_title),
            style = MaterialTheme.typography.subtitle1,
        )
        Text(
            text = stringResource(R.string.diagnostics_feedback_desc),
            fontSize = 12.sp,
            color = colors.textSecondary,
        )
        if (environment != null) {
            Text(
                text = stringResource(R.string.diagnostics_device_summary_title),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = colors.textSecondary,
            )
            Text(
                text = DiagnosticsFeedback.deviceSummary(environment),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = colors.text,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.divider.copy(alpha = if (colors.isNightMode) 0.28f else 0.16f))
                    .padding(10.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            DiagnosticsActionButton(
                text = stringResource(R.string.diagnostics_copy_template),
                primary = false,
                enabled = environment != null,
                onClick = onCopyTemplate,
                modifier = Modifier.weight(1f),
            )
            DiagnosticsActionButton(
                text = stringResource(R.string.diagnostics_open_issue),
                primary = true,
                enabled = environment != null,
                onClick = onOpenIssue,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DiagnosticsActionButton(
    text: String,
    primary: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ExtendedTheme.colors
    val backgroundColor = if (primary) {
        colors.primary
    } else {
        colors.divider.copy(alpha = if (colors.isNightMode) 0.38f else 0.24f)
    }
    val contentColor = if (primary) colors.onPrimary else colors.text
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = contentColor,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun diagnosticsLevelLabel(level: DiagnosticsLevel): String = stringResource(
    when (level) {
        DiagnosticsLevel.STANDARD -> R.string.diagnostics_level_standard
        DiagnosticsLevel.DETAILED -> R.string.diagnostics_level_detailed
    }
)

@Composable
private fun diagnosticsExitReasonLabel(reason: AbnormalExitReason): String = stringResource(
    when (reason) {
        AbnormalExitReason.CRASH -> R.string.diagnostics_exit_reason_crash
        AbnormalExitReason.ANR -> R.string.diagnostics_exit_reason_anr
        AbnormalExitReason.NATIVE_CRASH -> R.string.diagnostics_exit_reason_native_crash
        AbnormalExitReason.LOW_MEMORY -> R.string.diagnostics_exit_reason_low_memory
        AbnormalExitReason.SIGNALED -> R.string.diagnostics_exit_reason_signaled
        AbnormalExitReason.INITIALIZATION_FAILURE -> R.string.diagnostics_exit_reason_initialization_failure
        AbnormalExitReason.UNKNOWN -> R.string.diagnostics_exit_reason_unknown
    }
)
