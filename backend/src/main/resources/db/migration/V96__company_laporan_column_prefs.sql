-- Company-wide laporan column visibility + order preferences
-- Preferensi per reportKey (bukan katalog kolom — katalog ada di frontend)

CREATE TABLE company_laporan_column_prefs (
    report_key    VARCHAR(64)  PRIMARY KEY,
    columns_json  JSONB        NOT NULL DEFAULT '[]'::jsonb,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_company_laporan_column_prefs_report_key CHECK (
        report_key IN (
            'JURNAL',
            'BUKU_BESAR',
            'ANGSURAN',
            'NOMINATIF_KREDIT',
            'NASABAH',
            'AGUNAN',
            'TRANSAKSI',
            'INVENTARIS',
            'BDD'
        )
    )
);

-- Seed menu ke admin
INSERT INTO user_menus (user_id, menu_code)
SELECT u.id, 'SETTING_KOLOM_LAPORAN'
FROM users u
WHERE u.username = 'admin'
ON CONFLICT (user_id, menu_code) DO NOTHING;

-- Grant ke user yang sudah punya menu Setting lain
INSERT INTO user_menus (user_id, menu_code)
SELECT DISTINCT um.user_id, 'SETTING_KOLOM_LAPORAN'
FROM user_menus um
WHERE um.menu_code IN (
    'SETTING_USER',
    'SETTING_MENU',
    'SETTING_HAK',
    'SETTING_LIMIT_USER',
    'SETTING_PENOMORAN',
    'SETTING_SISTEM'
)
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_company_laporan_column_prefs', 'V96')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
