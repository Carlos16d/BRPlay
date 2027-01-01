package com.example.mynative.brplay.data

import kotlinx.serialization.Serializable

@Serializable
enum class ThemeMode(val label: String, val desc: String) {
    BLACK("Preto", "OLED profundo"),
    LIGHT("Branco", "Claro estilo iOS"),
    MIDNIGHT("Azul Noturno", "Azul quase preto"),
}

@Serializable
data class Episode(
    val number: Int = 1,
    val title: String = "",
    val duration: String = "",
    val coverUrl: String = "",
    val videoUrls: List<String> = emptyList(),
    val audioUrls: List<String> = emptyList(),
    val subtitleUrls: List<String> = emptyList(),
    val torrentUrl: String? = null,
    val magnetUri: String? = null,
    val season: Int = 1,
    val description: String = "",
    val resolution: String = "FHD",
    val isDubbed: Boolean = false,
    val isSubtitled: Boolean = false,
    val externalAudioUrl: String = "",
    val audioOffsetMs: Long = 0L,
)

@Serializable
data class Movie(
    val id: String? = null,
    val tmdbId: Long? = null,
    val mediaType: String = "movie", // "movie" or "tv"
    val title: String = "",
    val imageUrl: String = "",
    val logoUrl: String = "",
    val backdropUrl: String = "",
    val trailerUrl: String = "",
    val videoUrls: List<String> = emptyList(),
    val audioUrls: List<String> = emptyList(),
    val subtitleUrls: List<String> = emptyList(),
    val genre: String = "",
    val rating: String = "",
    val year: String = "",
    val description: String = "",
    val episodes: List<Episode> = emptyList(),
    val isFavorite: Boolean = false,
    val torrentUrl: String? = null,
    val magnetUri: String? = null,
    val alternativeNames: List<String> = emptyList(),
    val cast: List<String> = emptyList(),
    val country: String = "",
    val resolution: String = "FHD",
    val isDubbed: Boolean = false,
    val isSubtitled: Boolean = false,
    val isNew: Boolean = false,
    val hasNewEpisodes: Boolean = false,
    val dubbingAdded: Boolean = false,
    val section: String = "Em Alta",
    val pageName: String = "Home", // Primary destination page
    val visibleIn: List<String> = emptyList(), // Extra pages where this title also appears
    val logoPosition: String = "bottom_center", // top_left, top_center, center, bottom_left, bottom_center
    val imdbId: String = "",
    val externalAudioUrl: String = "",
    val audioOffsetMs: Long = 0L,
)

@Serializable
enum class SearchLanguageFilter(val id: String, val label: String) {
    ALL("all", "Todos"),
    PT("pt", "Português (BR)"),
    EN("en", "Inglês"),
    JA("ja", "Japonês"),
    KO("ko", "Coreano"),
    ES("es", "Espanhol"),
    MULTI("multi", "Dual / Multi"),
}

data class PlayRequest(
    val url: String,
    val title: String,
    val isTrailer: Boolean = false,
    val externalAudioUrl: String = "",
    val audioOffsetMs: Long = 0L,
    val subtitleUrls: List<String> = emptyList(),
)

fun Movie.isVisibleOnPage(target: String): Boolean =
    pageName.equals(target, ignoreCase = true) ||
        visibleIn.any { it.equals(target, ignoreCase = true) }

fun Movie.allTargetPages(): List<String> =
    (listOf(pageName.ifBlank { "Home" }) + visibleIn).distinctBy { it.lowercase() }

@Serializable
data class Banner(
    val title: String = "",
    val subtitle: String = "",
    val trailerUrl: String = "",
    val imageUrl: String = "",
    val genre: String = "",
    val logoUrl: String = "",
    val logoPosition: String = "bottom_center",
)

data class LogoPositionOption(val id: String, val label: String)

val LOGO_POSITIONS = listOf(
    LogoPositionOption("top_left", "Topo Esq."),
    LogoPositionOption("top_center", "Topo Centro"),
    LogoPositionOption("center", "Centro"),
    LogoPositionOption("bottom_left", "Base Esq."),
    LogoPositionOption("bottom_center", "Base Centro"),
)

fun logoPositionLabel(id: String): String =
    LOGO_POSITIONS.firstOrNull { it.id == id }?.label ?: "Base Centro"

@Serializable
data class Carousel(val name: String, val movies: List<Movie> = emptyList())

@Serializable
data class PageDef(
    val name: String,
    val carousels: List<String> = emptyList(),
    val isFixed: Boolean = false,
)

