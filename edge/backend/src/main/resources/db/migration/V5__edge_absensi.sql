-- PHASE 3.2 — staging absensi Edge (1 baris / core_user_id + tanggal WIB).

CREATE TABLE IF NOT EXISTS edge_absensi (
    id                   BIGSERIAL PRIMARY KEY,
    core_user_id         BIGINT NOT NULL REFERENCES edge_users (core_user_id) ON DELETE CASCADE,
    tanggal              DATE NOT NULL,
    masuk_at             TIMESTAMPTZ,
    pulang_at            TIMESTAMPTZ,
    kode_cabang_masuk    VARCHAR(8),
    kode_cabang_pulang   VARCHAR(8),
    sync_status          VARCHAR(32) NOT NULL DEFAULT 'SUBMITTED',
    masuk_lat            DOUBLE PRECISION,
    masuk_lng            DOUBLE PRECISION,
    pulang_lat           DOUBLE PRECISION,
    pulang_lng           DOUBLE PRECISION,
    updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_edge_absensi_user_tanggal UNIQUE (core_user_id, tanggal),
    CONSTRAINT chk_edge_absensi_sync CHECK (sync_status IN ('SUBMITTED', 'IMPORTED', 'IMPORT_FAILED'))
);

CREATE INDEX IF NOT EXISTS idx_edge_absensi_sync_status ON edge_absensi (sync_status);
CREATE INDEX IF NOT EXISTS idx_edge_absensi_updated_at ON edge_absensi (updated_at);

INSERT INTO edge_meta (meta_key, meta_value)
VALUES ('schema_edge_absensi', 'V5')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
