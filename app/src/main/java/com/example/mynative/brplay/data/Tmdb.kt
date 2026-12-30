package com.example.mynative.brplay.data

import kotlinx.serialization.Serializable
import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Query

@Serializable
data class TmdbItem(
    val id: Long = 0,
    val title: String? = null,
    val name: String? = null,
    val overview: String = "",
    val poster_path: String? = null,
    val release_date: String? = null,
    val first_air_date: String? = null,
    val media_type: String = "",
    val vote_average: Double = 0.0,
)

@Serializable
data class TmdbResponse(val results: List<TmdbItem> = emptyList())

interface TmdbApi {
    @GET("search/multi")
    suspend fun search(
        @Query("api_key") apiKey: String,
        @Query("query") query: String,
        @Query("include_adult") adult: Boolean = false,
        @Query("language") language: String = "pt-BR",
    ): ResponseBody
}

object Tmdb {
    const val BASE = "https://api.themoviedb.org/3/"
    fun poster(path: String?): String? =
        if (path.isNullOrBlank()) null else "https://image.tmdb.org/t/p/w500$path"

    fun itemToMovie(item: TmdbItem, section: String): Movie {
        val date = item.release_date ?: item.first_air_date ?: ""
        return Movie(
            id = "tmdb-${item.media_type}-${item.id}",
            title = (item.title ?: item.name ?: "Sem título").trim(),
            imageUrl = poster(item.poster_path) ?: "",
            description = item.overview,
            year = date.takeIf { it.length >= 4 }?.take(4) ?: "",
            rating = if (item.vote_average > 0) String.format("%.1f", item.vote_average) else "",
            genre = item.media_type.replaceFirstChar { it.titlecase() },
            section = section,
            resolution = "FHD",
        )
    }
}
