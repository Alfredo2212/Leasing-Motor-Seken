-- Phase 3.2.2 — otorisasi_requests + otorisasi_snapshots (window otor dropping)
-- Status: MENUNGGU | DISETUJUI | DITOLAK | REVISI | DIBATALKAN
-- Satu request MENUNGGU aktif per kredit (DROPPING_KREDIT)

CREATE TABLE otorisasi_requests (
    id                  BIGSERIAL PRIMARY KEY,
    jenis               VARCHAR(64)  NOT NULL,
    status              VARCHAR(32)  NOT NULL,
    jalur               VARCHAR(16)  NOT NULL,
    loan_contract_id    BIGINT       NULL,
    user_pengaju_id     BIGINT       NOT NULL,
    assignee_user_id    BIGINT       NOT NULL,
    keterangan          VARCHAR(1000) NULL,
    snapshot_ringkas    TEXT         NULL,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    decided_at          TIMESTAMPTZ  NULL,
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_otor_req_loan
        FOREIGN KEY (loan_contract_id) REFERENCES loan_contracts (id),
    CONSTRAINT fk_otor_req_pengaju
        FOREIGN KEY (user_pengaju_id) REFERENCES users (id),
    CONSTRAINT fk_otor_req_assignee
        FOREIGN KEY (assignee_user_id) REFERENCES users (id),
    CONSTRAINT ck_otor_req_jenis CHECK (
        jenis IN (
            'DROPPING_KREDIT',
            'OTOR_TRANSAKSI',
            'OTOR_REVERSAL',
            'OTOR_PELUNASAN_DIPERCEPAT'
        )
    ),
    CONSTRAINT ck_otor_req_status CHECK (
        status IN ('MENUNGGU', 'DISETUJUI', 'DITOLAK', 'REVISI', 'DIBATALKAN')
    ),
    CONSTRAINT ck_otor_req_jalur CHECK (jalur IN ('REMOTE', 'MEJA'))
);

CREATE INDEX idx_otor_req_assignee_status ON otorisasi_requests (assignee_user_id, status);
CREATE INDEX idx_otor_req_pengaju ON otorisasi_requests (user_pengaju_id);
CREATE INDEX idx_otor_req_loan ON otorisasi_requests (loan_contract_id);
CREATE INDEX idx_otor_req_jenis_status ON otorisasi_requests (jenis, status);

-- Satu MENUNGGU aktif per kredit dropping
CREATE UNIQUE INDEX uq_otor_req_menunggu_loan_dropping
    ON otorisasi_requests (loan_contract_id)
    WHERE status = 'MENUNGGU'
      AND jenis = 'DROPPING_KREDIT'
      AND loan_contract_id IS NOT NULL;

CREATE TABLE otorisasi_snapshots (
    id                      BIGSERIAL PRIMARY KEY,
    otorisasi_request_id    BIGINT       NOT NULL,
    keputusan               VARCHAR(16)  NOT NULL,
    user_pengaju_id         BIGINT       NOT NULL,
    user_otor_id            BIGINT       NOT NULL,
    catatan                 VARCHAR(1000) NULL,
    payload_json            TEXT         NOT NULL,
    created_at              TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_otor_snap_request
        FOREIGN KEY (otorisasi_request_id) REFERENCES otorisasi_requests (id),
    CONSTRAINT fk_otor_snap_pengaju
        FOREIGN KEY (user_pengaju_id) REFERENCES users (id),
    CONSTRAINT fk_otor_snap_otor
        FOREIGN KEY (user_otor_id) REFERENCES users (id),
    CONSTRAINT ck_otor_snap_keputusan CHECK (
        keputusan IN ('SETUJU', 'TOLAK', 'REVISI')
    )
);

CREATE INDEX idx_otor_snap_request ON otorisasi_snapshots (otorisasi_request_id);

INSERT INTO app_meta (meta_key, meta_value)
VALUES ('schema_otorisasi_requests', '3.2.2')
ON CONFLICT (meta_key) DO UPDATE
SET meta_value = EXCLUDED.meta_value,
    updated_at = NOW();
