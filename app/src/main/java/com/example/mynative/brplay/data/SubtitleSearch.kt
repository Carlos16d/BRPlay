package com.example.mynative.brplay.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

data class SubtitleResult(
    val id: String,
    val label: String,
    val langCode: String,
    val langLabel: String,
    val url: String,
    val source: String,
    val format: String = "SRT",
    val isPortugueseBr: Boolean = false,
    val isPortuguese: Boolean = false,
)

/**
 * Searches free public PT-BR & multi-language subtitle APIs/sites:
 * 0. Auto-resolves missing IMDb ID via Stremio Cinemeta (so "Ben 10" -> tt0760437 automatically!)
 * 1. OpenSubtitles v3 Stremio JSON API (opensubtitles-v3.strem.fun — no API key, exact S:E)
 * 2. OpenSubtitles legacy REST API (rest.opensubtitles.org)
 * 3. SubtitleCat.com (direct instant .srt links for classic cartoons, anime, series & movies)
 * 4. OpenSubtitles.org PB web search (season/episode + text search)
 * 5. YTS-Subs (movies)
 *
 * Always ranks Português (BR) FIRST, then Português (PT), then other languages.
 */
object SubtitleSearch {
    private const val UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

    private val client = OkHttpClient.Builder()
        .connectTimeout(7, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun search(
        query: String,
        imdbId: String = "",
        mediaType: String = "movie",
        season: Int? = null,
        episode: Int? = null,
        onlyPortuguese: Boolean = false,
    ): List<SubtitleResult> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val isSeries = mediaType.equals("tv", true) || (season != null && episode != null)
        var cleanImdb = imdbId.trim()

        // Critical fix: when TMDB entry didn't include imdbId, resolve via public Cinemeta catalog!
        if (!cleanImdb.startsWith("tt") && cleanQuery.isNotBlank()) {
            cleanImdb = resolveImdbIdViaCinemeta(cleanQuery, isSeries)
        }

        val collected = coroutineScope {
            val jobs = listOf(
                async {
                    if (cleanImdb.startsWith("tt")) {
                        searchOpenSubtitlesV3(cleanImdb, isSeries, season, episode)
                    } else emptyList()
                },
                async {
                    searchOpenSubtitlesRest(cleanQuery, cleanImdb, season, episode)
                },
                async {
                    if (cleanQuery.isNotBlank()) {
                        searchSubtitleCat(cleanQuery, season, episode)
                    } else emptyList()
                },
                async {
                    if (cleanQuery.isNotBlank()) {
                        searchOpenSubtitlesOrgWeb(cleanQuery, season, episode)
                    } else emptyList()
                },
                async {
                    if (!isSeries && cleanImdb.startsWith("tt")) {
                        searchYtsSubs(cleanImdb)
                    } else emptyList()
                },
            )
            jobs.awaitAll().flatten()
        }

        collected
            .distinctBy { it.url }
            .filter { !onlyPortuguese || it.isPortuguese }
            .sortedWith(
                compareByDescending<SubtitleResult> { it.isPortugueseBr }
                    .thenByDescending { it.isPortuguese }
                    .thenBy { it.langCode }
            )
            .take(60)
    }

    private fun resolveImdbIdViaCinemeta(query: String, isSeries: Boolean): String {
        val types = if (isSeries) listOf("series", "movie") else listOf("movie", "series")
        val enc = URLEncoder.encode(query, "UTF-8")
        for (t in types) {
            val found = runCatching {
                val req = Request.Builder()
                    .url("https://v3-cinemeta.strem.io/catalog/$t/top/search=$enc.json")
                    .header("User-Agent", "BRPlay/2.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use ""
                    val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                    val metas = root["metas"]?.jsonArray ?: return@use ""
                    val best = metas.firstOrNull { el ->
                        val name = el.jsonObject["name"]?.jsonPrimitive?.content.orEmpty()
                        name.equals(query, ignoreCase = true)
                    } ?: metas.firstOrNull()
                    val id = best?.jsonObject?.get("id")?.jsonPrimitive?.content.orEmpty()
                    if (id.startsWith("tt")) id else ""
                }
            }.getOrDefault("")
            if (found.isNotBlank()) return found
        }
        return ""
    }

