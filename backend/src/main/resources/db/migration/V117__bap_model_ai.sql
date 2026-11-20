-- PHASE 5.2 — folder latih, model aktif, jadwal cek ulang X/Y.

CREATE TABLE IF NOT EXISTS bap_model_state (
    id                   SMALLINT PRIMARY KEY DEFAULT 1,
    model_version        INTEGER NOT NULL DEFAULT 0,
    model_relative_path  VARCHAR(512),
    train_status         VARCHAR(16) NOT NULL DEFAULT 'IDLE',
    train_start          TIMESTAMPTZ,
    train_finish         TIMESTAMPTZ,
    train_error          VARCHAR(500),
    train_source         VARCHAR(16),
    train_lookback       INTEGER,
    cek_interval_menit   INTEGER NOT NULL DEFAULT 10,
    cek_hari_kerja       INTEGER NOT NULL DEFAULT 3,
    last_cek_at          TIMESTAMPTZ,
    CONSTRAINT chk_bap_model_state_id CHECK (id = 1),
    CONSTRAINT chk_bap_model_train_status CHECK (train_status IN ('IDLE', 'RUNNING', 'FAILED'))
);

INSERT INTO bap_model_state (id)
VALUES (1)
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS bap_model_folder (
    id          BIGSERIAL PRIMARY KEY,
    label       VARCHAR(120) NOT NULL,
    ikut_cetak  BOOLEAN NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_bap_model_folder_label UNIQUE (label)
);

CREATE TABLE IF NOT EXISTS bap_model_train_file (
    id             BIGSERIAL PRIMARY KEY,
    folder_id      BIGINT NOT NULL REFERENCES bap_model_folder (id) ON DELETE CASCADE,
    original_name  VARCHAR(255) NOT NULL,
    sha256         CHAR(64) NOT NULL,
    size_bytes     BIGINT NOT NULL,
    relative_path  VARCHAR(512) NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_bap_model_train_file_folder ON bap_model_train_file (folder_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_bap_model_ai', 'V117')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
