-- PHASE 16.1 — Master Kehadiran multi-titik per cabang (Cabang §7; EDGE §2.14).
-- Seed default jam/radius untuk slot cabang yang belum punya titik;
-- nonaktifkan titik bila unit cabang NONAKTIF (absen tidak boleh di titik itu).

INSERT INTO kehadiran_points (kode_cabang, jam_masuk, jam_pulang, radius_m, aktif)
SELECT c.kode_cabang, TIME '08:00', TIME '17:00', 100, c.aktif
FROM master_cabang c
WHERE NOT EXISTS (
    SELECT 1 FROM kehadiran_points k WHERE k.kode_cabang = c.kode_cabang
);

UPDATE kehadiran_points k
SET aktif = FALSE,
    updated_at = NOW()
FROM master_cabang c
WHERE k.kode_cabang = c.kode_cabang
  AND c.aktif = FALSE
  AND k.aktif = TRUE;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('phase_16_1_kehadiran_multi_cabang', 'V139')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
