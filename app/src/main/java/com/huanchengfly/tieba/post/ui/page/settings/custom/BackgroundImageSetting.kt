package com.huanchengfly.tieba.post.ui.page.settings.custom

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Slider
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PhotoSizeSelectActual
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.github.panpf.sketch.compose.AsyncImage
import com.github.panpf.sketch.fetch.newFileUri
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.rememberPreferenceAsMutableState
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.settings.components.AppearanceCard
import com.huanchengfly.tieba.post.ui.page.settings.components.CardDivider
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingsDetailPage
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

private const val KEY_BACKGROUND_PATH = "translucent_theme_background_path"
private const val KEY_BACKGROUND_ALPHA = "translucent_background_alpha"
private const val KEY_BACKGROUND_BLUR = "translucent_background_blur"

@Destination
@Composable
fun BackgroundImageSettingsPage(navigator: DestinationsNavigator) {
    SettingsDetailPage(R.string.title_background_image_section, navigator) {
        item { BackgroundImageSetting() }
    }
}

@Composable
fun BackgroundImageSetting() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var backgroundPath by rememberPreferenceAsMutableState(
        key = stringPreferencesKey(KEY_BACKGROUND_PATH),
        defaultValue = ""
    )
    var backgroundAlpha by rememberPreferenceAsMutableState(
        key = intPreferencesKey(KEY_BACKGROUND_ALPHA),
        defaultValue = 255
    )
    var backgroundBlur by rememberPreferenceAsMutableState(
        key = intPreferencesKey(KEY_BACKGROUND_BLUR),
        defaultValue = 0
    )
    var alphaValue by remember { mutableFloatStateOf(backgroundAlpha.toFloat()) }
    var blurValue by remember { mutableFloatStateOf(backgroundBlur.toFloat()) }
    LaunchedEffect(backgroundAlpha) {
        alphaValue = backgroundAlpha.toFloat()
    }
    LaunchedEffect(backgroundBlur) {
        blurValue = backgroundBlur.toFloat()
    }

    val pickLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    runCatching {
                        val oldFile = backgroundPath.takeIf { it.isNotBlank() }?.let(::File)
                        val file = File(
                            context.filesDir,
                            "background_${System.currentTimeMillis()}.jpg"
                        )
                        val input = context.contentResolver.openInputStream(uri)
                            ?: error("open input stream failed")
                        input.use { source ->
                            file.outputStream().use { target ->
                                source.copyTo(target)
                            }
                        }
                        oldFile?.delete()
                        file.absolutePath
                    }.getOrNull()
                }
                if (savedPath != null) {
                    backgroundPath = savedPath
                } else {
                    context.toastShort(R.string.toast_background_image_save_failed)
                }
            }
        }
    }

    AppearanceCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(60.dp)
                        .height(84.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ExtendedTheme.colors.chip),
                    contentAlignment = Alignment.Center
                ) {
                    if (backgroundPath.isNotBlank()) {
                        AsyncImage(
                            imageUri = remember(backgroundPath) { newFileUri(backgroundPath) },
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PhotoSizeSelectActual,
                            contentDescription = null,
                            tint = ExtendedTheme.colors.onChip,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(id = R.string.title_background_image),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = ExtendedTheme.colors.text
                    )
                    Text(
                        text = stringResource(
                            id = if (backgroundPath.isBlank()) {
                                R.string.summary_background_image_none
                            } else {
                                R.string.summary_background_image_set
                            }
                        ),
                        fontSize = 12.sp,
                        color = ExtendedTheme.colors.textSecondary
                    )
                }
                TextButton(onClick = { pickLauncher.launch("image/*") }) {
                    Text(text = stringResource(id = R.string.title_select_pic))
                }
            }

            if (backgroundPath.isNotBlank()) {
                androidx.compose.material.Divider(
                    thickness = 0.5.dp,
                    color = ExtendedTheme.colors.divider.copy(alpha = 0.28f),
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "${stringResource(id = R.string.title_translucent_theme_alpha)} ${alphaValue.roundToInt()}",
                        fontSize = 13.sp,
                        color = ExtendedTheme.colors.text
                    )
                    androidx.compose.material3.Slider(
                        value = alphaValue,
                        onValueChange = { alphaValue = it },
                        onValueChangeFinished = {
                            backgroundAlpha = alphaValue.roundToInt().coerceIn(0, 255)
                        },
                        valueRange = 0f..255f
                    )
                    Text(
                        text = "${stringResource(id = R.string.title_translucent_theme_blur)} ${blurValue.roundToInt()}",
                        fontSize = 13.sp,
                        color = ExtendedTheme.colors.text
                    )
                    androidx.compose.material3.Slider(
                        value = blurValue,
                        onValueChange = { blurValue = it },
                        onValueChangeFinished = {
                            backgroundBlur = blurValue.roundToInt().coerceIn(0, 25)
                        },
                        valueRange = 0f..25f
                    )
                }
                androidx.compose.material.Divider(
                    thickness = 0.5.dp,
                    color = ExtendedTheme.colors.divider.copy(alpha = 0.28f),
                )
                TextButton(
                    onClick = {
                        val oldPath = backgroundPath
                        backgroundPath = ""
                        backgroundAlpha = 255
                        backgroundBlur = 0
                        scope.launch(Dispatchers.IO) {
                            oldPath.takeIf { it.isNotBlank() }?.let(::File)?.delete()
                        }
                    }
                ) {
                    Text(
                        text = stringResource(id = R.string.button_remove_background_image),
                        color = MaterialTheme.colors.error
                    )
                }
            }
        }
    }
}
