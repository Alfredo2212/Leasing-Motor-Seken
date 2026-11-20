-- PHASE 2.5 — embedding wajah per user (descriptor face-api.js, JSON float[]).

ALTER TABLE edge_users
    ADD COLUMN IF NOT EXISTS face_reset_token BIGINT NOT NULL DEFAULT 0;

CREATE TABLE IF NOT EXISTS edge_face_embeddings (
    core_user_id       BIGINT PRIMARY KEY REFERENCES edge_users (core_user_id) ON DELETE CASCADE,
    descriptor_json    TEXT NOT NULL,
    face_reset_token   BIGINT NOT NULL DEFAULT 0,
    enrolled_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO edge_meta (meta_key, meta_value)
VALUES ('schema_edge_face_embeddings', 'V3')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
