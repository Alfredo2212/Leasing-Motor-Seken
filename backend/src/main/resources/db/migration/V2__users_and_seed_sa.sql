-- Phase 1.2.1 — tabel user minimal untuk session login SA
-- (menu / HAK / limit → Section 1.3)

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    username        VARCHAR(64)  NOT NULL,
    password_hash   VARCHAR(100) NOT NULL,
    full_name       VARCHAR(128) NOT NULL,
    is_active       BOOLEAN      NOT NULL DEFAULT TRUE,
    is_sa           BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_users_username UNIQUE (username)
);

CREATE INDEX idx_users_username ON users (username);

-- Seed SA dev (idempotent). Password plaintext: Admin@123 (BCrypt).
INSERT INTO users (username, password_hash, full_name, is_active, is_sa)
VALUES (
    'admin',
    '$2a$10$ePKwY.VRHurcxezvdmgHb.xYOtkxSoFFiKdbHgZNYQxNRDjLUhoK2',
    'Security Administrator',
    TRUE,
    TRUE
)
ON CONFLICT (username) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_auth', '1.2.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
