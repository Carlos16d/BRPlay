package com.example.mynative.brplay.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import android.util.Base64

data class ExtractedStream(
    val url: String,
    val format: String, // "M3U8", "MP4", "MKV", "WEBM"
    val originPage: String,
    val referer: String = originPage,
)

data class ParsedStreamUrl(
    val cleanUrl: String,
    val referer: String,
    val origin: String,
    val userAgent: String,
    val extraHeaders: Map<String, String> = emptyMap(),
)

/**
 * Multi-stage native video stream extractor for Brazilian & international anime/cartoon sites
 * (aniture-pt.com.br, animesdigital.org, animefire.plus, animesonlinecc.to, goanimes.net,
 * betteranime.net, wcoflix.tv, plus common embed players like Blogger, Streamtape, Dood, Mixdrop,
 * MP4Upload, Ok.ru, and generic HTML5 <video>/<source>/JSON configs).
 *
 * Returns real direct media URLs (.mp4 / .m3u8 / .mkv / .webm) instead of raw webpage URLs.
 */
object WebStreamExtractor {
    const val UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

    /**
     * Parses optional `url|referer=...|ua=...` suffixes saved by StreamSnifferSheet
     * and infers sensible Referer/Origin headers for known CDNs (prevents HTTP 403 Forbidden!).
     */
    fun parseStreamWithHeaders(rawUrl: String): ParsedStreamUrl {
        val trimmed = rawUrl.trim()
        val parts = trimmed.split('|')
        val cleanUrl = parts.firstOrNull().orEmpty().trim()
        var referer = ""
        var ua = UA
        val extras = mutableMapOf<String, String>()
        parts.drop(1).forEach { seg ->
            val key = seg.substringBefore('=').trim().lowercase(Locale.US)
            val valStr = seg.substringAfter('=', "").trim()
            if (valStr.isNotBlank()) {
                when (key) {
                    "referer", "referrer" -> referer = valStr
                    "user-agent", "ua" -> ua = valStr
                    "cookie" -> extras["Cookie"] = valStr
                    "origin" -> extras["Origin"] = valStr
                }
            }
        }
        val low = cleanUrl.lowercase(Locale.US)
        if (referer.isBlank()) {
            referer = when {
                "googlevideo.com" in low -> "https://www.youtube.com/"
                "googleusercontent.com" in low || "blogger.com" in low -> "https://www.blogger.com/"
                "aniture-pt" in low -> "https://aniture-pt.com.br/"
                "animesdigital" in low -> "https://animesdigital.org/"
                "animefire" in low -> "https://animefire.plus/"
                "animesonlinecc" in low -> "https://animesonlinecc.to/"
                "goanimes" in low -> "https://goanimes.net/"
                "wcoflix" in low || "wcofun" in low || "wcostream" in low -> "https://www.wcoflix.tv/"
                "streamtape" in low -> "https://streamtape.com/"
                "mp4upload" in low -> "https://www.mp4upload.com/"
                "dood" in low -> "https://d000d.com/"
                "mixdrop" in low -> "https://mixdrop.ag/"
                "vidsrc" in low -> "https://vidsrc.cc/"
                else -> runCatching {
                    val uri = URI(cleanUrl)
                    if (uri.scheme != null && uri.host != null) "${uri.scheme}://${uri.host}/" else ""
                }.getOrDefault("")
            }
        }
        val origin = extras["Origin"] ?: runCatching {
            val uri = URI(referer)
            if (uri.scheme != null && uri.host != null) "${uri.scheme}://${uri.host}" else ""
        }.getOrDefault("")
        return ParsedStreamUrl(
            cleanUrl = cleanUrl,
            referer = referer,
            origin = origin,
            userAgent = ua,
            extraHeaders = extras,
        )
    }

