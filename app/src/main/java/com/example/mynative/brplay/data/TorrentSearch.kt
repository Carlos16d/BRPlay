package com.example.mynative.brplay.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.Locale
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

@Serializable
private data class ApibayItem(
    val id: String = "",
    val name: String = "",
    val info_hash: String = "",
    val seeders: String = "0",
    val size: String = "0",
)

object TorrentSearch {
    private val client = OkHttpClient.Builder()
        .connectTimeout(9, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val trackers = listOf(
        "udp://tracker.opentrackr.org:1337/announce",
        "udp://open.stealth.si:80/announce",
        "udp://tracker.torrent.eu.org:451/announce",
        "udp://tracker.openbittorrent.com:6969/announce",
        "udp://exodus.desync.com:6969/announce",
        "udp://tracker.dler.org:6969/announce",
    )

    fun buildMagnet(
        infoHash: String,
        displayName: String,
        fileIdx: Int? = null,
        fileName: String = "",
    ): String {
        val cleanHash = infoHash.trim().lowercase()
        val encodedName = URLEncoder.encode(displayName.trim(), "UTF-8")
        val trackerParams = trackers.joinToString("&") {
            "tr=${URLEncoder.encode(it, "UTF-8")}"
        }
        val base = "magnet:?xt=urn:btih:$cleanHash&dn=$encodedName&$trackerParams"
        val fragParts = buildList {
            if (fileIdx != null && fileIdx >= 0) add("brplay_fileIdx=$fileIdx")
            if (fileName.isNotBlank()) add("brplay_file=${URLEncoder.encode(fileName.trim(), "UTF-8")}")
        }
        return if (fragParts.isEmpty()) base else "$base#${fragParts.joinToString("&")}"
    }

    private fun parseIndexer(text: String): String {
        val match = Regex("⚙️\\s*([^\\n]+)").find(text)
        return match?.groupValues?.getOrNull(1)?.trim().orEmpty()
    }

    private fun extractQuality(raw: String): String {
        val upper = raw.uppercase()
        return when {
            "4320P" in upper || "8K" in upper -> "8K"
            "2160P" in upper || "4K" in upper || "UHD" in upper -> "4K"
            "1080P" in upper || "FHD" in upper -> "FHD"
            "720P" in upper || "HD" in upper -> "HD"
            "480P" in upper || "SD" in upper -> "SD"
            else -> "HD"
        }
    }

    private fun qualityScore(q: String): Int = when (q.uppercase()) {
        "8K" -> 5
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

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1024.0) {
            String.format(Locale.US, "%.2f GB", mb / 1024.0)
        } else {
            String.format(Locale.US, "%.0f MB", mb)
        }
    }

    /**
     * Classifies a candidate release against an optional target (season, episode).
     * Returns Pair(isExactMatch, isWrongEpisodeOrSeasonPack):
     * - isExactMatch: true when the release clearly references the requested season & episode
     * - isSeasonPack: true when the release is a full-season/batch pack
     * - isWrongEpisode: true when it explicitly references a DIFFERENT episode number
     */
    private data class EpisodeMatch(
        val isExact: Boolean,
        val isSeasonPack: Boolean,
        val isWrongEpisode: Boolean,
    )

    private fun evaluateEpisodeMatch(title: String, targetSeason: Int, targetEpisode: Int): EpisodeMatch {
        val norm = title.replace('_', ' ').replace('.', ' ')

        // Explicit full-season / batch detection
        val packRegex = Regex(
            "(?i)(\\bcomplete\\b|\\bbatch\\b|\\btemporada\\s*completa\\b|\\bfull\\s*season\\b|\\bseason\\s*\\d+\\s*complete\\b|\\b0?1\\s*[-~]\\s*\\d{2}\\b|\\[\\d{2}\\s*-\\s*\\d{2}\\])"
        )
        val hasPackKeyword = packRegex.containsMatchIn(norm)

        // Check SxxEyy / SxEy / XxYY
        val seRegex = Regex("(?i)\\bS(\\d{1,2})\\s*E(\\d{1,3})\\b")
        val seMatches = seRegex.findAll(norm).toList()
        if (seMatches.isNotEmpty()) {
            // Check range like S02E01-E12
            val hasEpRange = Regex("(?i)\\bS\\d{1,2}E\\d{1,3}\\s*[-~]\\s*E?\\d{1,3}\\b").containsMatchIn(norm)
            if (hasEpRange) return EpisodeMatch(isExact = false, isSeasonPack = true, isWrongEpisode = false)

            val matchesTarget = seMatches.any { m ->
                val s = m.groupValues[1].toIntOrNull()
                val e = m.groupValues[2].toIntOrNull()
                s == targetSeason && e == targetEpisode
            }
            return EpisodeMatch(
                isExact = matchesTarget,
                isSeasonPack = false,
                isWrongEpisode = !matchesTarget,
            )
        }

        val altRegex = Regex("(?i)\\b(\\d{1,2})x(\\d{1,3})\\b")
        val altMatches = altRegex.findAll(norm).toList()
        if (altMatches.isNotEmpty()) {
            val matchesTarget = altMatches.any { m ->
                val s = m.groupValues[1].toIntOrNull()
                val e = m.groupValues[2].toIntOrNull()
                s == targetSeason && e == targetEpisode
            }
            return EpisodeMatch(
                isExact = matchesTarget,
                isSeasonPack = false,
                isWrongEpisode = !matchesTarget,
            )
        }

        // Check anime-style "- 05" / "Ep 05" / "Episode 5" / "Episódio 05"
        val epOnlyRegex = Regex("(?i)(?:\\b(?:ep|epis[oó]dio|episode)\\s*0*(\\d{1,3})\\b|\\s-\\s*0*(\\d{1,3})(?:\\s*v\\d+)?\\s*(?:\\[|\\(|$))")
        val epOnlyMatch = epOnlyRegex.find(norm)
        if (epOnlyMatch != null) {
            val e = (epOnlyMatch.groupValues[1].ifBlank { epOnlyMatch.groupValues[2] }).toIntOrNull()
            // Check if a different season number is stated explicitly
            val sExplicit = Regex("(?i)(?:\\bseason\\s*(\\d{1,2})\\b|\\btemporada\\s*(\\d{1,2})\\b|\\bS(\\d{1,2})\\b)").find(norm)
            val foundSeason = sExplicit?.let { m ->
                (m.groupValues[1].ifBlank { m.groupValues[2] }.ifBlank { m.groupValues[3] }).toIntOrNull()
            }
            val seasonOk = foundSeason == null || foundSeason == targetSeason
            return if (e == targetEpisode && seasonOk && !hasPackKeyword) {
                EpisodeMatch(isExact = true, isSeasonPack = false, isWrongEpisode = false)
            } else if (hasPackKeyword) {
                EpisodeMatch(isExact = false, isSeasonPack = true, isWrongEpisode = false)
            } else {
                EpisodeMatch(isExact = false, isSeasonPack = false, isWrongEpisode = true)
            }
        }

        // Season mention without episode -> likely season pack
        if (hasPackKeyword || Regex("(?i)\\bS0*$targetSeason\\b").containsMatchIn(norm)) {
            return EpisodeMatch(isExact = false, isSeasonPack = true, isWrongEpisode = false)
        }

        return EpisodeMatch(isExact = false, isSeasonPack = false, isWrongEpisode = false)
    }

