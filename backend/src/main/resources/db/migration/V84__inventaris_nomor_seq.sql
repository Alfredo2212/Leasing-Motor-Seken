-- Sequence nomor Inventaris (INV00001…) — berbagi Berwujud + Tidak Berwujud.

CREATE TABLE IF NOT EXISTS inventaris_nomor_seq (
    id          SMALLINT PRIMARY KEY DEFAULT 1,
    next_value  BIGINT   NOT NULL DEFAULT 1,
    CONSTRAINT ck_inventaris_nomor_seq_singleton CHECK (id = 1),
    CONSTRAINT ck_inventaris_nomor_seq_next CHECK (next_value >= 1)
);

INSERT INTO inventaris_nomor_seq (id, next_value)
VALUES (1, 1)
ON CONFLICT (id) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_inventaris_nomor_seq', 'V84')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