    private fun searchOpenSubtitlesV3(
        imdbId: String,
        isSeries: Boolean,
        season: Int?,
        episode: Int?,
    ): List<SubtitleResult> {
        val endpoints = when {
            isSeries && season != null && episode != null -> listOf(
                "https://opensubtitles-v3.strem.fun/subtitles/series/$imdbId:$season:$episode.json",
                "https://opensubtitles.strem.io/subtitles/series/$imdbId:$season:$episode.json",
            )
            !isSeries -> listOf(
                "https://opensubtitles-v3.strem.fun/subtitles/movie/$imdbId.json",
                "https://opensubtitles.strem.io/subtitles/movie/$imdbId.json",
            )
            else -> return emptyList()
        }
        for (endpoint in endpoints) {
            val found = runCatching {
                val req = Request.Builder()
                    .url(endpoint)
                    .header("User-Agent", "BRPlay/2.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                    val subs = root["subtitles"]?.jsonArray ?: return@use emptyList()
                    subs.mapNotNull { el ->
                        val obj = el.jsonObject
                        val url = obj["url"]?.jsonPrimitive?.content.orEmpty().trim()
                        val lang = obj["lang"]?.jsonPrimitive?.content.orEmpty().lowercase(Locale.US)
                        val id = obj["id"]?.jsonPrimitive?.content.orEmpty().ifBlank { url }
                        if (url.isBlank() || !url.startsWith("http")) return@mapNotNull null
                        val (langLabel, isPtBr, isPt) = mapLang(lang)
                        val fmt = if (".vtt" in url.lowercase(Locale.US)) "VTT" else "SRT"
                        SubtitleResult(
                            id = "osv3:$id",
                            label = "$langLabel — OpenSubtitles v3 ($fmt)",
                            langCode = lang,
                            langLabel = langLabel,
                            url = url,
                            source = "OpenSubtitles v3",
                            format = fmt,
                            isPortugueseBr = isPtBr,
                            isPortuguese = isPt,
                        )
                    }
                }
            }.getOrDefault(emptyList())
            if (found.isNotEmpty()) return found
        }
        return emptyList()
    }

