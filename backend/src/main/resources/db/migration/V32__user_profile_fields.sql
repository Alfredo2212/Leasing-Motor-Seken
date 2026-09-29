-- Pengguna & Akses — profil user lengkap (mockup UI)

ALTER TABLE users
    ADD COLUMN nik              VARCHAR(32)  NULL,
    ADD COLUMN email            VARCHAR(128) NULL,
    ADD COLUMN phone            VARCHAR(32)  NULL,
    ADD COLUMN jabatan          VARCHAR(128) NULL,
    ADD COLUMN departemen       VARCHAR(128) NULL,
    ADD COLUMN role_label       VARCHAR(128) NULL,
    ADD COLUMN account_status   VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    ADD COLUMN access_start_at  DATE         NULL,
    ADD COLUMN access_end_at    DATE         NULL,
    ADD COLUMN last_login_at    TIMESTAMPTZ  NULL,
    ADD COLUMN notes            TEXT         NULL,
    ADD COLUMN avatar_path      VARCHAR(512) NULL;

UPDATE users
SET account_status = CASE WHEN is_active THEN 'ACTIVE' ELSE 'INACTIVE' END
WHERE account_status = 'ACTIVE' AND is_active = FALSE;

CREATE INDEX idx_users_account_status ON users (account_status);
CREATE INDEX idx_users_role_label ON users (role_label);
CREATE UNIQUE INDEX uq_users_nik ON users (nik) WHERE nik IS NOT NULL;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_auth', '1.4.0')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
