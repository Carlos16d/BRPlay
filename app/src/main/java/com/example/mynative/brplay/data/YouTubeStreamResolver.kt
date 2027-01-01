package com.example.mynative.brplay.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class ResolvedYouTubeStream(
    val url: String,
    val isHls: Boolean = false,
    val sourceLabel: String = "YouTube Direto",
    val userAgent: String = ANDROID_VR_UA,
    val referer: String = "https://www.youtube.com/",
) {
    companion object {
        const val ANDROID_VR_UA = "com.google.android.apps.youtube.vr.oculus/1.60.19 (Linux; U; Android 12L; eureka-user Build/SQ3A.220605.009.A1) gzip"
        const val ANDROID_YT_UA = "com.google.android.youtube/19.44.38 (Linux; U; Android 14) gzip"
        const val IOS_YT_UA = "com.google.ios.youtube/19.45.4 (iPhone16,2; U; CPU iOS 18_1_0 like Mac OS X;)"
        const val WEB_UA = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
    }
}

/**
 * FAST parallel YouTube videoId -> direct playable MP4/HLS resolver!
 * Races all providers concurrently so the FIRST valid direct stream wins immediately (eliminating
 * the sequential multi-second delay/stutter when trailers open!).
 *
 * Clients raced in parallel:
 * - YouTube InnerTube ANDROID_VR (returns direct progressive MP4 reliably without PO-token)
 * - YouTube InnerTube ANDROID
 * - YouTube InnerTube IOS (often returns adaptive HLS manifest with audio!)
 * - YouTube InnerTube TVHTML5_SIMPLY_EMBEDDED_PLAYER
 * - Piped public instances (MP4 / HLS)
 * - Invidious public instances (MP4 / HLS)
 */
object YouTubeStreamResolver {
    private val client = OkHttpClient.Builder()
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private data class CacheEntry(val stream: ResolvedYouTubeStream, val expiresAt: Long)
    private val cache = ConcurrentHashMap<String, CacheEntry>()
    private val missCache = ConcurrentHashMap<String, Long>()

    private val pipedInstances = listOf(
        "https://pipedapi.kavin.rocks",
        "https://pipedapi.adminforge.de",
        "https://pipedapi.r4fo.com",
        "https://api.piped.projectsegfau.lt",
        "https://pipedapi.darkness.services",
    )

    private val invidiousInstances = listOf(
        "https://inv.nadeko.net",
        "https://invidious.nerdvpn.de",
        "https://invidious.privacyredirect.com",
        "https://yewtu.be",
    )

    suspend fun resolve(videoId: String): ResolvedYouTubeStream? = withContext(Dispatchers.IO) {
        val cleanId = videoId.trim()
        if (cleanId.length < 6) return@withContext null

        val now = System.currentTimeMillis()
        cache[cleanId]?.let { entry ->
            if (entry.expiresAt > now) return@withContext entry.stream
            cache.remove(cleanId)
        }
        missCache[cleanId]?.let { retryAfter ->
            if (retryAfter > now) return@withContext null
        }

        val resolved = raceProviders(cleanId)

        if (resolved != null) {
            cache[cleanId] = CacheEntry(resolved, now + 90 * 60 * 1000L)
            missCache.remove(cleanId)
        } else {
            missCache[cleanId] = now + 20_000L
        }
        resolved
    }

