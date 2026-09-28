-- Phase 2.1.3 — sample wilayah cascade (1 rantai) agar dropdown tidak kosong.
-- Master wilayah nasional penuh = menyusul; jangan andalkan hanya sample ini di produksi.

INSERT INTO wilayah (kode, nama, level, parent_id, kode_pos)
SELECT '31', 'DKI JAKARTA', 1, NULL, NULL
WHERE NOT EXISTS (SELECT 1 FROM wilayah WHERE kode = '31');

INSERT INTO wilayah (kode, nama, level, parent_id, kode_pos)
SELECT '3171', 'KOTA ADM. JAKARTA PUSAT', 2, p.id, NULL
FROM wilayah p
WHERE p.kode = '31'
  AND NOT EXISTS (SELECT 1 FROM wilayah WHERE kode = '3171');

INSERT INTO wilayah (kode, nama, level, parent_id, kode_pos)
SELECT '317101', 'GAMBIR', 3, p.id, NULL
FROM wilayah p
WHERE p.kode = '3171'
  AND NOT EXISTS (SELECT 1 FROM wilayah WHERE kode = '317101');

INSERT INTO wilayah (kode, nama, level, parent_id, kode_pos)
SELECT '3171011001', 'GAMBIR', 4, p.id, '10110'
FROM wilayah p
WHERE p.kode = '317101'
  AND NOT EXISTS (SELECT 1 FROM wilayah WHERE kode = '3171011001');

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_wilayah_sample', '2.1.3')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
