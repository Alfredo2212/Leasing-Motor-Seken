-- PHASE 7.6 — snapshot Pantau Cek Setoran / Cek NPL.

CREATE TABLE IF NOT EXISTS edge_collector_pantau_settings (
    id           SMALLINT PRIMARY KEY DEFAULT 1,
    setoran_on   BOOLEAN NOT NULL DEFAULT TRUE,
    npl_on       BOOLEAN NOT NULL DEFAULT TRUE,
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_edge_collector_pantau_singleton CHECK (id = 1)
);

INSERT INTO edge_collector_pantau_settings (id)
VALUES (1)
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS edge_collector_pantau (
    id              BIGSERIAL PRIMARY KEY,
    mode            VARCHAR(16)  NOT NULL,
    cif             VARCHAR(16)  NOT NULL,
    nama            VARCHAR(255) NOT NULL,
    norek           VARCHAR(32)  NOT NULL,
    hari_tunggak    INTEGER      NOT NULL DEFAULT 0,
    saldo_titipan   NUMERIC(18,2) NOT NULL DEFAULT 0,
    CONSTRAINT chk_edge_collector_pantau_mode CHECK (mode IN ('SETORAN', 'NPL'))
);

CREATE INDEX IF NOT EXISTS idx_edge_collector_pantau_mode ON edge_collector_pantau (mode);

INSERT INTO edge_meta (meta_key, meta_value)
VALUES ('schema_edge_collector_pantau', 'V11')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
