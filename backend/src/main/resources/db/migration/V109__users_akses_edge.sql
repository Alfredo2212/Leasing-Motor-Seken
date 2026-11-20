-- PHASE 2.4 — flag Akses Edge per user (default ON). Menu Edge tetap di user_menus (EDGE_*).

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS akses_edge BOOLEAN NOT NULL DEFAULT TRUE;

COMMENT ON COLUMN users.akses_edge IS 'Kill-switch login Edge; default ON. OFF → push segera → Edge tolak login.';

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_users_akses_edge', 'V109')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
