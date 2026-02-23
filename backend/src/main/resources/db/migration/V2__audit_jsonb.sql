ALTER TABLE audit_events
    ADD COLUMN IF NOT EXISTS metadata_json JSONB;

CREATE INDEX IF NOT EXISTS idx_audit_events_metadata_gin
    ON audit_events USING GIN (metadata_json);
