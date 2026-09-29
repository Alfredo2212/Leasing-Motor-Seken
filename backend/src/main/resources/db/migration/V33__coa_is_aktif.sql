-- Master COA — flag aktif/nonaktif (UI polish + gate mapping)
-- Root selalu aktif; nonaktif hanya jika belum terpakai (used_flag = false)

ALTER TABLE chart_of_accounts
    ADD COLUMN IF NOT EXISTS is_aktif BOOLEAN NOT NULL DEFAULT TRUE;

UPDATE chart_of_accounts
SET is_aktif = TRUE
WHERE is_root_locked = TRUE;

CREATE INDEX IF NOT EXISTS idx_coa_is_aktif ON chart_of_accounts (is_aktif);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_coa_aktif', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
