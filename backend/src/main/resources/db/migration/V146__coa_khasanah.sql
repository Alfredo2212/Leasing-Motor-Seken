-- Flag singleton leaf Khasanah (Kas Khasanah per cabang memakai satu leaf COA).
-- Hanya satu akun di seluruh COA yang boleh is_khasanah = TRUE.
-- Hanya level 5. MECE vs RAK dan Laba / Rugi (Berjalan & Tahun Lalu).
-- Seed innate: tick 111101 KAS KHASANAH jika leaf itu ada.

ALTER TABLE chart_of_accounts
    ADD COLUMN IF NOT EXISTS is_khasanah BOOLEAN NOT NULL DEFAULT FALSE;

ALTER TABLE chart_of_accounts
    DROP CONSTRAINT IF EXISTS ck_coa_khasanah_level;

ALTER TABLE chart_of_accounts
    ADD CONSTRAINT ck_coa_khasanah_level
        CHECK (is_khasanah = FALSE OR level = 5);

ALTER TABLE chart_of_accounts
    DROP CONSTRAINT IF EXISTS ck_coa_khasanah_mece;

ALTER TABLE chart_of_accounts
    ADD CONSTRAINT ck_coa_khasanah_mece
        CHECK (
            is_khasanah = FALSE
            OR (
                is_rak = FALSE
                AND is_coa_laba_rugi = FALSE
                AND is_coa_laba_rugi_tahun_lalu = FALSE
            )
        );

CREATE UNIQUE INDEX IF NOT EXISTS uq_coa_khasanah_singleton
    ON chart_of_accounts (is_khasanah)
    WHERE is_khasanah = TRUE;

UPDATE chart_of_accounts
SET is_khasanah = TRUE,
    updated_at = NOW()
WHERE kode = '111101'
  AND level = 5
  AND is_khasanah = FALSE;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_coa_khasanah', 'V146')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
