-- PHASE 7.2 / 7.3 — staging feedback Collector.

CREATE TABLE IF NOT EXISTS edge_collector_feedback (
    id                  BIGSERIAL PRIMARY KEY,
    cif                 VARCHAR(16)  NOT NULL,
    jenis               VARCHAR(16)  NOT NULL,
    keterangan          VARCHAR(500) NOT NULL,
    foto                BYTEA,
    submitted_at        TIMESTAMPTZ  NOT NULL,
    submitter_user_id   BIGINT       NOT NULL,
    submitter_name      VARCHAR(160) NOT NULL,
    synced              BOOLEAN      NOT NULL DEFAULT FALSE,
    CONSTRAINT chk_edge_collector_feedback_jenis CHECK (jenis IN ('TELEPON', 'KUNJUNGAN', 'SP'))
);

CREATE INDEX IF NOT EXISTS idx_edge_collector_feedback_cif ON edge_collector_feedback (cif, submitted_at DESC);
CREATE INDEX IF NOT EXISTS idx_edge_collector_feedback_synced ON edge_collector_feedback (synced);

INSERT INTO edge_meta (meta_key, meta_value)
VALUES ('schema_edge_collector_feedback', 'V9')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
