package com.example.mynative.brplay.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "movies")
data class MovieEntity(
    @PrimaryKey val id: String,
    val title: String,
    val section: String,
    val json: String,
)

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: Long,
    val json: String,
)

@Dao
interface CatalogDao {
    @Query("SELECT * FROM movies ORDER BY section, title")
    fun observeMovies(): Flow<List<MovieEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMovies(items: List<MovieEntity>)

    @Query("DELETE FROM movies WHERE id = :id")
    suspend fun deleteMovie(id: String)

    @Query("DELETE FROM movies")
    suspend fun clearMovies()

    @Query("SELECT COUNT(*) FROM profiles")
    suspend fun profileCount(): Int

    @Query("SELECT * FROM profiles ORDER BY id")
    fun observeProfiles(): Flow<List<ProfileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfiles(items: List<ProfileEntity>)

    @Query("DELETE FROM profiles WHERE id = :id")
    suspend fun deleteProfile(id: Long)
}

@Database(entities = [MovieEntity::class, ProfileEntity::class], version = 1, exportSchema = false)
abstract class CatalogDatabase : RoomDatabase() {
    abstract fun dao(): CatalogDao

    companion object {
        @Volatile private var INSTANCE: CatalogDatabase? = null
        fun get(context: Context): CatalogDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    CatalogDatabase::class.java,
                    "brplay.db"
                ).build().also { INSTANCE = it }
            }
    }
}
