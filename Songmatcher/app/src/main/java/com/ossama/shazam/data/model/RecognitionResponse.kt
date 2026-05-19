package com.ossama.shazam.data.model

import com.google.gson.annotations.SerializedName

/**
 * ═══════════════════════════════════════════════════════════════════
 * RecognitionResponse — Shazam RapidAPI Response Data Models
 * ═══════════════════════════════════════════════════════════════════
 *
 * Maps the JSON response from the Shazam "detect" endpoint on RapidAPI.
 * The real API returns a deeply nested JSON structure. We only model
 * the fields we need for the UI — Gson silently ignores the rest.
 *
 * Endpoint: POST https://shazam.p.rapidapi.com/songs/v2/detect
 *
 * Simplified JSON shape we care about:
 * {
 *   "track": {
 *     "title": "Bohemian Rhapsody",
 *     "subtitle": "Queen",
 *     "share": { "image": "https://..." },
 *     "sections": [
 *       { "type": "SONG", "metadata": [ { "title": "Album", "text": "A Night at the Opera" }, ... ] }
 *     ],
 *     "images": { "coverart": "https://...", "coverarthq": "https://..." },
 *     "genres": { "primary": "Rock" },
 *     "url": "https://www.shazam.com/..."
 *   }
 * }
 */
data class RecognitionResponse(
    @SerializedName("track")
    val track: TrackInfo?
)

data class TrackInfo(
    @SerializedName("key")
    val key: String,

    @SerializedName("title")
    val title: String,

    @SerializedName("subtitle")
    val artist: String,

    @SerializedName("images")
    val images: TrackImages?,

    @SerializedName("genres")
    val genres: TrackGenres?,

    @SerializedName("sections")
    val sections: List<TrackSection>?,

    @SerializedName("url")
    val shazamUrl: String?,

    @SerializedName("share")
    val share: TrackShare?
) {
    /** Extracts the album name from the SONG section metadata, if available. */
    val album: String?
        get() = sections
            ?.firstOrNull { it.type == "SONG" }
            ?.metadata
            ?.firstOrNull { it.title == "Album" }
            ?.text

    /** Extracts the release year from the SONG section metadata, if available. */
    val releaseYear: String?
        get() = sections
            ?.firstOrNull { it.type == "SONG" }
            ?.metadata
            ?.firstOrNull { it.title == "Released" }
            ?.text

    /** Extracts the record label from the SONG section metadata, if available. */
    val label: String?
        get() = sections
            ?.firstOrNull { it.type == "SONG" }
            ?.metadata
            ?.firstOrNull { it.title == "Label" }
            ?.text

    /** Extracts the lyrics from the LYRICS section, if available. */
    val lyrics: List<String>?
        get() = sections
            ?.firstOrNull { it.type == "LYRICS" }
            ?.lyrics

    /** Best available cover art URL. */
    val coverArtUrl: String?
        get() = images?.coverArtHq ?: images?.coverArt ?: share?.image
}

data class TrackImages(
    @SerializedName("coverart")
    val coverArt: String?,

    @SerializedName("coverarthq")
    val coverArtHq: String?,

    @SerializedName("background")
    val background: String?
)

data class TrackGenres(
    @SerializedName("primary")
    val primary: String?
)

data class TrackSection(
    @SerializedName("type")
    val type: String?,

    @SerializedName("metadata")
    val metadata: List<TrackMetadata>?,

    @SerializedName("text")
    val lyrics: List<String>?
)

data class TrackMetadata(
    @SerializedName("title")
    val title: String?,

    @SerializedName("text")
    val text: String?
)

data class TrackShare(
    @SerializedName("image")
    val image: String?
)
