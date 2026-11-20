-- PHASE 7.3 — feedback Collector yang sudah di-pull dari Edge (immutable).

CREATE TABLE IF NOT EXISTS collector_feedback (
    id                  BIGSERIAL PRIMARY KEY,
    edge_feedback_id    BIGINT       NOT NULL UNIQUE,
    cif                 VARCHAR(16)  NOT NULL,
    debitur_id          BIGINT,
    debtor_nama         VARCHAR(255) NOT NULL,
    jenis               VARCHAR(16)  NOT NULL,
    keterangan          VARCHAR(500) NOT NULL,
    foto_path           VARCHAR(512),
    submitted_at        TIMESTAMPTZ  NOT NULL,
    submitter_user_id   BIGINT       NOT NULL,
    submitter_name      VARCHAR(160) NOT NULL,
    pulled_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_collector_feedback_jenis CHECK (jenis IN ('TELEPON', 'KUNJUNGAN', 'SP'))
);

CREATE INDEX IF NOT EXISTS idx_collector_feedback_cif ON collector_feedback (cif);
CREATE INDEX IF NOT EXISTS idx_collector_feedback_submitted ON collector_feedback (submitted_at DESC);
CREATE INDEX IF NOT EXISTS idx_collector_feedback_submitter ON collector_feedback (submitter_user_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_collector_feedback', 'V121')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
