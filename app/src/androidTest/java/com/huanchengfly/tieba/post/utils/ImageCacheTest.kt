package com.huanchengfly.tieba.post.utils

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.github.panpf.sketch.sketch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ImageCacheTest {
    @Test
    fun clearingDeletesBothImageEnginesAndLegacyFilesButPreservesSavedContent() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val token = UUID.randomUUID().toString()
        val protectedFile = File(context.filesDir, "cache-clear-protected-" + token)
        protectedFile.writeText("已保存的离线内容和表情不属于缓存")
        try {
            ImageCacheUtil.clearImageAllCache(context)
            val legacyDirectories = listOfNotNull(
                File(context.cacheDir, ImageCacheUtil.DEFAULT_DISK_CACHE_DIR),
                context.externalCacheDir?.let { File(it, ImageCacheUtil.DEFAULT_DISK_CACHE_DIR) },
                File(context.cacheDir, ".shareTemp"),
            )
            val legacyFiles = legacyDirectories.map { directory ->
                check(directory.isDirectory || directory.mkdirs())
                File(directory, "cache-clear-" + token).apply { writeBytes(ByteArray(2048) { 7 }) }
            }
            val sketchFiles = listOf(context.sketch.downloadCache, context.sketch.resultCache).mapIndexed { index, cache ->
                val key = "cache-clear-" + token + "-" + index
                val editor = checkNotNull(cache.edit(key))
                editor.newOutputStream().use { it.write(ByteArray(4096) { 9 }) }
                editor.newMetadataOutputStream().use { it.write("{}".toByteArray()) }
                editor.commit()
                val snapshot = checkNotNull(cache.get(key))
                snapshot.file
            }
            assertTrue(ImageCacheUtil.getCacheBytes(context) >= legacyFiles.size * 2048L + 8192L)
            val remaining = ImageCacheUtil.clearImageAllCache(context)
            legacyFiles.forEach { assertFalse("遗留缓存必须实际删除", it.exists()) }
            sketchFiles.forEach { assertFalse("Sketch 缓存必须实际删除", it.exists()) }
            assertEquals(0L, remaining)
            assertEquals(0L, ImageCacheUtil.getCacheBytes(context))
            assertEquals("已保存的离线内容和表情不属于缓存", protectedFile.readText())
        } finally { protectedFile.delete() }
    }
}
