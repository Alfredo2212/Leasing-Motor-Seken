-- Company branding (singleton) + menu SETTING_SISTEM
-- Setting → Pengaturan Sistem (rebrand lokal offline-first)

CREATE TABLE company_branding (
    id                  SMALLINT     PRIMARY KEY DEFAULT 1,
    nama_sistem         VARCHAR(100),
    nama_pdf            VARCHAR(100),
    tagline             VARCHAR(80),
    logo_path           VARCHAR(512),
    login_bg_path       VARCHAR(512),
    color_primary       VARCHAR(7),
    alamat              VARCHAR(300),
    telepon             VARCHAR(100),
    email_perusahaan    VARCHAR(100),
    email_it            VARCHAR(100),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_company_branding_singleton CHECK (id = 1),
    CONSTRAINT ck_company_branding_color CHECK (
        color_primary IS NULL OR color_primary ~ '^#[0-9A-Fa-f]{6}$'
    )
);

INSERT INTO company_branding (id)
VALUES (1)
ON CONFLICT (id) DO NOTHING;

-- Seed menu ke admin
INSERT INTO user_menus (user_id, menu_code)
SELECT u.id, 'SETTING_SISTEM'
FROM users u
WHERE u.username = 'admin'
ON CONFLICT (user_id, menu_code) DO NOTHING;

-- Grant ke user yang sudah punya menu Setting lain
INSERT INTO user_menus (user_id, menu_code)
SELECT DISTINCT um.user_id, 'SETTING_SISTEM'
FROM user_menus um
WHERE um.menu_code IN (
    'SETTING_USER',
    'SETTING_MENU',
    'SETTING_HAK',
    'SETTING_LIMIT_USER',
    'SETTING_PENOMORAN'
)
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_company_branding', 'V92')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
