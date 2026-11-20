-- PHASE 2.5 — token reset wajah (SA CORE). Edge hapus embedding jika token push > lokal.

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS face_reset_token BIGINT NOT NULL DEFAULT 0;

COMMENT ON COLUMN users.face_reset_token IS 'Naikkan saat SA reset wajah; ikut push ke Edge.';

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_users_face_reset_token', 'V110')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
