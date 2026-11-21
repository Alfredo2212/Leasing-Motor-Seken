-- Auth internal HQ — terpisah total dari user CORE buyer.

CREATE TABLE hq_users (
    id            BIGSERIAL PRIMARY KEY,
    username      VARCHAR(64)  NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    full_name     VARCHAR(128) NOT NULL,
    aktif         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_hq_users_username UNIQUE (username)
);

CREATE INDEX idx_hq_users_aktif ON hq_users (aktif);

INSERT INTO hq_meta (meta_key, meta_value)
VALUES ('phase_17_1_users', 'hq_users')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
