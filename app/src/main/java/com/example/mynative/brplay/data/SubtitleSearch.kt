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
                // 3. YTS-Subs (PT-BR movie subtitles)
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