@Serializable
data class AppData(
    val banner: Banner = Banner(),
    val carousels: List<Carousel> = listOf(
        Carousel("Em Alta"),
        Carousel("Séries"),
        Carousel("Filmes"),
    ),
    val pages: List<PageDef> = defaultPages(),
    val lastUpdated: Long = 0L,
)

fun defaultPages(): List<PageDef> = listOf(
    PageDef("Home", listOf("Em Alta", "Populares", "Lançamentos"), isFixed = true),
    PageDef("Séries", listOf("Séries", "Em Alta"), isFixed = true),
    PageDef("Filmes", listOf("Filmes", "Em Alta"), isFixed = true),
    PageDef("Novidades", listOf("Em breve", "Todo mundo assistindo", "Top 10 Séries", "Top 10 Filmes"), isFixed = true),
)

@Serializable
data class Profile(
    val id: Long = 1,
    val name: String = "Lucas",
    val avatar: String = "🍿",
    val colorIndex: Int = 0,
    val pin: String? = null,
    val isKidsMode: Boolean = false,
    val audioLanguage: String = "pt-BR",
    val subtitleLanguage: String = "pt-BR",
    val isActive: Boolean = true,
)

data class TmdbPosterOption(
    val url: String,
    val lang: String, // "pt", "en", "es", "ja", or "none"
    val voteAverage: Double = 0.0,
)

data class TmdbMediaImages(
    val posters: List<TmdbPosterOption> = emptyList(),
    val logos: List<TmdbPosterOption> = emptyList(),
    val backdrops: List<TmdbPosterOption> = emptyList(),
)

data class TmdbVideoOption(
    val key: String,
    val name: String,
    val site: String,
    val type: String,
    val lang: String,
    val official: Boolean = false,
) {
    val youtubeUrl: String
        get() = when {
            site.equals("Vimeo", ignoreCase = true) -> "https://vimeo.com/$key"
            else -> "https://www.youtube.com/watch?v=$key"
        }

    val sourceLabel: String
        get() = when {
            site.equals("YouTube", ignoreCase = true) -> "YouTube"
            site.equals("Vimeo", ignoreCase = true) -> "Vimeo"
            else -> site.ifBlank { "Web" }
        }
}

data class MediaSourceInfo(
    val label: String,
    val domain: String,
    val format: String,
    val isYouTube: Boolean = false,
    val isDirectVideo: Boolean = false,
    val isTorrent: Boolean = false,
)

fun detectMediaSource(rawUrl: String): MediaSourceInfo {
    val trimmed = rawUrl.trim()
    val lower = trimmed.lowercase()
    if (lower.isBlank()) {
        return MediaSourceInfo("Sem fonte", "", "", false, false, false)
    }
    if (lower.startsWith("magnet:")) {
        return MediaSourceInfo("Magnet (P2P)", "magnet", "MAGNET", isTorrent = true)
    }
    if (lower.endsWith(".torrent") || ".torrent?" in lower) {
        val host = extractHost(trimmed)
        return MediaSourceInfo("Torrent", host, "TORRENT", isTorrent = true)
    }
    val host = extractHost(trimmed)
    return when {
        "youtube.com" in lower || "youtu.be" in lower || "youtube-nocookie.com" in lower ->
            MediaSourceInfo("YouTube", host.ifBlank { "youtube.com" }, "YOUTUBE", isYouTube = true)
        "vimeo.com" in lower ->
            MediaSourceInfo("Vimeo", host.ifBlank { "vimeo.com" }, "VIMEO")
        ".m3u8" in lower ->
            MediaSourceInfo("Stream HLS", host, "M3U8", isDirectVideo = true)
        ".mp4" in lower ->
            MediaSourceInfo("MP4 Direto", host, "MP4", isDirectVideo = true)
        ".mkv" in lower ->
            MediaSourceInfo("MKV Direto", host, "MKV", isDirectVideo = true)
        ".webm" in lower ->
            MediaSourceInfo("WebM Direto", host, "WEBM", isDirectVideo = true)
        ".mov" in lower ->
            MediaSourceInfo("MOV Direto", host, "MOV", isDirectVideo = true)
        ".avi" in lower ->
            MediaSourceInfo("AVI Direto", host, "AVI", isDirectVideo = true)
        "archive.org" in lower ->
            MediaSourceInfo("Archive.org", host.ifBlank { "archive.org" }, "VIDEO", isDirectVideo = true)
        else ->
            MediaSourceInfo(if (host.isNotBlank()) host else "Link Externo", host, "WEB")
    }
}

