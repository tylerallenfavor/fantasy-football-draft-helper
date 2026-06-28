CREATE TABLE drafts (
    id                UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    league_id         UUID        NOT NULL REFERENCES leagues(id) ON DELETE CASCADE,
    external_draft_id VARCHAR(100) NOT NULL,
    status            VARCHAR(20) NOT NULL,
    draft_order       JSONB,
    settings          JSONB,
    started_at        TIMESTAMPTZ,
    CONSTRAINT uk_drafts_external_id UNIQUE (external_draft_id)
);

CREATE INDEX idx_drafts_league_id ON drafts(league_id);
CREATE INDEX idx_drafts_status    ON drafts(status);
