package com.kaisarnajar.muhasabah.data.cache

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** The last answer for one part of the API, as JSON. The server holds the data; this only makes it readable offline. */
@Entity(tableName = "cache")
data class CacheEntry(@PrimaryKey val key: String, val json: String, val savedAt: Long)

@Dao
abstract class CacheDao {
    @Query("SELECT * FROM cache WHERE `key` = :key")
    abstract fun observe(key: String): Flow<CacheEntry?>

    @Query("SELECT * FROM cache WHERE `key` = :key")
    abstract suspend fun get(key: String): CacheEntry?

    @Upsert
    abstract suspend fun put(entry: CacheEntry)

    @Query("DELETE FROM cache")
    abstract suspend fun clear()

    /** Changes a saved answer in one step, so two quick taps can't overwrite each other. */
    @Transaction
    open suspend fun update(key: String, transform: (String) -> String) {
        val entry = get(key) ?: return
        put(entry.copy(json = transform(entry.json)))
    }
}

@Database(entities = [CacheEntry::class], version = 1, exportSchema = false)
abstract class CacheDatabase : RoomDatabase() {
    abstract fun cache(): CacheDao
}
