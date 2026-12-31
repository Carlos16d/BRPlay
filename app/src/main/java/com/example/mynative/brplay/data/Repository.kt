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
    val themeMode: Flow<ThemeMode> = prefs.themeMode
    val pages: Flow<List<PageDef>> = prefs.pages

    val appData: Flow<AppData> = combine(movies, prefs.banner, prefs.pages) { list, bannerValue, pageList ->
        val sections = list.groupBy { it.section.ifBlank { "Em Alta" } }
        val order = (listOf("Em Alta", "Séries", "Filmes", "Novidades") + pageList.flatMap { it.carousels }).distinct()
        val carousels = order.map { name -> Carousel(name, sections[name].orEmpty()) } +
            sections.filterKeys { it !in order }.map { (k, v) -> Carousel(k, v) }
        AppData(banner = bannerValue, carousels = carousels, pages = pageList)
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

    suspend fun upsertProfile(profile: Profile) = dao.upsertProfiles(
        listOf(ProfileEntity(profile.id, json.encodeToString(Profile.serializer(), profile)))
    )

    suspend fun deleteProfile(id: Long) = dao.deleteProfile(id)

    suspend fun saveMovie(movie: Movie, section: String, pageName: String = movie.pageName) {
        val id = movie.id ?: "${pageName}-${section}-${movie.title.trim().lowercase().hashCode()}"
        val saved = movie.copy(id = id, section = section, pageName = pageName)
        val entity = MovieEntity(
            id = id,
            title = saved.title,
            section = section,
            json = json.encodeToString(Movie.serializer(), saved),
        )
        dao.upsertMovies(listOf(entity))
    }

    suspend fun deleteMovie(id: String) = dao.deleteMovie(id)
    suspend fun setActiveProfile(id: Long?) = prefs.setActiveProfile(id)
    suspend fun setGlass(value: Int) = prefs.setGlassOpacity(value)
    suspend fun setBanner(banner: Banner) = prefs.setBanner(banner)
    suspend fun setThemeMode(mode: ThemeMode) = prefs.setThemeMode(mode)
    suspend fun setPages(list: List<PageDef>) = prefs.setPages(list)

    suspend fun searchTmdb(query: String, section: String = "Em Alta", pageName: String = "Home"): List<Movie> {
        if (BuildConfig.TMDB_API_KEY.isBlank() || query.isBlank()) return emptyList()
        return runCatching {
            val body: ResponseBody = api.search(BuildConfig.TMDB_API_KEY, query)
            val response = json.decodeFromString(TmdbResponse.serializer(), body.string())
            response.results
                .filter { it.media_type == "movie" || it.media_type == "tv" }
                .take(24)
                .map { Tmdb.itemToMovie(it, section, pageName) }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchTmdbMediaImages(mediaType: String, tmdbId: Long): TmdbMediaImages {
        if (BuildConfig.TMDB_API_KEY.isBlank() || tmdbId <= 0L) return TmdbMediaImages()
        val safeType = if (mediaType == "tv") "tv" else "movie"
        fun mapList(items: List<TmdbImageItem>, toUrl: (String?) -> String?): List<TmdbPosterOption> =
            items
                .filter { it.file_path.isNotBlank() }
                .distinctBy { it.file_path }
                .sortedWith(
                    compareByDescending<TmdbImageItem> {
                        when (it.iso_639_1) {
                            "pt" -> 3
                            null -> 2
                            "en" -> 1
                            else -> 0
                        }
                    }.thenByDescending { it.vote_average }
                )
                .take(48)
                .mapNotNull { item ->
                    val url = toUrl(item.file_path) ?: return@mapNotNull null
                    TmdbPosterOption(
                        url = url,
                        lang = item.iso_639_1?.lowercase() ?: "none",
                        voteAverage = item.vote_average,
                    )
                }

        return runCatching {
            val body = api.images(safeType, tmdbId, BuildConfig.TMDB_API_KEY)
            val resp = json.decodeFromString(TmdbImagesResponse.serializer(), body.string())
            TmdbMediaImages(
                posters = mapList(resp.posters, Tmdb::poster),
                logos = mapList(resp.logos, Tmdb::logo),
                backdrops = mapList(resp.backdrops, Tmdb::backdrop),
            )
        }.getOrDefault(TmdbMediaImages())
    }

    suspend fun fetchTmdbPosters(mediaType: String, tmdbId: Long): List<TmdbPosterOption> =
        fetchTmdbMediaImages(mediaType, tmdbId).posters

    suspend fun fetchTmdbDetails(
        mediaType: String,
        tmdbId: Long,
        posterUrl: String,
        section: String,
        pageName: String,
    ): TmdbDetailedMeta? {
        if (BuildConfig.TMDB_API_KEY.isBlank() || tmdbId <= 0L) return null
        val safeType = if (mediaType == "tv") "tv" else "movie"
        return runCatching {
            val body = api.details(safeType, tmdbId, BuildConfig.TMDB_API_KEY)
            val d = json.decodeFromString(TmdbDetailResponse.serializer(), body.string())
            val date = d.release_date ?: d.first_air_date ?: ""
            val title = (d.title ?: d.name ?: "Sem título").trim()
            val orig = (d.original_title ?: d.original_name)?.trim().orEmpty()
            val trailers = runCatching { fetchTmdbTrailers(safeType, tmdbId) }.getOrDefault(emptyList())
            val trailer = trailers.firstOrNull()?.youtubeUrl
                ?: d.videos?.results
                    ?.firstOrNull { it.site.equals("YouTube", true) && it.type.equals("Trailer", true) }
                    ?.let { "https://www.youtube.com/watch?v=${it.key}" }
                    ?: ""
            val country = d.production_countries.firstOrNull()?.name
                ?: d.origin_country.firstOrNull().orEmpty()
            val seasonNums = d.seasons
                .map { it.season_number }
                .filter { it >= 1 }
                .sorted()
            val movie = Movie(
                id = "tmdb-$safeType-${d.id}",
                tmdbId = d.id,
                imdbId = d.external_ids?.imdb_id.orEmpty(),
                mediaType = safeType,
                title = title,
                alternativeNames = if (orig.isNotBlank() && orig != title) listOf(orig) else emptyList(),
                imageUrl = posterUrl.ifBlank { Tmdb.poster(d.poster_path).orEmpty() },
                backdropUrl = Tmdb.backdrop(d.backdrop_path).orEmpty(),
                trailerUrl = trailer,
                genre = d.genres.joinToString(", ") { it.name },
                rating = if (d.vote_average > 0) String.format("%.1f", d.vote_average) else "",
                year = date.takeIf { it.length >= 4 }?.take(4).orEmpty(),
                description = d.overview,
                cast = d.credits?.cast?.take(8)?.map { it.name } ?: emptyList(),
                country = country,
                resolution = "FHD",
                isDubbed = false,
                isSubtitled = false,
                section = section,
                pageName = pageName,
            )
            TmdbDetailedMeta(
                movie = movie,
                seasonCount = d.number_of_seasons.coerceAtLeast(seasonNums.size),
                seasonNumbers = seasonNums,
            )
        }.getOrNull()
    }

    suspend fun fetchTmdbTrailers(mediaType: String, tmdbId: Long): List<TmdbVideoOption> {
        if (BuildConfig.TMDB_API_KEY.isBlank() || tmdbId <= 0L) return emptyList()
        val safeType = if (mediaType == "tv") "tv" else "movie"
        val collected = mutableListOf<TmdbVideo>()
        runCatching {
            val ptBody = api.videos(safeType, tmdbId, BuildConfig.TMDB_API_KEY, "pt-BR")
            collected += json.decodeFromString(TmdbVideos.serializer(), ptBody.string()).results
        }
        runCatching {
            val enBody = api.videos(safeType, tmdbId, BuildConfig.TMDB_API_KEY, "en-US")
            collected += json.decodeFromString(TmdbVideos.serializer(), enBody.string()).results
        }
        runCatching {
            val allBody = api.videos(safeType, tmdbId, BuildConfig.TMDB_API_KEY, null)
            collected += json.decodeFromString(TmdbVideos.serializer(), allBody.string()).results
        }
        return collected
            .filter { it.key.isNotBlank() && it.site.equals("YouTube", ignoreCase = true) }
            .distinctBy { it.key }
            .sortedWith(
                compareByDescending<TmdbVideo> {
                    when (it.iso_639_1?.lowercase()) {
                        "pt" -> 3
                        "en" -> 2
                        else -> 1
                    }
                }.thenByDescending {
                    when (it.type.lowercase()) {
                        "trailer" -> 3
                        "teaser" -> 2
                        else -> 1
                    }
                }.thenByDescending { if (it.official) 1 else 0 }
            )
            .take(24)
            .map { v ->
                TmdbVideoOption(
                    key = v.key,
                    name = v.name.ifBlank { "${v.type} (${v.iso_639_1?.uppercase() ?: "?"})" },
                    site = v.site,
                    type = v.type,
                    lang = v.iso_639_1?.lowercase() ?: "none",
                    official = v.official,
                )
            }
    }

    suspend fun fetchTmdbSeasonEpisodes(tmdbId: Long, seasonNumber: Int): List<Episode> {
        if (BuildConfig.TMDB_API_KEY.isBlank() || tmdbId <= 0L || seasonNumber < 0) return emptyList()
        return runCatching {
            val body = api.season(tmdbId, seasonNumber, BuildConfig.TMDB_API_KEY)
            val resp = json.decodeFromString(TmdbSeasonResponse.serializer(), body.string())
            resp.episodes.map { ep ->
                Episode(
                    season = ep.season_number.takeIf { it > 0 } ?: seasonNumber,
                    number = ep.episode_number,
                    title = ep.name.ifBlank { "Episódio ${ep.episode_number}" },
                    description = ep.overview,
                    duration = ep.runtime?.let { "${it}m" }.orEmpty(),
                    coverUrl = Tmdb.still(ep.still_path).orEmpty(),
                    resolution = "FHD",
                    isDubbed = false,
                    isSubtitled = false,
                )
            }
        }.getOrDefault(emptyList())
    }
}
