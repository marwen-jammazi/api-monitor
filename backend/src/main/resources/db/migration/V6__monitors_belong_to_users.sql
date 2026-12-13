-- no real data exists yet, so we start clean (this also removes your local test monitors)
DELETE FROM monitors;

ALTER TABLE monitors ADD COLUMN user_id BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE;

CREATE INDEX idx_monitors_user ON monitors (user_id);