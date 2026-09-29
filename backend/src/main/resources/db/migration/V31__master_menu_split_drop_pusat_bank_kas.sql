-- Split Master Parameter menjadi menu per halaman; hapus Pusat & Bank/Kas.

-- Migrasi hak: user yang punya MASTER_PARAMETER mendapat 5 menu baru.
INSERT INTO user_menus (user_id, menu_code)
SELECT um.user_id, m.menu_code
FROM user_menus um
CROSS JOIN (
    VALUES
        ('MASTER_AUTO_DEBET'),
        ('MASTER_JADWAL_KREDIT'),
        ('MASTER_HARI_LIBUR'),
        ('MASTER_KOLEKTIBILITAS'),
        ('MASTER_PELUNASAN')
) AS m(menu_code)
WHERE um.menu_code = 'MASTER_PARAMETER'
  AND NOT EXISTS (
    SELECT 1
    FROM user_menus existing
    WHERE existing.user_id = um.user_id
      AND existing.menu_code = m.menu_code
  );

-- Hapus menu lama yang tidak dipakai lagi.
DELETE FROM user_menus
WHERE menu_code IN ('MASTER_PUSAT', 'MASTER_PARAMETER', 'MASTER_BANK_KAS');

-- Drop master data Pusat & Bank/Kas (MVP: tidak dipakai).
DROP TABLE IF EXISTS bank_kas;
DROP TABLE IF EXISTS organization_units;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_menu_split', '1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
