package com.example.mynative.brplay.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

@Serializable
private data class TorrentioStream(
    val name: String = "",
    val title: String = "",
    val infoHash: String = "",
    val fileIdx: Int? = null,
)

@Serializable
private data class TorrentioResponse(
    val streams: List<TorrentioStream> = emptyList(),
)

@Serializable
private data class YtsTorrent(
    val hash: String = "",
    val quality: String = "",
    val type: String = "",
    val seeds: Int = 0,
    val size: String = "",
)

@Serializable
private data class YtsMovie(
    val title: String = "",
    val year: Int = 0,
    val imdb_code: String = "",
    val torrents: List<YtsTorrent> = emptyList(),
)

@Serializable
private data class YtsData(
    val movies: List<YtsMovie> = emptyList(),
)

@Serializable
private data class YtsResponse(
    val data: YtsData? = null,
)

object TorrentSearch {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val trackers = listOf(
        "udp://tracker.opentrackr.org:1337/announce",
        "udp://open.stealth.si:80/announce",
        "udp://tracker.torrent.eu.org:451/announce",
        "udp://tracker.openbittorrent.com:6969/announce",
        "udp://exodus.desync.com:6969/announce",
    )

    fun buildMagnet(infoHash: String, displayName: String): String {
        val cleanHash = infoHash.trim().lowercase()
        val encodedName = URLEncoder.encode(displayName.trim(), "UTF-8")
        val trackerParams = trackers.joinToString("&") {
            "tr=${URLEncoder.encode(it, "UTF-8")}"
        }
        return "magnet:?xt=urn:btih:$cleanHash&dn=$encodedName&$trackerParams"
    }

    private fun extractQuality(raw: String): String {
        val upper = raw.uppercase()
        return when {
            "2160P" in upper || "4K" in upper -> "4K"
            "1080P" in upper -> "FHD"
            "720P" in upper -> "HD"
            else -> "SD"
        }
    }

    private fun qualityScore(q: String): Int = when (q.uppercase()) {
        "4K" -> 4
        "FHD" -> 3
        "HD" -> 2
        else -> 1
    }

    private fun parseSeeders(text: String): Int {
        val match = Regex("👤\\s*(\\d+)").find(text)
            ?: Regex("(?i)seed(?:ers|s)?[:\\s]+(\\d+)").find(text)
        return match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    }

    private fun parseSize(text: String): String {
        val match = Regex("💾\\s*([0-9.,]+\\s*[KMGT]?B)").find(text)
            ?: Regex("([0-9.,]+\\s*(?:GB|MB))", RegexOption.IGNORE_CASE).find(text)
        return match?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    suspend fun search(
        query: String,
        imdbId: String = "",
        mediaType: String = "movie",
        season: Int? = null,
        episode: Int? = null,
    ): List<TorrentResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<TorrentResult>()
        val cleanImdb = imdbId.trim()
        val isSeries = mediaType.equals("tv", ignoreCase = true)

        // 1. Torrentio (Stremio public addon API) via IMDb ID
        if (cleanImdb.startsWith("tt")) {
            val endpoint = if (isSeries && season != null && episode != null) {
                "https://torrentio.strem.fun/stream/series/$cleanImdb:$season:$episode.json"
            } else if (!isSeries) {
                "https://torrentio.strem.fun/stream/movie/$cleanImdb.json"
            } else {
                null
            }
            if (endpoint != null) {
                runCatching {
                    val req = Request.Builder()
                        .url(endpoint)
                        .header("User-Agent", "BRPlay/1.0")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val body = resp.body?.string().orEmpty()
                            val parsed = json.decodeFromString(TorrentioResponse.serializer(), body)
                            parsed.streams.forEach { st ->
                                if (st.infoHash.isNotBlank()) {
                                    val firstLine = st.title.lineSequence().firstOrNull().orEmpty().ifBlank { query }
                                    val combined = "${st.name} ${st.title}"
                                    val quality = extractQuality(combined)
                                    val seeds = parseSeeders(st.title)
                                    val size = parseSize(st.title)
                                    val sourceTag = st.name.lineSequence().firstOrNull()?.trim().orEmpty()
                                        .ifBlank { "Torrentio" }
                                    results += TorrentResult(
                                        title = firstLine,
                                        quality = quality,
                                        size = size,
                                        seeders = seeds,
                                        source = sourceTag,
                                        magnetUri = buildMagnet(st.infoHash, firstLine),
                                        infoHash = st.infoHash.lowercase(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. YTS public API (for movies by title or IMDb ID)
        if (!isSeries) {
            val term = if (cleanImdb.startsWith("tt")) cleanImdb else query.trim()
            if (term.isNotBlank()) {
                runCatching {
                    val encoded = URLEncoder.encode(term, "UTF-8")
                    val req = Request.Builder()
                        .url("https://yts.mx/api/v2/list_movies.json?query_term=$encoded&limit=12")
                        .header("User-Agent", "BRPlay/1.0")
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val body = resp.body?.string().orEmpty()
                            val parsed = json.decodeFromString(YtsResponse.serializer(), body)
                            parsed.data?.movies.orEmpty().forEach { movie ->
                                movie.torrents.forEach { t ->
                                    if (t.hash.isNotBlank()) {
                                        val display = "${movie.title} (${movie.year}) [${t.quality} ${t.type}]"
                                        results += TorrentResult(
                                            title = display,
                                            quality = extractQuality(t.quality),
                                            size = t.size,
                                            seeders = t.seeds,
                                            source = "YTS",
                                            magnetUri = buildMagnet(t.hash, display),
                                            infoHash = t.hash.lowercase(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        results
            .distinctBy { it.infoHash.ifBlank { it.magnetUri } }
            .sortedWith(
                compareByDescending<TorrentResult> { qualityScore(it.quality) }
                    .thenByDescending { it.seeders }
            )
            .take(30)
    }
}
