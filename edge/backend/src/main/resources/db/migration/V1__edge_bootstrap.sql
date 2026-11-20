-- DB Edge terpisah — jangan campur Flyway CORE.

CREATE TABLE IF NOT EXISTS edge_meta (
    meta_key   VARCHAR(128) PRIMARY KEY,
    meta_value VARCHAR(512) NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO edge_meta (meta_key, meta_value)
VALUES ('schema_bootstrap', 'V1'),
       ('product', 'Xentrix EDGE')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
