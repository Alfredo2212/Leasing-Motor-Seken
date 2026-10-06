-- Laporan Inventaris & Laporan BDD (menu Pelaporan).
-- Pola grant mengikuti V80: seed admin + user yang sudah punya menu pembukuan terkait
-- (PEMBUKUAN_INVENTARIS → LAPORAN_INVENTARIS; PEMBUKUAN_BDD → LAPORAN_BDD).
-- Tidak bulk-grant ke semua pemegang LAPORAN_* agar akses tetap spesifik per modul.

INSERT INTO user_menus (user_id, menu_code)
SELECT u.id, m.menu_code
FROM users u
CROSS JOIN (
    VALUES
        ('LAPORAN_INVENTARIS'),
        ('LAPORAN_BDD')
) AS m(menu_code)
WHERE u.username = 'admin'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO user_menus (user_id, menu_code)
SELECT DISTINCT um.user_id, 'LAPORAN_INVENTARIS'
FROM user_menus um
WHERE um.menu_code = 'PEMBUKUAN_INVENTARIS'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO user_menus (user_id, menu_code)
SELECT DISTINCT um.user_id, 'LAPORAN_BDD'
FROM user_menus um
WHERE um.menu_code = 'PEMBUKUAN_BDD'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_laporan_inventaris_bdd_menus', 'V85')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
