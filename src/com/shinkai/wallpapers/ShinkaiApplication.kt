package com.shinkai.wallpapers

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.Cache
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request

object ShinkaiHttpClient {
    @Volatile private var httpCacheDir: File? = null

    fun init(cacheDir: File) {
        httpCacheDir = File(cacheDir, "http_cache")
    }

    val instance: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .apply {
                httpCacheDir?.let { dir ->
                    cache(Cache(dir, 10L * 1024 * 1024)) // 10 MB JSON/API HTTP cache
                }
            }
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun getString(
        url: String,
        headers: Map<String, String> = emptyMap(),
        forceNetwork: Boolean = false,
        maxStaleSeconds: Int = 3600,
    ): String {
        val builder = Request.Builder().url(url)
        headers.forEach { (k, v) -> builder.header(k, v) }
        builder.cacheControl(
            if (forceNetwork) {
                CacheControl.FORCE_NETWORK
            } else {
                CacheControl.Builder()
                    .maxAge(maxStaleSeconds, TimeUnit.SECONDS)
                    .maxStale(7, TimeUnit.DAYS)
                    .build()
            },
        )
        instance.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} for $url")
            }
            return response.body?.string() ?: throw IOException("Empty response body for $url")
        }
    }

    fun downloadToFile(url: String, dest: File): Boolean {
        if (url.isBlank()) return false
        val tmp = File(dest.parentFile, "${dest.name}.tmp")
        return try {
            val request = Request.Builder().url(url).build()
            instance.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return false
                val body = response.body ?: return false
                body.byteStream().use { input ->
                    tmp.outputStream().use { output -> input.copyTo(output) }
                }
            }
            if (tmp.exists() && tmp.length() > 0) {
                tmp.renameTo(dest)
            } else {
                tmp.delete()
                false
            }
        } catch (_: Exception) {
            tmp.delete()
            false
        }
    }
}

class ShinkaiApplication : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        ShinkaiHttpClient.init(cacheDir)
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient { ShinkaiHttpClient.instance }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("coil_image_cache"))
                    .maxSizeBytes(256L * 1024 * 1024) // 256 MB persistent image cache
                    .build()
            }
            .crossfade(180)
            .allowHardware(true)
            .respectCacheHeaders(false)
            .build()
    }
}
