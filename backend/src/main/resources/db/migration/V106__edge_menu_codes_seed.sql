-- PHASE 2.0 — seed menu_code EDGE fondasi (nama dikunci di MenuCodes).
-- Grant ke username admin saja; user lain lewat Aktifkan Menu.
-- EDGE_* grants user → PHASE 2.4 (bukan seed di sini).

INSERT INTO user_menus (user_id, menu_code)
SELECT u.id, m.menu_code
FROM users u
CROSS JOIN (
    VALUES
        ('SETTING_LISENSI'),
        ('SETTING_JADWAL_OTOMATISASI'),
        ('SETTING_MODEL_AI_FOTO_AGUNAN'),
        ('SETTING_SMTP'),
        ('MASTER_OPERASIONAL_KEHADIRAN'),
        ('MASTER_PENGAJUAN_KR'),
        ('MASTER_LAINNYA'),
        ('PENGAJUAN_DENAH'),
        ('LAPORAN_KEHADIRAN'),
        ('LAPORAN_COLLECTOR')
) AS m(menu_code)
WHERE u.username = 'admin'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_edge_menu_codes_seed', 'V106')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
