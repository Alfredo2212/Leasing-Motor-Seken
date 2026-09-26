-- Phase 1.1.3 — foundational baseline only (no domain schema yet)
CREATE TABLE app_meta (
    meta_key   VARCHAR(64)  PRIMARY KEY,
    meta_value VARCHAR(255) NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_baseline', '1.1.3');