private fun extractHost(url: String): String = runCatching {
    val afterScheme = url.substringAfter("://", url)
    afterScheme.substringBefore("/").substringBefore("?").removePrefix("www.")
}.getOrDefault("")

fun detectFormatFromText(urlOrTitle: String): String {
    val u = urlOrTitle.lowercase()
    return when {
        u.startsWith("magnet:") -> "MAGNET"
        ".m3u8" in u || " hls" in u -> "M3U8"
        ".mkv" in u || " mkv" in u -> "MKV"
        ".mp4" in u || " mp4" in u -> "MP4"
        ".webm" in u || " webm" in u -> "WEBM"
        ".avi" in u || " avi" in u -> "AVI"
        ".torrent" in u -> "TORRENT"
        else -> "MAGNET"
    }
}

fun isPortugueseTag(lang: String): Boolean {
    val l = lang.lowercase()
    return "🇧🇷" in lang || "🇵🇹" in lang ||
        "portugu" in l || "pt-br" in l || "pt_br" in l || "pt-pt" in l ||
        l == "pt" || "brasil" in l || "brazil" in l || "dublado" in l || "nacional" in l
}

fun prioritizePortuguese(langs: List<String>): List<String> =
    langs.map { it.trim() }
        .filter { it.isNotBlank() }
        .distinctBy { it.lowercase() }
        .sortedBy { if (isPortugueseTag(it)) 0 else 1 }

/**
 * Exact country flag -> Portuguese display name mapping matching Stremio/Torrentio flags.
 */
private val FLAG_LANGUAGE_MAP = listOf(
    "🇧🇷" to "🇧🇷 Português (BR)",
    "🇵🇹" to "🇵🇹 Português",
    "🇬🇧" to "🇬🇧 Inglês",
    "🇺🇸" to "🇺🇸 Inglês",
    "🇯🇵" to "🇯🇵 Japonês",
    "🇪🇸" to "🇪🇸 Espanhol",
    "🇲🇽" to "🇲🇽 Espanhol (Lat.)",
    "🇫🇷" to "🇫🇷 Francês",
    "🇮🇹" to "🇮🇹 Italiano",
    "🇩🇪" to "🇩🇪 Alemão",
    "🇷🇺" to "🇷🇺 Russo",
    "🇨🇳" to "🇨🇳 Chinês",
    "🇰🇷" to "🇰🇷 Coreano",
    "🇵🇱" to "🇵🇱 Polonês",
    "🇳🇱" to "🇳🇱 Holandês",
    "🇨🇿" to "🇨🇿 Tcheco",
    "🇭🇺" to "🇭🇺 Húngaro",
    "🇷🇴" to "🇷🇴 Romeno",
    "🇬🇷" to "🇬🇷 Grego",
    "🇹🇷" to "🇹🇷 Turco",
    "🇸🇦" to "🇸🇦 Árabe",
    "🇮🇱" to "🇮🇱 Hebraico",
    "🇻🇳" to "🇻🇳 Vietnamita",
    "🇮🇩" to "🇮🇩 Indonésio",
    "🇲🇾" to "🇲🇾 Malaio",
    "🇹🇭" to "🇹🇭 Tailandês",
    "🇸🇪" to "🇸🇪 Sueco",
    "🇩🇰" to "🇩🇰 Dinamarquês",
    "🇳🇴" to "🇳🇴 Norueguês",
    "🇺🇦" to "🇺🇦 Ucraniano",
    "🇮🇳" to "🇮🇳 Hindi",
    "🇧🇬" to "🇧🇬 Búlgaro",
    "🇷🇸" to "🇷🇸 Sérvio",
    "🇭🇷" to "🇭🇷 Croata",
)

fun parseFlagLanguages(text: String): List<String> {
    val found = mutableListOf<String>()
    for ((flag, label) in FLAG_LANGUAGE_MAP) {
        if (flag in text) found += label
    }
    return prioritizePortuguese(found)
}

/**
 * Parses explicit audio and subtitle languages from release text/metadata.
 * CRITICAL: NEVER maps generic "Dual Audio" or "Multi Audio" to Portuguese!
 * Only genuine Portuguese markers (PT-BR, PT-PT, Português, Portuguese, Brasil,
 * Dublado, Nacional, 🇧🇷, 🇵🇹) produce a Portuguese tag.
 */
