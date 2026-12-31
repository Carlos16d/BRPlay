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
import okhttp3.OkHttpClient
import okhttp3.Request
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
        formatFilter: String = "all", // "all", "torrent", "direct", "pt"
    ): List<TorrentResult> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        val cleanImdb = imdbId.trim()
        val isSeries = mediaType.equals("tv", ignoreCase = true) || (season != null && episode != null)
        val hasTargetEpisode = isSeries && season != null && episode != null

        val sPad = season?.let { String.format(Locale.US, "%02d", it) }
        val ePad = episode?.let { String.format(Locale.US, "%02d", it) }

        val collected = coroutineScope {
            val jobs = listOf(
                // 1A. Torrentio with language=portuguese (EXACT Stremio PT-BR / PT ordering + flags + fileIdx!)
                async {
                    searchTorrentio(cleanQuery, cleanImdb, isSeries, season, episode, prioritizePt = true)
                },
                // 1B. Torrentio default (broad high-seed coverage when browsing "Todos")
                async {
                    searchTorrentio(cleanQuery, cleanImdb, isSeries, season, episode, prioritizePt = false)
                },
                // 2. AnimeTosho (exact anime episode magnets, sizes, seeds)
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
                // 3. Apibay / TPB (broad movie / series / PT-BR dubbed coverage)
                async {
                    if (cleanQuery.isNotBlank()) {
                        val queries = if (hasTargetEpisode) {
                            listOf("$cleanQuery S${sPad}E${ePad}", "$cleanQuery ${season}x${ePad}")
                        } else {
                            listOf(cleanQuery, "$cleanQuery dublado")
                        }
                        queries.flatMap { searchApibay(it, season, episode) }
                    } else emptyList()
                },
                // 4. YTS public API (movies)
                async {
                    if (!isSeries && (cleanImdb.startsWith("tt") || cleanQuery.isNotBlank())) {
                        searchYts(cleanQuery, cleanImdb)
                    } else emptyList()
                },
                // 5. Internet Archive (direct MP4 / MKV / WEBM video links)
                async {
                    if (cleanQuery.isNotBlank()) {
                        val q = if (hasTargetEpisode) "$cleanQuery S${sPad}E${ePad}" else cleanQuery
                        searchArchiveOrgDirectVideos(q, season, episode)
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
            "torrent" -> filteredByEpisode.filter { !it.isDirectVideo }
            "direct" -> filteredByEpisode.filter { it.isDirectVideo }
            "pt" -> filteredByEpisode.filter { it.hasPortuguese }
            else -> filteredByEpisode
        }

        filteredByFormat
            .distinctBy { r ->
                if (r.infoHash.isNotBlank()) "${r.infoHash}:${r.fileIdx ?: -1}" else r.magnetUri
            }
            .sortedWith(
                compareByDescending<TorrentResult> { it.hasPortuguese }
                    .thenByDescending { it.hasExplicitAudioPt }
                    .thenByDescending { it.isExactEpisodeMatch }
                    .thenByDescending { !it.isSeasonPack }
                    .thenByDescending { qualityScore(it.quality) }
                    .thenByDescending { it.seeders }
            )
            .take(60)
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
}