    private fun searchOpenSubtitlesRest(
        query: String,
        imdbId: String,
        season: Int?,
        episode: Int?,
    ): List<SubtitleResult> {
        val parts = mutableListOf<String>()
        if (imdbId.startsWith("tt")) {
            val num = imdbId.removePrefix("tt")
            if (num.all { it.isDigit() }) parts += "imdbid-$num"
        }
        if (season != null && episode != null) {
            parts += "episode-$episode"
            parts += "season-$season"
        }
        if (parts.none { it.startsWith("imdbid-") } && query.isNotBlank()) {
            parts += "query-${URLEncoder.encode(query.lowercase(Locale.US), "UTF-8").replace("+", "%20")}"
        }
        if (parts.isEmpty()) return emptyList()
        parts += "sublanguageid-pob,por,eng,spa"

        val url = "https://rest.opensubtitles.org/search/${parts.sorted().joinToString("/")}"
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "VLSub 0.11.1")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val arr = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonArray
                arr.take(30).mapNotNull { el ->
                    val obj = el.jsonObject
                    val rawDl = obj["SubDownloadLink"]?.jsonPrimitive?.content.orEmpty()
                        .replace(".gz", "")
                    val lang = obj["SubLanguageID"]?.jsonPrimitive?.content.orEmpty().lowercase(Locale.US)
                    val release = obj["MovieReleaseName"]?.jsonPrimitive?.content.orEmpty()
                        .ifBlank { obj["SubFileName"]?.jsonPrimitive?.content.orEmpty() }
                    val id = obj["IDSubtitleFile"]?.jsonPrimitive?.content.orEmpty().ifBlank { rawDl }
                    if (rawDl.isBlank() || !rawDl.startsWith("http")) return@mapNotNull null
                    val (langLabel, isPtBr, isPt) = mapLang(lang)
                    val fmt = obj["SubFormat"]?.jsonPrimitive?.content?.uppercase(Locale.US).orEmpty().ifBlank { "SRT" }
                    SubtitleResult(
                        id = "osrest:$id",
                        label = release.ifBlank { "$langLabel ($fmt)" },
                        langCode = lang,
                        langLabel = langLabel,
                        url = rawDl,
                        source = "OpenSubtitles",
                        format = fmt,
                        isPortugueseBr = isPtBr,
                        isPortuguese = isPt,
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun searchYtsSubs(imdbId: String): List<SubtitleResult> {
        return runCatching {
            val req = Request.Builder()
                .url("https://yts-subs.com/movie-imdb/$imdbId")
                .header("User-Agent", UA)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val html = resp.body?.string().orEmpty()
                val rowRegex = Regex("""<tr[^>]*data-id="(\d+)"[\s\S]*?class="sub-lang">([^<]+)<[\s\S]*?href="(/subtitles/[^"]+)"[^>]*>([^<]*)</a>""", RegexOption.IGNORE_CASE)
                rowRegex.findAll(html).take(25).mapNotNull { m ->
                    val id = m.groupValues[1]
                    val langRaw = m.groupValues[2].trim()
                    val href = m.groupValues[3].trim()
                    val name = m.groupValues[4].trim()
                    val lowLang = langRaw.lowercase(Locale.US)
                    val code = when {
                        "brazil" in lowLang || "brazillian" in lowLang -> "pob"
                        "portugu" in lowLang -> "por"
                        "english" in lowLang -> "eng"
                        "spanish" in lowLang -> "spa"
                        else -> lowLang.take(3)
                    }
                    val (langLabel, isPtBr, isPt) = mapLang(code)
                    val zipUrl = "https://yts-subs.com${href.replace("/subtitles/", "/subtitle/")}.zip"
                    if (!isPt && code != "eng" && code != "spa") return@mapNotNull null
                    SubtitleResult(
                        id = "yts:$id",
                        label = name.ifBlank { "$langLabel — YTS-Subs" },
                        langCode = code,
                        langLabel = langLabel,
                        url = zipUrl,
                        source = "YTS-Subs",
                        format = "ZIP/SRT",
                        isPortugueseBr = isPtBr,
                        isPortuguese = isPt,
                    )
                }.toList()
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Searches subtitlecat.com (classic cartoons, anime, series & movies) and extracts direct `.srt` links.
     * Supports both leading-slash (`/subs/...`) and relative (`subs/...`) hrefs and nested anchor markup.
     */
    private fun searchSubtitleCat(
        query: String,
        season: Int?,
        episode: Int?,
    ): List<SubtitleResult> {
        val searchQueries = buildList {
            if (season != null && episode != null) {
                val sPad = String.format(Locale.US, "%02d", season)
                val ePad = String.format(Locale.US, "%02d", episode)
                add("$query season $sPad episode $ePad")
                add("$query S${sPad}E${ePad}")
                add("$query ${season}x${ePad}")
            }
            add(query)
        }.distinct()

        val out = mutableListOf<SubtitleResult>()
        val seenPages = mutableSetOf<String>()
        val htmlTagRegex = Regex("<[^>]+>")
        val pageRegex = Regex("""href=["'](/?subs/\d+/[^"']+\.html)["'][^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)
        val srtRegex = Regex("""href=["']((?:https?://(?:www\.)?subtitlecat\.com)?/?subs/[^"']+\.srt)["']""", RegexOption.IGNORE_CASE)

        for (q in searchQueries) {
            runCatching {
                val enc = URLEncoder.encode(q, "UTF-8")
                val req = Request.Builder()
                    .url("https://www.subtitlecat.com/index.php?search=$enc")
                    .header("User-Agent", UA)
                    .header("Accept", "text/html,application/xhtml+xml")
                    .header("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.8")
                    .build()
                val html = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use ""
                    resp.body?.string().orEmpty()
                }
                if (html.isBlank()) return@runCatching

                val matches = pageRegex.findAll(html).take(5).toList()
                for (m in matches) {
                    val rawPath = m.groupValues[1].let { if (it.startsWith("/")) it else "/$it" }
                    val cleanTitle = m.groupValues[2].replace(htmlTagRegex, " ").replace(Regex("\\s+"), " ").trim()
                        .ifBlank { rawPath.substringAfterLast('/').removeSuffix(".html").replace("%20", " ") }
                    if (!seenPages.add(rawPath)) continue

                    val pageUrl = "https://www.subtitlecat.com$rawPath"
                    val subHtml = runCatching {
                        val pr = Request.Builder()
                            .url(pageUrl)
                            .header("User-Agent", UA)
                            .header("Referer", "https://www.subtitlecat.com/")
                            .build()
                        client.newCall(pr).execute().use { prResp ->
                            if (!prResp.isSuccessful) "" else prResp.body?.string().orEmpty()
                        }
                    }.getOrDefault("")
                    if (subHtml.isBlank()) continue

                    val srtLinks = srtRegex.findAll(subHtml).map { hit ->
                        val raw = hit.groupValues[1].trim()
                        when {
                            raw.startsWith("http") -> raw
                            raw.startsWith("/") -> "https://www.subtitlecat.com$raw"
                            else -> "https://www.subtitlecat.com/$raw"
                        }
                    }.distinct().toList()

                    val pickedLinks = srtLinks.sortedBy { link ->
                        val l = link.lowercase(Locale.US)
                        when {
                            "-pt-br.srt" in l || "-pob.srt" in l || "_pt_br" in l || "-ptbr" in l -> 0
                            "-pt.srt" in l || "-por.srt" in l -> 1
                            "-orig.srt" in l -> 2
                            "-en.srt" in l || "-eng.srt" in l -> 3
                            "-es.srt" in l || "-spa.srt" in l -> 4
                            else -> 5
                        }
                    }.take(5)

                    for (fullUrl in pickedLinks) {
                        val low = fullUrl.lowercase(Locale.US)
                        val code = when {
                            "-pt-br" in low || "-pob" in low || "_pt_br" in low || "-ptbr" in low -> "pob"
                            "-pt." in low || "-por" in low -> "por"
                            "-es." in low || "-spa" in low -> "spa"
                            "-en." in low || "-eng" in low -> "eng"
                            "-orig" in low -> "orig"
                            else -> low.substringAfterLast('-').removeSuffix(".srt").take(4)
                        }
                        val (langLabel, isPtBr, isPt) = mapLang(if (code == "orig") "eng" else code)
                        val finalLabel = if (code == "orig") "Original" else langLabel
                        out += SubtitleResult(
                            id = "subcat:$fullUrl",
                            label = "$cleanTitle ($finalLabel)",
                            langCode = code,
                            langLabel = finalLabel,
                            url = fullUrl,
                            source = "SubtitleCat",
                            format = "SRT",
                            isPortugueseBr = isPtBr,
                            isPortuguese = isPt,
                        )
                    }
                }
            }
            if (out.any { it.isPortuguese } || out.size >= 8) break
        }
        return out
    }

    /**
     * Scrapes opensubtitles.org/pb/search/ using season/episode path segments matching their live router.
     */
    private fun searchOpenSubtitlesOrgWeb(
        query: String,
        season: Int?,
        episode: Int?,
    ): List<SubtitleResult> {
        val slug = URLEncoder.encode(query.lowercase(Locale.US), "UTF-8").replace("+", "%20")
        val urls = buildList {
            if (season != null && episode != null) {
                add("https://www.opensubtitles.org/pb/search/sublanguageid-pob,por/season-$season/episode-$episode/moviename-$slug")
                add("https://www.opensubtitles.org/pb/search/sublanguageid-all/season-$season/episode-$episode/moviename-$slug")
            }
            add("https://www.opensubtitles.org/pb/search/sublanguageid-pob,por/moviename-$slug")
            add("https://www.opensubtitles.org/pb/search/sublanguageid-all/moviename-$slug")
        }
        val out = mutableListOf<SubtitleResult>()
        val htmlTagRegex = Regex("<[^>]+>")
        val rowRegex = Regex(
            """href=["']/(?:pb|en)/subtitles/(\d+)/[^"']*["'][^>]*>([\s\S]*?)</a>""",
            RegexOption.IGNORE_CASE,
        )
        val altRegex = Regex("""/(?:pb|en)/subtitleserve/sub/(\d+)""", RegexOption.IGNORE_CASE)

        for (searchUrl in urls) {
            runCatching {
                val req = Request.Builder()
                    .url(searchUrl)
                    .header("User-Agent", UA)
                    .header("Accept", "text/html,application/xhtml+xml")
                    .header("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.8")
                    .build()
                val html = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) "" else resp.body?.string().orEmpty()
                }
                if (html.isBlank()) return@runCatching

                val isPtFilter = "sublanguageid-pob,por" in searchUrl
                val ids = mutableSetOf<String>()
                rowRegex.findAll(html).take(16).forEach { m ->
                    val id = m.groupValues[1]
                    val name = m.groupValues[2].replace(htmlTagRegex, " ").replace(Regex("\\s+"), " ").trim()
                        .ifBlank { "$query — OpenSubtitles.org #$id" }
                    if (ids.add(id)) {
                        val (langLabel, isPtBr, isPt) = if (isPtFilter) {
                            Triple("🇧🇷 Português (BR)", true, true)
                        } else {
                            Triple("Multi / Web", false, false)
                        }
                        out += SubtitleResult(
                            id = "osorg:$id",
                            label = name,
                            langCode = if (isPtFilter) "pob" else "all",
                            langLabel = langLabel,
                            url = "https://dl.opensubtitles.org/pb/download/sub/$id",
                            source = "OpenSubtitles.org",
                            format = "SRT",
                            isPortugueseBr = isPtBr,
                            isPortuguese = isPt,
                        )
                    }
                }
                if (ids.isEmpty()) {
                    altRegex.findAll(html).take(12).forEach { m ->
                        val id = m.groupValues[1]
                        if (ids.add(id)) {
                            out += SubtitleResult(
                                id = "osorg:$id",
                                label = "$query — OpenSubtitles.org #$id",
                                langCode = if (isPtFilter) "pob" else "all",
                                langLabel = if (isPtFilter) "🇧🇷 Português (BR)" else "Multi / Web",
                                url = "https://dl.opensubtitles.org/pb/download/sub/$id",
                                source = "OpenSubtitles.org",
                                format = "SRT",
                                isPortugueseBr = isPtFilter,
                                isPortuguese = isPtFilter,
                            )
                        }
                    }
                }
            }
            if (out.any { it.isPortuguese } || out.size >= 8) break
        }
        return out
    }

    private fun mapLang(code: String): Triple<String, Boolean, Boolean> {
        val c = code.lowercase(Locale.US)
        return when {
            c == "pob" || c == "pt-br" || c == "pt_br" || c == "pb" || "brazil" in c ->
                Triple("🇧🇷 Português (BR)", true, true)
            c == "por" || c == "pt" || c == "pt-pt" || "portug" in c ->
                Triple("🇵🇹 Português", false, true)
            c == "eng" || c == "en" -> Triple("🇬🇧 Inglês", false, false)
            c == "spa" || c == "es" -> Triple("🇪🇸 Espanhol", false, false)
            c == "fre" || c == "fra" || c == "fr" -> Triple("🇫🇷 Francês", false, false)
            c == "ita" || c == "it" -> Triple("🇮🇹 Italiano", false, false)
            c == "ger" || c == "deu" || c == "de" -> Triple("🇩🇪 Alemão", false, false)
            c == "jpn" || c == "ja" -> Triple("🇯🇵 Japonês", false, false)
            c == "kor" || c == "ko" -> Triple("🇰🇷 Coreano", false, false)
            else -> Triple(code.uppercase(Locale.US).ifBlank { "WEB" }, false, false)
        }
    }
}
