-- Cap cabang pembuat CIF = home user saat create. Data lama belum punya jejak → 001.

ALTER TABLE debitur
    ADD COLUMN IF NOT EXISTS kode_cabang VARCHAR(3);

UPDATE debitur
SET kode_cabang = '001'
WHERE kode_cabang IS NULL OR btrim(kode_cabang) = '';

ALTER TABLE debitur
    ALTER COLUMN kode_cabang SET DEFAULT '001',
    ALTER COLUMN kode_cabang SET NOT NULL;

ALTER TABLE debitur
    DROP CONSTRAINT IF EXISTS fk_debitur_kode_cabang;

ALTER TABLE debitur
    ADD CONSTRAINT fk_debitur_kode_cabang
        FOREIGN KEY (kode_cabang) REFERENCES master_cabang (kode_cabang);

CREATE INDEX IF NOT EXISTS idx_debitur_kode_cabang ON debitur (kode_cabang);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('debitur_kode_cabang_pembuat', 'V145')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
