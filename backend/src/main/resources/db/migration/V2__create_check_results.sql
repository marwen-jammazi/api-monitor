ALTER TABLE monitors ADD COLUMN next_check_at TIMESTAMPTZ NOT NULL DEFAULT now();

CREATE TABLE check_results (
                               id          BIGSERIAL PRIMARY KEY,
                               monitor_id  BIGINT      NOT NULL REFERENCES monitors (id) ON DELETE CASCADE,
                               checked_at  TIMESTAMPTZ NOT NULL,
                               status_code INTEGER,
                               latency_ms  INTEGER     NOT NULL,
                               success     BOOLEAN     NOT NULL,
                               error       VARCHAR(255)
);

CREATE INDEX idx_check_results_monitor_time ON check_results (monitor_id, checked_at DESC);
