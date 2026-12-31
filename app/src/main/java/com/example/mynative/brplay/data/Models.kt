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
    val isDubbed: Boolean = true,
    val isSubtitled: Boolean = false,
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
    val isSubtitled: Boolean = true,
    val isNew: Boolean = false,
    val hasNewEpisodes: Boolean = false,
    val dubbingAdded: Boolean = false,
    val section: String = "Em Alta",
    val pageName: String = "Home", // Primary destination page
    val visibleIn: List<String> = emptyList(), // Extra pages where this title also appears
    val logoPosition: String = "bottom_center", // top_left, top_center, center, bottom_left, bottom_center
    val imdbId: String = "",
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
    return "portugu" in l || "pt-br" in l || "pt_br" in l || l == "pt" || "brasil" in l || "dublado" in l
}

fun prioritizePortuguese(langs: List<String>): List<String> =
    langs.map { it.trim() }
        .filter { it.isNotBlank() }
        .distinctBy { it.lowercase() }
        .sortedBy { if (isPortugueseTag(it)) 0 else 1 }

fun detectLanguagesFromText(text: String): Pair<List<String>, List<String>> {
    val low = text.lowercase()
    val audio = mutableListOf<String>()
    val subs = mutableListOf<String>()

    val hasPt = Regex("(?i)(pt[-_. ]?br|portugu[eê]s|brazil|brasil|🇧🇷|🇵🇹|dublado|\\bdub\\b|dual[ ._-]?[aá]udio|nacional)").containsMatchIn(text)
    val hasDual = Regex("(?i)(dual[ ._-]?[aá]udio|multi[ ._-]?[aá]udio|\\bmulti\\b)").containsMatchIn(text)
    val hasEn = Regex("(?i)(\\beng\\b|english|ingl[eê]s|🇺🇸|🇬🇧)").containsMatchIn(text)
    val hasJp = Regex("(?i)(\\bjpn\\b|\\bjp\\b|japanese|japon[eê]s|🇯🇵)").containsMatchIn(text)
    val hasEs = Regex("(?i)(\\bspa\\b|spanish|espanhol|latino|castellano|🇪🇸|🇲🇽)").containsMatchIn(text)
    val hasFr = Regex("(?i)(\\bfre\\b|\\bfra\\b|french|franc[eê]s|🇫🇷)").containsMatchIn(text)
    val hasIt = Regex("(?i)(\\bita\\b|italian|italiano|🇮🇹)").containsMatchIn(text)

    if (hasPt) audio += "Português (PT-BR)"
    if (hasDual) audio += "Dual Áudio"
    if (hasJp) audio += "Japonês"
    if (hasEn) audio += "Inglês"
    if (hasEs) audio += "Espanhol"
    if (hasFr) audio += "Francês"
    if (hasIt) audio += "Italiano"

    val hasPtSub = Regex("(?i)(leg(endado|enda)?[ ._-]?(pt|br)?|sub[s]?[ ._-]?pt|pt[-_. ]?br[ ._-]?sub|🇧🇷|multi[ ._-]?sub)").containsMatchIn(text)
    val hasMultiSub = Regex("(?i)(multi[ ._-]?sub|multisub|m[-_. ]?sub)").containsMatchIn(text)
    if (hasPtSub) subs += "Português (PT-BR)"
    if (hasMultiSub) subs += "Multi Legendas"
    if (Regex("(?i)(eng[ ._-]?sub|english[ ._-]?sub|esub)").containsMatchIn(text) || ("eng" in low && "sub" in low)) {
        subs += "Inglês"
    }
    if (Regex("(?i)(spa[ ._-]?sub|lat[ ._-]?sub|sub[ ._-]?es)").containsMatchIn(text)) {
        subs += "Espanhol"
    }

    return prioritizePortuguese(audio) to prioritizePortuguese(subs)
}

fun Movie.detectedAudioLanguages(): List<String> {
    val list = mutableListOf<String>()
    if (isDubbed || dubbingAdded) list += "Português (PT-BR)"
    val sampleText = buildString {
        append(country).append(' ')
        append(audioUrls.joinToString(" ")).append(' ')
        magnetUri?.let { append(it).append(' ') }
        append(videoUrls.joinToString(" "))
    }
    list += detectLanguagesFromText(sampleText).first
    if (list.isEmpty()) {
        val c = country.lowercase()
        when {
            "japan" in c || "jp" in c || genre.contains("anime", true) -> list += "Japonês"
            "brazil" in c || "brasil" in c || "br" in c -> list += "Português (PT-BR)"
            else -> list += "Original"
        }
    }
    return prioritizePortuguese(list)
}

fun Movie.detectedSubtitleLanguages(): List<String> {
    val list = mutableListOf<String>()
    if (isSubtitled) list += "Português (PT-BR)"
    val sampleText = buildString {
        append(subtitleUrls.joinToString(" ")).append(' ')
        magnetUri?.let { append(it).append(' ') }
    }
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
    val audioLanguages: List<String> = emptyList(),
    val subtitleLanguages: List<String> = emptyList(),
    val isExactEpisodeMatch: Boolean = false,
    val isSeasonPack: Boolean = false,
) {
    val isDirectVideo: Boolean get() = format in setOf("MP4", "MKV", "M3U8", "WEBM", "AVI", "MOV")
    val hasPortuguese: Boolean
        get() = audioLanguages.any(::isPortugueseTag) || subtitleLanguages.any(::isPortugueseTag)
}

data class TmdbDetailedMeta(
    val movie: Movie,
    val seasonCount: Int = 0,
    val seasonNumbers: List<Int> = emptyList(),
)
