-- PHASE 8.1 — antrian pending otorisasi assignee di Edge (bukan history).

CREATE TABLE IF NOT EXISTS edge_otorisasi_pending (
    core_request_id     BIGINT       PRIMARY KEY,
    assignee_user_id    BIGINT       NOT NULL,
    jenis               VARCHAR(64)  NOT NULL,
    pengaju_nama        VARCHAR(160) NOT NULL,
    assignee_nama       VARCHAR(160) NOT NULL,
    loan_contract_id    BIGINT,
    no_referensi        VARCHAR(64),
    plafon              NUMERIC(18, 2),
    snapshot_ringkas    TEXT,
    created_at_core     TIMESTAMPTZ  NOT NULL,
    -- PENDING | DECIDED | CONFIRMED
    local_status        VARCHAR(16)  NOT NULL DEFAULT 'PENDING',
    decided_aksi        VARCHAR(16),
    decided_keterangan  VARCHAR(1000),
    decided_at          TIMESTAMPTZ,
    confirm_ok          BOOLEAN,
    confirm_message     VARCHAR(512),
    confirmed_at        TIMESTAMPTZ,
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_edge_otor_local_status CHECK (local_status IN ('PENDING', 'DECIDED', 'CONFIRMED')),
    CONSTRAINT chk_edge_otor_aksi CHECK (
        decided_aksi IS NULL OR decided_aksi IN ('SETUJU', 'TOLAK', 'REVISI')
    )
);

CREATE INDEX IF NOT EXISTS idx_edge_otor_assignee_status
    ON edge_otorisasi_pending (assignee_user_id, local_status);

INSERT INTO edge_meta (meta_key, meta_value)
VALUES ('schema_edge_otorisasi_pending', 'V12')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
