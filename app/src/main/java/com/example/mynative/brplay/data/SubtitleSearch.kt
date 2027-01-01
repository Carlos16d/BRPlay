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
 * 1. OpenSubtitles v3 Stremio API (opensubtitles-v3.strem.fun — JSON, no API key needed!)
 * 2. OpenSubtitles legacy REST search (rest.opensubtitles.org)
 * 3. YTS-Subs (yts-subs.com — movies)
 *
 * Always ranks Português (BR) FIRST, then Português (PT), then other languages.
 */
object SubtitleSearch {
    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(11, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun search(
        query: String,
        imdbId: String = "",
        mediaType: String = "movie",
        season: Int? = null,
        episode: Int? = null,
        onlyPortuguese: Boolean = false,
    ): List<SubtitleResult> = withContext(Dispatchers.IO) {
        val cleanImdb = imdbId.trim()
        val cleanQuery = query.trim()
        val isSeries = mediaType.equals("tv", true) || (season != null && episode != null)

        val collected = coroutineScope {
            val jobs = listOf(
                // 1. OpenSubtitles v3 (Stremio public addon — best for IMDb + exact S:E!)
                async {
                    if (cleanImdb.startsWith("tt")) {
                        searchOpenSubtitlesV3(cleanImdb, isSeries, season, episode)
                    } else emptyList()
                },
                // 2. OpenSubtitles REST fallback (supports text query + IMDb + S:E)
                async {
                    searchOpenSubtitlesRest(cleanQuery, cleanImdb, season, episode)
                },
                // 3. SubtitleCat.com (HUGE anime/cartoon/series database with direct instant .srt files!)
                async {
                    if (cleanQuery.isNotBlank()) {
                        searchSubtitleCat(cleanQuery, season, episode)
                    } else emptyList()
                },
                // 4. OpenSubtitles.org PB web search (matches opensubtitles.org/pb/search/...)
                async {
                    if (cleanQuery.isNotBlank()) {
                        searchOpenSubtitlesOrgWeb(cleanQuery, season, episode)
                    } else emptyList()
                },
                // 5. YTS-Subs (PT-BR movie subtitles)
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
            .take(50)
    }

    private fun searchOpenSubtitlesV3(
        imdbId: String,
        isSeries: Boolean,
        season: Int?,
        episode: Int?,
    ): List<SubtitleResult> {
        val endpoint = when {
            isSeries && season != null && episode != null ->
                "https://opensubtitles-v3.strem.fun/subtitles/series/$imdbId:$season:$episode.json"
            !isSeries ->
                "https://opensubtitles-v3.strem.fun/subtitles/movie/$imdbId.json"
            else -> return emptyList()
        }
        return runCatching {
            val req = Request.Builder()
                .url(endpoint)
                .header("User-Agent", "BRPlay/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val subs = root["subtitles"]?.jsonArray ?: return emptyList()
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
        if (parts.isEmpty() && query.isNotBlank()) {
            parts += "query-${URLEncoder.encode(query.lowercase(Locale.US), "UTF-8")}"
        }
        if (parts.isEmpty()) return emptyList()
        parts += "sublanguageid-pob,por,eng,spa"

        val url = "https://rest.opensubtitles.org/search/${parts.sorted().joinToString("/")}"
        return runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "TemporaryUserAgent")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val arr = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonArray
                arr.take(25).mapNotNull { el ->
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
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36")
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
     * Searches subtitlecat.com (supports classic cartoons, anime, series, exact episode queries like
     * "ben 10 classic season 01 episode 01") and extracts DIRECT instant `.srt` download links!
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
            }
            add(query)
        }.distinct()

        val ua = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
        val out = mutableListOf<SubtitleResult>()
        val seenPages = mutableSetOf<String>()

        for (q in searchQueries) {
            runCatching {
                val enc = URLEncoder.encode(q, "UTF-8")
                val req = Request.Builder()
                    .url("https://www.subtitlecat.com/index.php?search=$enc")
                    .header("User-Agent", ua)
                    .header("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.8")
                    .build()
                val html = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use ""
                    resp.body?.string().orEmpty()
                }
                val pageRegex = Regex("""href=["'](/subs/\d+/[^"']+\.html)["'][^>]*>([^<]*)</a>""", RegexOption.IGNORE_CASE)
                val matches = pageRegex.findAll(html).take(4).toList()
                for (m in matches) {
                    val relPage = m.groupValues[1]
                    val pageTitle = m.groupValues[2].trim().ifBlank { relPage.substringAfterLast('/').removeSuffix(".html") }
                    if (!seenPages.add(relPage)) continue

                    // Fetch individual subtitle page to locate exact direct `.srt` download links
                    val pageUrl = "https://www.subtitlecat.com$relPage"
                    val subHtml = runCatching {
                        val pr = Request.Builder()
                            .url(pageUrl)
                            .header("User-Agent", ua)
                            .header("Referer", "https://www.subtitlecat.com/")
                            .build()
                        client.newCall(pr).execute().use { prResp ->
                            if (!prResp.isSuccessful) "" else prResp.body?.string().orEmpty()
                        }
                    }.getOrDefault("")
                    if (subHtml.isBlank()) continue

                    val srtRegex = Regex("""href=["'](/subs/[^"']+\.srt)["']""", RegexOption.IGNORE_CASE)
                    val srtLinks = srtRegex.findAll(subHtml).map { it.groupValues[1] }.distinct().toList()

                    // Prioritize Portuguese (-pt, -pt-br, -por, -pob) then original / eng / spa
                    val pickedLinks = srtLinks.sortedBy { link ->
                        val l = link.lowercase(Locale.US)
                        when {
                            "-pt-br.srt" in l || "-pob.srt" in l || "_pt_br" in l -> 0
                            "-pt.srt" in l || "-por.srt" in l -> 1
                            "-orig.srt" in l -> 2
                            "-en.srt" in l || "-eng.srt" in l -> 3
                            "-es.srt" in l || "-spa.srt" in l -> 4
                            else -> 5
                        }
                    }.take(4)

                    for (srtRel in pickedLinks) {
                        val fullUrl = "https://www.subtitlecat.com$srtRel"
                        val low = srtRel.lowercase(Locale.US)
                        val code = when {
                            "-pt-br" in low || "-pob" in low || "_pt_br" in low -> "pob"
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
                            label = "$pageTitle (${if (code == "orig") "Original" else finalLabel})",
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
            if (out.any { it.isPortuguese }) break
        }
        return out
    }

    /**
     * Scrapes opensubtitles.org/pb/search/ (exact site URL format requested by user)
     * returning direct dl.opensubtitles.org subtitle links!
     */
    private fun searchOpenSubtitlesOrgWeb(
        query: String,
        season: Int?,
        episode: Int?,
    ): List<SubtitleResult> {
        val ua = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"
        val cleanQ = if (season != null && episode != null) {
            val sPad = String.format(Locale.US, "%02d", season)
            val ePad = String.format(Locale.US, "%02d", episode)
            "$query S${sPad}E${ePad}"
        } else {
            query
        }
        val slug = URLEncoder.encode(cleanQ.lowercase(Locale.US), "UTF-8").replace("+", "%20")
        val urls = listOf(
            "https://www.opensubtitles.org/pb/search/sublanguageid-pob,por/moviename-$slug",
            "https://www.opensubtitles.org/pb/search/sublanguageid-all/moviename-$slug",
        )
        val out = mutableListOf<SubtitleResult>()
        for (searchUrl in urls) {
            runCatching {
                val req = Request.Builder()
                    .url(searchUrl)
                    .header("User-Agent", ua)
                    .header("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.8")
                    .build()
                val html = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) "" else resp.body?.string().orEmpty()
                }
                if (html.isBlank()) return@runCatching

                val rowRegex = Regex(
                    """/pb/subtitles/(\d+)/[^"']+["'][^>]*title=["']([^"']*)["']""",
                    RegexOption.IGNORE_CASE,
                )
                val altRegex = Regex(
                    """/pb/subtitleserve/sub/(\d+)""",
                    RegexOption.IGNORE_CASE,
                )
                val ids = mutableSetOf<String>()
                rowRegex.findAll(html).take(14).forEach { m ->
                    val id = m.groupValues[1]
                    val name = m.groupValues[2].trim().ifBlank { "$cleanQ — OpenSubtitles.org #$id" }
                    if (ids.add(id)) {
                        val isPtFilter = "sublanguageid-pob,por" in searchUrl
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
                            val isPtFilter = "sublanguageid-pob,por" in searchUrl
                            out += SubtitleResult(
                                id = "osorg:$id",
                                label = "$cleanQ — OpenSubtitles.org #$id",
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
            if (out.any { it.isPortuguese }) break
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
