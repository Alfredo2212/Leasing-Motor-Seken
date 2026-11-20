-- PHASE 3.1 — cache titik Kehadiran dari CORE (upsert by kode_cabang).

CREATE TABLE IF NOT EXISTS edge_kehadiran_points (
    kode_cabang     VARCHAR(8) PRIMARY KEY,
    jam_masuk       TIME NOT NULL,
    jam_pulang      TIME NOT NULL,
    lat             DOUBLE PRECISION NOT NULL,
    lng             DOUBLE PRECISION NOT NULL,
    radius_m        INTEGER NOT NULL,
    core_updated_at TIMESTAMPTZ,
    pushed_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO edge_meta (meta_key, meta_value)
VALUES ('schema_edge_kehadiran_points', 'V4')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
