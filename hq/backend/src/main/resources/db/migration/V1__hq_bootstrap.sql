-- DB HQ terpisah — jangan campur Flyway CORE / EDGE.

CREATE TABLE IF NOT EXISTS hq_meta (
    meta_key   VARCHAR(128) PRIMARY KEY,
    meta_value VARCHAR(512) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO hq_meta (meta_key, meta_value)
VALUES ('schema_bootstrap', 'V1'),
       ('product', 'Xentrix HQ'),
       ('phase_17_1', 'hq_scaffold_auth_companies')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
