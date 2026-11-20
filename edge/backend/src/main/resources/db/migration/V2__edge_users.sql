-- PHASE 2.4 — mirror user dari CORE (upsert by core_user_id).

CREATE TABLE IF NOT EXISTS edge_users (
    core_user_id       BIGINT PRIMARY KEY,
    username           VARCHAR(64)  NOT NULL,
    password_hash      VARCHAR(100) NOT NULL,
    full_name          VARCHAR(128) NOT NULL,
    jabatan            VARCHAR(128),
    role_label         VARCHAR(128),
    edge_access        BOOLEAN      NOT NULL DEFAULT TRUE,
    account_active     BOOLEAN      NOT NULL DEFAULT TRUE,
    edge_menu_codes    TEXT         NOT NULL DEFAULT '[]',
    home_branch        VARCHAR(32),
    core_updated_at    TIMESTAMPTZ,
    pushed_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_edge_users_username UNIQUE (username)
);

CREATE INDEX IF NOT EXISTS idx_edge_users_username ON edge_users (username);

INSERT INTO edge_meta (meta_key, meta_value)
VALUES ('schema_edge_users', 'V2')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
