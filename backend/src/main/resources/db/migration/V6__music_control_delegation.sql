CREATE TABLE device_delegations (
    device_id        UUID        NOT NULL REFERENCES devices (id) ON DELETE CASCADE,
    delegate_user_id UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    owner_id         UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (device_id, delegate_user_id)
);

CREATE INDEX idx_device_delegations_delegate ON device_delegations (delegate_user_id);

CREATE TABLE device_playback_states (
    device_id        UUID        PRIMARY KEY REFERENCES devices (id) ON DELETE CASCADE,
    current_track_id UUID        NULL REFERENCES tracks (id) ON DELETE SET NULL,
    is_playing       BOOLEAN     NOT NULL DEFAULT FALSE,
    position_ms      BIGINT      NOT NULL DEFAULT 0,
    updated_by       UUID        NULL REFERENCES users (id) ON DELETE SET NULL,
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
