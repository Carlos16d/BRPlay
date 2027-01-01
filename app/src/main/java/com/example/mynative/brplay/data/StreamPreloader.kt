package com.example.mynative.brplay.data

import android.content.Context
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Lightweight native content preloader triggered when opening a title's detail sheet:
 * - Warms Coil image memory/disk cache for poster, backdrop, and first episode cover.
 * - Sends a small HTTP Range GET (0..65535) for direct video/audio streams so DNS,
 *   TLS handshake, and CDN edge cache are warm before the user taps "Assistir".
 */
object StreamPreloader {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val warmedUrls = ConcurrentHashMap.newKeySet<String>()
    private val warmedImages = ConcurrentHashMap.newKeySet<String>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun preloadImage(context: Context, url: String) {
        val clean = url.trim()
        if (clean.isBlank() || (!clean.startsWith("http://") && !clean.startsWith("https://"))) return
        if (!warmedImages.add(clean)) return
        runCatching {
            val req = ImageRequest.Builder(context.applicationContext)
                .data(clean)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .build()
            context.applicationContext.imageLoader.enqueue(req)
        }
    }

    fun preloadDirectStream(url: String) {
        val clean = url.trim()
        if (clean.isBlank()) return
        val info = detectMediaSource(clean)
        if (!info.isDirectVideo && !clean.lowercase().contains(".mp3") && !clean.lowercase().contains(".m4a")) return
        if (!warmedUrls.add(clean)) return

        scope.launch {
            runCatching {
                val req = Request.Builder()
                    .url(clean)
                    .header("User-Agent", "BRPlay/2.0")
                    .header("Range", "bytes=0-65535")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    // Drain up to 64KB chunk to warm CDN & TCP connection
                    resp.body?.byteStream()?.use { stream ->
                        val buf = ByteArray(8192)
                        var total = 0
                        while (total < 65_536) {
                            val r = stream.read(buf)
                            if (r <= 0) break
                            total += r
                        }
                    }
                }
            }.onFailure {
                warmedUrls.remove(clean)
            }
        }
    }

    fun preloadMovie(context: Context, movie: Movie) {
        preloadImage(context, movie.backdropUrl)
        preloadImage(context, movie.imageUrl)
        preloadImage(context, movie.logoUrl)
        movie.firstPlayableUrl()?.let { preloadDirectStream(it) }
        if (movie.externalAudioUrl.isNotBlank()) preloadDirectStream(movie.externalAudioUrl)
        val firstEp = movie.episodes.minWithOrNull(compareBy({ it.season }, { it.number }))
        if (firstEp != null) {
            preloadImage(context, firstEp.coverUrl)
            val epUrl = firstEp.videoUrls.firstOrNull { it.isNotBlank() }
                ?: firstEp.magnetUri
                ?: firstEp.torrentUrl
            epUrl?.let { preloadDirectStream(it) }
            if (firstEp.externalAudioUrl.isNotBlank()) preloadDirectStream(firstEp.externalAudioUrl)
        }
    }
}