    private fun buildEpisodeAwareResult(
        rawTitle: String,
        sourceName: String,
        magnetUri: String,
        infoHash: String,
        size: String,
        seeders: Int,
        fullText: String,
        formatOverride: String? = null,
        season: Int? = null,
        episode: Int? = null,
        fileName: String = "",
        fileIdx: Int? = null,
        indexer: String = "",
        langLine: String = "",
    ): TorrentResult {
        val flagLangs = parseFlagLanguages(if (langLine.isNotBlank()) langLine else fullText)
        val (parsedAudio, parsedSubs) = detectLanguagesFromText(fullText)
        val hasMultiAudio = Regex("(?i)(multi[ ._-]?audio|multi[ ._-]?dub)").containsMatchIn(fullText)
        val hasMultiSubs = Regex("(?i)(multi[ ._-]?subs?|multisub|m[-_. ]?sub)").containsMatchIn(fullText)
        val isDubbedTag = Regex("(?i)(\\bdubbed\\b|\\bdublado\\b)").containsMatchIn(fullText)

        // Strict Portuguese audio detection (never inferred from generic Dual Audio!)
        val onlySubsMentionPor = Regex("(?i)multisubs?\\s*[:\\[]?[^\\]]*\\b(por|pt[-_. ]?br)\\b").containsMatchIn(fullText) &&
            !Regex("(?i)(dublado|nacional|pt[-_. ]?br\\s*\\+|\\+\\s*pt[-_. ]?br|audio[ ._-]*(pt|por)|micoleaodublado|bludv|comando)").containsMatchIn(fullText)
        val isPtIndexer = indexer.equals("BluDV", true) ||
            indexer.equals("Comando", true) ||
            indexer.equals("MicoLeaoDublado", true) ||
            indexer.equals("RedeCanais", true)
        val hasPtFlag = flagLangs.any(::isPortugueseTag)
        val hasExplicitAudioPt = isPtIndexer ||
            (parsedAudio.any(::isPortugueseTag) && !onlySubsMentionPor) ||
            (hasPtFlag && (isDubbedTag || hasMultiAudio) && !onlySubsMentionPor)
        val hasExplicitSubPt = parsedSubs.any(::isPortugueseTag)

        // Combine all real language flags (for Torrentio transparent Stremio display)
        val combinedFlags = prioritizePortuguese(flagLangs + parsedAudio + parsedSubs)

        val detectedFmt = formatOverride ?: detectFormatFromText("$magnetUri $fileName $rawTitle")
        val epMatch = if (season != null && episode != null) {
            // Check exact episode filename first when present (crucial for season packs!)
            if (fileName.isNotBlank()) {
                val fileEval = evaluateEpisodeMatch(fileName, season, episode)
                val titleEval = evaluateEpisodeMatch(rawTitle, season, episode)
                EpisodeMatch(
                    isExact = fileEval.isExact || titleEval.isExact,
                    isSeasonPack = titleEval.isSeasonPack,
                    isWrongEpisode = fileEval.isWrongEpisode,
                )
            } else {
                evaluateEpisodeMatch(rawTitle, season, episode)
            }
        } else {
            EpisodeMatch(isExact = false, isSeasonPack = false, isWrongEpisode = false)
        }

        return TorrentResult(
            title = rawTitle.trim(),
            quality = extractQuality(fullText),
            size = size,
            seeders = seeders,
            source = sourceName,
            magnetUri = magnetUri,
            infoHash = infoHash.lowercase(),
            format = detectedFmt,
            fileName = fileName.trim(),
            fileIdx = fileIdx,
            indexer = indexer.trim(),
            allLanguages = combinedFlags,
            audioLanguages = prioritizePortuguese(parsedAudio),
            subtitleLanguages = prioritizePortuguese(parsedSubs),
            hasMultiAudio = hasMultiAudio,
            hasMultiSubs = hasMultiSubs,
            isDubbedTag = isDubbedTag,
            hasExplicitAudioPt = hasExplicitAudioPt,
            hasExplicitSubPt = hasExplicitSubPt,
            isExactEpisodeMatch = epMatch.isExact,
            isSeasonPack = epMatch.isSeasonPack,
        )
    }

    suspend fun search(
        query: String,
        imdbId: String = "",
        mediaType: String = "movie",
        season: Int? = null,
        episode: Int? = null,
        includeSeasonPacks: Boolean = false,
        formatFilter: String = "all", // "all", "torrent", "direct", "web", "pt"
        languageFilter: SearchLanguageFilter = SearchLanguageFilter.ALL,
    ): List<TorrentResult> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val cleanImdb = imdbId.trim()
        val isSeries = mediaType.equals("tv", ignoreCase = true) || (season != null && episode != null)
        val hasTargetEpisode = isSeries && season != null && episode != null

        val sPad = season?.let { String.format(Locale.US, "%02d", it) }
        val ePad = episode?.let { String.format(Locale.US, "%02d", it) }

        val effectiveLangFilter = if (formatFilter.equals("pt", true)) SearchLanguageFilter.PT else languageFilter

