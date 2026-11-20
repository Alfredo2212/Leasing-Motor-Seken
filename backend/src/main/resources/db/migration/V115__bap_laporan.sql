-- PHASE 4.3 — Laporan BAP: nomor cetak, nonaktif, shell Foto Agunan, grup mapping.

ALTER TABLE bap_records ALTER COLUMN bap_edge_id DROP NOT NULL;

ALTER TABLE bap_records ADD COLUMN IF NOT EXISTS aktif BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE bap_records ADD COLUMN IF NOT EXISTS nomor_bap VARCHAR(32);
ALTER TABLE bap_records ADD COLUMN IF NOT EXISTS nomor_tahun INTEGER;
ALTER TABLE bap_records ADD COLUMN IF NOT EXISTS nomor_urut INTEGER;
ALTER TABLE bap_records ADD COLUMN IF NOT EXISTS dicetak_at TIMESTAMPTZ;

CREATE TABLE IF NOT EXISTS bap_foto_agunan (
    bap_id  BIGINT PRIMARY KEY REFERENCES bap_records (id),
    aktif   BOOLEAN NOT NULL DEFAULT TRUE
);

INSERT INTO bap_foto_agunan (bap_id, aktif)
SELECT id, aktif FROM bap_records
ON CONFLICT (bap_id) DO NOTHING;

CREATE TABLE IF NOT EXISTS bap_nomor_counter (
    tahun      INTEGER PRIMARY KEY,
    last_urut  INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS bap_cetak_grup (
    id                       BIGSERIAL PRIMARY KEY,
    nama                     VARCHAR(160) NOT NULL,
    kota                     VARCHAR(120) NOT NULL,
    disetujui_kiri_user_id   BIGINT NOT NULL,
    disetujui_kanan_user_id  BIGINT NOT NULL
);

CREATE TABLE IF NOT EXISTS bap_cetak_grup_anggota (
    id       BIGSERIAL PRIMARY KEY,
    grup_id  BIGINT NOT NULL REFERENCES bap_cetak_grup (id) ON DELETE CASCADE,
    user_id  BIGINT NOT NULL,
    CONSTRAINT uq_bap_cetak_anggota_user UNIQUE (user_id)
);

CREATE INDEX IF NOT EXISTS idx_bap_cetak_anggota_grup ON bap_cetak_grup_anggota (grup_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_bap_laporan', 'V115')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
