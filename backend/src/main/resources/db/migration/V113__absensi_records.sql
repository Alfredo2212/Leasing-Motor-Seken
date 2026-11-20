-- PHASE 3.3 — Import Absensi Core←Edge + appeal kalender.

CREATE TABLE IF NOT EXISTS absensi_records (
    id                   BIGSERIAL PRIMARY KEY,
    core_user_id         BIGINT NOT NULL,
    tanggal              DATE NOT NULL,
    masuk_at             TIMESTAMPTZ,
    pulang_at            TIMESTAMPTZ,
    kode_cabang_masuk    VARCHAR(8),
    kode_cabang_pulang   VARCHAR(8),
    appeal_text          TEXT,
    edge_updated_at      TIMESTAMPTZ,
    imported_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_absensi_records_user_tanggal UNIQUE (core_user_id, tanggal)
);

CREATE INDEX IF NOT EXISTS idx_absensi_records_tanggal ON absensi_records (tanggal);
CREATE INDEX IF NOT EXISTS idx_absensi_records_user ON absensi_records (core_user_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_absensi_records', 'V113')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
