-- Riwayat request package zip (DELTA / FULL) dari arsip permanen.

CREATE TABLE hq_package_requests (
    id             BIGSERIAL PRIMARY KEY,
    company_id     BIGINT       NOT NULL REFERENCES hq_companies (id),
    kind           VARCHAR(16)  NOT NULL,
    version_label  VARCHAR(64)  NOT NULL,
    artifact_name  VARCHAR(256),
    issued_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    issued_by      BIGINT       NOT NULL REFERENCES hq_users (id),
    notes          VARCHAR(1000),
    CONSTRAINT ck_hq_package_kind CHECK (kind IN ('DELTA', 'FULL'))
);

CREATE INDEX idx_hq_package_company ON hq_package_requests (company_id, issued_at DESC);
CREATE INDEX idx_hq_package_kind_ver ON hq_package_requests (kind, version_label, issued_at DESC);

INSERT INTO hq_meta (meta_key, meta_value)
VALUES ('phase_17_3', 'hq_package_requests')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
