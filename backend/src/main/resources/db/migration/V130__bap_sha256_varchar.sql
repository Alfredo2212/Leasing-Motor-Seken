-- Unblock Hibernate validate: CHAR(64) sha256 → VARCHAR(64) (V114/V116/V117 memakai CHAR).
ALTER TABLE bap_record_files
  ALTER COLUMN sha256 TYPE VARCHAR(64);

ALTER TABLE bap_foto_file
  ALTER COLUMN sha256 TYPE VARCHAR(64);

ALTER TABLE bap_model_train_file
  ALTER COLUMN sha256 TYPE VARCHAR(64);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('phase_fix_bap_sha256_varchar', 'V130')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
