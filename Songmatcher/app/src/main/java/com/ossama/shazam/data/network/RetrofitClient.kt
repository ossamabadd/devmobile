package com.ossama.shazam.data.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * ═══════════════════════════════════════════════════════════════════
 * RetrofitClient — Singleton Network Client for Shazam RapidAPI
 * ═══════════════════════════════════════════════════════════════════
 *
 * Provides a lazily-initialized, thread-safe Retrofit instance
 * configured for the Shazam API on RapidAPI.
 *
 * Base URL: https://shazam.p.rapidapi.com/
 *
 * Architecture decisions:
 * • Singleton via `object` — Single OkHttpClient connection pool.
 * • Generous write timeout (60s) — Audio data upload can be slow on mobile.
 * • GsonConverterFactory — Maps the nested Shazam JSON response automatically.
 */
object RetrofitClient {

    private const val BASE_URL = "https://shazam.p.rapidapi.com/"

    /**
     * OkHttp client with logging and appropriate timeouts for
     * uploading audio payloads over mobile networks.
     */
    private val okHttpClient: OkHttpClient by lazy {
        val loggingInterceptor = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.HEADERS
        }

        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    /**
     * Lazily-built Retrofit instance.
     * Access the Shazam API service via: RetrofitClient.shazamApi
     */
    val shazamApi: ShazamApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ShazamApi::class.java)
    }
}
