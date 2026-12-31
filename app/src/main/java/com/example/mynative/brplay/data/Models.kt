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
    val youtubeUrl: String get() = "https://www.youtube.com/watch?v=$key"
}

data class TorrentResult(
    val title: String,
    val quality: String,
    val size: String,
    val seeders: Int,
    val source: String,
    val magnetUri: String,
    val infoHash: String = "",
)

data class TmdbDetailedMeta(
    val movie: Movie,
    val seasonCount: Int = 0,
    val seasonNumbers: List<Int> = emptyList(),
)
