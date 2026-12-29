package com.huanchengfly.tieba.post.activities

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.lifecycle.lifecycleScope
import com.huanchengfly.tieba.post.App
import com.huanchengfly.tieba.post.R
import com.huanchengfly.tieba.post.arch.BaseComposeActivity
import com.huanchengfly.tieba.post.dataStore
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.page.settings.custom.FontScalePolicy
import com.huanchengfly.tieba.post.ui.page.settings.custom.FontSizeSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

class AppFontSizeActivity : BaseComposeActivity() {
    companion object {
        const val FONT_SCALE_MIN = FontScalePolicy.MIN_SCALE
        const val FONT_SCALE_MAX = FontScalePolicy.MAX_SCALE
        const val FONT_SCALE_STEP = FontScalePolicy.STEP
        val SIZE_TEXT_MAPPING = mapOf(
            R.string.text_size_small to (0..1), R.string.text_size_little_small to (2..3),
            R.string.text_size_default to (4..4), R.string.text_size_little_large to (5..6),
            R.string.text_size_large to (7..8), R.string.text_size_very_large to (9..10),
        )
    }

    @Composable
    override fun Content() {
        val initialScale = remember { appPreferences.fontScale }
        var saving by remember { mutableStateOf(false) }
        FontSizeSettings(initialScale, saving, onBack = { if (!saving) finish() }, onApply = { scale ->
            if (!saving) {
                saving = true
                lifecycleScope.launch {
                    try {
                        val intent = checkNotNull(packageManager.getLaunchIntentForPackage(packageName))
                        dataStore.edit { it[floatPreferencesKey("fontScale")] = scale }
                        toastShort(R.string.toast_after_change_will_restart)
                        App.INSTANCE.removeAllActivity()
                        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                    } catch (cancelled: CancellationException) { throw cancelled }
                    catch (_: Exception) { saving = false; toastShort(R.string.settings_save_error) }
                }
            }
        })
    }
}
