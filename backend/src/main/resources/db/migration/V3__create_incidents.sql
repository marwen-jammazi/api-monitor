CREATE TABLE incidents (
                           id          BIGSERIAL PRIMARY KEY,
                           monitor_id  BIGINT      NOT NULL REFERENCES monitors (id) ON DELETE CASCADE,
                           started_at  TIMESTAMPTZ NOT NULL,
                           resolved_at TIMESTAMPTZ,
                           last_error  VARCHAR(255)
);

CREATE INDEX idx_incidents_monitor_started ON incidents (monitor_id, started_at DESC);

-- the database itself guarantees at most one open incident per monitor
CREATE UNIQUE INDEX uq_one_open_incident ON incidents (monitor_id) WHERE resolved_at IS NULL;