CREATE TABLE tracks (
    id          UUID         PRIMARY KEY,
    title       VARCHAR(255) NOT NULL,
    artist      VARCHAR(255) NOT NULL,
    media_path  VARCHAR(500) NOT NULL UNIQUE,
    duration_ms BIGINT       NULL,
    license     VARCHAR(32)  NOT NULL,
    source_url  VARCHAR(500) NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE events (
    id               UUID         PRIMARY KEY,
    owner_id         UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title            VARCHAR(255) NOT NULL,
    visibility       VARCHAR(16)  NOT NULL,
    vote_license     VARCHAR(16)  NOT NULL,
    latitude         DOUBLE PRECISION NULL,
    longitude        DOUBLE PRECISION NULL,
    radius_meters    INTEGER      NULL,
    starts_at        TIMESTAMPTZ  NULL,
    ends_at          TIMESTAMPTZ  NULL,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_events_owner ON events (owner_id);

CREATE TABLE event_invites (
    event_id  UUID NOT NULL REFERENCES events (id) ON DELETE CASCADE,
    user_id   UUID NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (event_id, user_id)
);

CREATE TABLE event_tracks (
    event_id   UUID        NOT NULL REFERENCES events (id) ON DELETE CASCADE,
    track_id   UUID        NOT NULL REFERENCES tracks (id) ON DELETE CASCADE,
    position   INTEGER     NOT NULL,
    added_by   UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (event_id, track_id),
    CONSTRAINT uq_event_track_position UNIQUE (event_id, position)
);

CREATE TABLE event_votes (
    event_id   UUID        NOT NULL REFERENCES events (id) ON DELETE CASCADE,
    track_id   UUID        NOT NULL REFERENCES tracks (id) ON DELETE CASCADE,
    user_id    UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (event_id, track_id, user_id)
);

CREATE INDEX idx_event_votes_event_track ON event_votes (event_id, track_id);

INSERT INTO tracks (id, title, artist, media_path, license)
VALUES
    ('00000000-0000-0000-0000-000000000001', 'Fur Elise', 'Ludwig van Beethoven', '/media/tracks/Fur_Elise.ogg', 'PUBLIC_DOMAIN'),
    ('00000000-0000-0000-0000-000000000002', 'La Marseillaise', 'Claude Joseph Rouget de Lisle', '/media/tracks/La_Marseillaise.ogg', 'PUBLIC_DOMAIN'),
    ('00000000-0000-0000-0000-000000000003', 'Bright Night', 'Little Glass Men', '/media/tracks/Little_Glass_Men_-_09_-_Bright_Night_020617_L2.ogg', 'PUBLIC_DOMAIN'),
    ('00000000-0000-0000-0000-000000000004', 'Moonlight Sonata', 'Ludwig van Beethoven', '/media/tracks/Ludwig_van_Beethoven_-_sonata_no._14_in_c_sharp_minor_''moonlight'',_op._27_no._2_-_i._adagio_sostenuto.ogg', 'PUBLIC_DOMAIN'),
    ('00000000-0000-0000-0000-000000000005', 'Clair de Lune', 'Claude Debussy', '/media/tracks/Moonlight_-_Clair_de_Lune_(As_the_rememberance_of_Sir_Debussy.ogg', 'PUBLIC_DOMAIN'),
    ('00000000-0000-0000-0000-000000000006', 'Eine kleine Nachtmusik', 'Wolfgang Amadeus Mozart', '/media/tracks/Mozart_-_Eine_kleine_Nachtmusik_-_1._Allegro.ogg', 'PUBLIC_DOMAIN');
