-- PHASE 6.3 — cache titik Denah aktif dari CORE (tanpa PNG Google).

CREATE TABLE IF NOT EXISTS edge_denah_titik (
    id           BIGSERIAL PRIMARY KEY,
    ref          VARCHAR(64)  NOT NULL UNIQUE,
    debitur_id   BIGINT       NOT NULL,
    cif          VARCHAR(16)  NOT NULL,
    label        VARCHAR(160) NOT NULL,
    lat          DOUBLE PRECISION NOT NULL,
    lng          DOUBLE PRECISION NOT NULL,
    foto         BYTEA,
    pushed_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_edge_denah_cif ON edge_denah_titik (cif);

INSERT INTO edge_meta (meta_key, meta_value)
VALUES ('schema_edge_denah_titik', 'V7')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
