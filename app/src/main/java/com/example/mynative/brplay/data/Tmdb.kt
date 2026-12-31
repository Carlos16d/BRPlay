package com.example.mynative.brplay.data

import kotlinx.serialization.Serializable
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class TmdbItem(
    val id: Long = 0,
    val title: String? = null,
    val name: String? = null,
    val original_title: String? = null,
    val original_name: String? = null,
    val overview: String = "",
    val poster_path: String? = null,
    val backdrop_path: String? = null,
    val release_date: String? = null,
    val first_air_date: String? = null,
    val media_type: String = "",
    val vote_average: Double = 0.0,
)

@Serializable
data class TmdbResponse(val results: List<TmdbItem> = emptyList())

@Serializable
data class TmdbImageItem(
    val file_path: String = "",
    val iso_639_1: String? = null,
    val vote_average: Double = 0.0,
    val width: Int = 0,
)

@Serializable
data class TmdbImagesResponse(
    val posters: List<TmdbImageItem> = emptyList(),
    val backdrops: List<TmdbImageItem> = emptyList(),
    val logos: List<TmdbImageItem> = emptyList(),
)

@Serializable
data class TmdbGenre(val id: Int = 0, val name: String = "")

@Serializable
data class TmdbCountry(val iso_3166_1: String = "", val name: String = "")

@Serializable
data class TmdbCastMember(val name: String = "")

@Serializable
data class TmdbCredits(val cast: List<TmdbCastMember> = emptyList())

@Serializable
data class TmdbVideo(
    val key: String = "",
    val site: String = "",
    val type: String = "",
    val name: String = "",
    val iso_639_1: String? = null,
    val official: Boolean = false,
)

@Serializable
data class TmdbVideos(val results: List<TmdbVideo> = emptyList())

@Serializable
data class TmdbExternalIds(val imdb_id: String? = null)

@Serializable
data class TmdbSeasonSummary(
    val season_number: Int = 0,
    val episode_count: Int = 0,
    val name: String = "",
)

@Serializable
data class TmdbDetailResponse(
    val id: Long = 0,
    val title: String? = null,
    val name: String? = null,
    val original_title: String? = null,
    val original_name: String? = null,
    val overview: String = "",
    val poster_path: String? = null,
    val backdrop_path: String? = null,
    val release_date: String? = null,
    val first_air_date: String? = null,
    val vote_average: Double = 0.0,
    val genres: List<TmdbGenre> = emptyList(),
    val production_countries: List<TmdbCountry> = emptyList(),
    val origin_country: List<String> = emptyList(),
    val number_of_seasons: Int = 0,
    val seasons: List<TmdbSeasonSummary> = emptyList(),
    val credits: TmdbCredits? = null,
    val videos: TmdbVideos? = null,
    val external_ids: TmdbExternalIds? = null,
)

@Serializable
data class TmdbEpisodeItem(
    val episode_number: Int = 1,
    val season_number: Int = 1,
    val name: String = "",
    val overview: String = "",
    val runtime: Int? = null,
    val still_path: String? = null,
)

@Serializable
data class TmdbSeasonResponse(
    val season_number: Int = 1,
    val episodes: List<TmdbEpisodeItem> = emptyList(),
)

interface TmdbApi {
    @GET("search/multi")
    suspend fun search(
        @Query("api_key") apiKey: String,
        @Query("query") query: String,
        @Query("include_adult") adult: Boolean = false,
        @Query("language") language: String = "pt-BR",
    ): ResponseBody

    @GET("{mediaType}/{id}/images")
    suspend fun images(
        @Path("mediaType") mediaType: String,
        @Path("id") id: Long,
        @Query("api_key") apiKey: String,
    ): ResponseBody

    @GET("{mediaType}/{id}/videos")
    suspend fun videos(
        @Path("mediaType") mediaType: String,
        @Path("id") id: Long,
        @Query("api_key") apiKey: String,
        @Query("language") language: String? = null,
    ): ResponseBody

    @GET("{mediaType}/{id}")
    suspend fun details(
        @Path("mediaType") mediaType: String,
        @Path("id") id: Long,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR",
        @Query("append_to_response") append: String = "credits,videos,external_ids",
    ): ResponseBody

    @GET("tv/{id}/season/{seasonNumber}")
    suspend fun season(
        @Path("id") id: Long,
        @Path("seasonNumber") seasonNumber: Int,
        @Query("api_key") apiKey: String,
        @Query("language") language: String = "pt-BR",
    ): ResponseBody
}

object Tmdb {
    const val BASE = "https://api.themoviedb.org/3/"

    fun poster(path: String?): String? =
        if (path.isNullOrBlank()) null else "https://image.tmdb.org/t/p/w500$path"

    fun backdrop(path: String?): String? =
        if (path.isNullOrBlank()) null else "https://image.tmdb.org/t/p/w780$path"

    fun logo(path: String?): String? =
        if (path.isNullOrBlank()) null else "https://image.tmdb.org/t/p/w500$path"

    fun still(path: String?): String? =
        if (path.isNullOrBlank()) null else "https://image.tmdb.org/t/p/w500$path"

    fun languageLabel(code: String): String = when (code.lowercase()) {
        "all" -> "Todos"
        "pt" -> "Português"
        "en" -> "Inglês"
        "es" -> "Espanhol"
        "ja" -> "Japonês"
        "ko" -> "Coreano"
        "fr" -> "Francês"
        "de" -> "Alemão"
        "it" -> "Italiano"
        "none" -> "Sem texto"
        else -> code.uppercase()
    }

    fun itemToMovie(item: TmdbItem, section: String, pageName: String = "Home"): Movie {
        val date = item.release_date ?: item.first_air_date ?: ""
        val type = if (item.media_type == "tv") "tv" else "movie"
        return Movie(
            id = "tmdb-$type-${item.id}",
            tmdbId = item.id,
            mediaType = type,
            title = (item.title ?: item.name ?: "Sem título").trim(),
            alternativeNames = listOfNotNull((item.original_title ?: item.original_name)?.takeIf { it.isNotBlank() }),
            imageUrl = poster(item.poster_path) ?: "",
            backdropUrl = backdrop(item.backdrop_path) ?: "",
            description = item.overview,
            year = date.takeIf { it.length >= 4 }?.take(4) ?: "",
            rating = if (item.vote_average > 0) String.format("%.1f", item.vote_average) else "",
            genre = if (type == "tv") "Série" else "Filme",
            section = section,
            pageName = pageName,
            resolution = "FHD",
        )
    }
}
