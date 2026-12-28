package com.huanchengfly.tieba.post.utils

import android.content.Context
import com.bumptech.glide.Glide
import com.github.panpf.sketch.sketch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.Locale

object ImageCacheUtil {
    const val DEFAULT_DISK_CACHE_DIR = "image_manager_disk_cache"
    private val clearing = Mutex()

    private fun imageCacheDirectories(context: Context): List<File> = buildList {
        add(File(context.cacheDir, DEFAULT_DISK_CACHE_DIR))
        context.externalCacheDir?.let { add(File(it, DEFAULT_DISK_CACHE_DIR)) }
        add(File(context.cacheDir, ".shareTemp"))
    }.distinctBy { it.absolutePath }

    suspend fun clearImageDiskCache(context: Context) = withContext(Dispatchers.IO) {
        context.sketch.downloadCache.clear()
        context.sketch.resultCache.clear()
        Glide.get(context).clearDiskCache()
        imageCacheDirectories(context).forEach { directory ->
            if (directory.exists()) {
                val children = directory.listFiles() ?: throw IOException("无法读取图片缓存目录")
                children.forEach { child ->
                    if (!child.deleteRecursively()) throw IOException("图片缓存文件删除失败")
                }
            }
        }
    }

    fun clearImageMemoryCache(context: Context) {
        context.sketch.memoryCache.clear()
        Glide.get(context).clearMemory()
    }

    suspend fun clearImageAllCache(context: Context): Long = clearing.withLock {
        val appContext = context.applicationContext
        withContext(Dispatchers.Main) { clearImageMemoryCache(appContext) }
        clearImageDiskCache(appContext)
        withContext(Dispatchers.IO) { getCacheBytes(appContext) }
    }

    fun getCacheBytes(context: Context): Long =
        context.sketch.run { downloadCache.size + resultCache.size } +
            imageCacheDirectories(context).sumOf(::getFolderSize)

    fun getCacheSize(context: Context): String = getFormatSize(getCacheBytes(context).toDouble())

    private fun getFolderSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        val children = file.listFiles() ?: throw IOException("无法读取图片缓存目录")
        return children.sumOf(::getFolderSize)
    }

    fun getFormatSize(size: Double): String {
        val units = listOf("B", "KB", "MB", "GB", "TB")
        var amount = size.coerceAtLeast(0.0)
        var unitIndex = 0
        while (amount >= 1024 && unitIndex < units.lastIndex) {
            amount /= 1024
            unitIndex++
        }
        return if (unitIndex == 0) "${amount.toLong()}B" else String.format(Locale.ROOT, "%.2f%s", amount, units[unitIndex])
    }
}
