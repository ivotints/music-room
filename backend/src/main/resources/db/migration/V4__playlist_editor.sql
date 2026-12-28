CREATE TABLE playlists (
    id         UUID         PRIMARY KEY,
    owner_id   UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title      VARCHAR(255) NOT NULL,
    version    BIGINT       NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_playlists_owner ON playlists (owner_id);

CREATE TABLE playlist_tracks (
    playlist_id UUID           NOT NULL REFERENCES playlists (id) ON DELETE CASCADE,
    track_id    UUID           NOT NULL REFERENCES tracks (id) ON DELETE CASCADE,
    position    NUMERIC(38,18) NOT NULL,
    added_by    UUID           NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    PRIMARY KEY (playlist_id, track_id)
);

CREATE INDEX idx_playlist_tracks_position
    ON playlist_tracks (playlist_id, position, created_at, track_id);
