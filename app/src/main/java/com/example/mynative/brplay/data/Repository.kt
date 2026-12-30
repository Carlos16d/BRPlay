package com.example.mynative.brplay.data

import android.content.Context
import com.example.mynative.brplay.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import okhttp3.ResponseBody
import retrofit2.Retrofit

class CatalogRepository(context: Context) {
    private val dao = CatalogDatabase.get(context).dao()
    private val prefs = Prefs(context)
    private val api: TmdbApi = Retrofit.Builder()
        .baseUrl(Tmdb.BASE)
        .build()
        .create(TmdbApi::class.java)

    val movies: Flow<List<Movie>> = dao.observeMovies().map { rows ->
        rows.map { row ->
            runCatching { json.decodeFromString(Movie.serializer(), row.json) }
                .getOrDefault(Movie(title = row.title, section = row.section))
                .copy(section = row.section, id = row.id)
        }
    }

    val profiles: Flow<List<Profile>> = dao.observeProfiles().map { rows ->
        rows.mapNotNull { row ->
            runCatching { json.decodeFromString(Profile.serializer(), row.json) }.getOrNull()
        }
    }

    val banner: Flow<Banner> = prefs.banner
    val glassOpacity: Flow<Int> = prefs.glassOpacity
    val activeProfileId: Flow<Long?> = prefs.activeProfileId

    val appData: Flow<AppData> = combine(movies, prefs.banner) { list, bannerValue ->
        val sections = list.groupBy { it.section.ifBlank { "Em Alta" } }
        val order = listOf("Em Alta", "Séries", "Filmes", "Novidades")
        val carousels = order.map { name -> Carousel(name, sections[name].orEmpty()) } +
            sections.filterKeys { it !in order }.map { (k, v) -> Carousel(k, v) }
        AppData(banner = bannerValue, carousels = carousels)
    }

    suspend fun ensureDefaults() {
        if (dao.profileCount() == 0) {
            val defaults = listOf(
                Profile(id = 1, name = "Lucas", avatar = "🍿", colorIndex = 0),
                Profile(id = 2, name = "Convidado", avatar = "🎬", colorIndex = 1),
            )
            dao.upsertProfiles(defaults.map { ProfileEntity(it.id, json.encodeToString(Profile.serializer(), it)) })
        }
    }

    suspend fun saveProfiles(list: List<Profile>) = dao.upsertProfiles(
        list.map { ProfileEntity(it.id, json.encodeToString(Profile.serializer(), it)) }
    )

    suspend fun saveMovie(movie: Movie, section: String) {
        val id = movie.id ?: "${section}-${movie.title.trim().lowercase().hashCode()}"
        val entity = MovieEntity(
            id = id,
            title = movie.title,
            section = section,
            json = json.encodeToString(Movie.serializer(), movie.copy(id = id, section = section)),
        )
        dao.upsertMovies(listOf(entity))
    }

    suspend fun deleteMovie(id: String) = dao.deleteMovie(id)
    suspend fun setActiveProfile(id: Long?) = prefs.setActiveProfile(id)
    suspend fun setGlass(value: Int) = prefs.setGlassOpacity(value)
    suspend fun setBanner(banner: Banner) = prefs.setBanner(banner)

    suspend fun searchTmdb(query: String, section: String = "Em Alta"): List<Movie> {
        if (BuildConfig.TMDB_API_KEY.isBlank() || query.isBlank()) return emptyList()
        return runCatching {
            val body: ResponseBody = api.search(BuildConfig.TMDB_API_KEY, query)
            val response = json.decodeFromString(TmdbResponse.serializer(), body.string())
            response.results
                .filter { !it.poster_path.isNullOrBlank() }
                .take(20)
                .map { Tmdb.itemToMovie(it, section) }
        }.getOrDefault(emptyList())
    }
}
