-- Pecah limit teller tunggal → Limit Setoran / Penarikan / Pemindahbukuan / Pendapatan / Biaya.
-- Nilai lama limit_teller digeser ke limit_setoran.

ALTER TABLE user_limits
    ADD COLUMN IF NOT EXISTS limit_setoran NUMERIC(18, 2) NULL,
    ADD COLUMN IF NOT EXISTS limit_penarikan NUMERIC(18, 2) NULL,
    ADD COLUMN IF NOT EXISTS limit_pemindahbukuan NUMERIC(18, 2) NULL,
    ADD COLUMN IF NOT EXISTS limit_pendapatan NUMERIC(18, 2) NULL,
    ADD COLUMN IF NOT EXISTS limit_biaya NUMERIC(18, 2) NULL;

UPDATE user_limits
SET limit_setoran = limit_teller
WHERE limit_setoran IS NULL
  AND limit_teller IS NOT NULL;

ALTER TABLE user_limits DROP COLUMN IF EXISTS limit_teller;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_user_limits_split', 'V40')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