fun detectLanguagesFromText(text: String): Pair<List<String>, List<String>> {
    val low = text.lowercase()
    val audio = mutableListOf<String>()
    val subs = mutableListOf<String>()

    val ptBrExplicit = Regex("(?i)(pt[-_. ]?br|brazil|brasil|🇧🇷|bludv|comando|micoleaodublado|nacional)").containsMatchIn(text)
    val ptAnyExplicit = Regex("(?i)(pt[-_. ]?pt|portugu[eê]s|portuguese|\\bpor\\b|🇵🇹|dublado)").containsMatchIn(text)
    val hasEn = Regex("(?i)(\\beng\\b|english|ingl[eê]s|🇺🇸|🇬🇧)").containsMatchIn(text)
    val hasJp = Regex("(?i)(\\bjpn\\b|\\bjp\\b|japanese|japon[eê]s|🇯🇵)").containsMatchIn(text)
    val hasEs = Regex("(?i)(\\bspa\\b|spanish|espanhol|castellano|🇪🇸)").containsMatchIn(text)
    val hasLat = Regex("(?i)(\\blat\\b|latino|🇲🇽)").containsMatchIn(text)
    val hasFr = Regex("(?i)(\\bfre\\b|\\bfra\\b|french|franc[eê]s|🇫🇷)").containsMatchIn(text)
    val hasIt = Regex("(?i)(\\bita\\b|italian|italiano|🇮🇹)").containsMatchIn(text)
    val hasDe = Regex("(?i)(\\bger\\b|\\bdeu\\b|german|alem[aã]o|🇩🇪)").containsMatchIn(text)
    val hasRu = Regex("(?i)(\\brus\\b|russian|russo|🇷🇺)").containsMatchIn(text)
    val hasKo = Regex("(?i)(\\bkor\\b|korean|coreano|🇰🇷)").containsMatchIn(text)

    // Note: if only subtitle mentions pt (e.g. "multisubs:eng fre por spa"), do NOT mark audio as PT!
    val onlySubsMentionPor = Regex("(?i)multisubs?\\s*[:\\[]?[^\\]]*\\b(por|pt[-_. ]?br)\\b").containsMatchIn(text) &&
        !Regex("(?i)(dublado|nacional|pt[-_. ]?br\\s*\\+|\\+\\s*pt[-_. ]?br|audio[ ._-]*(pt|por)|micoleaodublado|bludv|comando)").containsMatchIn(text)

    if ((ptBrExplicit || ptAnyExplicit) && !onlySubsMentionPor) {
        audio += if (ptBrExplicit) "🇧🇷 Português (BR)" else "🇵🇹 Português"
    }
    if (hasJp) audio += "🇯🇵 Japonês"
    if (hasKo) audio += "🇰🇷 Coreano"
    if (hasEn) audio += "🇬🇧 Inglês"
    if (hasEs) audio += "🇪🇸 Espanhol"
    if (hasLat) audio += "🇲🇽 Espanhol (Lat.)"
    if (hasFr) audio += "🇫🇷 Francês"
    if (hasIt) audio += "🇮🇹 Italiano"
    if (hasDe) audio += "🇩🇪 Alemão"
    if (hasRu) audio += "🇷🇺 Russo"

    val hasPtSub = Regex("(?i)(leg(endado|enda)?[ ._-]*(pt|br)?|sub[s]?[ ._-]*(pt|por)|pt[-_. ]?br[ ._-]*sub|multisubs?\\s*[:\\[]?[^\\]]*\\b(por|pt[-_. ]?br)\\b)").containsMatchIn(text)
    val hasMultiSub = Regex("(?i)(multi[ ._-]?subs?|multisub|m[-_. ]?sub)").containsMatchIn(text)
    if (hasPtSub) subs += if (ptBrExplicit) "🇧🇷 Português (BR)" else "🇵🇹 Português"
    if (hasMultiSub) subs += "Multi Legendas"
    if (Regex("(?i)(eng[ ._-]?subs?|english[ ._-]?subs?|esub|multisubs?\\s*[:\\[]?[^\\]]*\\beng\\b)").containsMatchIn(text) || ("eng" in low && "sub" in low)) {
        subs += "🇬🇧 Inglês"
    }
    if (Regex("(?i)(spa[ ._-]?subs?|lat[ ._-]?subs?|sub[ ._-]?es|multisubs?\\s*[:\\[]?[^\\]]*\\bspa\\b)").containsMatchIn(text)) {
        subs += "🇪🇸 Espanhol"
    }
    if (Regex("(?i)(fre[ ._-]?subs?|fra[ ._-]?subs?|vostfr|multisubs?\\s*[:\\[]?[^\\]]*\\bfre\\b)").containsMatchIn(text)) {
        subs += "🇫🇷 Francês"
    }

    return prioritizePortuguese(audio) to prioritizePortuguese(subs)
}

