CREATE TABLE monitors (
    id               BIGSERIAL PRIMARY KEY,
    name             VARCHAR(100)  NOT NULL,
    url              VARCHAR(2048) NOT NULL,
    interval_seconds INTEGER       NOT NULL DEFAULT 60 CHECK (interval_seconds >= 30),
    active           BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now()
);
