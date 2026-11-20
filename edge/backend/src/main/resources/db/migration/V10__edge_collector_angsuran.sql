-- PHASE 7.5 — snapshot angsuran JTO per CIF pool.

CREATE TABLE IF NOT EXISTS edge_collector_angsuran (
    cif         VARCHAR(16)  PRIMARY KEY,
    nama        VARCHAR(255) NOT NULL,
    no_hp       VARCHAR(32),
    alamat      TEXT,
    as_of       VARCHAR(16),
    payload     TEXT         NOT NULL,
    pushed_at   TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

INSERT INTO edge_meta (meta_key, meta_value)
VALUES ('schema_edge_collector_angsuran', 'V10')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
