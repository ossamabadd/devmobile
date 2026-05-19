package com.ossama.shazam.ui.navigation

/**
 * Navigation route constants for the app's screens.
 */
object Routes {
    const val RECOGNITION = "recognition"
    const val HISTORY = "history"
    const val CONCERTS = "concerts"
    const val SONG_DETAILS = "song_details/{songId}"
    const val LYRICS = "lyrics/{songId}"
    const val CAMERA = "camera/{songId}"
    
    fun createSongDetailsRoute(songId: String) = "song_details/${java.net.URLEncoder.encode(songId, "UTF-8")}"
    fun createLyricsRoute(songId: String) = "lyrics/${java.net.URLEncoder.encode(songId, "UTF-8")}"
    fun createCameraRoute(songId: String) = "camera/${java.net.URLEncoder.encode(songId, "UTF-8")}"
}
