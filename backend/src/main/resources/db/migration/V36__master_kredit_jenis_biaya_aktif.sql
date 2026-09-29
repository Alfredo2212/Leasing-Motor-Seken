-- Master Kredit jenis biaya — soft nonaktif (ke depan tidak bisa dipilih; histori tetap)

ALTER TABLE master_kredit_jenis_biaya
    ADD COLUMN IF NOT EXISTS is_aktif BOOLEAN NOT NULL DEFAULT TRUE;

CREATE INDEX IF NOT EXISTS idx_master_kredit_jenis_biaya_aktif
    ON master_kredit_jenis_biaya (is_aktif);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_kredit_jenis_aktif', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
