-- Riwayat issue lisensi HQ (CORE / EDGE / BRANCH). Tidak ada blacklist MVP.

CREATE TABLE hq_license_issues (
    id           BIGSERIAL PRIMARY KEY,
    company_id   BIGINT       NOT NULL REFERENCES hq_companies (id),
    kind         VARCHAR(16)  NOT NULL,
    mid          VARCHAR(25)  NOT NULL,
    seat         INTEGER,
    nonce        VARCHAR(64)  NOT NULL,
    nbf          TIMESTAMPTZ  NOT NULL,
    exp          TIMESTAMPTZ  NOT NULL,
    issued_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    issued_by    BIGINT       NOT NULL REFERENCES hq_users (id),
    notes        VARCHAR(1000),
    token_prefix VARCHAR(16)  NOT NULL,
    CONSTRAINT ck_hq_license_kind CHECK (kind IN ('CORE', 'EDGE', 'BRANCH')),
    CONSTRAINT ck_hq_license_seat CHECK (
        (kind = 'BRANCH' AND seat IS NOT NULL AND seat >= 2)
        OR (kind <> 'BRANCH' AND seat IS NULL)
    ),
    CONSTRAINT uq_hq_license_nonce UNIQUE (nonce)
);

CREATE INDEX idx_hq_license_company ON hq_license_issues (company_id, issued_at DESC);
CREATE INDEX idx_hq_license_kind_mid ON hq_license_issues (kind, mid, seat);
CREATE INDEX idx_hq_license_issued_at ON hq_license_issues (issued_at DESC);

INSERT INTO hq_meta (meta_key, meta_value)
VALUES ('phase_17_2', 'hq_license_issues')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
