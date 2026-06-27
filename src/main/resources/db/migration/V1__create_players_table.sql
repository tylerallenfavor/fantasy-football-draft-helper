CREATE TABLE players (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    sleeper_id    VARCHAR(50)  NOT NULL,
    name          VARCHAR(255) NOT NULL,
    position      VARCHAR(10)  NOT NULL,
    nfl_team      VARCHAR(10),
    status        VARCHAR(50),
    injury_status VARCHAR(50),
    age           INTEGER,
    years_exp     INTEGER,
    adp           NUMERIC(8, 2),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_players_sleeper_id UNIQUE (sleeper_id)
);

CREATE INDEX idx_players_position ON players(position);
CREATE INDEX idx_players_nfl_team  ON players(nfl_team);
CREATE INDEX idx_players_adp       ON players(adp);