    private suspend fun raceProviders(videoId: String): ResolvedYouTubeStream? = coroutineScope {
        val deferreds = listOf(
            async { tryInnerTube(videoId, "ANDROID_VR", "1.60.19", ResolvedYouTubeStream.ANDROID_VR_UA, 28) },
            async { tryInnerTube(videoId, "IOS", "19.45.4", ResolvedYouTubeStream.IOS_YT_UA, 5) },
            async { tryInnerTube(videoId, "ANDROID", "19.44.38", ResolvedYouTubeStream.ANDROID_YT_UA, 3) },
            async { tryInnerTube(videoId, "TVHTML5_SIMPLY_EMBEDDED_PLAYER", "2.0", ResolvedYouTubeStream.WEB_UA, 85) },
            async { tryPiped(videoId) },
            async { tryInvidious(videoId) },
        )

        val remaining = deferreds.toMutableList()
        while (remaining.isNotEmpty()) {
            val winner = select<Pair<kotlinx.coroutines.Deferred<ResolvedYouTubeStream?>, ResolvedYouTubeStream?>> {
                remaining.forEach { d ->
                    d.onAwait { res -> d to res }
                }
            }
            remaining.remove(winner.first)
            if (winner.second != null) {
                coroutineContext.cancelChildren()
                return@coroutineScope winner.second
            }
        }
        null
    }

