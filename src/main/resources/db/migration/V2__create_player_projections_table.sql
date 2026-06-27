CREATE TABLE player_projections (
    id               UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    player_id        UUID        NOT NULL REFERENCES players(id) ON DELETE CASCADE,
    season           INTEGER     NOT NULL,
    week             INTEGER,
    projected_points NUMERIC(8, 2),
    source           VARCHAR(50) NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_player_projections UNIQUE (player_id, season, week, source)
);

CREATE INDEX idx_projections_player_id   ON player_projections(player_id);
CREATE INDEX idx_projections_season_week ON player_projections(season, week);
