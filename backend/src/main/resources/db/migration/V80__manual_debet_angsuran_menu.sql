-- Manual Debet Angsuran: seed menu assignable ke admin + user yang sudah punya
-- Pelunasan Dipercepat / Jadwal (Menu Admin Kredit).

INSERT INTO user_menus (user_id, menu_code)
SELECT u.id, 'MANUAL_DEBET_ANGSURAN'
FROM users u
WHERE u.username = 'admin'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO user_menus (user_id, menu_code)
SELECT DISTINCT um.user_id, 'MANUAL_DEBET_ANGSURAN'
FROM user_menus um
WHERE um.menu_code IN ('TRANSAKSI_PELUNASAN_DIPERCEPAT', 'JADWAL')
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_manual_debet_angsuran_menu', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
