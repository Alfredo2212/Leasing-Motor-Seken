-- Phase 1 auth hardening foundation:
-- password policy columns, security audit log, session idle setting seed.
-- Decision: temp password (create/reset/unlock) sets password_changed_at = NOW()
-- and must_change_password = TRUE. Gate uses must_change; expiry uses age of password_changed_at.

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS failed_password_count INT NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS must_change_password BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS password_changed_at TIMESTAMPTZ NULL;

UPDATE users
SET password_changed_at = COALESCE(password_changed_at, updated_at, created_at, NOW())
WHERE password_changed_at IS NULL;

CREATE TABLE IF NOT EXISTS security_audit_events (
    id              BIGSERIAL PRIMARY KEY,
    event_type      VARCHAR(64)  NOT NULL,
    user_id         BIGINT       NULL,
    username        VARCHAR(64)  NULL,
    actor_user_id   BIGINT       NULL,
    actor_username  VARCHAR(64)  NULL,
    ip_address      VARCHAR(64)  NULL,
    detail          VARCHAR(512) NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_security_audit_events_created_at
    ON security_audit_events (created_at DESC);

CREATE INDEX IF NOT EXISTS idx_security_audit_events_user_id
    ON security_audit_events (user_id);

CREATE INDEX IF NOT EXISTS idx_security_audit_events_event_type
    ON security_audit_events (event_type);

CREATE TABLE IF NOT EXISTS security_settings (
    setting_key   VARCHAR(64)  PRIMARY KEY,
    setting_value VARCHAR(255) NOT NULL,
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

INSERT INTO security_settings (setting_key, setting_value)
VALUES ('session_idle_minutes', '15')
ON CONFLICT (setting_key) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_auth_password_security', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
