-- Hibernate validate: CHAR(3) kode_cabang / home_branch → VARCHAR(3) (V127/V128).
ALTER TABLE license_branch_redeems
  ALTER COLUMN kode_cabang TYPE VARCHAR(3);

ALTER TABLE users
  ALTER COLUMN home_branch TYPE VARCHAR(3);

ALTER TABLE master_cabang
  ALTER COLUMN kode_cabang TYPE VARCHAR(3);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('phase_fix_cabang_kode_varchar', 'V131')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
