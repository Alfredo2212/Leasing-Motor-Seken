-- Regroup Master menus: Operasional / Pembukuan / Teller / Kredit (group-level assignable).

-- Master Operasional ← Hari Libur
INSERT INTO user_menus (user_id, menu_code)
SELECT um.user_id, 'MASTER_OPERASIONAL'
FROM user_menus um
WHERE um.menu_code = 'MASTER_HARI_LIBUR'
  AND NOT EXISTS (
    SELECT 1
    FROM user_menus existing
    WHERE existing.user_id = um.user_id
      AND existing.menu_code = 'MASTER_OPERASIONAL'
  );

-- Master Pembukuan ← Chart of Accounts
INSERT INTO user_menus (user_id, menu_code)
SELECT um.user_id, 'MASTER_PEMBUKUAN'
FROM user_menus um
WHERE um.menu_code = 'MASTER_COA'
  AND NOT EXISTS (
    SELECT 1
    FROM user_menus existing
    WHERE existing.user_id = um.user_id
      AND existing.menu_code = 'MASTER_PEMBUKUAN'
  );

-- Master Kredit ← sub-menu kredit (termasuk yang sudah punya MASTER_KREDIT / Biaya Kredit)
INSERT INTO user_menus (user_id, menu_code)
SELECT DISTINCT um.user_id, 'MASTER_KREDIT'
FROM user_menus um
WHERE um.menu_code IN (
    'MASTER_AUTO_DEBET',
    'MASTER_JADWAL_KREDIT',
    'MASTER_KOLEKTIBILITAS',
    'MASTER_PELUNASAN',
    'MASTER_PRODUK',
    'MASTER_KREDIT'
  )
  AND NOT EXISTS (
    SELECT 1
    FROM user_menus existing
    WHERE existing.user_id = um.user_id
      AND existing.menu_code = 'MASTER_KREDIT'
  );

-- Hapus kode menu Master granular yang digantikan group.
DELETE FROM user_menus
WHERE menu_code IN (
    'MASTER_AUTO_DEBET',
    'MASTER_JADWAL_KREDIT',
    'MASTER_HARI_LIBUR',
    'MASTER_KOLEKTIBILITAS',
    'MASTER_PELUNASAN',
    'MASTER_PRODUK',
    'MASTER_COA'
);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_menu_regroup', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
