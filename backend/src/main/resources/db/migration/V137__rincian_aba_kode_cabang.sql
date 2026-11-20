-- PHASE 15.10 — Cap kartu Rincian ABA = home pengaju saat buka/penempatan (Cabang §19.7).

ALTER TABLE rincian_aba
    ADD COLUMN IF NOT EXISTS kode_cabang VARCHAR(3);

UPDATE rincian_aba r
SET kode_cabang = COALESCE(
    (SELECT u.home_branch FROM users u WHERE u.id = r.created_by),
    '001'
)
WHERE kode_cabang IS NULL OR btrim(kode_cabang) = '';

ALTER TABLE rincian_aba
    ALTER COLUMN kode_cabang SET DEFAULT '001',
    ALTER COLUMN kode_cabang SET NOT NULL;

ALTER TABLE rincian_aba
    DROP CONSTRAINT IF EXISTS fk_rincian_aba_kode_cabang;

ALTER TABLE rincian_aba
    ADD CONSTRAINT fk_rincian_aba_kode_cabang
        FOREIGN KEY (kode_cabang) REFERENCES master_cabang (kode_cabang);

CREATE INDEX IF NOT EXISTS idx_rincian_aba_kode_cabang ON rincian_aba (kode_cabang);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('phase_15_10_rincian_aba_kode_cabang', 'V137')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();