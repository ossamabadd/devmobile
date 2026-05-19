package com.ossama.shazam.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * ═══════════════════════════════════════════════════════════════════
 * SongHistoryDao — Data Access Object for Song History
 * ═══════════════════════════════════════════════════════════════════
 *
 * Defines all database operations for the song_history table.
 *
 * Design decisions:
 * • Flow return types — Room emits new values whenever the table changes,
 *   so the UI automatically refreshes when a new song is recognized.
 * • Descending order — Most recent recognitions appear first.
 * • Suspend insert/delete — These are one-shot operations that complete
 *   on a background dispatcher.
 */
@Dao
interface SongHistoryDao {

    /** Observes all songs ordered by most recently recognized first. */
    @Query("SELECT * FROM song_history ORDER BY recognizedAt DESC")
    fun getAllSongs(): Flow<List<SongHistoryEntity>>

    @Query("SELECT * FROM song_history WHERE trackKey = :trackKey LIMIT 1")
    fun getSongByKey(trackKey: String): Flow<SongHistoryEntity?>

    /** Inserts a newly recognized song. Replaces on conflict (shouldn't happen with auto-ID). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSong(song: SongHistoryEntity)

    /** Deletes a specific song from history. */
    @Delete
    suspend fun deleteSong(song: SongHistoryEntity)

    /** Deletes all songs from history. */
    @Query("DELETE FROM song_history")
    suspend fun deleteAllSongs()

    /** Returns the total count of recognized songs. */
    @Query("SELECT COUNT(*) FROM song_history")
    fun getSongCount(): Flow<Int>

    /** Updates the photo path for a given song. */
    @Query("UPDATE song_history SET photoPath = :photoPath WHERE trackKey = :trackKey")
    suspend fun updatePhotoPath(trackKey: String, photoPath: String)

    /** Updates the lyrics for a given song (e.g. after fetching from AI). */
    @Query("UPDATE song_history SET lyrics = :lyrics WHERE trackKey = :trackKey")
    suspend fun updateLyrics(trackKey: String, lyrics: String)
}
