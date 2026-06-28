CREATE TABLE leagues (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    platform         VARCHAR(20)  NOT NULL,
    external_id      VARCHAR(100) NOT NULL,
    name             VARCHAR(255) NOT NULL,
    scoring_format   VARCHAR(20)  NOT NULL,
    roster_positions JSONB        NOT NULL DEFAULT '[]',
    scoring_settings JSONB,
    team_count       INTEGER      NOT NULL,
    season           INTEGER      NOT NULL,
    CONSTRAINT uk_leagues_platform_external UNIQUE (platform, external_id)
);

CREATE INDEX idx_leagues_season   ON leagues(season);
CREATE INDEX idx_leagues_platform ON leagues(platform);
