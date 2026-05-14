package com.codex.musicprototype

import android.content.Context
import androidx.compose.runtime.staticCompositionLocalOf
import coil.annotation.ExperimentalCoilApi
import coil.ImageLoader
import coil.disk.DiskCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class ArtworkCacheLimit(
    val label: String,
    val maxBytes: Long
) {
    SMALL("256 MB", 256L * 1024 * 1024),
    MEDIUM("512 MB", 512L * 1024 * 1024),
    LARGE("1 GB", 1024L * 1024 * 1024),
    XLARGE("10 GB", 10L * 1024 * 1024 * 1024);

    companion object {
        fun fromStored(value: String?): ArtworkCacheLimit {
            return entries.firstOrNull { it.name == value } ?: MEDIUM
        }
    }
}

val LocalArtworkImageLoader = staticCompositionLocalOf<ImageLoader> {
    error("No artwork image loader provided")
}

object ArtworkImageLoaderProvider {
    private const val PREFERENCES_NAME = "bili_session_cache"
    private const val PREF_CACHE_LIMIT = "artwork_cache_limit"

    @Volatile
    private var imageLoader: ImageLoader? = null

    @Volatile
    private var currentLimit: ArtworkCacheLimit? = null

    @Volatile
    private var legacyCacheCleared = false

    fun savedLimit(context: Context): ArtworkCacheLimit {
        val preferences = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        return ArtworkCacheLimit.fromStored(
            preferences.getString(PREF_CACHE_LIMIT, ArtworkCacheLimit.MEDIUM.name)
        )
    }

    fun obtain(
        context: Context,
        limit: ArtworkCacheLimit = savedLimit(context)
    ): ImageLoader {
        val appContext = context.applicationContext
        synchronized(this) {
            clearLegacyCacheIfNeeded(appContext)
            if (imageLoader == null || currentLimit != limit) {
                imageLoader?.shutdown()
                imageLoader = ImageLoader.Builder(appContext)
                    .diskCache {
                        DiskCache.Builder()
                            .directory(currentCacheDir(appContext))
                            .maxSizeBytes(limit.maxBytes)
                            .build()
                    }
                    .respectCacheHeaders(false)
                    .build()
                currentLimit = limit
            }
            return imageLoader ?: error("封面缓存初始化失败")
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    suspend fun clearAll(context: Context) = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        synchronized(this@ArtworkImageLoaderProvider) {
            runCatching { imageLoader?.memoryCache?.clear() }
            runCatching { imageLoader?.diskCache?.clear() }
            imageLoader?.shutdown()
            imageLoader = null
        }
        currentCacheDir(appContext).deleteRecursively()
        legacyCacheDir(appContext).deleteRecursively()
    }

    @OptIn(ExperimentalCoilApi::class)
    suspend fun cacheUsageBytes(context: Context): Long = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        synchronized(this@ArtworkImageLoaderProvider) {
            imageLoader?.diskCache?.size
        } ?: (directorySize(currentCacheDir(appContext)) + directorySize(legacyCacheDir(appContext)))
    }

    private fun clearLegacyCacheIfNeeded(context: Context) {
        if (legacyCacheCleared) return
        legacyCacheCleared = true
        runCatching { legacyCacheDir(context).deleteRecursively() }
    }

    private fun currentCacheDir(context: Context): File = File(context.cacheDir, "artwork_cache")

    private fun legacyCacheDir(context: Context): File = File(context.cacheDir, "image_cache")

    private fun directorySize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles().orEmpty().sumOf(::directorySize)
    }
}

fun formatCacheSize(bytes: Long): String {
    if (bytes <= 0L) return "0 MB"
    val mb = bytes / (1024f * 1024f)
    return if (mb >= 1024f) {
        String.format("%.2f GB", mb / 1024f)
    } else {
        String.format("%.1f MB", mb)
    }
}
