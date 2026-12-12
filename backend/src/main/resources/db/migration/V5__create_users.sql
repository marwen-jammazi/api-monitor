CREATE TABLE users (
                       id            BIGSERIAL PRIMARY KEY,
                       email         VARCHAR(254) NOT NULL UNIQUE,
                       password_hash VARCHAR(100) NOT NULL,
                       guest         BOOLEAN      NOT NULL DEFAULT FALSE,
                       created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);