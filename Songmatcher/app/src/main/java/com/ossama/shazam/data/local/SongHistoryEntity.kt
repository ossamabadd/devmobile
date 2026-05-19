package com.ossama.shazam.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * ═══════════════════════════════════════════════════════════════════
 * SongHistoryEntity — Room Database Entity
 * ═══════════════════════════════════════════════════════════════════
 *
 * Represents a single recognized song stored in the local database.
 * Every successful recognition saves a row here so users can review
 * their Shazam history offline.
 *
 * Design decisions:
 * • Auto-generated ID — Simple primary key for ordering and deletion.
 * • Timestamp as Long — Stored as epoch millis for reliable sorting
 *   and timezone-independent storage.
 * • Nullable cover art — Not all songs have artwork in the API response.
 */
@Entity(tableName = "song_history")
data class SongHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val trackKey: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val genre: String? = null,
    val releaseYear: String? = null,
    val coverArtUrl: String? = null,
    val shazamUrl: String? = null,
    val lyrics: String? = null,

    /** Epoch millis when the song was recognized */
    val recognizedAt: Long = System.currentTimeMillis(),

    /** Geographic location where the song was recorded */
    val latitude: Double? = null,
    val longitude: Double? = null,

    /** Local file path to a photo captured at recognition time */
    val photoPath: String? = null
)
