package com.ossama.shazam.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * ═══════════════════════════════════════════════════════════════════
 * ShazamDatabase — Room Database Singleton
 * ═══════════════════════════════════════════════════════════════════
 *
 * The single Room database for the entire app. Contains only the
 * song_history table for now, but the architecture supports adding
 * more entities (e.g., playlists, favorites) in future versions.
 *
 * Design decisions:
 * • Singleton with double-checked locking — Thread-safe lazy initialization
 *   ensuring only one database connection exists across the app lifecycle.
 * • Application context — Avoids Activity memory leaks.
 * • Export schema = false — We're not versioning the schema file for now.
 *   For production, set to true and provide a migration strategy.
 */
@Database(
    entities = [SongHistoryEntity::class],
    version = 5,
    exportSchema = false
)
abstract class ShazamDatabase : RoomDatabase() {

    abstract fun songHistoryDao(): SongHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: ShazamDatabase? = null

        fun getInstance(context: Context): ShazamDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ShazamDatabase::class.java,
                    "shazam_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
