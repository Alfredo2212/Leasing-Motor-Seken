-- Hibernate validate: V135 membuat kode_cabang sebagai CHAR(3);
-- entity UserHakOtorisasi / UserLimits mengharapkan VARCHAR(3) (sama pola V131).
ALTER TABLE user_hak_otorisasi
  ALTER COLUMN kode_cabang TYPE VARCHAR(3);

ALTER TABLE user_limits
  ALTER COLUMN kode_cabang TYPE VARCHAR(3);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('phase_fix_hak_limit_kode_cabang_varchar', 'V141')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
