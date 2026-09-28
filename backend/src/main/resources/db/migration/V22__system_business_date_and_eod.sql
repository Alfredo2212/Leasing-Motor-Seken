-- Section 4B.1 — Tanggal sistem bisnis + bukti EOD manual (1 hari)
-- Seed tanggal = CURRENT_DATE di zona Asia/Jakarta saat migrasi.

CREATE TABLE system_business_date (
    id              SMALLINT       PRIMARY KEY DEFAULT 1,
    business_date   DATE           NOT NULL,
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT ck_system_business_date_singleton CHECK (id = 1)
);

INSERT INTO system_business_date (id, business_date)
VALUES (1, (CURRENT_TIMESTAMP AT TIME ZONE 'Asia/Jakarta')::date)
ON CONFLICT (id) DO NOTHING;

CREATE TABLE eod_runs (
    id                      BIGSERIAL      PRIMARY KEY,
    business_date           DATE           NOT NULL,
    status                  VARCHAR(16)    NOT NULL,
    started_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    finished_at             TIMESTAMPTZ    NULL,
    triggered_by_user_id    BIGINT         NULL REFERENCES users (id),
    error_message           VARCHAR(512)   NULL,
    steps_summary           TEXT           NULL,
    CONSTRAINT ck_eod_runs_status CHECK (status IN ('SUCCESS', 'FAILED'))
);

CREATE INDEX idx_eod_runs_business_date ON eod_runs (business_date);
CREATE INDEX idx_eod_runs_started ON eod_runs (started_at DESC);

-- Satu EOD sukses per tanggal bisnis yang ditutup
CREATE UNIQUE INDEX uq_eod_runs_success_date
    ON eod_runs (business_date)
    WHERE status = 'SUCCESS';

-- Menu baru PEMBUKUAN_EOD → assign ke SA admin (idempotent)
INSERT INTO user_menus (user_id, menu_code)
SELECT u.id, 'PEMBUKUAN_EOD'
FROM users u
WHERE u.username = 'admin'
ON CONFLICT (user_id, menu_code) DO NOTHING;

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_eod_4b1', '4B.1.1')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
