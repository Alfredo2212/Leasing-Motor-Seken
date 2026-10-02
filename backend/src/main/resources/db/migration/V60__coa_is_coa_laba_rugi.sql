-- Flag singleton leaf Laba / Rugi (container pendapatan - beban).
-- Hanya satu akun di seluruh COA yang boleh is_coa_laba_rugi = TRUE.

ALTER TABLE chart_of_accounts
    ADD COLUMN IF NOT EXISTS is_coa_laba_rugi BOOLEAN NOT NULL DEFAULT FALSE;

CREATE UNIQUE INDEX IF NOT EXISTS uq_coa_laba_rugi_singleton
    ON chart_of_accounts (is_coa_laba_rugi)
    WHERE is_coa_laba_rugi = TRUE;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_coa_laba_rugi', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
