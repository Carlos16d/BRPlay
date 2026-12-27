package com.example.mynative.brplay.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.example.mynative.brplay.models.*

class StorageManager(context: Context) {
    private val prefs: SharedPreferences = 
        context.getSharedPreferences("BRPlay", Context.MODE_PRIVATE)
    private val gson = Gson()

    // ===== AUTENTICAÇÃO =====
    fun saveLoginState(isLoggedIn: Boolean) {
        prefs.edit().putBoolean("is_logged_in", isLoggedIn).apply()
    }

    fun isLoggedIn(): Boolean {
        return prefs.getBoolean("is_logged_in", false)
    }

    // ===== PERFIS =====
    fun saveProfiles(profiles: List<UserProfile>) {
        prefs.edit().putString("profiles", gson.toJson(profiles)).apply()
    }

    fun loadProfiles(): List<UserProfile> {
        val json = prefs.getString("profiles", null) ?: return defaultProfiles()
        return try {
            gson.fromJson(json, object : TypeToken<List<UserProfile>>() {}.type)
        } catch (e: Exception) {
            defaultProfiles()
        }
    }

    fun saveCurrentProfile(profileId: Long) {
        prefs.edit().putLong("current_profile", profileId).apply()
    }

    fun getCurrentProfileId(): Long? {
        val id = prefs.getLong("current_profile", -1)
        return if (id != -1L) id else null
    }

    fun getCurrentProfile(): UserProfile? {
        val id = getCurrentProfileId() ?: return null
        return loadProfiles().find { it.id == id }
    }

    // ===== AVATARES =====
    fun saveAvatars(avatars: List<Avatar>) {
        prefs.edit().putString("avatars", gson.toJson(avatars)).apply()
    }

    fun loadAvatars(): List<Avatar> {
        val json = prefs.getString("avatars", null) ?: return defaultAvatars()
        return try {
            gson.fromJson(json, object : TypeToken<List<Avatar>>() {}.type)
        } catch (e: Exception) {
            defaultAvatars()
        }
    }

    // ===== DADOS DO APP =====
    fun saveAppData(data: AppData) {
        prefs.edit().putString("app_data", gson.toJson(data)).apply()
    }

    fun loadAppData(): AppData {
        val json = prefs.getString("app_data", null) ?: return defaultAppData()
        return try {
            gson.fromJson(json, AppData::class.java)
        } catch (e: Exception) {
            defaultAppData()
        }
    }

    // ===== MINHA LISTA =====
    fun saveMyList(profileId: Long, movies: List<Movie>) {
        prefs.edit().putString("mylist_$profileId", gson.toJson(movies)).apply()
    }

    fun loadMyList(profileId: Long): List<Movie> {
        val json = prefs.getString("mylist_$profileId", null) ?: return emptyList()
        return try {
            gson.fromJson(json, object : TypeToken<List<Movie>>() {}.type)
        } catch (e: Exception) {
            emptyList()
        }
    }

    // ===== PREFERÊNCIAS =====
    fun savePreference(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    fun getPreference(key: String, default: String = ""): String {
        return prefs.getString(key, default) ?: default
    }

    // ===== LOGOUT =====
    fun logout() {
        prefs.edit().apply {
            remove("current_profile")
            putBoolean("is_logged_in", false)
        }.apply()
    }

    // ===== LIMPAR DADOS =====
    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private fun defaultProfiles(): List<UserProfile> {
        return listOf(
            UserProfile(
                id = 1,
                name = "Lucas",
                avatarEmoji = "🍿",
                colorIndex = 0
            ),
            UserProfile(
                id = 2,
                name = "Convidado",
                avatarEmoji = "🎬",
                colorIndex = 1
            )
        )
    }

    private fun defaultAvatars(): List<Avatar> {
        return listOf(
            Avatar(
                id = 1,
                name = "Netflix Avatar 1",
                imageUrl = "https://loodibee.com/wp-content/uploads/Netflix-avatar-1.png",
                colorIndex = 0
            ),
            Avatar(
                id = 2,
                name = "Netflix Avatar 2",
                imageUrl = "https://loodibee.com/wp-content/uploads/Netflix-avatar-2.png",
                colorIndex = 1
            ),
            Avatar(
                id = 3,
                name = "Netflix Avatar 3",
                imageUrl = "https://loodibee.com/wp-content/uploads/Netflix-avatar-3.png",
                colorIndex = 2
            )
        )
    }

    private fun defaultAppData(): AppData {
        return AppData(
            banner = Banner(
                title = "",
                subtitle = "",
                trailerUrl = ""
            ),
            carousels = mutableListOf(
                Carousel(
                    name = "Em Alta",
                    movies = mutableListOf()
                ),
                Carousel(
                    name = "Séries",
                    movies = mutableListOf()
                ),
                Carousel(
                    name = "Filmes",
                    movies = mutableListOf()
                )
            )
        )
    }
}