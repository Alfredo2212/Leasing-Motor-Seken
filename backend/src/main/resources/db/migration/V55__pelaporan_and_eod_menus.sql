-- Restructure: hapus parent Pembukuan & Collection → Pelaporan + EOD standalone.
-- Master Pembukuan (COA) tidak disentuh.

-- 1) PEMBUKUAN_COA → pastikan user punya MASTER_PEMBUKUAN, lalu hapus kode lama
INSERT INTO user_menus (user_id, menu_code)
SELECT um.user_id, 'MASTER_PEMBUKUAN'
FROM user_menus um
WHERE um.menu_code = 'PEMBUKUAN_COA'
ON CONFLICT (user_id, menu_code) DO NOTHING;

DELETE FROM user_menus WHERE menu_code = 'PEMBUKUAN_COA';

-- 2) Rename 1:1 via insert+delete (aman terhadap UNIQUE conflict)
INSERT INTO user_menus (user_id, menu_code)
SELECT um.user_id, 'EOD'
FROM user_menus um
WHERE um.menu_code = 'PEMBUKUAN_EOD'
ON CONFLICT (user_id, menu_code) DO NOTHING;
DELETE FROM user_menus WHERE menu_code = 'PEMBUKUAN_EOD';

INSERT INTO user_menus (user_id, menu_code)
SELECT um.user_id, 'LAPORAN_JURNAL'
FROM user_menus um
WHERE um.menu_code = 'PEMBUKUAN_JURNAL'
ON CONFLICT (user_id, menu_code) DO NOTHING;
DELETE FROM user_menus WHERE menu_code = 'PEMBUKUAN_JURNAL';

INSERT INTO user_menus (user_id, menu_code)
SELECT um.user_id, 'LAPORAN_BUKU_BESAR'
FROM user_menus um
WHERE um.menu_code = 'PEMBUKUAN_GL'
ON CONFLICT (user_id, menu_code) DO NOTHING;
DELETE FROM user_menus WHERE menu_code = 'PEMBUKUAN_GL';

-- 3) COLLECTION_JTO / COLLECTION_KOLEK → LAPORAN_ANGSURAN (merge unik)
INSERT INTO user_menus (user_id, menu_code)
SELECT DISTINCT um.user_id, 'LAPORAN_ANGSURAN'
FROM user_menus um
WHERE um.menu_code IN ('COLLECTION_JTO', 'COLLECTION_KOLEK')
ON CONFLICT (user_id, menu_code) DO NOTHING;

DELETE FROM user_menus WHERE menu_code IN ('COLLECTION_JTO', 'COLLECTION_KOLEK');

-- 4) Hapus stub parent LAPORAN lama
DELETE FROM user_menus WHERE menu_code = 'LAPORAN';

-- 5) Seed menu Pelaporan baru (stub) + EOD ke SA admin (idempotent)
INSERT INTO user_menus (user_id, menu_code)
SELECT u.id, m.menu_code
FROM users u
CROSS JOIN (
    VALUES
        ('LAPORAN_JURNAL'),
        ('LAPORAN_BUKU_BESAR'),
        ('LAPORAN_ANGSURAN'),
        ('LAPORAN_NOMINATIF_KREDIT'),
        ('LAPORAN_NASABAH'),
        ('LAPORAN_AGUNAN'),
        ('LAPORAN_TRANSAKSI_TELLER'),
        ('LAPORAN_NERACA'),
        ('LAPORAN_LABA_RUGI'),
        ('EOD')
) AS m(menu_code)
WHERE u.username = 'admin'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_pelaporan_eod_menus', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
