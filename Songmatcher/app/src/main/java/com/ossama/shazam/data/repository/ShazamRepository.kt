package com.ossama.shazam.data.repository

import com.ossama.shazam.data.local.ShazamDatabase
import com.ossama.shazam.data.local.SongHistoryEntity
import com.ossama.shazam.data.model.RecognitionResponse
import com.ossama.shazam.data.model.TrackInfo
import com.ossama.shazam.data.network.RetrofitClient
import kotlinx.coroutines.flow.Flow
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import android.util.Base64
import java.io.File


class ShazamRepository(
    private val database: ShazamDatabase
) {
    private val shazamApi = RetrofitClient.shazamApi
    private val songHistoryDao = database.songHistoryDao()

    companion object {
        private const val RAPID_API_KEY = "94cb51f080msh70c08ba2831b4a3p1d9312jsnc5ef97afa618"
        private const val RAPID_API_HOST = "shazam.p.rapidapi.com"
    }


    suspend fun recognizeSong(audioFile: File): RecognitionResponse {
        // Read the audio file and encode it as base64
        val audioBytes = audioFile.readBytes()
        val base64Audio = Base64.encodeToString(audioBytes, Base64.NO_WRAP)

        // Create request body as text/plain
        val requestBody = base64Audio.toRequestBody("text/plain".toMediaTypeOrNull())

        // Call the Shazam API
        val response = shazamApi.detectSong(
            apiKey = RAPID_API_KEY,
            apiHost = RAPID_API_HOST,
            body = requestBody
        )

        if (response.isSuccessful && response.body() != null) {
            val result = response.body()!!

            // Shazam returns an empty/null track when it can't identify the song
            if (result.track == null) {
                throw NoMatchException("Couldn't identify this song. Try again with clearer audio.")
            }

            return result
        } else {
            val errorMessage = when (response.code()) {
                401, 403 -> "Invalid API key. Please check your RapidAPI credentials."
                429 -> "Rate limit exceeded. Please wait a moment and try again."
                500, 502, 503 -> "Shazam service is temporarily unavailable. Try again later."
                else -> "Recognition failed (HTTP ${response.code()})"
            }
            throw Exception(errorMessage)
        }
    }

    /**
     * Saves a recognized track to local history.
     */
    suspend fun saveToHistory(track: TrackInfo, latitude: Double? = null, longitude: Double? = null) {
        val entity = SongHistoryEntity(
            trackKey = track.key,
            title = track.title,
            artist = track.artist,
            album = track.album,
            genre = track.genres?.primary,
            releaseYear = track.releaseYear,
            coverArtUrl = track.coverArtUrl,
            shazamUrl = track.shazamUrl,
            lyrics = track.lyrics?.joinToString("\n"),
            latitude = latitude,
            longitude = longitude
        )
        songHistoryDao.insertSong(entity)
    }

    /** Observes the full song history (reactive). */
    fun getSongHistory(): Flow<List<SongHistoryEntity>> = songHistoryDao.getAllSongs()
    
    /** Observes a specific song by its Shazam track key. */
    fun getSongByKey(trackKey: String): Flow<SongHistoryEntity?> = songHistoryDao.getSongByKey(trackKey)

    /** Observes the song count (reactive). */
    fun getSongCount(): Flow<Int> = songHistoryDao.getSongCount()

    /** Deletes a single song from history. */
    suspend fun deleteSong(song: SongHistoryEntity) = songHistoryDao.deleteSong(song)

    /** Clears all recognition history. */
    suspend fun clearHistory() = songHistoryDao.deleteAllSongs()

    /** Updates the photo path for a specific song. */
    suspend fun updatePhotoPath(trackKey: String, photoPath: String) =
        songHistoryDao.updatePhotoPath(trackKey, photoPath)

    /** Updates the lyrics for a specific song. */
    suspend fun updateLyrics(trackKey: String, lyrics: String) =
        songHistoryDao.updateLyrics(trackKey, lyrics)
}

/**
 * Thrown when Shazam can't identify the audio — distinct from network errors.
 */
class NoMatchException(message: String) : Exception(message)
