package com.example.mynative.brplay.models

data class Movie(
    var title: String,
    var imageUrl: String,
    var trailerUrl: String = "",
    var videoUrls: MutableList<String> = mutableListOf(),
    var audioUrls: MutableList<String> = mutableListOf(),
    var subtitleUrls: MutableList<String> = mutableListOf(),
    var genre: String = "",
    var rating: String = "A14",
    var year: String = "",
    var description: String = "",
    var episodes: MutableList<Episode> = mutableListOf(),
    var isFavorite: Boolean = false,
    var torrentUrl: String? = null,
    var magnetUri: String? = null,
    var alternativeNames: MutableList<String> = mutableListOf(),
    var cast: MutableList<String> = mutableListOf(),
    var country: String = "",
    var resolution: String = "HD",
    var isDubbed: Boolean = false,
    var isSubtitled: Boolean = true,
    var isNew: Boolean = false,
    var hasNewEpisodes: Boolean = false,
    var dubbingAdded: Boolean = false
)

data class Episode(
    var number: Int,
    var title: String,
    var duration: String = "",
    var coverUrl: String = "",
    var videoUrls: MutableList<String> = mutableListOf(),
    var audioUrls: MutableList<String> = mutableListOf(),
    var subtitleUrls: MutableList<String> = mutableListOf(),
    var torrentUrl: String? = null,
    var magnetUri: String? = null,
    var season: Int = 1,
    var description: String = "",
    var resolution: String = "HD",
    var isDubbed: Boolean = false,
    var isSubtitled: Boolean = true
)

data class Banner(
    var title: String = "",
    var subtitle: String = "",
    var trailerUrl: String = "",
    var imageUrl: String = "",
    var genre: String = "",
    var logoUrl: String = ""
)

data class Carousel(
    var name: String,
    var movies: MutableList<Movie> = mutableListOf()
)

// NOVO: Modelo de Página
data class Page(
    var id: Long = 0,
    var name: String = "",
    var type: String = "page", // "home", "series", "movies", "custom"
    var banners: MutableList<Banner> = mutableListOf(),
    var carousels: MutableList<Carousel> = mutableListOf()
)

data class AppData(
    var banner: Banner = Banner(),
    var carousels: MutableList<Carousel> = mutableListOf(),
    var pages: MutableList<Page> = mutableListOf(),
    var lastUpdated: Long = System.currentTimeMillis()
)