        val collected = coroutineScope {
            val jobs = listOf(
                // 1A. Torrentio with language=portuguese (EXACT Stremio PT-BR / PT ordering + flags + fileIdx!)
                async {
                    searchTorrentio(cleanQuery, cleanImdb, isSeries, season, episode, prioritizePt = true)
                },
                // 1B. Torrentio default (broad high-seed coverage)
                async {
                    searchTorrentio(cleanQuery, cleanImdb, isSeries, season, episode, prioritizePt = false)
                },
                // 2. Knaben API (aggregates 1337x, TPB, Nyaa, SubsPlease, RARBG)
                async {
                    if (cleanQuery.isNotBlank()) {
                        val q = if (hasTargetEpisode) "$cleanQuery S${sPad}E${ePad}" else cleanQuery
                        buildList {
                            addAll(searchKnaben(q, season, episode))
                            if (effectiveLangFilter == SearchLanguageFilter.PT || effectiveLangFilter == SearchLanguageFilter.ALL) {
                                addAll(searchKnaben("$cleanQuery dublado", season, episode))
                            }
                        }
                    } else emptyList()
                },
                // 3. Nyaa.si RSS (anime / cartoons / dual-audio / high-seed releases)
                async {
                    if (cleanQuery.isNotBlank()) {
                        val q = if (hasTargetEpisode) "$cleanQuery S${sPad}E${ePad}" else cleanQuery
                        val altQ = if (hasTargetEpisode) "$cleanQuery $ePad" else null
                        buildList {
                            addAll(searchNyaaRss(q, season, episode))
                            if (size < 5 && altQ != null) {
                                addAll(searchNyaaRss(altQ, season, episode))
                            }
                        }
                    } else emptyList()
                },
                // 4. EZTV API (series & cartoons by IMDb ID)
                async {
                    if (isSeries && cleanImdb.startsWith("tt")) {
                        searchEztv(cleanImdb, season, episode)
                    } else emptyList()
                },
                // 5. AnimeTosho (exact anime episode magnets, sizes, seeds)
                async {
                    if (cleanQuery.isNotBlank()) {
                        val q = if (hasTargetEpisode) "$cleanQuery S${sPad}E${ePad}" else cleanQuery
                        val altQ = if (hasTargetEpisode) "$cleanQuery $ePad" else null
                        buildList {
                            addAll(searchAnimeTosho(q, season, episode))
                            if (size < 4 && altQ != null) {
                                addAll(searchAnimeTosho(altQ, season, episode))
                            }
                        }
                    } else emptyList()
                },
                // 6. Apibay / TPB (broad movie / series / PT-BR dubbed coverage)
                async {
                    if (cleanQuery.isNotBlank()) {
                        val queries = if (hasTargetEpisode) {
                            listOf("$cleanQuery S${sPad}E${ePad}", "$cleanQuery ${season}x${ePad}", "$cleanQuery dublado")
                        } else {
                            listOf(cleanQuery, "$cleanQuery dublado")
                        }
                        queries.flatMap { searchApibay(it, season, episode) }
                    } else emptyList()
                },
                // 7. YTS public API (movies)
                async {
                    if (!isSeries && (cleanImdb.startsWith("tt") || cleanQuery.isNotBlank())) {
                        searchYts(cleanQuery, cleanImdb)
                    } else emptyList()
                },
                // 8. Internet Archive (direct MP4 / MKV / WEBM video links)
                async {
                    if (cleanQuery.isNotBlank()) {
                        val q = if (hasTargetEpisode) "$cleanQuery S${sPad}E${ePad}" else cleanQuery
                        searchArchiveOrgDirectVideos(q, season, episode)
                    } else emptyList()
                },
                // 9. SolidTorrents API (high-seed movies/series/anime)
                async {
                    if (cleanQuery.isNotBlank()) {
                        val q = if (hasTargetEpisode) "$cleanQuery S${sPad}E${ePad}" else cleanQuery
                        searchSolidTorrents(q, season, episode)
                    } else emptyList()
                },
                // 10. Comet / MediaFusion public Stremio fallback addons (when IMDb ID present)
                async {
                    if (cleanImdb.startsWith("tt")) {
                        searchStremioAddon(
                            baseUrl = "https://comet.elfhosted.com",
                            sourceName = "Comet",
                            imdbId = cleanImdb,
                            isSeries = isSeries,
                            season = season,
                            episode = episode,
                            query = cleanQuery,
                        )
                    } else emptyList()
                },
                // 11. PT-BR & EN Streaming Web Sites + REAL MP4/M3U8 extraction!
                // (aniture-pt.com.br, animesdigital.org, animefire.plus, animesonlinecc.to, goanimes.net, betteranime.net, redecanais, wcoflix.tv, vidsrc)
                async {
                    if (cleanQuery.isNotBlank() || cleanImdb.startsWith("tt")) {
                        searchExternalStreamingSites(cleanQuery, cleanImdb, isSeries, season, episode)
                    } else emptyList()
                },
            )
            jobs.awaitAll().flatten()
        }

        // Strict episode filtering when searching a specific episode.
        // Season packs WITH an exact Torrentio fileIdx / matching episode filename ARE kept
        // (and TorrentEngine streams ONLY that exact episode file inside the pack!).
        val filteredByEpisode = if (hasTargetEpisode && season != null && episode != null) {
            collected.filter { r ->
                if (r.isWebSource) return@filter true
                val targetName = r.fileName.ifBlank { r.title }
                val ev = evaluateEpisodeMatch(targetName, season, episode)
                val hasExactPackTarget = r.fileIdx != null && r.isExactEpisodeMatch
                when {
                    ev.isWrongEpisode && !hasExactPackTarget -> false
                    r.isSeasonPack && !hasExactPackTarget && !includeSeasonPacks -> false
                    r.source.contains("Torrentio", ignoreCase = true) -> !r.isSeasonPack || hasExactPackTarget || includeSeasonPacks
                    else -> r.isExactEpisodeMatch || (!r.isSeasonPack && !ev.isWrongEpisode)
                }
            }
        } else {
            collected
        }

