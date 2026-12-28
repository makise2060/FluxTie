package com.huanchengfly.tieba.post.ui.page.thread

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedButton
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.ImageNotSupported
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.github.panpf.sketch.compose.AsyncImage
import com.github.panpf.sketch.compose.rememberAsyncImageState
import com.github.panpf.sketch.request.DisplayRequest
import com.github.panpf.sketch.request.DisplayResult
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.normalizedTiebaImageUri
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.settings.components.SettingsSegments
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamicColorScheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.floor

private const val POSTER_TEXT_LIMIT = 2400
private const val POSTER_PHOTO_LIMIT = 3

internal fun threadShareUrl(threadId: Long): String = "https://tieba.baidu.com/p/$threadId"

internal fun threadShareQr(url: String): BitMatrix = QRCodeWriter().encode(
    url, BarcodeFormat.QR_CODE, 0, 0,
    mapOf(EncodeHintType.MARGIN to 4, EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M),
)

private enum class PosterTheme(val title: Int, val dark: Boolean) {
    LIGHT(R.string.title_theme_mode_light, false),
    DARK(R.string.title_theme_mode_dark, true),
}

private data class PosterPalette(
    val background: Color,
    val text: Color,
    val secondary: Color,
    val stamp: Color,
    val stampInk: Color,
    val line: Color,
)

