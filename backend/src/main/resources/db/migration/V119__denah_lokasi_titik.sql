-- PHASE 6.2 — overlay Denah Lokasi (bukan salinan alamat Nasabah).

CREATE TABLE IF NOT EXISTS denah_lokasi_titik (
    id                BIGSERIAL PRIMARY KEY,
    debitur_id        BIGINT       NOT NULL REFERENCES debitur (id) ON DELETE CASCADE,
    jenis             VARCHAR(24)  NOT NULL,
    label             VARCHAR(160),
    alamat_teks       TEXT,
    lat               DOUBLE PRECISION,
    lng               DOUBLE PRECISION,
    aktif             BOOLEAN      NOT NULL DEFAULT TRUE,
    foto_path         VARCHAR(512),
    map_path          VARCHAR(512),
    map_generated_at  TIMESTAMPTZ,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_denah_jenis CHECK (
        jenis IN ('DOMISILI', 'TEMPAT_TINGGAL', 'TEMPAT_KERJA', 'TAMBAHAN')
    )
);

CREATE INDEX IF NOT EXISTS idx_denah_titik_debitur ON denah_lokasi_titik (debitur_id, id);

CREATE UNIQUE INDEX IF NOT EXISTS uq_denah_slot_tetap
    ON denah_lokasi_titik (debitur_id, jenis)
    WHERE jenis <> 'TAMBAHAN';

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_denah_lokasi_titik', 'V119')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