fun Movie.detectedAudioLanguages(): List<String> {
    val list = mutableListOf<String>()
    val sampleText = buildString {
        append(audioUrls.joinToString(" ")).append(' ')
        magnetUri?.let { append(it).append(' ') }
        append(videoUrls.joinToString(" "))
    }
    val parsedFlags = parseFlagLanguages(sampleText)
    val (parsedAudio, _) = detectLanguagesFromText(sampleText)
    if (isDubbed || dubbingAdded) list += "🇧🇷 Português (BR)"
    list += parsedAudio
    if (list.isEmpty() && parsedFlags.isNotEmpty()) {
        list += parsedFlags
    }
    if (list.isEmpty()) {
        return emptyList()
    }
    return prioritizePortuguese(list)
}

fun Movie.detectedSubtitleLanguages(): List<String> {
    val list = mutableListOf<String>()
    val sampleText = buildString {
        append(subtitleUrls.joinToString(" ")).append(' ')
        magnetUri?.let { append(it).append(' ') }
    }
    if (isSubtitled) list += "🇧🇷 Português (BR)"
    list += detectLanguagesFromText(sampleText).second
    return prioritizePortuguese(list)
}

data class TorrentResult(
    val title: String,
    val quality: String,
    val size: String,
    val seeders: Int,
    val source: String,
    val magnetUri: String,
    val infoHash: String = "",
    val format: String = "MAGNET",
    val fileName: String = "",
    val fileIdx: Int? = null,
    val indexer: String = "",
    val allLanguages: List<String> = emptyList(),
    val audioLanguages: List<String> = emptyList(),
    val subtitleLanguages: List<String> = emptyList(),
    val hasMultiAudio: Boolean = false,
    val hasMultiSubs: Boolean = false,
    val isDubbedTag: Boolean = false,
    val hasExplicitAudioPt: Boolean = false,
    val hasExplicitSubPt: Boolean = false,
    val isExactEpisodeMatch: Boolean = false,
    val isSeasonPack: Boolean = false,
) {
    val isDirectVideo: Boolean get() = format in setOf("MP4", "MKV", "M3U8", "WEBM", "AVI", "MOV")
    val isWebSource: Boolean get() = format == "WEB"
    val hasPortuguese: Boolean
        get() = allLanguages.any(::isPortugueseTag) ||
            audioLanguages.any(::isPortugueseTag) ||
            subtitleLanguages.any(::isPortugueseTag) ||
            hasExplicitAudioPt ||
            hasExplicitSubPt

    fun matchesLanguage(filter: SearchLanguageFilter): Boolean {
        val allText = (allLanguages + audioLanguages + subtitleLanguages + listOf(title, fileName, indexer)).joinToString(" ").lowercase()
        return when (filter) {
            SearchLanguageFilter.ALL -> true
            SearchLanguageFilter.PT -> hasPortuguese
            SearchLanguageFilter.EN -> "inglês" in allText || "ingles" in allText || "english" in allText || "🇬🇧" in allText || "🇺🇸" in allText || Regex("\\beng\\b").containsMatchIn(allText)
            SearchLanguageFilter.JA -> "japonês" in allText || "japones" in allText || "japanese" in allText || "🇯🇵" in allText || Regex("\\bjpn?\\b").containsMatchIn(allText)
            SearchLanguageFilter.KO -> "coreano" in allText || "korean" in allText || "🇰🇷" in allText || Regex("\\bkor\\b").containsMatchIn(allText)
            SearchLanguageFilter.ES -> "espanhol" in allText || "spanish" in allText || "castellano" in allText || "latino" in allText || "🇪🇸" in allText || "🇲🇽" in allText || Regex("\\bspa\\b").containsMatchIn(allText)
            SearchLanguageFilter.MULTI -> hasMultiAudio || "dual audio" in allText || "multi audio" in allText || "dual-audio" in allText || audioLanguages.size >= 2
        }
    }
}

data class TmdbDetailedMeta(
    val movie: Movie,
    val seasonCount: Int = 0,
    val seasonNumbers: List<Int> = emptyList(),
)
