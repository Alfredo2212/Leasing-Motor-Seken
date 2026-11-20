-- PHASE 3.1 — Master Kehadiran single-point (MVP kode_cabang=001).

CREATE TABLE IF NOT EXISTS kehadiran_points (
    kode_cabang     VARCHAR(8) PRIMARY KEY,
    jam_masuk       TIME NOT NULL DEFAULT TIME '08:00',
    jam_pulang      TIME NOT NULL DEFAULT TIME '17:00',
    lat             DOUBLE PRECISION,
    lng             DOUBLE PRECISION,
    radius_m        INTEGER NOT NULL DEFAULT 100,
    aktif           BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_kehadiran_radius CHECK (radius_m >= 10 AND radius_m <= 5000)
);

INSERT INTO kehadiran_points (kode_cabang, jam_masuk, jam_pulang, radius_m, aktif)
VALUES ('001', TIME '08:00', TIME '17:00', 100, TRUE)
ON CONFLICT (kode_cabang) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_kehadiran_points', 'V112')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
