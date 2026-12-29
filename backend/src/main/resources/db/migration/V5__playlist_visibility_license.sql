ALTER TABLE playlists
    ADD COLUMN visibility VARCHAR(16) NOT NULL DEFAULT 'PUBLIC',
    ADD COLUMN edit_license VARCHAR(16) NOT NULL DEFAULT 'EVERYONE';

CREATE TABLE playlist_invites (
    playlist_id UUID        NOT NULL REFERENCES playlists (id) ON DELETE CASCADE,
    user_id     UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (playlist_id, user_id)
);

CREATE INDEX idx_playlist_invites_user ON playlist_invites (user_id);
