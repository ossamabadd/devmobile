package com.ossama.shazam.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ossama.shazam.data.network.GeminiApiHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import java.util.concurrent.ConcurrentHashMap
import com.ossama.shazam.audio.AudioRecorderHelper
import com.ossama.shazam.audio.AudioRecordingException
import com.ossama.shazam.data.local.ShazamDatabase
import com.ossama.shazam.data.local.SongHistoryEntity
import com.ossama.shazam.data.model.RecognitionResponse
import com.ossama.shazam.data.repository.NoMatchException
import com.ossama.shazam.data.repository.ShazamRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class RecognitionViewModel @Inject constructor(
    private val audioRecorder: AudioRecorderHelper,
    private val repository: ShazamRepository,
    private val locationHelper: com.ossama.shazam.location.LocationHelper
) : ViewModel() {

    companion object {
        private const val TAG = "RecognitionViewModel"
        private const val RECORDING_DURATION_MS = 6000L
        private const val GEMINI_API_KEY = "AIzaSyBh37MpIGvqabq9jIy_R7GWp8cZ4oT4NRI"
        private const val GEMINI_MODEL = "gemini-flash-latest"
    }

    // ── UI State ──
    private val _uiState = MutableStateFlow<RecognitionUiState>(RecognitionUiState.Idle)
    val uiState: StateFlow<RecognitionUiState> = _uiState.asStateFlow()

    private val _amplitude = MutableStateFlow(0)
    val amplitude: StateFlow<Int> = _amplitude.asStateFlow()

    // ── Song History (reactive from Room) ──
    val songHistory: StateFlow<List<SongHistoryEntity>> = repository.getSongHistory()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Cache song flows to prevent recreation on every recomposition.
    // Without this, each recomposition creates a new StateFlow starting
    // from null, causing the UI to flicker between "Unknown" and the
    // actual song name before stabilizing.
    private val songFlowCache = ConcurrentHashMap<String, StateFlow<SongHistoryEntity?>>()

    fun getSongByKey(trackKey: String): StateFlow<SongHistoryEntity?> =
        songFlowCache.getOrPut(trackKey) {
            repository.getSongByKey(trackKey)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000),
                    initialValue = null
                )
        }

    val songCount: StateFlow<Int> = repository.getSongCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    // Track the current recognition job for cancellation
    private var recognitionJob: Job? = null

    /**
     * Starts the full recognition pipeline:
     * 1. Record audio → 2. Upload to Shazam → 3. Save & display result → 4. Fetch AI fun fact
     */
    fun startRecognition() {
        if (_uiState.value is RecognitionUiState.Listening ||
            _uiState.value is RecognitionUiState.Analyzing
        ) {
            Log.w(TAG, "Recognition already in progress — ignoring tap")
            return
        }

        recognitionJob = viewModelScope.launch {
            try {
                // ── Phase 1: Record Audio ──
                _uiState.value = RecognitionUiState.Listening
                _amplitude.value = 0
                Log.d(TAG, "Phase 1: Recording audio (${RECORDING_DURATION_MS}ms)")

                val audioFile = audioRecorder.recordAudio(RECORDING_DURATION_MS) { currentAmplitude ->
                    _amplitude.value = currentAmplitude
                }

                // ── Phase 2: Send to Shazam API ──
                _uiState.value = RecognitionUiState.Analyzing
                Log.d(TAG, "Phase 2: Sending to Shazam API (${audioFile.length()} bytes)")

                val result = repository.recognizeSong(audioFile)

                // ── Phase 3: Save to History & Display ──
                val location = locationHelper.getCurrentLocation()
                
                result.track?.let { track ->
                    repository.saveToHistory(
                        track = track,
                        latitude = location?.latitude,
                        longitude = location?.longitude
                    )
                    Log.d(TAG, "Saved to history: ${track.title} by ${track.artist} at ${location?.latitude}, ${location?.longitude}")
                }

                _uiState.value = RecognitionUiState.Success(
                    response = result,
                    latitude = location?.latitude,
                    longitude = location?.longitude,
                    aiFunFact = null // Will be populated asynchronously
                )
                Log.d(TAG, "Recognition successful: ${result.track?.title}")

                // ── Phase 4: Fetch AI Fun Fact + Lyrics (async, non-blocking) ──
                val title = result.track?.title
                val artist = result.track?.artist
                val trackKey = result.track?.key
                if (title != null && artist != null) {
                    fetchAiFunFact(title, artist)
                    // If Shazam didn't return lyrics, fetch them via AI
                    if (result.track?.lyrics.isNullOrEmpty() && trackKey != null) {
                        fetchLyricsWithAI(trackKey, title, artist)
                    }
                }

                // Clean up temp file
                audioRecorder.cleanup()

            } catch (e: AudioRecordingException) {
                Log.e(TAG, "Recording failed", e)
                _uiState.value = RecognitionUiState.Error(
                    message = "Couldn't capture audio. Please check your microphone and try again.",
                    isRecordingError = true
                )
            } catch (e: NoMatchException) {
                Log.w(TAG, "No match found", e)
                _uiState.value = RecognitionUiState.Error(
                    message = e.message ?: "Couldn't identify this song. Try again with clearer audio.",
                    isRecordingError = false
                )
            } catch (e: Exception) {
                Log.e(TAG, "Recognition failed", e)
                _uiState.value = RecognitionUiState.Error(
                    message = e.message ?: "An unexpected error occurred. Please try again.",
                    isRecordingError = false
                )
            }
        }
    }

    /**
     * Uses the Gemini REST API to create a short, fun fact
     * about the recognized song. Updates the Success state in-place
     * once the response arrives.
     *
     * This runs as a fire-and-forget coroutine so the success card
     * appears immediately — the fun fact fades in when ready.
     *
     * Implementation note: We call the Gemini REST API directly via
     * OkHttp rather than using the official generativeai SDK, because
     * that SDK bundles Ktor 2.x which conflicts with Supabase's Ktor 3.x.
     *
     * @param title  The song title from Shazam recognition
     * @param artist The artist name from Shazam recognition
     */
    private fun fetchAiFunFact(title: String, artist: String) {
        viewModelScope.launch {
            try {
                val prompt = "Give me a short, fun and interesting 2-sentence fun fact " +
                        "about the song \"$title\" by $artist. " +
                        "Keep it concise, entertaining, and suitable for a music discovery app. " +
                        "Do not use any markdown formatting."

                Log.d(TAG, "🤖 Fetching AI fun fact for: $title by $artist")

                val funFact = GeminiApiHelper.generateContent(
                    prompt = prompt,
                    apiKey = GEMINI_API_KEY,
                    modelName = GEMINI_MODEL
                )

                if (!funFact.isNullOrEmpty()) {
                    // Update the current success state with the fun fact
                    val currentState = _uiState.value
                    if (currentState is RecognitionUiState.Success) {
                        _uiState.value = currentState.copy(aiFunFact = funFact.trim())
                        Log.d(TAG, "✅ AI fun fact received: $funFact")
                    }
                } else {
                    Log.w(TAG, "⚠️ Gemini returned an empty response")
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Failed to fetch AI fun fact: ${e.message}", e)
                // Non-critical — the UI still works without the fun fact
            }
        }
    }

    /** Cancels any in-progress recognition and returns to idle. */
    fun cancelRecognition() {
        recognitionJob?.cancel()
        recognitionJob = null
        _uiState.value = RecognitionUiState.Idle
        _amplitude.value = 0
        audioRecorder.cleanup()
        Log.d(TAG, "Recognition cancelled by user")
    }

    /** Resets the UI back to idle state. */
    fun resetState() {
        _uiState.value = RecognitionUiState.Idle
        _amplitude.value = 0
    }

    /** Deletes a single song from history. */
    fun deleteSong(song: SongHistoryEntity) {
        viewModelScope.launch {
            repository.deleteSong(song)
        }
    }

    /** Clears all recognition history. */
    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    /** Saves a captured photo path for a song in the database. */
    fun savePhotoForSong(trackKey: String, photoPath: String) {
        viewModelScope.launch {
            repository.updatePhotoPath(trackKey, photoPath)
            Log.d(TAG, "📸 Photo saved for song $trackKey: $photoPath")
        }
    }

    /**
     * Fetches lyrics for a song if they're not already stored in the database.
     * Called from LyricsScreen when the user opens lyrics and none are available.
     */
    fun fetchLyricsIfMissing(trackKey: String, title: String, artist: String) {
        viewModelScope.launch {
            fetchLyricsWithAI(trackKey, title, artist)
        }
    }

    /**
     * Synchronous version of fetchLyricsIfMissing that returns a boolean indicating success.
     * Useful for UI components that need to know if the fetch failed so they can show an error state.
     */
    suspend fun fetchLyricsIfMissingSync(trackKey: String, title: String, artist: String): Boolean {
        return fetchLyricsWithAI(trackKey, title, artist)
    }

    /**
     * Uses Gemini AI to fetch lyrics for a song and persists them to the database.
     * The Shazam detect endpoint often doesn't include lyrics, so this provides
     * a reliable fallback. The lyrics are saved to Room, so subsequent visits
     * to the LyricsScreen will show them instantly.
     * 
     * Returns true if lyrics were successfully fetched and saved, false otherwise.
     */
    private suspend fun fetchLyricsWithAI(trackKey: String, title: String, artist: String): Boolean {
        return try {
            val prompt = """Give me the complete lyrics for the song "$title" by $artist.
Return ONLY the lyrics text, with each line on a new line.
Do not include any introductions, explanations, section labels like [Chorus] or [Verse], or markdown formatting.
Just the raw song lyrics."""

            Log.d(TAG, "🎤 Fetching AI lyrics for: $title by $artist")

            val lyrics = GeminiApiHelper.generateContent(
                prompt = prompt,
                apiKey = GEMINI_API_KEY,
                modelName = GEMINI_MODEL
            )

            if (!lyrics.isNullOrBlank()) {
                repository.updateLyrics(trackKey, lyrics.trim())
                Log.d(TAG, "✅ AI lyrics saved for $title (${lyrics.length} chars)")
                true
            } else {
                Log.w(TAG, "⚠️ Gemini returned empty lyrics for $title")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to fetch AI lyrics: ${e.message}", e)
            false
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioRecorder.cleanup()
        Log.d(TAG, "ViewModel cleared — resources released")
    }
}

sealed interface RecognitionUiState {
    /** Default state — button shows "Tap to Listen" */
    data object Idle : RecognitionUiState

    /** Recording audio from microphone */
    data object Listening : RecognitionUiState

    /** Audio uploaded, waiting for Shazam API response */
    data object Analyzing : RecognitionUiState

    /** Recognition succeeded — display track information + AI fun fact */
    data class Success(
        val response: RecognitionResponse,
        val latitude: Double?,
        val longitude: Double?,
        val aiFunFact: String? = null
    ) : RecognitionUiState

    /** Something went wrong — show error with retry option */
    data class Error(
        val message: String,
        val isRecordingError: Boolean
    ) : RecognitionUiState
}
