-- PHASE 6 — Laporan Kas Kasanah (menu Pelaporan TERBATAS).
-- Seed: admin + user yang sudah punya TRANSAKSI_KAS_KASANAH (pola V85/V123).
-- SA innate via MenuAccessService (ASSIGNABLE) — tidak perlu baris user_menus.

INSERT INTO user_menus (user_id, menu_code)
SELECT u.id, 'LAPORAN_KAS_KASANAH'
FROM users u
WHERE u.username = 'admin'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO user_menus (user_id, menu_code)
SELECT DISTINCT um.user_id, 'LAPORAN_KAS_KASANAH'
FROM user_menus um
WHERE um.menu_code = 'TRANSAKSI_KAS_KASANAH'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_laporan_kas_kasanah_menu', 'V148')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