    private fun tryInnerTube(
        videoId: String,
        clientName: String,
        clientVersion: String,
        userAgent: String,
        clientIdHeader: Int,
    ): ResolvedYouTubeStream? = runCatching {
        val payload = when (clientName) {
            "ANDROID_VR" -> """{"context":{"client":{"clientName":"ANDROID_VR","clientVersion":"$clientVersion","deviceMake":"Oculus","deviceModel":"Quest 3","androidSdkVersion":32,"hl":"pt","gl":"BR"}},"videoId":"$videoId","contentCheckOk":true,"racyCheckOk":true}"""
            "ANDROID" -> """{"context":{"client":{"clientName":"ANDROID","clientVersion":"$clientVersion","androidSdkVersion":34,"hl":"pt","gl":"BR"}},"videoId":"$videoId","contentCheckOk":true,"racyCheckOk":true}"""
            "IOS" -> """{"context":{"client":{"clientName":"IOS","clientVersion":"$clientVersion","deviceMake":"Apple","deviceModel":"iPhone16,2","hl":"pt","gl":"BR"}},"videoId":"$videoId","contentCheckOk":true,"racyCheckOk":true}"""
            else -> """{"context":{"client":{"clientName":"TVHTML5_SIMPLY_EMBEDDED_PLAYER","clientVersion":"$clientVersion","hl":"pt","gl":"BR"},"thirdParty":{"embedUrl":"https://www.youtube.com/"}},"videoId":"$videoId","contentCheckOk":true,"racyCheckOk":true}"""
        }
        val req = Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
            .header("User-Agent", userAgent)
            .header("X-YouTube-Client-Name", clientIdHeader.toString())
            .header("X-YouTube-Client-Version", clientVersion)
            .header("Origin", "https://www.youtube.com")
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val body = resp.body?.string().orEmpty()
            val root = json.parseToJsonElement(body).jsonObject
            val status = root["playabilityStatus"]?.jsonObject?.get("status")?.jsonPrimitive?.content.orEmpty()
            if (!status.equals("OK", true)) return@use null

            val streaming = root["streamingData"]?.jsonObject ?: return@use null

            val hlsUrl = streaming["hlsManifestUrl"]?.jsonPrimitive?.content.orEmpty()
            if (hlsUrl.startsWith("http")) {
                return@use ResolvedYouTubeStream(
                    url = hlsUrl,
                    isHls = true,
                    sourceLabel = "HLS Direto",
                    userAgent = userAgent,
                    referer = "https://www.youtube.com/",
                )
            }

            val formats: JsonArray = streaming["formats"]?.jsonArray ?: return@use null
            val bestMp4 = formats.mapNotNull { el ->
                val obj = el.jsonObject
                val u = obj["url"]?.jsonPrimitive?.content.orEmpty()
                val mime = obj["mimeType"]?.jsonPrimitive?.content.orEmpty().lowercase()
                val height = obj["height"]?.jsonPrimitive?.intOrNull ?: 0
                if (!u.startsWith("http") || "video/mp4" !in mime) null
                else Triple(u, height, obj["itag"]?.jsonPrimitive?.intOrNull ?: 0)
            }.maxByOrNull { (_, h, itag) ->
                when (itag) {
                    22 -> 10_000
                    18 -> 5_000
                    else -> h
                }
            }

            bestMp4?.let { (u, _, _) ->
                ResolvedYouTubeStream(
                    url = u,
                    isHls = false,
                    sourceLabel = "MP4 Direto",
                    userAgent = userAgent,
                    referer = "https://www.youtube.com/",
                )
            }
        }
    }.getOrNull()

    private fun tryPiped(videoId: String): ResolvedYouTubeStream? {
        for (base in pipedInstances) {
            val found = runCatching {
                val req = Request.Builder()
                    .url("$base/streams/$videoId")
                    .header("User-Agent", ResolvedYouTubeStream.WEB_UA)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                    val hls = root["hls"]?.jsonPrimitive?.content.orEmpty()
                    if (hls.startsWith("http")) {
                        return@use ResolvedYouTubeStream(
                            url = hls,
                            isHls = true,
                            sourceLabel = "HLS Direto",
                            userAgent = ResolvedYouTubeStream.WEB_UA,
                            referer = base,
                        )
                    }
                    val streams = root["videoStreams"]?.jsonArray ?: return@use null
                    val muxed = streams.mapNotNull { el ->
                        val obj = el.jsonObject
                        val videoOnly = obj["videoOnly"]?.jsonPrimitive?.content?.toBooleanStrictOrNull() ?: true
                        val u = obj["url"]?.jsonPrimitive?.content.orEmpty()
                        val mime = obj["mimeType"]?.jsonPrimitive?.content.orEmpty().lowercase()
                        val q = obj["quality"]?.jsonPrimitive?.content.orEmpty()
                        val score = when {
                            "1080" in q -> 1080
                            "720" in q -> 720
                            "480" in q -> 480
                            "360" in q -> 360
                            else -> 240
                        }
                        if (!videoOnly && u.startsWith("http") && "mp4" in mime) u to score else null
                    }.maxByOrNull { it.second }
                    muxed?.let { (u, _) ->
                        ResolvedYouTubeStream(
                            url = u,
                            isHls = false,
                            sourceLabel = "MP4 Direto",
                            userAgent = ResolvedYouTubeStream.WEB_UA,
                            referer = base,
                        )
                    }
                }
            }.getOrNull()
            if (found != null) return found
        }
        return null
    }

    private fun tryInvidious(videoId: String): ResolvedYouTubeStream? {
        for (base in invidiousInstances) {
            val found = runCatching {
                val req = Request.Builder()
                    .url("$base/api/v1/videos/$videoId?fields=formatStreams,hlsUrl")
                    .header("User-Agent", ResolvedYouTubeStream.WEB_UA)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                    val hls = root["hlsUrl"]?.jsonPrimitive?.content.orEmpty()
                    if (hls.startsWith("http")) {
                        return@use ResolvedYouTubeStream(
                            url = hls,
                            isHls = true,
                            sourceLabel = "HLS Direto",
                            userAgent = ResolvedYouTubeStream.WEB_UA,
                            referer = base,
                        )
                    }
                    val streams = root["formatStreams"]?.jsonArray ?: return@use null
                    val best = streams.mapNotNull { el ->
                        val obj = el.jsonObject
                        val u = obj["url"]?.jsonPrimitive?.content.orEmpty()
                        val type = obj["type"]?.jsonPrimitive?.content.orEmpty().lowercase()
                        val res = obj["resolution"]?.jsonPrimitive?.content.orEmpty()
                        val score = when {
                            "720" in res -> 720
                            "480" in res -> 480
                            "360" in res -> 360
                            else -> 240
                        }
                        if (u.startsWith("http") && "video/mp4" in type) u to score else null
                    }.maxByOrNull { it.second }
                    best?.let { (u, _) ->
                        ResolvedYouTubeStream(
                            url = u,
                            isHls = false,
                            sourceLabel = "MP4 Direto",
                            userAgent = ResolvedYouTubeStream.WEB_UA,
                            referer = base,
                        )
                    }
                }
            }.getOrNull()
            if (found != null) return found
        }
        return null
    }
}
