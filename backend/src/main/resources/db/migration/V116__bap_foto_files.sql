-- PHASE 5.1 — file Foto Agunan, status MENTAH/FINAL. Belum ada model → folder Mentah.

ALTER TABLE bap_foto_agunan
    ADD COLUMN IF NOT EXISTS klasifikasi VARCHAR(16) NOT NULL DEFAULT 'MENTAH';

ALTER TABLE bap_foto_agunan
    ADD COLUMN IF NOT EXISTS cek_ulang_upaya INTEGER NOT NULL DEFAULT 0;

ALTER TABLE bap_foto_agunan DROP CONSTRAINT IF EXISTS chk_bap_foto_klasifikasi;
ALTER TABLE bap_foto_agunan
    ADD CONSTRAINT chk_bap_foto_klasifikasi CHECK (klasifikasi IN ('MENTAH', 'FINAL'));

CREATE TABLE IF NOT EXISTS bap_foto_file (
    id             BIGSERIAL PRIMARY KEY,
    bap_id         BIGINT NOT NULL REFERENCES bap_foto_agunan (bap_id),
    original_name  VARCHAR(255) NOT NULL,
    sha256         CHAR(64) NOT NULL,
    size_bytes     BIGINT NOT NULL,
    relative_path  VARCHAR(512) NOT NULL,
    folder_label   VARCHAR(120) NOT NULL DEFAULT 'Mentah',
    hard_override  BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_bap_foto_file_bap ON bap_foto_file (bap_id, folder_label);

INSERT INTO bap_foto_file (bap_id, original_name, sha256, size_bytes, relative_path, folder_label, hard_override)
SELECT f.bap_id, f.original_name, f.sha256, f.size_bytes, f.relative_path, 'Mentah', FALSE
FROM bap_record_files f
WHERE NOT EXISTS (
    SELECT 1 FROM bap_foto_file x
    WHERE x.bap_id = f.bap_id AND x.relative_path = f.relative_path
);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_bap_foto_files', 'V116')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
