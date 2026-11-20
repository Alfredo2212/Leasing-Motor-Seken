-- PHASE 6.1 — koordinat dan foto lokasi pada master Nasabah.

ALTER TABLE debitur
    ADD COLUMN IF NOT EXISTS ktp_lat DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS ktp_lng DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS dom_lat DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS dom_lng DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS kantor_lat DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS kantor_lng DOUBLE PRECISION,
    ADD COLUMN IF NOT EXISTS foto_lokasi_ktp_path VARCHAR(512),
    ADD COLUMN IF NOT EXISTS foto_lokasi_dom_path VARCHAR(512),
    ADD COLUMN IF NOT EXISTS foto_lokasi_kantor_path VARCHAR(512);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_debitur_koordinat_lokasi', 'V118')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