@Composable
internal fun ThreadShareDialog(
    document: ThreadToolDocument,
    onDismiss: () -> Unit,
    onShare: (Intent) -> Unit,
) {
    val colors = ExtendedTheme.colors
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val url = remember(document.threadId) { threadShareUrl(document.threadId) }
    val qr = remember(url) { threadShareQr(url) }
    val content = document.firstPost?.content
    val photos = remember(content) {
        content?.images.orEmpty().map { it.url }.distinct().take(POSTER_PHOTO_LIMIT).toImmutableList()
    }
    var finishedPhotos by remember(photos) { mutableStateOf(persistentSetOf<String>()) }
    var avatarFinished by remember(document.forumAvatar, document.forumName) { mutableStateOf(document.forumAvatar.isBlank() || document.forumName.isBlank()) }
    val loadingPhotos = finishedPhotos.size < photos.size || !avatarFinished
    var theme by rememberSaveable { mutableStateOf(if (colors.isNightMode) PosterTheme.DARK else PosterTheme.LIGHT) }
    val accent = colors.primary
    val palette = remember(accent, theme) {
        val scheme = dynamicColorScheme(seedColor = accent, isDark = theme.dark, style = PaletteStyle.TonalSpot)
        PosterPalette(scheme.surface, scheme.onSurface, scheme.onSurfaceVariant, scheme.primaryContainer, scheme.onPrimaryContainer, scheme.outlineVariant)
    }
    var sharing by remember { mutableStateOf(false) }
    var pendingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val saveDocument = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val bitmap = pendingBitmap
        pendingBitmap = null
        if (uri != null && bitmap != null) coroutineScope.launch {
            sharing = true
            try {
                withContext(Dispatchers.IO) { context.writeThreadPoster(uri, bitmap) }
                context.toastShort(R.string.thread_share_document_saved)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                context.toastShort(R.string.thread_share_image_save_failed)
            } finally {
                sharing = false
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!sharing) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val layer = rememberGraphicsLayer()
        var measured by remember { mutableStateOf(false) }
        fun exportImage(save: Boolean) {
            sharing = true
            coroutineScope.launch {
                try {
                    withFrameNanos { }
                    val bitmap = layer.toImageBitmap().asAndroidBitmap()
                    if (save) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            withContext(Dispatchers.IO) { context.saveThreadPosterToGallery(document, bitmap) }
                            context.toastShort(R.string.thread_share_image_saved)
                        } else {
                            pendingBitmap = bitmap
                            saveDocument.launch("FluxTie-${document.threadId}.png")
                        }
                    } else {
                        val intent = withContext(Dispatchers.IO) { context.threadPosterIntent(document, bitmap) }
                        onShare(intent)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    context.toastShort(if (save) R.string.thread_share_image_save_failed else R.string.thread_share_image_failed)
                } finally {
                    sharing = false
                }
            }
        }
        Box(Modifier.safeDrawingPadding().padding(horizontal = 16.dp, vertical = 20.dp), contentAlignment = Alignment.Center) {
            Surface(shape = RoundedCornerShape(28.dp), color = colors.card, modifier = Modifier.widthIn(max = 440.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.title_share_pic),
                            modifier = Modifier.weight(1f).padding(start = 4.dp),
                            style = MaterialTheme.typography.h6,
                            color = colors.text,
                            fontWeight = FontWeight.SemiBold,
                        )
                        IconButton(onClick = onDismiss, enabled = !sharing) {
                            Icon(Icons.Rounded.Close, stringResource(R.string.btn_close), tint = colors.textSecondary)
                        }
                    }
                    SettingsSegments(
                        options = PosterTheme.entries,
                        selected = theme,
                        label = { stringResource(it.title) },
                        onSelect = { if (!sharing) theme = it },
                    )
                    Column(
                        modifier = Modifier.weight(1f, fill = false).fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp)).background(colors.chip)
                            .verticalScroll(rememberScrollState()).padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ThreadSharePoster(
                            document = document,
                            url = url,
                            qr = qr,
                            palette = palette,
                            photos = photos,
                            onPhotoFinished = { finishedPhotos = finishedPhotos.add(it) },
                            onAvatarFinished = { avatarFinished = true },
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .onSizeChanged { measured = it != IntSize.Zero }
                                .drawWithContent {
                                    layer.record { this@drawWithContent.drawContent() }
                                    drawLayer(layer)
                                },
                        )
                    }
                    if (loadingPhotos || sharing) {
                        Text(stringResource(R.string.thread_share_image_preparing), style = MaterialTheme.typography.caption, color = colors.textSecondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val enabled = measured && !sharing && !loadingPhotos
                        OutlinedButton(
                            enabled = enabled,
                            onClick = { exportImage(save = true) },
                            modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
                            colors = ButtonDefaults.outlinedButtonColors(backgroundColor = colors.card, contentColor = colors.primary),
                        ) {
                            Icon(Icons.Rounded.SaveAlt, null, Modifier.size(18.dp))
                            Text(stringResource(R.string.thread_share_save_image), Modifier.padding(start = 6.dp))
                        }
                        Button(
                            enabled = enabled,
                            onClick = { exportImage(save = false) },
                            modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(backgroundColor = colors.primary, contentColor = colors.onPrimary),
                            elevation = null,
                        ) {
                            Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                            Text(stringResource(R.string.thread_share_system_share), Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThreadSharePoster(
    document: ThreadToolDocument,
    url: String,
    qr: BitMatrix,
    palette: PosterPalette,
    photos: ImmutableList<String>,
    onPhotoFinished: (String) -> Unit,
    onAvatarFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rawText = document.firstPost?.content?.plainText.orEmpty().trim().let { content ->
        if (document.title.isNotBlank() && content.lineSequence().firstOrNull() == document.title.trim()) {
            content.substringAfter('\n', "").trimStart()
        } else content
    }
    var textClipped by remember(rawText) { mutableStateOf(false) }
    val clipNotice = textClipped || rawText.length > POSTER_TEXT_LIMIT ||
        (document.firstPost?.content?.images?.distinctBy { it.url }?.size ?: 0) > photos.size
    Column(modifier.background(palette.background)) {
        Row(
            Modifier.fillMaxWidth().background(palette.stamp).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(painterResource(R.drawable.ic_launcher_new_round), contentDescription = null, modifier = Modifier.size(28.dp).clip(CircleShape))
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.subtitle2, fontWeight = FontWeight.Bold, color = palette.stampInk)
            if (document.forumName.isNotBlank()) {
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                ) {
                    ThreadPosterForumAvatar(document.forumAvatar, palette, onAvatarFinished)
                    Text(stringResource(R.string.thread_share_forum, document.forumName), color = palette.stampInk, style = MaterialTheme.typography.caption, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(document.title.ifBlank { stringResource(R.string.thread_share_untitled) }, style = MaterialTheme.typography.h6, color = palette.text, fontWeight = FontWeight.Bold, maxLines = 6, overflow = TextOverflow.Ellipsis)
            if (document.threadAuthorName.isNotBlank()) {
                Text(document.threadAuthorName, style = MaterialTheme.typography.caption, color = palette.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (rawText.isNotBlank()) {
                Text(
                    text = rawText.take(POSTER_TEXT_LIMIT),
                    style = MaterialTheme.typography.body2,
                    color = palette.text,
                    maxLines = 36,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { textClipped = it.hasVisualOverflow },
                )
            }
            photos.forEach { imageUrl ->
                key(imageUrl) { ThreadPosterPhoto(imageUrl, palette) { onPhotoFinished(imageUrl) } }
            }
            if (clipNotice) {
                Text(stringResource(R.string.thread_share_excerpt), style = MaterialTheme.typography.caption, color = palette.secondary)
            }
            androidx.compose.material.Divider(color = palette.line)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.thread_share_scan_prompt), style = MaterialTheme.typography.subtitle2, color = palette.text)
                    Text(url, style = MaterialTheme.typography.caption, color = palette.secondary)
                }
                val qrLabel = stringResource(R.string.thread_share_qr_description)
                Canvas(Modifier.size(76.dp).background(Color.White).semantics { contentDescription = qrLabel }) {
                    val pixel = floor(size.minDimension / qr.width).coerceAtLeast(1f)
                    val inset = (size.minDimension - pixel * qr.width) / 2f
                    for (row in 0 until qr.height) for (column in 0 until qr.width) {
                        if (qr[column, row]) drawRect(Color.Black, Offset(inset + column * pixel, inset + row * pixel), Size(pixel, pixel))
                    }
                }
            }
        }
    }
}

@Composable
private fun ThreadPosterForumAvatar(imageUrl: String, palette: PosterPalette, onFinished: () -> Unit) {
    val state = rememberAsyncImageState()
    val result = state.result
    LaunchedEffect(imageUrl, result) {
        if (imageUrl.isBlank() || result is DisplayResult.Success || result is DisplayResult.Error) onFinished()
    }
    val description = stringResource(R.string.thread_share_forum_avatar)
    Box(Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)).background(palette.background), contentAlignment = Alignment.Center) {
        if (imageUrl.isNotBlank()) {
            AsyncImage(
                imageUri = normalizedTiebaImageUri(imageUrl),
                contentDescription = description,
                state = state,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
        if (imageUrl.isBlank() || result is DisplayResult.Error) {
            Icon(Icons.Rounded.Forum, description, Modifier.size(18.dp), tint = palette.stampInk)
        }
    }
}

@Composable
private fun ThreadPosterPhoto(imageUrl: String, palette: PosterPalette, onFinished: () -> Unit) {
    val context = LocalContext.current
    val state = rememberAsyncImageState()
    val result = state.result
    LaunchedEffect(result) {
        if (result is DisplayResult.Success || result is DisplayResult.Error) onFinished()
    }
    Box(
        Modifier.fillMaxWidth().aspectRatio(1.7f).clip(RoundedCornerShape(10.dp)).background(palette.stamp.copy(alpha = 0.35f)),
        contentAlignment = Alignment.Center,
    ) {
        AsyncImage(
            request = remember(context, imageUrl) { DisplayRequest(context, normalizedTiebaImageUri(imageUrl)) },
            contentDescription = null,
            state = state,
            contentScale = ContentScale.Fit,
            modifier = Modifier.matchParentSize(),
        )
        if (result is DisplayResult.Error) {
            Icon(Icons.Rounded.ImageNotSupported, stringResource(R.string.thread_share_photo_unavailable), tint = palette.secondary)
        }
    }
}

private fun Context.writeThreadPoster(uri: Uri, bitmap: Bitmap) {
    checkNotNull(contentResolver.openOutputStream(uri)).use { output ->
        check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output))
    }
}

internal fun Context.saveThreadPosterToGallery(document: ThreadToolDocument, bitmap: Bitmap): Uri {
    check(Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "FluxTie-${document.threadId}-${System.currentTimeMillis()}.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FluxTie")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val uri = checkNotNull(contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values))
    try {
        writeThreadPoster(uri, bitmap)
        check(contentResolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null) > 0)
        return uri
    } catch (error: Exception) {
        contentResolver.delete(uri, null, null)
        throw error
    }
}

private fun Context.threadPosterIntent(document: ThreadToolDocument, bitmap: Bitmap): Intent {
    val directory = File(cacheDir, ".shareTemp/thread-posters")
    check(directory.isDirectory || directory.mkdirs())
    val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
    directory.listFiles()?.filter { it.isFile && it.lastModified() < cutoff }?.forEach { it.delete() }
    val file = File.createTempFile("FluxTie-${document.threadId}-", ".png", directory)
    try {
        file.outputStream().use { output -> check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) }
        val uri = FileProvider.getUriForFile(this, "$packageName.share.FileProvider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TITLE, document.title)
            clipData = ClipData.newUri(contentResolver, document.title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } catch (error: Exception) {
        file.delete()
        throw error
    }
}
