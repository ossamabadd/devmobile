package com.ossama.shazam.data.network

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest

/**
 * ═══════════════════════════════════════════════════════════════════
 * SupabaseClientProvider — Singleton Supabase Client
 * ═══════════════════════════════════════════════════════════════════
 *
 * Provides a single, lazily-initialized SupabaseClient configured
 * for the local Supabase instance running via Docker.
 *
 * Important:
 * • The Android Emulator cannot reach the host machine's localhost
 *   directly. Instead, 10.0.2.2 is the special alias that maps to
 *   the host machine's loopback interface.
 * • The default local Supabase API port is 54321.
 * • The anon key below is the DEFAULT local development key that
 *   Supabase CLI generates. Run `supabase status` to confirm yours.
 */
object SupabaseClientProvider {

    // ┌──────────────────────────────────────────────────────────────┐
    // │  LOCAL SUPABASE CONFIGURATION                               │
    // │  Run `supabase status` after `supabase start` to get these. │
    // │  The values below are the Supabase CLI defaults.            │
    // └──────────────────────────────────────────────────────────────┘
    private const val SUPABASE_URL = "http://10.0.2.2:54321"
    private const val SUPABASE_ANON_KEY =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9." +
        "eyJpc3MiOiJzdXBhYmFzZS1kZW1vIiwicm9sZSI6ImFub24iLCJleHAiOjE5ODM4MTI5OTZ9." +
        "CRXP1A7WO_o0BopYoAhfG0Y9lk-lLUJEqoTxxPNvmY4"

    /**
     * The lazily-initialized SupabaseClient.
     * Only the Postgrest plugin is installed since we only need
     * database CRUD operations for the discoveries table.
     */
    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = SUPABASE_URL,
            supabaseKey = SUPABASE_ANON_KEY
        ) {
            install(Postgrest)
        }
    }
}
