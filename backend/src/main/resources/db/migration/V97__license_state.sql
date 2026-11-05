-- Offline trial license (singleton). Dates stay null until the first login.

CREATE TABLE license_state (
    id                          SMALLINT     PRIMARY KEY DEFAULT 1,
    first_login_at              TIMESTAMPTZ,
    first_login_business_date   DATE,
    unlocked_at                 TIMESTAMPTZ,
    redeemed_nonce              VARCHAR(256),
    CONSTRAINT ck_license_state_singleton CHECK (id = 1)
);

INSERT INTO license_state (id)
VALUES (1)
ON CONFLICT (id) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_license_state', 'V97')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
