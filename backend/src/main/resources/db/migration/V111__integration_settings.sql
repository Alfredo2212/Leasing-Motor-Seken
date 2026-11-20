-- PHASE 2.6 — SMTP + Google API key (singleton; secret tidak di-echo ke API).

CREATE TABLE IF NOT EXISTS integration_settings (
    id                  SMALLINT PRIMARY KEY DEFAULT 1,
    smtp_host           VARCHAR(255),
    smtp_port           INTEGER,
    smtp_username       VARCHAR(255),
    smtp_password       VARCHAR(512),
    smtp_from_email     VARCHAR(255),
    smtp_from_name      VARCHAR(128),
    smtp_use_tls        BOOLEAN NOT NULL DEFAULT TRUE,
    google_api_key      VARCHAR(512),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_integration_settings_singleton CHECK (id = 1),
    CONSTRAINT chk_smtp_port_range CHECK (smtp_port IS NULL OR (smtp_port >= 1 AND smtp_port <= 65535))
);

INSERT INTO integration_settings (id)
VALUES (1)
ON CONFLICT (id) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_integration_settings', 'V111')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
