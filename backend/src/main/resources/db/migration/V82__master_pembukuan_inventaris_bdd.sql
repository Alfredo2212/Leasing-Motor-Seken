-- Master Pembukuan Inventaris/BDD: induk COA L2–L4 + limit transaksi.

CREATE TABLE IF NOT EXISTS master_pembukuan_globals (
    id                              SMALLINT PRIMARY KEY,
    inventaris_berwujud_coa_id      BIGINT NULL REFERENCES chart_of_accounts (id),
    inventaris_tidak_berwujud_coa_id BIGINT NULL REFERENCES chart_of_accounts (id),
    bdd_coa_id                      BIGINT NULL REFERENCES chart_of_accounts (id),
    updated_at                      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_by                      BIGINT NULL REFERENCES users (id),
    CONSTRAINT ck_master_pembukuan_globals_singleton CHECK (id = 1)
);

INSERT INTO master_pembukuan_globals (id)
VALUES (1)
ON CONFLICT (id) DO NOTHING;

ALTER TABLE user_limits
    ADD COLUMN IF NOT EXISTS limit_inventaris NUMERIC(18, 2) NULL,
    ADD COLUMN IF NOT EXISTS limit_bdd NUMERIC(18, 2) NULL;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_master_pembukuan_inventaris_bdd', 'V82')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