        val filteredByFormat = when (formatFilter.lowercase()) {
            "torrent" -> filteredByEpisode.filter { !it.isDirectVideo && !it.isWebSource }
            "direct" -> filteredByEpisode.filter { it.isDirectVideo }
            "web" -> filteredByEpisode.filter { it.isWebSource }
            "pt" -> filteredByEpisode.filter { it.hasPortuguese }
            else -> filteredByEpisode
        }

        val filteredByLang = if (effectiveLangFilter == SearchLanguageFilter.ALL) {
            filteredByFormat
        } else {
            filteredByFormat.filter { it.matchesLanguage(effectiveLangFilter) }
        }

        // Sort: exact episode -> language priority match -> highest SEEDERS first -> non-pack -> quality
        filteredByLang
            .distinctBy { r ->
                if (r.infoHash.isNotBlank()) "${r.infoHash}:${r.fileIdx ?: -1}" else r.magnetUri
            }
            .sortedWith(
                compareByDescending<TorrentResult> { if (hasTargetEpisode) it.isExactEpisodeMatch else false }
                    .thenByDescending {
                        when (effectiveLangFilter) {
                            SearchLanguageFilter.ALL -> it.hasPortuguese
                            else -> it.matchesLanguage(effectiveLangFilter)
                        }
                    }
                    .thenByDescending { if (effectiveLangFilter == SearchLanguageFilter.PT || effectiveLangFilter == SearchLanguageFilter.ALL) it.hasExplicitAudioPt else false }
                    .thenByDescending { !it.isWebSource }
                    .thenByDescending { it.seeders }
                    .thenByDescending { !it.isSeasonPack }
                    .thenByDescending { qualityScore(it.quality) }
            )
            .take(80)
    }

    private fun searchTorrentio(
        query: String,
        imdbId: String,
        isSeries: Boolean,
        season: Int?,
        episode: Int?,
        prioritizePt: Boolean,
    ): List<TorrentResult> {
        if (!imdbId.startsWith("tt")) return emptyList()
        val prefix = if (prioritizePt) "https://torrentio.strem.fun/language=portuguese" else "https://torrentio.strem.fun"
        val endpoint = when {
            isSeries && season != null && episode != null ->
                "$prefix/stream/series/$imdbId:$season:$episode.json"
            !isSeries ->
                "$prefix/stream/movie/$imdbId.json"
            else -> return emptyList()
        }
        return runCatching {
            val req = Request.Builder()
                .url(endpoint)
                .header("User-Agent", "BRPlay/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string().orEmpty()
                val parsed = json.decodeFromString(TorrentioResponse.serializer(), body)
                parsed.streams.mapNotNull { st ->
                    if (st.infoHash.isBlank()) return@mapNotNull null
                    val lines = st.title.lines().map { it.trim() }.filter { it.isNotBlank() }
                    val firstLine = lines.firstOrNull().orEmpty().ifBlank { query }
                    // Find exact episode file line (line 2 when not stats/flags)
                    val fileLine = lines.drop(1).firstOrNull { line ->
                        !line.startsWith("👤") &&
                            !line.startsWith("💾") &&
                            !line.startsWith("⚙️") &&
                            (Regex("(?i)\\.(mkv|mp4|avi|webm|mov|m4v)$").containsMatchIn(line) ||
                                Regex("(?i)(s\\d{1,2}e\\d{1,3}|\\s-\\s*\\d{1,3}\\b)").containsMatchIn(line))
                    }.orEmpty()
                    // Last line that holds flags or Dubbed / Multi Audio / Multi Subs / Dual Audio
                    val langLine = lines.lastOrNull { line ->
                        line != firstLine &&
                            !line.startsWith("👤") &&
                            !line.startsWith("💾") &&
                            (line.contains("Dubbed", true) ||
                                line.contains("Dual Audio", true) ||
                                line.contains("Multi Audio", true) ||
                                line.contains("Multi Subs", true) ||
                                Regex("[\\uD83C][\\uDDE6-\\uDDFF]").containsMatchIn(line))
                    }.orEmpty()
                    val indexer = parseIndexer(st.title)
                    val combined = "${st.name}\n${st.title}"
                    val sourceTag = st.name.lineSequence().firstOrNull()?.trim().orEmpty().ifBlank { "Torrentio" }
                    val res = buildEpisodeAwareResult(
                        rawTitle = firstLine,
                        sourceName = sourceTag,
                        magnetUri = buildMagnet(st.infoHash, fileLine.ifBlank { firstLine }, st.fileIdx, fileLine),
                        infoHash = st.infoHash,
                        size = parseSize(st.title),
                        seeders = parseSeeders(st.title),
                        fullText = combined,
                        season = season,
                        episode = episode,
                        fileName = fileLine,
                        fileIdx = st.fileIdx,
                        indexer = indexer,
                        langLine = langLine,
                    )
                    // Torrentio's series endpoint targets this exact S:E specifically when fileIdx or fileLine is present
                    if (isSeries && season != null && episode != null && (res.fileIdx != null || fileLine.isNotBlank())) {
                        val fileEval = if (fileLine.isNotBlank()) evaluateEpisodeMatch(fileLine, season, episode) else null
                        if (fileEval == null || !fileEval.isWrongEpisode) {
                            res.copy(isExactEpisodeMatch = true)
                        } else {
                            res
                        }
                    } else {
                        res
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun searchAnimeTosho(query: String, season: Int?, episode: Int?): List<TorrentResult> {
        return runCatching {
            val enc = URLEncoder.encode(query, "UTF-8")
            val req = Request.Builder()
                .url("https://feed.animetosho.org/json?q=$enc&only_tor=0")
                .header("User-Agent", "BRPlay/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string().orEmpty()
                val arr: JsonArray = json.parseToJsonElement(body).jsonArray
                arr.take(18).mapNotNull { el ->
                    val obj: JsonObject = el.jsonObject
                    val title = obj["title"]?.jsonPrimitive?.content.orEmpty()
                    val magnet = obj["magnet_uri"]?.jsonPrimitive?.content.orEmpty()
                    val hash = obj["info_hash"]?.jsonPrimitive?.content.orEmpty()
                    if (title.isBlank() || (magnet.isBlank() && hash.isBlank())) return@mapNotNull null
                    val sizeBytes = obj["total_size"]?.jsonPrimitive?.longOrNull ?: 0L
                    val seeds = obj["seeders"]?.jsonPrimitive?.intOrNull ?: 0
                    val finalMagnet = magnet.ifBlank { buildMagnet(hash, title) }
                    buildEpisodeAwareResult(
                        rawTitle = title,
                        sourceName = "AnimeTosho",
                        magnetUri = finalMagnet,
                        infoHash = hash,
                        size = formatBytes(sizeBytes),
                        seeders = seeds,
                        fullText = title,
                        season = season,
                        episode = episode,
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun searchApibay(query: String, season: Int?, episode: Int?): List<TorrentResult> {
        return runCatching {
            val enc = URLEncoder.encode(query, "UTF-8")
            val req = Request.Builder()
                .url("https://apibay.org/q.php?q=$enc&cat=200")
                .header("User-Agent", "BRPlay/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string().orEmpty()
                val items = json.decodeFromString(ListSerializer(ApibayItem.serializer()), body)
                items.take(18).mapNotNull { it ->
                    val hash = it.info_hash.trim()
                    if (hash.isBlank() || hash.all { c -> c == '0' } || it.name.equals("No results returned", true)) {
                        return@mapNotNull null
                    }
                    val sizeBytes = it.size.toLongOrNull() ?: 0L
                    val seeds = it.seeders.toIntOrNull() ?: 0
                    buildEpisodeAwareResult(
                        rawTitle = it.name,
                        sourceName = "TPB",
                        magnetUri = buildMagnet(hash, it.name),
                        infoHash = hash,
                        size = formatBytes(sizeBytes),
                        seeders = seeds,
                        fullText = it.name,
                        season = season,
                        episode = episode,
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun searchYts(query: String, imdbId: String): List<TorrentResult> {
        val term = if (imdbId.startsWith("tt")) imdbId else query
        return runCatching {
            val enc = URLEncoder.encode(term, "UTF-8")
            val req = Request.Builder()
                .url("https://yts.mx/api/v2/list_movies.json?query_term=$enc&limit=10")
                .header("User-Agent", "BRPlay/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val body = resp.body?.string().orEmpty()
                val parsed = json.decodeFromString(YtsResponse.serializer(), body)
                parsed.data?.movies.orEmpty().flatMap { movie ->
                    movie.torrents.mapNotNull { t ->
                        if (t.hash.isBlank()) return@mapNotNull null
                        val display = "${movie.title} (${movie.year}) [${t.quality} ${t.type}]"
                        buildEpisodeAwareResult(
                            rawTitle = display,
                            sourceName = "YTS",
                            magnetUri = buildMagnet(t.hash, display),
                            infoHash = t.hash,
                            size = t.size,
                            seeders = t.seeds,
                            fullText = display,
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Searches Internet Archive for direct public MP4/MKV/WEBM video items.
     */
    private fun searchArchiveOrgDirectVideos(query: String, season: Int?, episode: Int?): List<TorrentResult> {
        return runCatching {
            val safeQ = query.replace("\"", "").trim()
            val lucene = "title:($safeQ) AND mediatype:movies"
            val enc = URLEncoder.encode(lucene, "UTF-8")
            val req = Request.Builder()
                .url("https://archive.org/advancedsearch.php?q=$enc&fl[]=identifier,title,item_size,language&rows=6&output=json")
                .header("User-Agent", "BRPlay/2.0")
                .build()
            val items = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val docs = root["response"]?.jsonObject?.get("docs")?.jsonArray ?: return emptyList()
                docs.mapNotNull { el ->
                    val obj = el.jsonObject
                    val id = obj["identifier"]?.jsonPrimitive?.content.orEmpty()
                    val title = obj["title"]?.jsonPrimitive?.content.orEmpty()
                    val size = obj["item_size"]?.jsonPrimitive?.longOrNull ?: 0L
                    if (id.isBlank() || title.isBlank()) null else Triple(id, title, size)
                }
            }
            items.mapNotNull { (id, title, itemSize) ->
                runCatching {
                    val metaReq = Request.Builder()
                        .url("https://archive.org/metadata/$id/files")
                        .header("User-Agent", "BRPlay/2.0")
                        .build()
                    client.newCall(metaReq).execute().use { resp ->
                        if (!resp.isSuccessful) return@use null
                        val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                        val files = root["result"]?.jsonArray ?: return@use null
                        val videoFile = files.firstOrNull { fe ->
                            val name = fe.jsonObject["name"]?.jsonPrimitive?.content.orEmpty().lowercase()
                            name.endsWith(".mp4") || name.endsWith(".mkv") || name.endsWith(".webm")
                        }?.jsonObject ?: return@use null
                        val fname = videoFile["name"]?.jsonPrimitive?.content.orEmpty()
                        val fsize = videoFile["size"]?.jsonPrimitive?.content?.toLongOrNull() ?: itemSize
                        val encName = URLEncoder.encode(fname, "UTF-8").replace("+", "%20")
                        val directUrl = "https://archive.org/download/$id/$encName"
                        val fmt = detectFormatFromText(fname)
                        buildEpisodeAwareResult(
                            rawTitle = "$title — $fname",
                            sourceName = "Archive.org",
                            magnetUri = directUrl,
                            infoHash = "",
                            size = formatBytes(fsize),
                            seeders = 100,
                            fullText = "$title $fname",
                            formatOverride = fmt,
                            season = season,
                            episode = episode,
                        )
                    }
                }.getOrNull()
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Knaben public JSON API — aggregates 1337x, TPB, Nyaa, SubsPlease, RARBG with seeders & sizes.
     */
    private fun searchKnaben(query: String, season: Int?, episode: Int?): List<TorrentResult> {
        return runCatching {
            val escaped = query.replace("\\", "\\\\").replace("\"", "\\\"")
            val payload = """{"search_field":"title","query":"$escaped","order_by":"seeders","order_direction":"desc","from":0,"size":20,"hide_unsafe":true,"hide_xxx":true}"""
            val bodyReq = payload.toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder()
                .url("https://api.knaben.org/v1")
                .header("User-Agent", "BRPlay/2.0")
                .post(bodyReq)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val hits = root["hits"]?.jsonArray ?: return emptyList()
                hits.mapNotNull { el ->
                    val obj = el.jsonObject
                    val title = obj["title"]?.jsonPrimitive?.content.orEmpty()
                    val magnet = obj["magnetUrl"]?.jsonPrimitive?.content.orEmpty()
                    val hash = obj["hash"]?.jsonPrimitive?.content.orEmpty()
                    if (title.isBlank() || (magnet.isBlank() && hash.isBlank())) return@mapNotNull null
                    val seeds = obj["seeders"]?.jsonPrimitive?.intOrNull ?: 0
                    val bytes = obj["bytes"]?.jsonPrimitive?.longOrNull ?: 0L
                    val origin = obj["tracker"]?.jsonPrimitive?.content.orEmpty().ifBlank { "Knaben" }
                    val finalMagnet = magnet.ifBlank { buildMagnet(hash, title) }
                    buildEpisodeAwareResult(
                        rawTitle = title,
                        sourceName = "Knaben",
                        magnetUri = finalMagnet,
                        infoHash = hash,
                        size = formatBytes(bytes),
                        seeders = seeds,
                        fullText = "$title $origin",
                        season = season,
                        episode = episode,
                        indexer = origin,
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Nyaa.si RSS feed — top public source for anime, cartoons, and dual-audio releases.
     */
    private fun searchNyaaRss(query: String, season: Int?, episode: Int?): List<TorrentResult> {
        return runCatching {
            val enc = URLEncoder.encode(query, "UTF-8")
            val req = Request.Builder()
                .url("https://nyaa.si/?page=rss&q=$enc&c=1_0&f=0&s=seeders&o=desc")
                .header("User-Agent", "BRPlay/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val xml = resp.body?.string().orEmpty()
                val itemRegex = Regex("<item>([\\s\\S]*?)</item>")
                val titleRegex = Regex("<title>(?:<!\\[CDATA\\[)?([\\s\\S]*?)(?:\\]\\]>)?</title>")
                val hashRegex = Regex("<nyaa:infoHash>([A-Fa-f0-9]+)</nyaa:infoHash>")
                val seedRegex = Regex("<nyaa:seeders>(\\d+)</nyaa:seeders>")
                val sizeRegex = Regex("<nyaa:size>([^<]+)</nyaa:size>")

                itemRegex.findAll(xml).take(18).mapNotNull { m ->
                    val block = m.groupValues[1]
                    val title = titleRegex.find(block)?.groupValues?.getOrNull(1)
                        ?.replace("&amp;", "&")
                        ?.replace("&lt;", "<")
                        ?.replace("&gt;", ">")
                        ?.replace("&quot;", "\"")
                        ?.trim().orEmpty()
                    val hash = hashRegex.find(block)?.groupValues?.getOrNull(1).orEmpty()
                    if (title.isBlank() || hash.isBlank()) return@mapNotNull null
                    val seeds = seedRegex.find(block)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
                    val size = sizeRegex.find(block)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                    buildEpisodeAwareResult(
                        rawTitle = title,
                        sourceName = "Nyaa.si",
                        magnetUri = buildMagnet(hash, title),
                        infoHash = hash,
                        size = size,
                        seeders = seeds,
                        fullText = title,
                        season = season,
                        episode = episode,
                        indexer = "Nyaa.si",
                    )
                }.toList()
            }
        }.getOrDefault(emptyList())
    }

    /**
     * EZTV public API — high-seed TV series and animated series by IMDb ID.
     */
    private fun searchEztv(imdbId: String, season: Int?, episode: Int?): List<TorrentResult> {
        val numericId = imdbId.removePrefix("tt").trim()
        if (numericId.isBlank() || !numericId.all { it.isDigit() }) return emptyList()
        return runCatching {
            val req = Request.Builder()
                .url("https://eztv.re/api/get-torrents?imdb_id=$numericId&limit=50")
                .header("User-Agent", "BRPlay/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val torrents = root["torrents"]?.jsonArray ?: return emptyList()
                torrents.mapNotNull { el ->
                    val obj = el.jsonObject
                    val title = obj["title"]?.jsonPrimitive?.content.orEmpty()
                    val magnet = obj["magnet_url"]?.jsonPrimitive?.content.orEmpty()
                    val hash = obj["hash"]?.jsonPrimitive?.content.orEmpty()
                    if (title.isBlank() || (magnet.isBlank() && hash.isBlank())) return@mapNotNull null
                    val seeds = obj["seeds"]?.jsonPrimitive?.intOrNull ?: 0
                    val bytes = obj["size_bytes"]?.jsonPrimitive?.content?.toLongOrNull() ?: 0L
                    val epSeason = obj["season"]?.jsonPrimitive?.content?.toIntOrNull()
                    val epNum = obj["episode"]?.jsonPrimitive?.content?.toIntOrNull()
                    if (season != null && episode != null && epSeason != null && epNum != null) {
                        if (epSeason != season || epNum != episode) return@mapNotNull null
                    }
                    buildEpisodeAwareResult(
                        rawTitle = title,
                        sourceName = "EZTV",
                        magnetUri = magnet.ifBlank { buildMagnet(hash, title) },
                        infoHash = hash,
                        size = formatBytes(bytes),
                        seeders = seeds,
                        fullText = title,
                        season = season,
                        episode = episode,
                        indexer = "EZTV",
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * SolidTorrents public JSON API — fast broad movie/series/anime index with seeds & sizes.
     */
    private fun searchSolidTorrents(query: String, season: Int?, episode: Int?): List<TorrentResult> {
        return runCatching {
            val enc = URLEncoder.encode(query, "UTF-8")
            val req = Request.Builder()
                .url("https://solidtorrents.to/api/v1/search?q=$enc&category=video&sort=seeders")
                .header("User-Agent", "BRPlay/2.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return emptyList()
                val root = json.parseToJsonElement(resp.body?.string().orEmpty()).jsonObject
                val arr = root["results"]?.jsonArray ?: return emptyList()
                arr.take(15).mapNotNull { el ->
                    val obj = el.jsonObject
                    val title = obj["title"]?.jsonPrimitive?.content.orEmpty()
                    val magnet = obj["magnet"]?.jsonPrimitive?.content.orEmpty()
                    val hash = obj["infohash"]?.jsonPrimitive?.content.orEmpty()
                    if (title.isBlank() || (magnet.isBlank() && hash.isBlank())) return@mapNotNull null
                    val seeds = obj["swarm"]?.jsonObject?.get("seeders")?.jsonPrimitive?.intOrNull ?: 0
                    val bytes = obj["size"]?.jsonPrimitive?.longOrNull ?: 0L
                    buildEpisodeAwareResult(
                        rawTitle = title,
                        sourceName = "SolidTorrents",
                        magnetUri = magnet.ifBlank { buildMagnet(hash, title) },
                        infoHash = hash,
                        size = formatBytes(bytes),
                        seeders = seeds,
                        fullText = title,
                        season = season,
                        episode = episode,
                        indexer = "SolidTorrents",
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Generic public Stremio addon fallback (e.g. Comet) supporting both magnet streams & direct URLs.
     */
    private fun searchStremioAddon(
        baseUrl: String,
        sourceName: String,
        imdbId: String,
        isSeries: Boolean,
        season: Int?,
        episode: Int?,
        query: String,
    ): List<TorrentResult> {
        val endpoint = when {
            isSeries && season != null && episode != null ->
                "$baseUrl/stream/series/$imdbId:$season:$episode.json"
            !isSeries ->
                "$baseUrl/stream/movie/$imdbId.json"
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
                val streams = root["streams"]?.jsonArray ?: return emptyList()
                streams.take(20).mapNotNull { el ->
                    val obj = el.jsonObject
                    val hash = obj["infoHash"]?.jsonPrimitive?.content.orEmpty()
                    val directUrl = obj["url"]?.jsonPrimitive?.content.orEmpty()
                    if (hash.isBlank() && directUrl.isBlank()) return@mapNotNull null
                    val name = obj["name"]?.jsonPrimitive?.content.orEmpty()
                    val title = obj["title"]?.jsonPrimitive?.content
                        ?: obj["description"]?.jsonPrimitive?.content.orEmpty()
                    val firstLine = title.lines().firstOrNull { it.isNotBlank() }?.trim().orEmpty().ifBlank { query }
                    val fileIdx = obj["fileIdx"]?.jsonPrimitive?.intOrNull
                    val finalUri = if (hash.isNotBlank()) buildMagnet(hash, firstLine, fileIdx) else directUrl
                    val fmtOverride = if (hash.isBlank() && directUrl.startsWith("http")) {
                        WebStreamExtractor.detectFormat(directUrl)
                    } else null
                    buildEpisodeAwareResult(
                        rawTitle = firstLine,
                        sourceName = name.lineSequence().firstOrNull()?.trim().orEmpty().ifBlank { sourceName },
                        magnetUri = finalUri,
                        infoHash = hash,
                        size = parseSize(title),
                        seeders = parseSeeders(title),
                        fullText = "$name\n$title",
                        formatOverride = fmtOverride,
                        season = season,
                        episode = episode,
                        fileIdx = fileIdx,
                        indexer = parseIndexer(title).ifBlank { sourceName },
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Discovers direct PT-BR dubbed & EN HD streams across Brazilian and international sites:
     * aniture-pt.com.br, animesdigital.org, animefire.plus, animesonlinecc.to, goanimes.net,
     * betteranime.net, redecanais, wcoflix.tv, and vidsrc.cc.
     *
     * Proactively runs WebStreamExtractor on top episode URLs so REAL .mp4 / .m3u8 links surface
     * immediately as MP4/M3U8 direct streams instead of raw webpages!
     */
    private suspend fun searchExternalStreamingSites(
        query: String,
        imdbId: String,
        isSeries: Boolean,
        season: Int?,
        episode: Int?,
    ): List<TorrentResult> {
        val slug = WebStreamExtractor.buildSlug(query)
        val enc = WebStreamExtractor.urlEncode(query)
        val sNum = season ?: 1
        val eNum = episode
        val ePad = eNum?.let { String.format(Locale.US, "%02d", it) }

        data class SiteCandidate(
            val label: String,
            val url: String,
            val source: String,
            val domain: String,
            val quality: String,
            val isPt: Boolean,
            val isExactEp: Boolean,
            val tryExtract: Boolean,
            val searchPageUrl: String? = null,
        )

        val candidates = mutableListOf<SiteCandidate>()
        if (query.isNotBlank()) {
            // 1. Aniture-PT (PT-BR Dublado)
            val anitureUrl = if (isSeries && ePad != null && slug.isNotBlank()) {
                "https://aniture-pt.com.br/episodios/${slug}-${sNum}x${ePad}-dublado-online/"
            } else {
                "https://aniture-pt.com.br/?s=$enc"
            }
            candidates += SiteCandidate(
                label = if (isSeries && ePad != null) "$query ${sNum}x${ePad} Dublado (Aniture-PT)" else "$query Dublado (Aniture-PT)",
                url = anitureUrl,
                source = "Aniture-PT",
                domain = "aniture-pt.com.br",
                quality = "HD",
                isPt = true,
                isExactEp = isSeries && ePad != null,
                tryExtract = true,
                searchPageUrl = if (isSeries && ePad != null) null else "https://aniture-pt.com.br/?s=$enc",
            )

            // 2. AnimesDigital (PT-BR Dublado / Legendado)
            candidates += SiteCandidate(
                label = "$query Dublado / Leg. (AnimesDigital)",
                url = "https://animesdigital.org/?s=$enc",
                source = "AnimesDigital",
                domain = "animesdigital.org",
                quality = "HD",
                isPt = true,
                isExactEp = false,
                tryExtract = true,
                searchPageUrl = "https://animesdigital.org/?s=$enc",
            )

            // 3. AnimeFire (PT-BR)
            val animeFireUrl = if (isSeries && eNum != null && slug.isNotBlank()) {
                "https://animefire.plus/animes/${slug}-dublado/$eNum"
            } else {
                "https://animefire.plus/pesquisar/$slug"
            }
            candidates += SiteCandidate(
                label = if (isSeries && eNum != null) "$query Ep $eNum Dublado (AnimeFire)" else "$query (AnimeFire PT-BR)",
                url = animeFireUrl,
                source = "AnimeFire",
                domain = "animefire.plus",
                quality = "HD",
                isPt = true,
                isExactEp = isSeries && eNum != null,
                tryExtract = true,
                searchPageUrl = "https://animefire.plus/pesquisar/$slug",
            )

            // 4. AnimesOnlineCC (PT-BR)
            val aoccUrl = if (isSeries && eNum != null && slug.isNotBlank()) {
                "https://animesonlinecc.to/episodio/${slug}-episodio-$eNum/"
            } else {
                "https://animesonlinecc.to/?s=$enc"
            }
            candidates += SiteCandidate(
                label = if (isSeries && eNum != null) "$query Ep $eNum (AnimesOnlineCC)" else "$query (AnimesOnlineCC PT-BR)",
                url = aoccUrl,
                source = "AnimesOnlineCC",
                domain = "animesonlinecc.to",
                quality = "HD",
                isPt = true,
                isExactEp = isSeries && eNum != null,
                tryExtract = true,
                searchPageUrl = "https://animesonlinecc.to/?s=$enc",
            )

            // 5. GoAnimes (PT-BR)
            candidates += SiteCandidate(
                label = "$query (GoAnimes PT-BR)",
                url = "https://goanimes.net/?s=$enc",
                source = "GoAnimes",
                domain = "goanimes.net",
                quality = "HD",
                isPt = true,
                isExactEp = false,
                tryExtract = true,
                searchPageUrl = "https://goanimes.net/?s=$enc",
            )

            // 6. BetterAnime (PT-BR)
            candidates += SiteCandidate(
                label = "$query (BetterAnime PT-BR)",
                url = "https://betteranime.net/pesquisa?titulo=$enc",
                source = "BetterAnime",
                domain = "betteranime.net",
                quality = "FHD",
                isPt = true,
                isExactEp = false,
                tryExtract = false,
            )

            // 7. RedeCanais (PT-BR Movies/Series/Cartoons)
            candidates += SiteCandidate(
                label = "$query Dublado (RedeCanais)",
                url = "https://redecanais.ps/search.php?keywords=$enc",
                source = "RedeCanais",
                domain = "redecanais.ps",
                quality = "HD",
                isPt = true,
                isExactEp = false,
                tryExtract = false,
            )

            // 8. WCOFlix (HD English — ideal pairing with external PT-BR audio!)
            val wcoUrl = if (slug.isNotBlank()) {
                "https://www.wcoflix.tv/anime/$slug/?season=all"
            } else {
                "https://www.wcoflix.tv/search"
            }
            candidates += SiteCandidate(
                label = "$query (HD Inglês — WCOFlix)",
                url = wcoUrl,
                source = "WCOFlix",
                domain = "wcoflix.tv",
                quality = "FHD",
                isPt = false,
                isExactEp = false,
                tryExtract = true,
            )
        }

        // 9. VidSrc (EN/Multi HD movies & series by IMDb ID)
        if (imdbId.startsWith("tt")) {
            val vidSrcUrl = if (isSeries && eNum != null) {
                "https://vidsrc.cc/v2/embed/tv/$imdbId/$sNum/$eNum"
            } else {
                "https://vidsrc.cc/v2/embed/movie/$imdbId"
            }
            candidates += SiteCandidate(
                label = if (isSeries && eNum != null) "${query.ifBlank { imdbId }} T${sNum}E${eNum} (VidSrc HD)" else "${query.ifBlank { imdbId }} (VidSrc HD)",
                url = vidSrcUrl,
                source = "VidSrc",
                domain = "vidsrc.cc",
                quality = "FHD",
                isPt = false,
                isExactEp = isSeries && eNum != null,
                tryExtract = false,
            )
        }

        // Probe top sites in parallel for REAL extracted .mp4 / .m3u8 URLs!
        return coroutineScope {
            candidates.map { c ->
                async {
                    val out = mutableListOf<TorrentResult>()
                    var extractedStream: ExtractedStream? = null

                    if (c.tryExtract) {
                        // First try direct URL extraction
                        extractedStream = runCatching {
                            WebStreamExtractor.extractPlayableUrl(c.url, maxDepth = 1)
                        }.getOrNull()

                        // If it was a search page and nothing found yet, follow top episode page
                        if (extractedStream == null && c.searchPageUrl != null) {
                            val epPages = runCatching {
                                WebStreamExtractor.discoverEpisodePages(c.searchPageUrl, query, season, episode, limit = 2)
                            }.getOrDefault(emptyList())
                            for (epPage in epPages) {
                                extractedStream = runCatching {
                                    WebStreamExtractor.extractPlayableUrl(epPage, maxDepth = 1)
                                }.getOrNull()
                                if (extractedStream != null) break
                            }
                        }
                    }

                    val langs = if (c.isPt) listOf("🇧🇷 Português (BR)") else listOf("🇬🇧 Inglês")
                    if (extractedStream != null) {
                        out += TorrentResult(
                            title = "${c.label} [Link Direto ${extractedStream.format}]",
                            quality = c.quality,
                            size = "Stream ${extractedStream.format}",
                            seeders = 90,
                            source = c.source,
                            magnetUri = extractedStream.url,
                            format = extractedStream.format,
                            indexer = c.domain,
                            allLanguages = langs,
                            audioLanguages = langs,
                            isDubbedTag = c.isPt,
                            hasExplicitAudioPt = c.isPt,
                            isExactEpisodeMatch = c.isExactEp,
                        )
                    } else {
                        // Fallback WEB page marker — Admin will auto-extract or launch StreamSnifferSheet (NEVER saved to magnetUri!)
                        out += TorrentResult(
                            title = c.label,
                            quality = c.quality,
                            size = "Extrair link",
                            seeders = 35,
                            source = c.source,
                            magnetUri = c.url,
                            format = "WEB",
                            indexer = c.domain,
                            allLanguages = langs,
                            audioLanguages = langs,
                            isDubbedTag = c.isPt,
                            hasExplicitAudioPt = c.isPt,
                            isExactEpisodeMatch = c.isExactEp,
                        )
                    }
                    out
                }
            }.awaitAll().flatten()
        }
    }
}
