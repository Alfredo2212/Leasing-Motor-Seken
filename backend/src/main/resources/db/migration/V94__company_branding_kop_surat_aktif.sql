-- Company branding: toggle kop surat PDF & Excel (default ON)

ALTER TABLE company_branding
    ADD COLUMN IF NOT EXISTS kop_surat_aktif BOOLEAN NOT NULL DEFAULT TRUE;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_company_branding_kop_surat', 'V94')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
