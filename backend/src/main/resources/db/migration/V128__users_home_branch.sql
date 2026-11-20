-- PHASE 10.3 — users.home_branch wajib; backfill semua user → 001.

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS home_branch CHAR(3);

UPDATE users
SET home_branch = '001'
WHERE home_branch IS NULL OR btrim(home_branch) = '';

ALTER TABLE users
    ALTER COLUMN home_branch SET DEFAULT '001',
    ALTER COLUMN home_branch SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'fk_users_home_branch_master_cabang'
    ) THEN
        ALTER TABLE users
            ADD CONSTRAINT fk_users_home_branch_master_cabang
            FOREIGN KEY (home_branch) REFERENCES master_cabang (kode_cabang);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_users_home_branch ON users (home_branch);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_users_home_branch', 'V128')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
