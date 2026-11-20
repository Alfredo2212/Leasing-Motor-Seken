-- PHASE 2.2 — koneksi CORE ↔ Edge (1 URL) + jadwal otomatisasi.

CREATE TABLE IF NOT EXISTS edge_connection_settings (
    id                  SMALLINT PRIMARY KEY DEFAULT 1,
    base_url            VARCHAR(512),
    api_key             VARCHAR(512),
    interval_minutes    INTEGER NOT NULL DEFAULT 5,
    last_run_at         TIMESTAMPTZ,
    last_status         VARCHAR(64),
    last_message        VARCHAR(512),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_edge_connection_singleton CHECK (id = 1),
    CONSTRAINT chk_edge_interval_positive CHECK (interval_minutes >= 1)
);

INSERT INTO edge_connection_settings (id, interval_minutes)
VALUES (1, 5)
ON CONFLICT (id) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_edge_connection_settings', 'V108')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
