package com.example.mynative.brplay.data

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder

data class TmdbResult(
    val id: Long,
    val title: String,
    val originalTitle: String,
    val mediaType: String,
    val year: String,
    val overview: String,
    val posterUrl: String,
    val backdropUrl: String,
    val rating: Double,
    val genres: List<String>,
    val country: String = "",
    val ageRating: String = "A14"
)

object TmdbService {
    private const val API_KEY = "98288823db015e4d0839668fd5e804a9"
    private const val BASE_URL = "https://api.themoviedb.org/3"
    private const val IMAGE_BASE = "https://image.tmdb.org/t/p/w500"
    
    private fun normalizeString(s: String): String {
        return s.lowercase()
            .trim()
            .replace("á", "a").replace("à", "a").replace("â", "a").replace("ã", "a")
            .replace("é", "e").replace("ê", "e")
            .replace("í", "i")
            .replace("ó", "o").replace("ô", "o").replace("õ", "o")
            .replace("ú", "u").replace("ü", "u")
            .replace("ç", "c")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
    
    private suspend fun correctSpelling(word: String): String = withContext(Dispatchers.IO) {
        try {
            val encodedWord = URLEncoder.encode(word, "UTF-8")
            val url = "https://api.datamuse.com/words?sp=$encodedWord&max=1"
            val response = URL(url).readText()
            val jsonArray = org.json.JSONArray(response)
            
            if (jsonArray.length() > 0) {
                val firstResult = jsonArray.getJSONObject(0)
                val suggestedWord = firstResult.optString("word", word)
                val score = firstResult.optInt("score", 0)
                
                if (score > 80 && suggestedWord.lowercase() != word.lowercase()) {
                    return@withContext suggestedWord
                }
            }
            word
        } catch (e: Exception) {
            word
        }
    }
    
    private suspend fun translateToEnglish(text: String): String = withContext(Dispatchers.IO) {
        try {
            val encodedText = URLEncoder.encode(text, "UTF-8")
            val url = "https://api.mymemory.translated.net/get?q=$encodedText&langpair=pt|en"
            val response = URL(url).readText()
            val json = JSONObject(response)
            val translatedText = json.getJSONObject("responseData").optString("translatedText", "")
            
            if (translatedText.isNotEmpty() && translatedText.lowercase() != text.lowercase()) {
                return@withContext translatedText
            }
            text
        } catch (e: Exception) {
            text
        }
    }
    
    suspend fun searchMulti(query: String): List<TmdbResult> = withContext(Dispatchers.IO) {
        try {
            val results = mutableListOf<TmdbResult>()
            val seenIds = mutableSetOf<Long>()
            
            val normalizedQuery = normalizeString(query)
            val correctedQuery = correctSpelling(normalizedQuery)
            val translatedQuery = translateToEnglish(normalizedQuery)
            
            val searchQueries = mutableListOf<String>()
            searchQueries.add(correctedQuery)
            searchQueries.add(normalizedQuery)
            
            if (translatedQuery != normalizedQuery && translatedQuery != correctedQuery) {
                searchQueries.add(translatedQuery)
            }
            
            val uniqueQueries = searchQueries.distinct()
            
            for (searchQuery in uniqueQueries) {
                if (results.size >= 50) break
                
                results.addAll(searchInLanguage(searchQuery, "pt-BR", seenIds))
                results.addAll(searchInLanguage(searchQuery, "en-US", seenIds))
                results.addAll(searchMoviesOnly(searchQuery, "pt-BR", seenIds))
                results.addAll(searchMoviesOnly(searchQuery, "en-US", seenIds))
                results.addAll(searchTVOnly(searchQuery, "pt-BR", seenIds))
                results.addAll(searchTVOnly(searchQuery, "en-US", seenIds))
            }
            
            results.distinctBy { it.id }
        } catch (e: Exception) {
            Log.e("TmdbService", "Erro na busca", e)
            emptyList()
        }
    }
    
    private suspend fun searchMoviesOnly(
        query: String, 
        language: String, 
        seenIds: MutableSet<Long>
    ): List<TmdbResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<TmdbResult>()
        
        try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val url = "$BASE_URL/search/movie?api_key=$API_KEY&query=$encodedQuery&language=$language&include_adult=false"
            val response = URL(url).readText()
            val json = JSONObject(response)
            val resultsArray = json.getJSONArray("results")
            
            for (i in 0 until resultsArray.length()) {
                val item = resultsArray.getJSONObject(i)
                val id = item.getLong("id")
                
                if (seenIds.contains(id)) continue
                seenIds.add(id)
                
                val title = item.optString("title", "")
                val originalTitle = item.optString("original_title", title)
                val year = item.optString("release_date", "").take(4)
                val posterPath = item.optString("poster_path", "")
                val backdropPath = item.optString("backdrop_path", "")
                
                results.add(TmdbResult(
                    id = id,
                    title = title,
                    originalTitle = originalTitle,
                    mediaType = "movie",
                    year = year,
                    overview = item.optString("overview", ""),
                    posterUrl = if (posterPath.isNotEmpty()) "$IMAGE_BASE$posterPath" else "",
                    backdropUrl = if (backdropPath.isNotEmpty()) "$IMAGE_BASE$backdropPath" else "",
                    rating = item.optDouble("vote_average", 0.0),
                    genres = emptyList()
                ))
            }
        } catch (e: Exception) {}
        