    fun isExpiringGoogleVideo(url: String): Boolean {
        val low = url.lowercase(Locale.US)
        return "googlevideo.com" in low || "googleusercontent.com" in low
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(9, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val directMediaExtRegex = Regex(
        """https?://[^\s"'<>\\]+?\.(?:m3u8|mp4|mkv|webm|mov)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE,
    )

    private val sourceTagRegex = Regex(
        """<(?:source|video)[^>]+src=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE,
    )

    private val iframeRegex = Regex(
        """<iframe[^>]+(?:src|data-src|data-lazy-src)=["']([^"']+)["']""",
        RegexOption.IGNORE_CASE,
    )

    private val jsonStreamKeyRegex = Regex(
        """["'](?:file|src|source|hls|stream|video_url|videoUrl|playbackUrl|mp4|m3u8)["']\s*:\s*["'](https?:[^"']+)["']""",
        RegexOption.IGNORE_CASE,
    )

    private val dataVideoRegex = Regex(
        """(?:data-video|data-src|data-player|data-embed)=["'](https?://[^"']+)["']""",
        RegexOption.IGNORE_CASE,
    )

    private val blockedSubstrings = listOf(
        "doubleclick.", "googlesyndication.", "google-analytics.", "googletagmanager.",
        "facebook.com/tr", "adservice.", "popads.", "exoclick.", "juicyads.",
        "preview.mp4", "trailer", "sample.mp4", "blank.mp4", "favicon", ".jpg", ".jpeg", ".png", ".webp", ".gif", ".css", ".js",
    )

    fun isDirectVideoUrl(url: String): Boolean {
        val low = url.trim().lowercase(Locale.US)
        if (!low.startsWith("http")) return false
        if (listOf(".jpg", ".jpeg", ".png", ".webp", ".gif", ".svg", ".css", ".js").any { it in low.substringBefore("?") }) {
            return false
        }
        val path = low.substringBefore("?").substringBefore("#")
        return path.endsWith(".m3u8") || path.endsWith(".mp4") || path.endsWith(".mkv") ||
            path.endsWith(".webm") || path.endsWith(".mov") || path.endsWith(".mp3") || path.endsWith(".m4a") ||
            "/videoplayback?" in low || "redirector.googlevideo.com" in low || "mime=video" in low
    }

    fun detectFormat(url: String): String {
        val low = url.lowercase(Locale.US)
        return when {
            ".m3u8" in low -> "M3U8"
            ".mkv" in low -> "MKV"
            ".webm" in low -> "WEBM"
            ".mp3" in low -> "MP3"
            ".m4a" in low -> "M4A"
            ".mov" in low -> "MOV"
            else -> "MP4"
        }
    }

    suspend fun extractPlayableUrl(
        pageUrl: String,
        maxDepth: Int = 2,
    ): ExtractedStream? = withContext(Dispatchers.IO) {
        val clean = pageUrl.trim()
        if (!clean.startsWith("http")) return@withContext null
        if (isDirectVideoUrl(clean)) {
            return@withContext ExtractedStream(clean, detectFormat(clean), clean, clean)
        }
        extractInternal(clean, clean, mutableSetOf(), maxDepth)
    }

    suspend fun extractAllCandidates(
        pageUrl: String,
        maxDepth: Int = 2,
    ): List<ExtractedStream> = withContext(Dispatchers.IO) {
        val clean = pageUrl.trim()
        if (!clean.startsWith("http")) return@withContext emptyList()
        if (isDirectVideoUrl(clean)) {
            return@withContext listOf(ExtractedStream(clean, detectFormat(clean), clean, clean))
        }
        val out = mutableListOf<ExtractedStream>()
        collectCandidates(clean, clean, mutableSetOf(), out, maxDepth)
        out.distinctBy { it.url }.sortedByDescending { streamScore(it) }
    }

    /**
     * Searches HTML search results on WordPress / anime streaming sites and extracts actual
     * episode links (e.g. /episodios/... or /video/...) so we can resolve real MP4/M3U8 URLs.
     */
    suspend fun discoverEpisodePages(
        searchPageUrl: String,
        query: String,
        season: Int?,
        episode: Int?,
        limit: Int = 4,
    ): List<String> = withContext(Dispatchers.IO) {
        val html = fetchHtml(searchPageUrl, searchPageUrl) ?: return@withContext emptyList()
        val host = extractOrigin(searchPageUrl) ?: return@withContext emptyList()
        val qTokens = query.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9\\s]+"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 }
        val epNum = episode
        val sNum = season ?: 1

        val hrefRegex = Regex("""href=["']([^"'#]+)["']""", RegexOption.IGNORE_CASE)
        val candidates = hrefRegex.findAll(html)
            .mapNotNull { resolveUrl(searchPageUrl, it.groupValues[1]) }
            .filter { it.startsWith(host, ignoreCase = true) }
            .filter { url ->
                val low = url.lowercase(Locale.US)
                !low.contains("/wp-") && !low.contains("/tag/") && !low.contains("/category/") &&
                    !low.contains("/genero/") && !low.contains("/page/") && !low.contains("?s=") &&
                    !low.endsWith(".css") && !low.endsWith(".js") && !low.endsWith(".png") && !low.endsWith(".jpg") &&
                    (low.contains("/episodio") || low.contains("/video/") || low.contains("/watch/") ||
                        low.contains("/anime/") || low.contains("/assistir") || low.contains("-online") ||
                        low.contains("dublado"))
            }
            .distinct()
            .toList()

        candidates.sortedByDescending { url ->
            val low = url.lowercase(Locale.US)
            var score = 0
            qTokens.forEach { tok -> if (tok in low) score += 10 }
            if ("dublado" in low || "pt-br" in low) score += 15
            if (epNum != null) {
                val ePad = String.format(Locale.US, "%02d", epNum)
                if ("${sNum}x${ePad}" in low || "s${String.format(Locale.US, "%02d", sNum)}e${ePad}" in low ||
                    "episodio-$epNum" in low || "episodio-$ePad" in low || "ep-$epNum" in low || "ep-$ePad" in low
                ) {
                    score += 40
                }
            }
            score
        }.take(limit)
    }

    private fun extractInternal(
        url: String,
        referer: String,
        visited: MutableSet<String>,
        depth: Int,
    ): ExtractedStream? {
        val list = mutableListOf<ExtractedStream>()
        collectCandidates(url, referer, visited, list, depth)
        return list.maxByOrNull { streamScore(it) }
    }

    private fun collectCandidates(
        url: String,
        referer: String,
        visited: MutableSet<String>,
        out: MutableList<ExtractedStream>,
        depth: Int,
    ) {
        if (depth < 0 || !visited.add(url)) return
        if (isDirectVideoUrl(url)) {
            out += ExtractedStream(url, detectFormat(url), referer, referer)
            return
        }

        val lowUrl = url.lowercase(Locale.US)

        // Special handler: AnimeFire / Blogger JSON API / MP4Upload / Streamtape
        if ("streamtape." in lowUrl) {
            fetchHtml(url, referer)?.let { html ->
                extractStreamtape(html, url)?.let { out += ExtractedStream(it, detectFormat(it), url, url) }
            }
            if (out.isNotEmpty()) return
        }
        if ("wcoflix.tv" in lowUrl || "wcofun." in lowUrl) {
            fetchHtml(url, referer)?.let { html ->
                extractWcoFlix(html, url, visited, out, depth)
            }
            if (out.isNotEmpty()) return
        }

        val html = fetchHtml(url, referer) ?: return

        // 1. Direct <video> / <source> tags
        sourceTagRegex.findAll(html).forEach { m ->
            val raw = unescapeUrl(m.groupValues[1])
            val resolved = resolveUrl(url, raw) ?: return@forEach
            if (looksValidStream(resolved)) {
                out += ExtractedStream(resolved, detectFormat(resolved), url, url)
            }
        }

        // 2. JSON keys ("file": "https://...", "src": "https://...", etc.)
        jsonStreamKeyRegex.findAll(html).forEach { m ->
            val raw = unescapeUrl(m.groupValues[1])
            val resolved = resolveUrl(url, raw) ?: return@forEach
            if (looksValidStream(resolved)) {
                out += ExtractedStream(resolved, detectFormat(resolved), url, url)
            }
        }

        // 3. Raw .m3u8 / .mp4 / .mkv / .webm URLs inside scripts/HTML
        val normalizedHtml = unescapeHtml(html)
        directMediaExtRegex.findAll(normalizedHtml).forEach { m ->
            val candidate = unescapeUrl(m.value).trimEnd(',', ';', ')', ']')
            if (looksValidStream(candidate)) {
                out += ExtractedStream(candidate, detectFormat(candidate), url, url)
            }
        }

        // 4. Base64-encoded stream hints (e.g. atob("aHR0cHM6Ly8..."))
        Regex("""atob\(["']([A-Za-z0-9+/=]{24,})["']\)""").findAll(html).take(8).forEach { m ->
            runCatching {
                val decoded = String(Base64.decode(m.groupValues[1], Base64.DEFAULT))
                directMediaExtRegex.findAll(decoded).forEach { dm ->
                    if (looksValidStream(dm.value)) {
                        out += ExtractedStream(dm.value, detectFormat(dm.value), url, url)
                    }
                }
            }
        }

        // 5. Blogger video.g streams ("streams":[{"play_url":"https://..."}])
        Regex("\"play_url\"\\s*:\\s*\"(https?:[^\"]+)\"").findAll(html).forEach { m ->
            val resolved = unescapeUrl(m.groupValues[1])
            if (resolved.startsWith("http")) {
                out += ExtractedStream(resolved, "MP4", url, url)
            }
        }

        // 6. Follow nested player iframes & data-video attributes if no direct link yet (or depth > 0)
        if (depth > 0 && out.none { it.format == "M3U8" || it.format == "MP4" }) {
            val embeds = mutableListOf<String>()
            iframeRegex.findAll(html).forEach { m ->
                resolveUrl(url, unescapeUrl(m.groupValues[1]))?.let { embeds += it }
            }
            dataVideoRegex.findAll(html).forEach { m ->
                resolveUrl(url, unescapeUrl(m.groupValues[1]))?.let { embeds += it }
            }
            embeds.distinct()
                .filter { e ->
                    val le = e.lowercase(Locale.US)
                    !le.contains("google.com/recaptcha") && !le.contains("facebook.com") &&
                        !le.contains("youtube.com/subscribe") && !le.contains("twitter.com") &&
                        !le.contains("disqus.") && !le.contains("ads") && !le.contains("analytics")
                }
                .take(4)
                .forEach { embedUrl ->
                    collectCandidates(embedUrl, url, visited, out, depth - 1)
                }
        }
    }

    private fun extractStreamtape(html: String, pageUrl: String): String? {
        // Common Streamtape obfuscated token assembly: get_video?id=...&expires=...
        val match = Regex("""//streamtape\.[^/"']+/get_video\?[^"'<>\s]+""").find(html)
        if (match != null) return "https:${match.value.replace("&amp;", "&")}"
        val robotMatch = Regex("""getElementById\(['"]robotlink['"]\)\.innerHTML\s*=\s*['"]([^'"]+)['"]\s*\+\s*\(['"]([^'"]+)['"]\)""").find(html)
        if (robotMatch != null) {
            val part1 = robotMatch.groupValues[1]
            val part2 = robotMatch.groupValues[2].drop(3)
            val combined = "$part1$part2"
            return if (combined.startsWith("//")) "https:$combined" else resolveUrl(pageUrl, combined)
        }
        return null
    }

    private fun extractWcoFlix(
        html: String,
        url: String,
        visited: MutableSet<String>,
        out: MutableList<ExtractedStream>,
        depth: Int,
    ) {
        // WCO pages often contain embed iframes or base64-decoded script writing an iframe
        Regex("""var\s+\w+\s*=\s*\[([^\]]{40,})\]""").findAll(html).take(2).forEach { m ->
            val offsetMatch = Regex("""-\s*(\d{5,9})""").find(html.substring(m.range.last.coerceAtMost(html.lastIndex)))
            val offset = offsetMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: return@forEach
            runCatching {
                val decoded = StringBuilder()
                Regex("\"([A-Za-z0-9+/=]+)\"").findAll(m.groupValues[1]).forEach { b ->
                    val str = String(Base64.decode(b.groupValues[1], Base64.DEFAULT))
                    val digits = str.replace(Regex("[^0-9]"), "")
                    val code = digits.toIntOrNull() ?: return@forEach
                    decoded.append((code - offset).toChar())
                }
                iframeRegex.findAll(decoded.toString()).forEach { ifr ->
                    val embed = resolveUrl(url, ifr.groupValues[1]) ?: return@forEach
                    if (depth > 0) collectCandidates(embed, url, visited, out, depth - 1)
                }
            }
        }
        directMediaExtRegex.findAll(unescapeHtml(html)).forEach { m ->
            if (looksValidStream(m.value)) {
                out += ExtractedStream(unescapeUrl(m.value), detectFormat(m.value), url, url)
            }
        }
    }

    private fun streamScore(s: ExtractedStream): Int {
        var score = 0
        when (s.format) {
            "M3U8" -> score += 30
            "MP4" -> score += 28
            "MKV" -> score += 22
            "WEBM" -> score += 18
        }
        val low = s.url.lowercase(Locale.US)
        if ("1080" in low || "fhd" in low) score += 10
        if ("720" in low || "hd" in low) score += 6
        if ("googlevideo.com" in low || "googleusercontent.com" in low) score += 8
        if ("sample" in low || "preview" in low || "thumb" in low) score -= 50
        return score
    }

    private fun looksValidStream(url: String): Boolean {
        val low = url.lowercase(Locale.US)
        if (!low.startsWith("http")) return false
        if (blockedSubstrings.any { it in low }) return false
        return isDirectVideoUrl(url) || ".m3u8" in low || ".mp4" in low || ".mkv" in low || ".webm" in low
    }

    private fun fetchHtml(url: String, referer: String): String? = runCatching {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", UA)
            .header("Referer", referer)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.8")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use null
            val body = resp.body?.string().orEmpty()
            if (body.length > 1_200_000) body.take(1_200_000) else body
        }
    }.getOrNull()

    private fun extractOrigin(url: String): String? = runCatching {
        val uri = URI(url)
        "${uri.scheme}://${uri.host}"
    }.getOrNull()

    private fun resolveUrl(base: String, target: String): String? = runCatching {
        val trimmed = target.trim()
        when {
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            else -> URI(base).resolve(trimmed).toString()
        }
    }.getOrNull()

    private fun unescapeUrl(raw: String): String = raw
        .replace("\\/", "/")
        .replace("\\u0026", "&")
        .replace("\\u003d", "=")
        .replace("\\u002f", "/")
        .replace("&amp;", "&")
        .trim()

    private fun unescapeHtml(raw: String): String = raw
        .replace("\\/", "/")
        .replace("&amp;", "&")

    fun buildSlug(query: String): String = query.lowercase(Locale.US)
        .replace(Regex("[áàâãä]"), "a")
        .replace(Regex("[éèêë]"), "e")
        .replace(Regex("[íìîï]"), "i")
        .replace(Regex("[óòôõö]"), "o")
        .replace(Regex("[úùûü]"), "u")
        .replace("ç", "c")
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')

    fun urlEncode(s: String): String = URLEncoder.encode(s, "UTF-8")
}
