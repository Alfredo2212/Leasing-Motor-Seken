-- PHASE 7.2 — pool CIF Collector dari CORE.

CREATE TABLE IF NOT EXISTS edge_collector_pool (
    cif             VARCHAR(16)  PRIMARY KEY,
    debitur_id      BIGINT       NOT NULL,
    nama            VARCHAR(255) NOT NULL,
    norek_aktif     TEXT         NOT NULL,
    norek_pool_json TEXT,
    pushed_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_edge_collector_pool_nama ON edge_collector_pool (nama);

INSERT INTO edge_meta (meta_key, meta_value)
VALUES ('schema_edge_collector_pool', 'V8')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