        results
    }
    
    private suspend fun searchTVOnly(
        query: String, 
        language: String, 
        seenIds: MutableSet<Long>
    ): List<TmdbResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<TmdbResult>()
        
        try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val url = "$BASE_URL/search/tv?api_key=$API_KEY&query=$encodedQuery&language=$language&include_adult=false"
            val response = URL(url).readText()
            val json = JSONObject(response)
            val resultsArray = json.getJSONArray("results")
            
            for (i in 0 until resultsArray.length()) {
                val item = resultsArray.getJSONObject(i)
                val id = item.getLong("id")
                
                if (seenIds.contains(id)) continue
                seenIds.add(id)
                
                val title = item.optString("name", "")
                val originalTitle = item.optString("original_name", title)
                val year = item.optString("first_air_date", "").take(4)
                val posterPath = item.optString("poster_path", "")
                val backdropPath = item.optString("backdrop_path", "")
                
                results.add(TmdbResult(
                    id = id,
                    title = title,
                    originalTitle = originalTitle,
                    mediaType = "tv",
                    year = year,
                    overview = item.optString("overview", ""),
                    posterUrl = if (posterPath.isNotEmpty()) "$IMAGE_BASE$posterPath" else "",
                    backdropUrl = if (backdropPath.isNotEmpty()) "$IMAGE_BASE$backdropPath" else "",
                    rating = item.optDouble("vote_average", 0.0),
                    genres = emptyList()
                ))
            }
        } catch (e: Exception) {}
        
        results
    }
    
    private suspend fun searchInLanguage(
        query: String, 
        language: String, 
        seenIds: MutableSet<Long>
    ): List<TmdbResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<TmdbResult>()
        
        try {
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            val url = "$BASE_URL/search/multi?api_key=$API_KEY&query=$encodedQuery&language=$language&include_adult=false"
            val response = URL(url).readText()
            val json = JSONObject(response)
            val resultsArray = json.getJSONArray("results")
            
            for (i in 0 until resultsArray.length()) {
                val item = resultsArray.getJSONObject(i)
                val mediaType = item.optString("media_type", "")
                
                if (mediaType == "movie" || mediaType == "tv") {
                    val id = item.getLong("id")
                    
                    if (seenIds.contains(id)) continue
                    seenIds.add(id)
                    
                    val title = if (mediaType == "movie") 
                        item.optString("title", "") 
                    else 
                        item.optString("name", "")
                    
                    val originalTitle = if (mediaType == "movie")
                        item.optString("original_title", title)
                    else
                        item.optString("original_name", title)
                    
                    val year = (if (mediaType == "movie")
                        item.optString("release_date", "")
                    else
                        item.optString("first_air_date", "")).take(4)
                    
                    val posterPath = item.optString("poster_path", "")
                    val backdropPath = item.optString("backdrop_path", "")
                    
                    results.add(TmdbResult(
                        id = id,
                        title = title,
                        originalTitle = originalTitle,
                        mediaType = mediaType,
                        year = year,
                        overview = item.optString("overview", ""),
                        posterUrl = if (posterPath.isNotEmpty()) "$IMAGE_BASE$posterPath" else "",
                        backdropUrl = if (backdropPath.isNotEmpty()) "$IMAGE_BASE$backdropPath" else "",
                        rating = item.optDouble("vote_average", 0.0),
                        genres = emptyList()
                    ))
                }
            }
        } catch (e: Exception) {}
        
        results
    }
    
    suspend fun getAllPosters(mediaType: String, id: Long): List<String> = withContext(Dispatchers.IO) {
        try {
            val url = "$BASE_URL/$mediaType/$id/images?api_key=$API_KEY"
            val response = URL(url).readText()
            val json = JSONObject(response)
            val posters = json.getJSONArray("posters")
            
            val allPosters = mutableListOf<Pair<String, Double>>()
            
            for (i in 0 until posters.length()) {
                val poster = posters.getJSONObject(i)
                val filePath = poster.optString("file_path", "")
                val voteAverage = poster.optDouble("vote_average", 0.0)
                
                if (filePath.isNotEmpty()) {
                    val fullUrl = "https://image.tmdb.org/t/p/original$filePath"
                    allPosters.add(fullUrl to voteAverage)
                }
            }
            
            val sortedPosters = allPosters.sortedByDescending { it.second }
            sortedPosters.map { it.first }
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    suspend fun getDetails(mediaType: String, id: Long): TmdbResult? = withContext(Dispatchers.IO) {
        try {
            val url = "$BASE_URL/$mediaType/$id?api_key=$API_KEY&language=pt-BR&append_to_response=content_ratings"
            val response = URL(url).readText()
            val json = JSONObject(response)
            
            val title = if (mediaType == "movie") 
                json.optString("title", "") 
            else 
                json.optString("name", "")
            
            val originalTitle = if (mediaType == "movie")
                json.optString("original_title", title)
            else
                json.optString("original_name", title)
            
            val year = (if (mediaType == "movie")
                json.optString("release_date", "")
            else
                json.optString("first_air_date", "")).take(4)
            
            val genres = mutableListOf<String>()
            val genresArray = json.optJSONArray("genres")
            if (genresArray != null) {
                for (i in 0 until genresArray.length()) {
                    genres.add(genresArray.getJSONObject(i).optString("name", ""))
                }
            }
            
            // País de origem
            val productionCountries = json.optJSONArray("production_countries")
            val countries = mutableListOf<String>()
            if (productionCountries != null) {
                for (i in 0 until productionCountries.length()) {
                    countries.add(productionCountries.getJSONObject(i).optString("name", ""))
                }
            }
            val country = countries.firstOrNull() ?: ""
            
            // Classificação etária
            var ageRating = "A14"
            val contentRatings = json.optJSONObject("content_ratings")
            val ratingsArray = contentRatings?.optJSONArray("results")
            if (ratingsArray != null) {
                for (i in 0 until ratingsArray.length()) {
                    val r = ratingsArray.getJSONObject(i)
                    if (r.optString("iso_3166_1") == "BR") {
                        ageRating = r.optString("rating", "A14")
                        break
                    }
                }
            }
            
            TmdbResult(
                id = id,
                title = title,
                originalTitle = originalTitle,
                mediaType = mediaType,
                year = year,
                overview = json.optString("overview", ""),
                posterUrl = json.optString("poster_path", "").let { 
                    if (it.isNotEmpty()) "$IMAGE_BASE$it" else "" 
                },
                backdropUrl = json.optString("backdrop_path", "").let { 
                    if (it.isNotEmpty()) "$IMAGE_BASE$it" else "" 
                },
                rating = json.optDouble("vote_average", 0.0),
                genres = genres,
                country = country,
                ageRating = ageRating
            )
        } catch (e: Exception) {
            null
        }
    }
    
    suspend fun searchLogos(query: String): List<String> = withContext(Dispatchers.IO) {
        try {
            val results = mutableListOf<String>()
            val encodedQuery = URLEncoder.encode(query, "UTF-8")
            
            val searchUrl = "$BASE_URL/search/multi?api_key=$API_KEY&query=$encodedQuery&language=pt-BR"
            val searchResponse = URL(searchUrl).readText()
            val searchJson = JSONObject(searchResponse)
            val resultsArray = searchJson.getJSONArray("results")
            
            if (resultsArray.length() > 0) {
                val firstResult = resultsArray.getJSONObject(0)
                val mediaType = firstResult.optString("media_type", "movie")
                val id = firstResult.getLong("id")
                
                val imagesUrl = "$BASE_URL/$mediaType/$id/images?api_key=$API_KEY&include_image_language=pt,en,null"
                val imagesResponse = URL(imagesUrl).readText()
                val imagesJson = JSONObject(imagesResponse)
                val logosArray = imagesJson.getJSONArray("logos")
                
                val allLogos = mutableListOf<Pair<String, Double>>()
                
                for (i in 0 until logosArray.length()) {
                    val logo = logosArray.getJSONObject(i)
                    val filePath = logo.optString("file_path", "")
                    val voteAverage = logo.optDouble("vote_average", 0.0)
                    
                    if (filePath.isNotEmpty()) {
                        val fullUrl = "https://image.tmdb.org/t/p/original$filePath"
                        allLogos.add(fullUrl to voteAverage)
                    }
                }
                
                val sortedLogos = allLogos.sortedByDescending { it.second }
                sortedLogos.forEach { results.add(it.first) }
            }
            
            results
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    suspend fun getAllLogos(mediaType: String, id: Long): List<String> = withContext(Dispatchers.IO) {
        try {
            val results = mutableListOf<String>()
            val url = "$BASE_URL/$mediaType/$id/images?api_key=$API_KEY&include_image_language=pt,en,null"
            val response = URL(url).readText()
            val json = JSONObject(response)
            val logosArray = json.getJSONArray("logos")
            
            val allLogos = mutableListOf<Pair<String, Double>>()
            
            for (i in 0 until logosArray.length()) {
                val logo = logosArray.getJSONObject(i)
                val filePath = logo.optString("file_path", "")
                val voteAverage = logo.optDouble("vote_average", 0.0)
                
                if (filePath.isNotEmpty()) {
                    val fullUrl = "https://image.tmdb.org/t/p/original$filePath"
                    allLogos.add(fullUrl to voteAverage)
                }
            }
            
            val sortedLogos = allLogos.sortedByDescending { it.second }
            sortedLogos.forEach { results.add(it.first) }
            results
        } catch (e: Exception) {
            emptyList()
        }
    }
}