package com.ossama.shazam.data.network

import android.util.Log
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

/**
 * ═══════════════════════════════════════════════════════════════════
 * GeminiApiHelper — Lightweight Gemini REST API Client
 * ═══════════════════════════════════════════════════════════════════
 *
 * Calls the Gemini REST API directly via OkHttp (which is already
 * in the project for Retrofit). This avoids pulling in the official
 * generativeai SDK, which bundles Ktor 2.x and conflicts with
 * Supabase's Ktor 3.x dependency.
 *
 * Endpoint:
 *   POST https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent?key={apiKey}
 *
 * Usage:
 *   val fact = GeminiApiHelper.generateContent("Tell me about...", apiKey)
 */
object GeminiApiHelper {

    private const val TAG = "GeminiApiHelper"
    private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"

    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    /**
     * Sends a text prompt to the Gemini API and returns the generated text.
     *
     * @param prompt    The text prompt to send
     * @param apiKey    Your Gemini API key from https://aistudio.google.com/apikey
     * @param modelName The model to use (default: gemini-1.5-flash)
     * @return The generated text response, or null if the request fails
     */
    suspend fun generateContent(
        prompt: String,
        apiKey: String,
        modelName: String = "gemini-flash-latest"
    ): String? = withContext(Dispatchers.IO) {
        try {
            val requestBody = GeminiRequest(
                contents = listOf(
                    Content(
                        parts = listOf(Part(text = prompt))
                    )
                )
            )

            val jsonBody = gson.toJson(requestBody)
            val url = "$BASE_URL/$modelName:generateContent?key=$apiKey"

            val request = Request.Builder()
                .url(url)
                .post(jsonBody.toRequestBody("application/json".toMediaTypeOrNull()))
                .build()

            val response = client.newCall(request).execute()

            if (response.isSuccessful) {
                val responseBody = response.body?.string()
                val geminiResponse = gson.fromJson(responseBody, GeminiResponse::class.java)
                val text = geminiResponse?.candidates?.firstOrNull()
                    ?.content?.parts?.firstOrNull()?.text

                Log.d(TAG, "✅ Gemini response received (${text?.length ?: 0} chars)")
                text
            } else {
                Log.e(TAG, "❌ Gemini API error: ${response.code} — ${response.body?.string()}")
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Gemini API call failed: ${e.message}", e)
            null
        }
    }

    // ── Request Models ──

    private data class GeminiRequest(
        val contents: List<Content>
    )

    private data class Content(
        val parts: List<Part>
    )

    private data class Part(
        val text: String
    )

    // ── Response Models ──

    private data class GeminiResponse(
        val candidates: List<Candidate>?
    )

    private data class Candidate(
        val content: CandidateContent?
    )

    private data class CandidateContent(
        val parts: List<CandidatePart>?
    )

    private data class CandidatePart(
        val text: String?
    )
}
