package com.example.mynative.brplay.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "brplay_prefs")
val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

class Prefs(private val context: Context) {
    private val logged = longPreferencesKey("logged_profile_id")
    private val glass = intPreferencesKey("glass_opacity")
    private val bannerKey = stringPreferencesKey("banner_json")

    val activeProfileId: Flow<Long?> = context.dataStore.data.map { it[logged] }
    val glassOpacity: Flow<Int> = context.dataStore.data.map { it[glass] ?: 38 }
    val banner: Flow<Banner> = context.dataStore.data.map { raw ->
        raw[bannerKey]?.let { runCatching { json.decodeFromString<Banner>(it) }.getOrNull() } ?: Banner()
    }

    suspend fun setActiveProfile(id: Long?) = context.dataStore.edit {
        if (id == null) it.remove(logged) else it[logged] = id
    }
    suspend fun setGlassOpacity(value: Int) = context.dataStore.edit { it[glass] = value.coerceIn(0, 100) }
    suspend fun setBanner(banner: Banner) = context.dataStore.edit {
        it[bannerKey] = json.encodeToString(Banner.serializer(), banner)
    }
}
