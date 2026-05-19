-- ═══════════════════════════════════════════════════════════════════
-- discoveries — Stores every recognized song with context
-- ═══════════════════════════════════════════════════════════════════
-- Each row represents a single "discovery": a song the user recognized
-- along with their geographic location and an optional photo.

CREATE TABLE IF NOT EXISTS discoveries (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    song_title    TEXT         NOT NULL,
    artist        TEXT         NOT NULL,
    location_name TEXT,
    latitude      FLOAT8,
    longitude     FLOAT8,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    photo_base64  TEXT
);

-- Index for fast ordering on the history screen
CREATE INDEX idx_discoveries_created_at ON discoveries (created_at DESC);

-- Enable Row Level Security (required by Supabase)
ALTER TABLE discoveries ENABLE ROW LEVEL SECURITY;

-- Allow anonymous inserts and selects (local development policy)
CREATE POLICY "Allow anonymous access"
    ON discoveries
    FOR ALL
    USING (true)
    WITH CHECK (true);
