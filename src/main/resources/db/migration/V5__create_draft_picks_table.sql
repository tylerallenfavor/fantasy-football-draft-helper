CREATE TABLE draft_picks (
    id                UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    draft_id          UUID         NOT NULL REFERENCES drafts(id) ON DELETE CASCADE,
    player_id         UUID         REFERENCES players(id),
    sleeper_player_id VARCHAR(100),
    pick_number       INT          NOT NULL,
    round             INT          NOT NULL,
    roster_slot       INT,
    picked_by         VARCHAR(100),
    picked_at         TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_draft_picks_pick UNIQUE (draft_id, pick_number)
);

CREATE INDEX idx_draft_picks_draft_id ON draft_picks(draft_id);
CREATE INDEX idx_draft_picks_picked_by ON draft_picks(picked_by);
