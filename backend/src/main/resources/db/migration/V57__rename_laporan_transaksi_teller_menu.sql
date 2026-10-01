-- Rename menu_code: LAPORAN_TRANSAKSI_TELLER → LAPORAN_TRANSAKSI
-- Idempotent; handle UNIQUE (user_id, menu_code) conflicts.

INSERT INTO user_menus (user_id, menu_code)
SELECT um.user_id, 'LAPORAN_TRANSAKSI'
FROM user_menus um
WHERE um.menu_code = 'LAPORAN_TRANSAKSI_TELLER'
ON CONFLICT (user_id, menu_code) DO NOTHING;

DELETE FROM user_menus WHERE menu_code = 'LAPORAN_TRANSAKSI_TELLER';

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_rename_laporan_transaksi_menu', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
