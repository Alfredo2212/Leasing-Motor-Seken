-- PHASE 7.1 — Master Lainnya tab Collector (pool + Pantau settings).

CREATE TABLE IF NOT EXISTS collector_settings (
    id                  SMALLINT PRIMARY KEY DEFAULT 1,
    pool_x              INTEGER NOT NULL DEFAULT 1,
    pool_kol_l          BOOLEAN NOT NULL DEFAULT FALSE,
    pool_kol_dpk        BOOLEAN NOT NULL DEFAULT TRUE,
    pool_kol_kl         BOOLEAN NOT NULL DEFAULT TRUE,
    pool_kol_d          BOOLEAN NOT NULL DEFAULT TRUE,
    pool_kol_m          BOOLEAN NOT NULL DEFAULT TRUE,
    setoran_on          BOOLEAN NOT NULL DEFAULT TRUE,
    setoran_x           INTEGER NOT NULL DEFAULT 1,
    setoran_kol_l       BOOLEAN NOT NULL DEFAULT FALSE,
    setoran_kol_dpk     BOOLEAN NOT NULL DEFAULT TRUE,
    setoran_kol_kl      BOOLEAN NOT NULL DEFAULT TRUE,
    setoran_kol_d       BOOLEAN NOT NULL DEFAULT TRUE,
    setoran_kol_m       BOOLEAN NOT NULL DEFAULT TRUE,
    npl_on              BOOLEAN NOT NULL DEFAULT TRUE,
    npl_xmin            INTEGER NOT NULL DEFAULT 80,
    npl_w               INTEGER NOT NULL DEFAULT 10,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_collector_settings_singleton CHECK (id = 1),
    CONSTRAINT chk_collector_pool_x CHECK (pool_x >= 0),
    CONSTRAINT chk_collector_setoran_x CHECK (setoran_x >= 0),
    CONSTRAINT chk_collector_npl_xmin CHECK (npl_xmin >= 0),
    CONSTRAINT chk_collector_npl_w CHECK (npl_w >= 0),
    CONSTRAINT chk_collector_pool_kol CHECK (
        pool_kol_l OR pool_kol_dpk OR pool_kol_kl OR pool_kol_d OR pool_kol_m
    )
);

INSERT INTO collector_settings (id)
VALUES (1)
ON CONFLICT (id) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_collector_settings', 'V120')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
