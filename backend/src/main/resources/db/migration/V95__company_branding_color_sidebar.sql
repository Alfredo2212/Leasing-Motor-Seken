-- Company branding: warna sidebar (+ overlay login)

ALTER TABLE company_branding
    ADD COLUMN IF NOT EXISTS color_sidebar VARCHAR(7);

ALTER TABLE company_branding
    DROP CONSTRAINT IF EXISTS ck_company_branding_color_sidebar;

ALTER TABLE company_branding
    ADD CONSTRAINT ck_company_branding_color_sidebar CHECK (
        color_sidebar IS NULL OR color_sidebar ~ '^#[0-9A-Fa-f]{6}$'
    );

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_company_branding_color_sidebar', 'V95')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
