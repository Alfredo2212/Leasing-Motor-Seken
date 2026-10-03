-- Flag singleton leaf Laba / Rugi Tahun Lalu.
-- Hanya satu akun di seluruh COA yang boleh is_coa_laba_rugi_tahun_lalu = TRUE.
-- (is_coa_laba_rugi = Laba / Rugi Tahun Berjalan — tidak diubah di migrasi ini.)

ALTER TABLE chart_of_accounts
    ADD COLUMN IF NOT EXISTS is_coa_laba_rugi_tahun_lalu BOOLEAN NOT NULL DEFAULT FALSE;

CREATE UNIQUE INDEX IF NOT EXISTS uq_coa_laba_rugi_tahun_lalu_singleton
    ON chart_of_accounts (is_coa_laba_rugi_tahun_lalu)
    WHERE is_coa_laba_rugi_tahun_lalu = TRUE;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_coa_laba_rugi_tahun_lalu', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
