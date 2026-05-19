package com.ossama.shazam.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * ═══════════════════════════════════════════════════════════════════
 * DiscoveryHistory — Supabase Data Transfer Object
 * ═══════════════════════════════════════════════════════════════════
 *
 * Maps exactly to the `discoveries` table in the local Supabase
 * PostgreSQL database. Uses KotlinX Serialization for automatic
 * JSON encoding/decoding by the supabase-kt PostgREST client.
 *
 * Column mapping:
 * ┌─────────────────┬──────────────┬─────────────────────────────┐
 * │ Kotlin Property  │ SQL Column   │ Type                        │
 * ├─────────────────┼──────────────┼─────────────────────────────┤
 * │ id               │ id           │ UUID (auto-generated)       │
 * │ songTitle        │ song_title   │ TEXT NOT NULL                │
 * │ artist           │ artist       │ TEXT NOT NULL                │
 * │ locationName     │ location_name│ TEXT (nullable)              │
 * │ latitude         │ latitude     │ FLOAT8 (nullable)           │
 * │ longitude        │ longitude    │ FLOAT8 (nullable)           │
 * │ createdAt        │ created_at   │ TIMESTAMPTZ (auto-generated)│
 * │ photoBase64      │ photo_base64 │ TEXT (nullable)              │
 * └─────────────────┴──────────────┴─────────────────────────────┘
 *
 * Design decisions:
 * • `id` and `createdAt` default to null on insert so PostgreSQL
 *   generates them server-side (gen_random_uuid() and now()).
 * • @SerialName annotations map camelCase Kotlin names to
 *   snake_case PostgreSQL column names.
 */
@Serializable
data class DiscoveryHistory(
    /** Auto-generated UUID primary key. Null on insert. */
    @SerialName("id")
    val id: String? = null,

    /** The title of the recognized song. */
    @SerialName("song_title")
    val songTitle: String,

    /** The artist / performer name. */
    @SerialName("artist")
    val artist: String,

    /** Human-readable location name (e.g., "Casablanca, Morocco"). */
    @SerialName("location_name")
    val locationName: String? = null,

    /** GPS latitude where the song was recognized. */
    @SerialName("latitude")
    val latitude: Double? = null,

    /** GPS longitude where the song was recognized. */
    @SerialName("longitude")
    val longitude: Double? = null,

    /** Server-generated timestamp. Null on insert. */
    @SerialName("created_at")
    val createdAt: String? = null,

    /** Base64-encoded photo captured at the moment of recognition. */
    @SerialName("photo_base64")
    val photoBase64: String? = null
)
