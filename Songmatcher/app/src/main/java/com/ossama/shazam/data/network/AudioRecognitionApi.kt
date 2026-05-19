package com.ossama.shazam.data.network

import com.ossama.shazam.data.model.RecognitionResponse
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

/**
 * ═══════════════════════════════════════════════════════════════════
 * ShazamApi — Retrofit Service for Shazam RapidAPI
 * ═══════════════════════════════════════════════════════════════════
 *
 * Defines the HTTP contract for the Shazam song detection endpoint
 * hosted on RapidAPI.
 *
 * Endpoint: POST https://shazam.p.rapidapi.com/songs/v2/detect
 *
 * The request body is the raw audio bytes (NOT multipart).
 * The Shazam API expects the audio content as a raw binary body
 * with content-type: text/plain (base64 encoded audio).
 *
 * Required headers:
 * • x-rapidapi-key — Your RapidAPI subscription key
 * • x-rapidapi-host — "shazam.p.rapidapi.com"
 */
interface ShazamApi {

    /**
     * Sends a base64-encoded audio snippet for song detection.
     *
     * @param apiKey    Your RapidAPI key
     * @param apiHost   The RapidAPI host (always "shazam.p.rapidapi.com")
     * @param body      Base64-encoded raw audio bytes as text/plain
     * @return          Parsed recognition result
     */
    @POST("songs/v2/detect")
    suspend fun detectSong(
        @Header("x-rapidapi-key") apiKey: String,
        @Header("x-rapidapi-host") apiHost: String = "shazam.p.rapidapi.com",
        @Body body: RequestBody
    ): Response<RecognitionResponse>
}
