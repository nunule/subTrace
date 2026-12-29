package com.example.util

import android.content.Context
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.local.PresetFeedStore
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Shared Coil ImageLoader with persistent disk cache (24 MB) and memory cache
 * for remote HTTPS subscription icons.
 */
object RemoteIconCache {
    private const val DISK_CACHE_DIR = "remote_icons"
    private const val MAX_DISK_CACHE_BYTES = 24L * 1024L * 1024L
    internal const val MAX_ICON_RESPONSE_BYTES = 2L * 1024L * 1024L

    @Volatile
    private var imageLoader: ImageLoader? = null

    fun getImageLoader(context: Context): ImageLoader {
        return imageLoader ?: synchronized(this) {
            imageLoader ?: buildImageLoader(context.applicationContext).also {
                imageLoader = it
            }
        }
    }

    internal fun createOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .dns(PublicOnlyDns())
            .followRedirects(true)
            .followSslRedirects(false)
            .addNetworkInterceptor(ValidatedRedirectInterceptor())
            .addInterceptor(MaxResponseSizeInterceptor(MAX_ICON_RESPONSE_BYTES))
            .build()
    }

    private fun buildImageLoader(appContext: Context): ImageLoader {
        val okHttpClient = createOkHttpClient()

        return ImageLoader.Builder(appContext)
            .okHttpClient(okHttpClient)
            .memoryCache {
                MemoryCache.Builder(appContext)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(appContext.cacheDir, DISK_CACHE_DIR))
                    .maxSizeBytes(MAX_DISK_CACHE_BYTES)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(true)
            .build()
    }

    /**
     * Pre-downloads remote icons into memory & disk cache when feeds are subscribed or refreshed.
     */
    fun prefetchIcons(context: Context, urls: Iterable<String?>) {
        val appContext = context.applicationContext
        val loader = getImageLoader(appContext)
        urls.mapNotNull { PresetFeedStore.sanitizeIconUrl(it) }
            .distinct()
            .forEach { safeUrl ->
                val request = ImageRequest.Builder(appContext)
                    .data(safeUrl)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .networkCachePolicy(CachePolicy.ENABLED)
                    .build()
                loader.enqueue(request)
            }
    }
}
