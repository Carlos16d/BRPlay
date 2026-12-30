package com.example.mynative.brplay.data

import kotlinx.serialization.Serializable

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
    val resolution: String = "HD",
    val isDubbed: Boolean = false,
    val isSubtitled: Boolean = false,
)

@Serializable
data class Movie(
    val id: String? = null,
    val title: String = "",
    val imageUrl: String = "",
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
    val resolution: String = "HD",
    val isDubbed: Boolean = false,
    val isSubtitled: Boolean = true,
    val isNew: Boolean = false,
    val hasNewEpisodes: Boolean = false,
    val dubbingAdded: Boolean = false,
    val section: String = "Em Alta",
)

@Serializable
data class Banner(
    val title: String = "",
    val subtitle: String = "",
    val trailerUrl: String = "",
    val imageUrl: String = "",
    val genre: String = "",
    val logoUrl: String = "",
)

@Serializable
data class Carousel(val name: String, val movies: List<Movie> = emptyList())

@Serializable
data class AppData(
    val banner: Banner = Banner(),
    val carousels: List<Carousel> = listOf(
        Carousel("Em Alta"),
        Carousel("Séries"),
        Carousel("Filmes"),
    ),
    val lastUpdated: Long = 0L,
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
