CREATE TABLE user_teams (
    id          UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    draft_id    UUID        NOT NULL REFERENCES drafts(id) ON DELETE CASCADE,
    player_id   UUID        NOT NULL REFERENCES players(id),
    drafted_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_user_teams_draft_player UNIQUE (draft_id, player_id)
);

CREATE INDEX idx_user_teams_draft_id ON user_teams(draft_id);
